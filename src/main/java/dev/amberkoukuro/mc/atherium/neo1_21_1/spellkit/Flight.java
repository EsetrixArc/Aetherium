package dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.neoforge.common.NeoForgeMod;

/** Lending a player flight. Each lender uses its own {@code key}, so they never take back each other's. */
public final class Flight {
    public static void grant(ServerPlayer player, ResourceLocation key) {
        AttributeInstance attribute = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (attribute != null) {
            attribute.addOrUpdateTransientModifier(
                    new AttributeModifier(key, 1, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    public static void revoke(ServerPlayer player, ResourceLocation key) {
        AttributeInstance attribute = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (attribute != null && attribute.getModifier(key) != null) {
            attribute.removeModifier(key);
            if (!player.mayFly()) {
                ground(player);
            }
        }
    }

    /** Stops them flying now and lets them down gently. */
    public static void ground(ServerPlayer player) {
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        if (!player.onGround() && !player.getAbilities().instabuild) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0, false, false, true));
        }
    }

    private Flight() {}
}
