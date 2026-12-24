package dev.amberkoukuro.mc.atherium.neo1_21_1.magic;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** The nine schools. Each is meant to change how you play, not just the damage colour. */
public enum School {
    ARCANA(0x5A8CE0, "Matrix editing: extra slots and modifiers"),
    ELEMENTALISM(0xE2663C, "Reactions between elements"),
    VERDANCY(0x3CAE72, "Symbiosis: living gear grows and adapts"),
    NECROMANCY(0xC22038, "Soul vessels keep the creature's traits"),
    CHRONOMANCY(0xE0B94A, "Temporal Debt: borrowed time is repaid"),
    ASTRAL(0x9FD8F0, "The sky matters: moon and constellations"),
    ILLUSION(0xD070C8, "Belief: unnoticed illusions are stronger"),
    THAUMATURGY(0x9AA6C4, "Circuits of runes and conduits"),
    OCCULT(0x7A4AB8, "Pacts: power for a permanent condition");

    public final int color;
    /** TODO stub: the school mechanics are described here but not yet simulated. */
    public final String mechanic;

    School(int color, String mechanic) {
        this.color = color;
        this.mechanic = mechanic;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("school.atherium." + id());
    }
}
