package dev.amberkoukuro.mc.atherium.neo1_21_1.ritual;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class RiteEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, Atherium.MODID);
    public static final DeferredHolder<MobEffect, MobEffect> MOONLIT =
            EFFECTS.register("moonlit", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xC8D8FF) {
            });

    public static final float MANA = 50, REGEN = 1.5F;

    private RiteEffects() {
    }
}
