package dev.amberkoukuro.mc.atherium.neo1_21_1.residue;

import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;

/** The elemental debuffs, shown in game as "Residue; <name>". */
public enum Residue {
    BLAZE(0xE2663C, 5, 60),
    CURRENT(0x4C8CF0, 1, 100),
    FREEZE(0xA8E0F5, 5, 100),
    ENTROPY(0x2A2240, 5, 100),
    DEREFERENCE(0x8A5CD8, 1, 100),
    BLOOM(0x3CAE72, 3, 100);

    public final int color;
    public final int maxStacks;
    public final int durationTicks;

    Residue(int color, int maxStacks, int durationTicks) {
        this.color = color;
        this.maxStacks = maxStacks;
        this.durationTicks = durationTicks;
    }

    public String id() {
        return "residue_" + name().toLowerCase(Locale.ROOT);
    }

    public Holder<MobEffect> effect() {
        return ResidueEffects.holder(this);
    }
}
