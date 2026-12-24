package dev.amberkoukuro.mc.atherium.neo1_21_1.spell;

import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.CrystalColor;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusParts;
import net.minecraft.server.level.ServerPlayer;

/** Who is casting, through what, and how hard. */
public record CastContext(ServerPlayer player, FocusParts focus, float power) {
    public CrystalColor color() {
        return focus.color();
    }
}
