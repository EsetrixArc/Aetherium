package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import net.minecraft.client.Minecraft;

public final class SpellClock {
    private static float ticks;

    private SpellClock() {
    }

    public static float now() {
        return ticks;
    }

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
}
