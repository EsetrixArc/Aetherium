package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import net.minecraft.client.multiplayer.ClientLevel;

/** Something that plays for a while: it remembers when it began and draws itself from the time since. */
public interface Effect {
    /** Removed once true. */
    boolean finished(float time);

    /** Once a client tick, for particles, sounds, shakes and flashes. */
    default void tick(ClientLevel level, float time) {}

    void draw(Canvas canvas, float time, float partial);
}
