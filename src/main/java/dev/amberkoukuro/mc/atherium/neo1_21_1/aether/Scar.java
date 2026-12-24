package dev.amberkoukuro.mc.atherium.neo1_21_1.aether;

import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.School;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Lasting marks from surviving Collapse: one boon and one flaw each. */
public enum Scar {
    EMBER_VEINS, RIME_SKIN, STATIC_PULSE, BARK_HAND, GRAVE_SIGHT, HOLLOW_EYE;

    public static Scar of(School school) {
        return switch (school) {
            case ELEMENTALISM -> EMBER_VEINS;
            case ASTRAL, CHRONOMANCY -> RIME_SKIN;
            case ARCANA, THAUMATURGY -> STATIC_PULSE;
            case VERDANCY -> BARK_HAND;
            case NECROMANCY -> GRAVE_SIGHT;
            case ILLUSION, OCCULT -> HOLLOW_EYE;
        };
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("scar.atherium." + id());
    }
}
