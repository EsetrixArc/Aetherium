package dev.amberkoukuro.mc.atherium.neo1_21_1.realm;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class RealmEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, Atherium.MODID);
    /** Dual Ascension: every move echoed, nothing to pay for them. */
    public static final DeferredHolder<MobEffect, MobEffect> ASCENSION =
            EFFECTS.register("dual_ascension", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xFFD27A) {});

    private RealmEffects() {}
}
