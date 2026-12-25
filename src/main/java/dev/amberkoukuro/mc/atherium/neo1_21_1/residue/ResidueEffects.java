package dev.amberkoukuro.mc.atherium.neo1_21_1.residue;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

public final class ResidueEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, Atherium.MODID);
    public static final DeferredHolder<MobEffect, MobEffect> WEAK_ENTROPY =
            EFFECTS.register("residue_entropy_weakened", () -> entropy(0.5));
    private static final Map<Residue, DeferredHolder<MobEffect, MobEffect>> HOLDERS = new EnumMap<>(Residue.class);

    static {
        for (Residue residue : Residue.values()) {
            HOLDERS.put(residue, EFFECTS.register(residue.id(), () -> create(residue)));
        }
    }

    private ResidueEffects() {
    }

    private static MobEffect create(Residue residue) {
        return switch (residue) {
            case BLAZE -> new Effect(residue.color).addAttributeModifier(Attributes.ARMOR, id("blaze"),
                    Operation.ADD_MULTIPLIED_TOTAL, amp -> -Math.min(1 - Math.pow(0.5, amp + 1), 0.95));
            case FREEZE -> new Effect(residue.color)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, id("freeze_move"),
                            Operation.ADD_MULTIPLIED_TOTAL, amp -> amp >= 4 ? -1.0 : -0.25)
                    .addAttributeModifier(Attributes.ATTACK_SPEED, id("freeze_attack"),
                            Operation.ADD_MULTIPLIED_TOTAL, amp -> amp >= 4 ? -1.0 : -0.25);
            case CURRENT -> new Effect(residue.color).addAttributeModifier(Attributes.MOVEMENT_SPEED,
                    id("current_stun"), -1, Operation.ADD_MULTIPLIED_TOTAL);
            case ENTROPY -> entropy(1);
            case DEREFERENCE, BLOOM -> new Effect(residue.color);
        };
    }

    private static MobEffect entropy(double strength) {
        return new Effect(Residue.ENTROPY.color).addAttributeModifier(Attributes.MAX_HEALTH, id("entropy"),
                Operation.ADD_MULTIPLIED_TOTAL, amp -> -Math.min(0.10 + 0.05 * amp, 0.30) * strength);
    }

    private static ResourceLocation id(String path) {
        return Atherium.id("residue." + path);
    }

    public static Holder<MobEffect> holder(Residue residue) {
        return HOLDERS.get(residue);
    }

    private static final class Effect extends MobEffect {
        private Effect(int color) {
            super(MobEffectCategory.HARMFUL, color);
        }
    }
}
