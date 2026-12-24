package dev.amberkoukuro.mc.atherium.neo1_21_1.sword;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class SwordEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, Atherium.MODID);
    /** "Divine Dream: Sword Dance": spell damage is up by half while the swords are wings. */
    public static final DeferredHolder<MobEffect, MobEffect> DANCE =
            EFFECTS.register("sword_dance", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x9FD8FF) {});
    public static final float DANCE_BONUS = 1.5F;

    private SwordEffects() {}
}
