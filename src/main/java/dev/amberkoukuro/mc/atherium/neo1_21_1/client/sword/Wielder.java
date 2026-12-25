package dev.amberkoukuro.mc.atherium.neo1_21_1.client.sword;

import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.Swords;
import net.minecraft.world.phys.Vec3;

final class Wielder {
    byte pose = Swords.NONE, previous = Swords.NONE;
    float since = -1000;
    Vec3 drag = Vec3.ZERO, dragOld = Vec3.ZERO;
    float air, airOld;

    void change(byte to, float at) {
        previous = pose;
        pose = to;
        since = at;
    }
}
