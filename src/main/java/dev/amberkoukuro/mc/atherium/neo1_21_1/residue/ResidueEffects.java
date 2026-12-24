package dev.amberkoukuro.mc.atherium.neo1_21_1.residue;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** One status effect per Residue; the amplifier is the stack count minus one. */
public final class ResidueEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, Atherium.MODID);
    private static final Map<Residue, DeferredHolder<MobEffect, MobEffect>> HOLDERS = new EnumMap<>(Residue.class);
    /** Entropy at half strength, for bosses and players. Same name in game. */
    public static final DeferredHolder<MobEffect, MobEffect> WEAK_ENTROPY =
            EFFECTS.register("residue_entropy_weakened", () -> entropy(0.5));

    private static final class Effect extends MobEffect {
        private Effect(int color) {
            super(MobEffectCategory.HARMFUL, color);
        }
    }

    static {
        for (Residue residue : Residue.values()) {
            HOLDERS.put(residue, EFFECTS.register(residue.id(), () -> create(residue)));
        }
    }

    private static MobEffect create(Residue residue) {
        return switch (residue) {
            // Armor halves per stack, compounding, capped at 95%.
            case BLAZE -> new Effect(residue.color).addAttributeModifier(Attributes.ARMOR, id("blaze"),
                    Operation.ADD_MULTIPLIED_TOTAL, amp -> -Math.min(1 - Math.pow(0.5, amp + 1), 0.95));
            // At five stacks the target is frozen in place.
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

    /** -10% max health on the first stack, -5% per stack after it, up to -30%. */
    private static MobEffect entropy(double strength) {
        return new Effect(Residue.ENTROPY.color).addAttributeModifier(Attributes.MAX_HEALTH, id("entropy"),
                Operation.ADD_MULTIPLIED_TOTAL, amp -> -Math.min(0.10 + 0.05 * amp, 0.30) * strength);
    }

    private static net.minecraft.resources.ResourceLocation id(String path) {
        return Atherium.id("residue." + path);
    }

    public static Holder<MobEffect> holder(Residue residue) {
        return HOLDERS.get(residue);
    }

    private ResidueEffects() {}
}
