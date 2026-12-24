package dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Every registered kit, and what they share on the server: the clock that runs their timelines,
 * cooldowns, and the protection of players who are watching a cutscene.
 */
public final class SpellKits {
    private static final Map<ResourceLocation, SpellKit> KITS = new LinkedHashMap<>();

    private record Task(SpellKit kit, UUID owner, ResourceKey<Level> dimension, long at, Consumer<ServerPlayer> run) {}

    private record Cooling(UUID player, ResourceLocation kit, String ability) {}

    private static final List<Task> TASKS = new ArrayList<>();
    private static final Map<Cooling, Long> READY = new HashMap<>();
    private static final Map<UUID, Long> PROTECTED = new HashMap<>();
    private static final Map<UUID, Long> SOFT_LANDING = new HashMap<>();

    /** Call while the mod is being built, once for each kit. */
    public static void register(SpellKit kit) {
        if (KITS.put(kit.id(), kit) != null) {
            throw new IllegalStateException("Two spell kits named " + kit.id());
        }
    }

    static SpellKit get(ResourceLocation id) {
        return KITS.get(id);
    }

    // --- protection and cooldowns ----------------------------------------------

    /** Nothing but the unstoppable hurts them for this long, and the fall afterwards is forgiven. */
    public static void protect(ServerPlayer player, int ticks) {
        long now = SpellKit.now(player);
        PROTECTED.put(player.getUUID(), now + ticks);
        SOFT_LANDING.put(player.getUUID(), now + ticks + 80);
    }

    public static boolean isProtected(LivingEntity entity) {
        return lasting(PROTECTED, entity);
    }

    private static boolean lasting(Map<UUID, Long> until, LivingEntity entity) {
        Long end = until.get(entity.getUUID());
        return end != null && entity.level().getGameTime() < end;
    }

    static void cool(ServerPlayer player, SpellKit kit, Ability ability, long ticks) {
        READY.put(new Cooling(player.getUUID(), kit.id(), ability.id()), SpellKit.now(player) + ticks);
    }

    static int cooling(ServerPlayer player, SpellKit kit, Ability ability) {
        long ready = READY.getOrDefault(new Cooling(player.getUUID(), kit.id(), ability.id()), 0L);
        return (int) Math.max(0, ready - SpellKit.now(player));
    }

    public static void clearCooldowns(ServerPlayer player) {
        READY.keySet().removeIf(c -> c.player.equals(player.getUUID()));
        KITS.values().forEach(kit -> kit.refresh(player));
    }

    // --- timelines ----------------------------------------------------------------

    static void later(SpellKit kit, ServerPlayer owner, int ticks, Consumer<ServerPlayer> run) {
        TASKS.add(new Task(kit, owner.getUUID(), owner.level().dimension(), SpellKit.now(owner) + ticks, run));
    }

    static void cancel(SpellKit kit, ServerPlayer owner) {
        TASKS.removeIf(task -> task.kit == kit && task.owner.equals(owner.getUUID()));
    }

    private static void run(MinecraftServer server) {
        // Tasks may add tasks, so take the due ones out first.
        List<Task> due = new ArrayList<>();
        TASKS.removeIf(task -> {
            ServerPlayer owner = server.getPlayerList().getPlayer(task.owner);
            if (owner == null || !owner.isAlive() || owner.level().dimension() != task.dimension) {
                return true;
            }
            if (owner.level().getGameTime() < task.at) {
                return false;
            }
            due.add(task);
            return true;
        });
        for (Task task : due) {
            task.run.accept(server.getPlayerList().getPlayer(task.owner));
        }
    }

    // --- events -------------------------------------------------------------------

    @SubscribeEvent
    static void tick(ServerTickEvent.Post event) {
        run(event.getServer());
        for (ServerPlayer player : List.copyOf(event.getServer().getPlayerList().getPlayers())) {
            if (player.isAlive()) {
                KITS.values().forEach(kit -> kit.tick(player));
            }
        }
    }

    @SubscribeEvent
    static void damage(LivingIncomingDamageEvent event) {
        if (isProtected(event.getEntity()) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
            return;
        }
        KITS.values().forEach(kit -> kit.incomingDamage(event));
    }

    @SubscribeEvent
    static void fall(LivingFallEvent event) {
        if (lasting(SOFT_LANDING, event.getEntity())) {
            event.setCanceled(true);
        }
    }

    private static void end(Object entity) {
        if (entity instanceof ServerPlayer player) {
            TASKS.removeIf(task -> task.owner.equals(player.getUUID()));
            PROTECTED.remove(player.getUUID());
            KITS.values().forEach(kit -> kit.end(player));
        }
    }

    @SubscribeEvent
    static void death(LivingDeathEvent event) {
        end(event.getEntity());
    }

    @SubscribeEvent
    static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        end(event.getEntity());
    }

    @SubscribeEvent
    static void travel(PlayerEvent.PlayerChangedDimensionEvent event) {
        end(event.getEntity());
    }

    @SubscribeEvent
    static void track(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof ServerPlayer owner) {
            KITS.values().forEach(kit -> kit.show(viewer, owner));
        }
    }

    @SubscribeEvent
    static void stopped(ServerStoppedEvent event) {
        TASKS.clear();
        READY.clear();
        PROTECTED.clear();
        SOFT_LANDING.clear();
        KITS.values().forEach(SpellKit::reset);
    }

    private SpellKits() {}
}
