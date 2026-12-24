package dev.amberkoukuro.mc.atherium.neo1_21_1.mana;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class ManaEvents {
    public static final TagKey<DamageType> BYPASSES_MANA_SHIELD =
            TagKey.create(Registries.DAMAGE_TYPE, Atherium.id("bypasses_mana_shield"));

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) {
            return;
        }
        Mana.tick(player);
        // Spawned by the server so that everyone nearby can see the shield.
        if (Mana.get(player).shield() && player.tickCount % 4 == 0) {
            double angle = player.tickCount * 0.35;
            player.serverLevel().sendParticles(ParticleTypes.ENCHANTED_HIT,
                    player.getX() + Math.cos(angle) * 0.8, player.getY() + 1, player.getZ() + Math.sin(angle) * 0.8,
                    2, 0, 0.35, 0, 0);
        }
    }

    @SubscribeEvent
    static void damage(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof ServerPlayer player && !event.getSource().is(BYPASSES_MANA_SHIELD)) {
            event.setNewDamage(Mana.absorb(player, event.getNewDamage()));
        }
    }

    // A client starts with no mana information, and a new player entity needs it again.
    @SubscribeEvent
    static void login(PlayerEvent.PlayerLoggedInEvent event) {
        sync(event);
    }

    @SubscribeEvent
    static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        sync(event);
    }

    @SubscribeEvent
    static void changeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        sync(event);
    }

    private static void sync(PlayerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Mana.sync(player);
            Magic.sync(player);
        }
    }

    private ManaEvents() {}
}
