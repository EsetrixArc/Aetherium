package dev.amberkoukuro.mc.atherium.neo1_21_1.client.sword;

import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.Swords;
import net.minecraft.world.phys.Vec3;

/** One player's swords as this client knows them. */
final class Wielder {
    byte pose = Swords.NONE, previous = Swords.NONE;
    /** Clock time the pose changed. */
    float since = -1000;
    /** Smoothed velocity, which the swords trail behind. */
    Vec3 drag = Vec3.ZERO, dragOld = Vec3.ZERO;
    /** 1 when off the ground, 0 when on it, smoothed. */
    float air, airOld;

    void change(byte to, float at) {
        previous = pose;
        pose = to;
        since = at;
    }
}
