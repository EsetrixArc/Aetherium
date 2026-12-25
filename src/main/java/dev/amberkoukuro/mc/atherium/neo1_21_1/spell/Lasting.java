package dev.amberkoukuro.mc.atherium.neo1_21_1.spell;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.*;
import java.util.function.IntConsumer;

@EventBusSubscriber(modid = Atherium.MODID)
public final class Lasting {
    static final String STASIS = "atherium:stasis", DECOY = "atherium:decoy", NO_FALL = "atherium:noFall";
    private static final int REMEMBERED = 11;
    private static final List<Work> WORK = new ArrayList<>();
    private static final Map<UUID, Deque<Moment>> PAST = new HashMap<>();

    private Lasting() {
    }

    static void during(ServerLevel level, int ticks, IntConsumer run) {
        WORK.add(new Work(level, level.getGameTime() + 1, ticks, run));
    }

    public static Moment past(ServerPlayer player) {
        var moments = PAST.get(player.getUUID());
        return moments == null || moments.isEmpty() ? null : moments.getFirst();
    }

    public static void rewind(ServerPlayer player, Moment moment) {
        ServerLevel level = player.serverLevel();
        Vec3 from = player.position();
        for (int i = 0; i <= 20; i++) {
            Vec3 at = from.lerp(moment.at(), i / 20.0);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 1, at.z, 6, 0.2, 0.4, 0.2, 0.01);
        }
        player.stopRiding();
        player.connection.teleport(moment.at().x, moment.at().y, moment.at().z, moment.yaw(), moment.pitch());
        player.setHealth(Math.max(player.getHealth(), moment.health()));
        player.clearFire();
        player.fallDistance = 0;
    }

    @SubscribeEvent
    static void remember(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.isAlive() && player.tickCount % 10 == 0) {
            var moments = PAST.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
            moments.add(new Moment(player.position(), player.getYRot(), player.getXRot(), player.getHealth()));
            while (moments.size() > REMEMBERED) {
                moments.removeFirst();
            }
        }
    }

    @SubscribeEvent
    static void changed(PlayerEvent.PlayerChangedDimensionEvent event) {
        PAST.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    static void respawned(PlayerEvent.PlayerRespawnEvent event) {
        PAST.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    static void left(PlayerEvent.PlayerLoggedOutEvent event) {
        PAST.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    static void work(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || WORK.isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        for (Work work : List.copyOf(WORK)) {
            if (work.level != level) {
                continue;
            }
            int t = (int) (now - work.from);
            if (t >= 0 && t < work.ticks) {
                work.run.accept(t);
            }
            if (t >= work.ticks - 1) {
                WORK.remove(work);
            }
        }
    }

    @SubscribeEvent
    static void release(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (entity.level().isClientSide || !(entity instanceof Mob || entity instanceof ArmorStand)) {
            return;
        }
        var data = entity.getPersistentData();
        long now = entity.level().getGameTime();
        if (entity instanceof Mob mob && data.contains(STASIS) && now >= data.getLong(STASIS)) {
            data.remove(STASIS);
            mob.setNoAi(false);
        }
        if (entity instanceof ArmorStand stand && data.contains(DECOY)) {
            ServerLevel level = (ServerLevel) entity.level();
            if (now >= data.getLong(DECOY)) {
                level.sendParticles(ParticleTypes.CLOUD, stand.getX(), stand.getY() + 1, stand.getZ(), 30, 0.3, 0.6,
                        0.3, 0.02);
                stand.discard();
            } else if (stand.tickCount % 10 == 1) {
                for (Mob mob : level.getEntitiesOfClass(Mob.class, stand.getBoundingBox().inflate(16),
                        m -> m instanceof Enemy)) {
                    if (mob.getTarget() == null || mob.getTarget().getUUID().equals(data.getUUID("atherium:of"))) {
                        mob.setTarget(null);
                        mob.getNavigation().moveTo(stand, 1.1);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    static void fooled(LivingChangeTargetEvent event) {
        var target = event.getNewAboutToBeSetTarget();
        if (target != null && target.getPersistentData().getLong("atherium:hidden") > target.level().getGameTime()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void landed(LivingFallEvent event) {
        var data = event.getEntity().getPersistentData();
        if (data.getLong(NO_FALL) > event.getEntity().level().getGameTime()) {
            data.remove(NO_FALL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void stopped(ServerStoppedEvent event) {
        WORK.clear();
        PAST.clear();
    }

    private record Work(ServerLevel level, long from, int ticks, IntConsumer run) {
    }

    public record Moment(Vec3 at, float yaw, float pitch, float health) {
    }
}
