package dev.amberkoukuro.mc.atherium.neo1_21_1.progression;

import net.minecraft.network.chat.Component;

import java.util.Locale;

public enum Stage {
    AWAKENING(0xB8C4D8), STUDY(0x6FA8F0), PRACTICE(0x58C98A), MASTERY(0xF0B448), BEYOND(0xB98CFF);

    public final int color;

    Stage(int color) {
        this.color = color;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("stage.atherium." + id());
    }
}
