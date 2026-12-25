package dev.amberkoukuro.mc.atherium.neo1_21_1.mana;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Casting;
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

    private ManaEvents() {
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) {
            return;
        }
        Mana.tick(player);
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

    @SubscribeEvent
    static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Casting.setOvercasting(player, false);
        }
        sync(event);
    }

    @SubscribeEvent
    static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!event.isEndConquered() && event.getEntity() instanceof ServerPlayer player) {
            Magic.get(player).entropy = 0;
        }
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
}
