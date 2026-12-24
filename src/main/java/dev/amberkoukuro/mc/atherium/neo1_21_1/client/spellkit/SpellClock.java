package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import net.minecraft.client.Minecraft;

/** Ticks of game time seen by this client, for timing animations. It stands still while the world does. */
public final class SpellClock {
    private static float ticks;

    public static float now() {
        return ticks;
    }

    /** Smooth between ticks, for drawing. */
    public static float time(float partial) {
        return ticks + (running() ? partial : 0);
    }

    static boolean running() {
        var level = Minecraft.getInstance().level;
        return level != null && level.tickRateManager().runsNormally();
    }

    static void advance() {
        ticks++;
    }

    private SpellClock() {}
}
