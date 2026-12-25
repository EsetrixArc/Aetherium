package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import net.minecraft.client.multiplayer.ClientLevel;

public interface Effect {
    boolean finished(float time);

    default void tick(ClientLevel level, float time) {
    }

    void draw(Canvas canvas, float time, float partial);
}
