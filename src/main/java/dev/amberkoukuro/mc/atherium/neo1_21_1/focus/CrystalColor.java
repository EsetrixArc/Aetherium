package dev.amberkoukuro.mc.atherium.neo1_21_1.focus;

import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residue;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Crystal colour decides what the spell leaves behind, plus a passive. */
public enum CrystalColor {
    AZURE(0x3E7CCF, Residue.CURRENT),
    FROST(0xA8DCF5, Residue.FREEZE),
    VOID(0x3A405C, Residue.DEREFERENCE),
    ARCANE(0x8A5CD8, null),
    VERDANT(0x30AE7A, Residue.BLOOM),
    EMBER(0xE2573C, Residue.BLAZE);

    public final int rgb;
    public final Residue residue;

    CrystalColor(int rgb, Residue residue) {
        this.rgb = rgb;
        this.residue = residue;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("color.atherium." + id());
    }
}
