package dev.amberkoukuro.mc.atherium.neo1_21_1.client.sword;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Body;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Xform;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.Swords;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Where a player's own nine swords hang. Slot 0 is underfoot; 1 to 4 climb from the left of it into
 * the start of a spiral; 5 to 8 sit off the right shoulder, pointing at the feet.
 */
final class Poses {
    /** Hilt end and point of each hovering sword: x, y, z. */
    private static final double[][] HILT = {null,
            {-1.70, 0.42, -0.45}, {-1.82, 1.46, -0.55}, {-1.52, 2.46, -0.65}, {-0.86, 3.22, -0.70},
            {0.55, 2.98, -0.55}, {1.16, 2.78, -0.60}, {1.68, 2.38, -0.65}, {2.04, 1.86, -0.70}};
    private static final double[][] TIP = {null,
            {-0.45, 0.04, -0.25}, {-0.66, 0.56, -0.35}, {-0.72, 1.20, -0.45}, {-0.52, 1.84, -0.50},
            {0.46, 1.56, -0.40}, {0.70, 1.40, -0.45}, {0.90, 1.20, -0.50}, {1.06, 0.95, -0.55}};

    static Xform slot(Body body, Wielder w, byte pose, int i, float time, float partial) {
        Vec3 drag = w.dragOld.lerp(w.drag, partial);
        if (i == 0) {
            return under(body, w, pose, drag, time, partial);
        }
        // The outer swords lag further behind than the inner ones.
        Vec3 lag = drag.scale(-(0.7 + (i - 1) % 4 * 0.3));
        if (lag.lengthSqr() > 0.6) {
            lag = lag.normalize().scale(0.775);
        }
        double bob = 0.045 * Mth.sin(time * 0.1F + i * 1.7F);
        boolean left = i <= 4;
        if (pose == Swords.WINGS) {
            return wing(body, i, left, time).shifted(lag.scale(0.5));
        }
        double[] h = HILT[i], t = TIP[i];
        Vec3 along = body.dir(t[0] - h[0], t[1] - h[1], t[2] - h[2]);
        double length = along.length();
        if (pose == Swords.NONE) {
            // Gathered and unlit, low behind the player: where swords come from and go to.
            return Xform.of(body.point((h[0] + t[0]) * 0.2, (h[1] + t[1]) * 0.5 - 1.0, -0.5), along,
                    body.dir(0, 0, -1), length * 0.35).fade(0);
        }
        Vec3 middle = body.point((h[0] + t[0]) / 2, (h[1] + t[1]) / 2 + bob, (h[2] + t[2]) / 2).add(lag);
        return Xform.of(middle, along, body.dir(0, 0, -1), length);
    }

    /** Six of the eight become two fans of three; the other two keep watch at the hips. */
    private static Xform wing(Body body, int i, boolean left, float time) {
        int side = left ? -1 : 1;
        if (i == 4 || i == 8) {
            double bob = 0.06 * Mth.sin(time * 0.12F + i);
            return Xform.of(body.point(side * 1.05, 0.8 + bob, 0.2), body.dir(0, -0.6, 0.8), body.dir(side, 0, 0), 1.3);
        }
        int k = (i - 1) % 4;
        float flap = Mth.sin(time * 0.17F - k * 0.55F);
        double angle = Math.toRadians(36 + k * 34 + flap * 7);
        Vec3 along = body.dir(side * Math.sin(angle), Math.cos(angle), -0.3 - 0.08 * flap).normalize();
        double length = 2.15 - k * 0.28;
        Vec3 root = body.point(side * 0.2, 1.32, -0.34);
        return Xform.of(root.add(along.scale(0.32 + length / 2)), along, body.dir(0, 0, -1), length);
    }

    /** The sword that carries them: flat beneath the feet aloft, slung behind the calves on foot. */
    private static Xform under(Body body, Wielder w, byte pose, Vec3 drag, float time, float partial) {
        float air = Mth.lerp(partial, w.airOld, w.air);
        double pitch = Mth.clamp(drag.y * 0.9, -0.4, 0.4);
        Xform aloft = Xform.of(body.point(0, -0.08 + 0.02 * Mth.sin(time * 0.12F), 0.12), body.dir(0, pitch, 1),
                body.dir(0, 1, 0), 2.1);
        Xform aground = Xform.of(body.point(0, 0.42 + 0.04 * Mth.sin(time * 0.1F), -0.6), body.dir(1, 0.1, 0),
                body.dir(0, 0, -1), 1.5);
        Xform x = aground.mix(aloft, air);
        return pose == Swords.NONE ? new Xform(x.pos(), x.rot(), x.length() * 0.3F, 0) : x;
    }

    /** The sword in a slot right now, part way through any change of pose. */
    static Xform current(Player player, Wielder w, int i, float time, float partial) {
        Body body = Body.of(player, partial);
        boolean wings = w.pose == Swords.WINGS || w.previous == Swords.WINGS;
        float delay = i == 0 ? 0 : wings ? (i - 1) % 4 * 0.9F : i * 0.9F;
        float k = Xform.ramp(time - w.since - delay, 0, 10);
        Xform to = slot(body, w, w.pose, i, time, partial);
        return k >= 1 ? to : slot(body, w, w.previous, i, time, partial).mix(to, k);
    }

    private Poses() {}
}
