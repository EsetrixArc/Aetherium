package dev.amberkoukuro.mc.atherium.neo1_21_1.client.realm;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Mesh;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Xform;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** The colours of the two realms and the shapes their moves share. */
final class Fx {
    static final int GOLD = 0xFFD27A, PALE_GOLD = 0xFFF2C8, DEEP_GOLD = 0xC87A06, VIOLET = 0xB58CFF,
            PALE_VIOLET = 0xE6D8FF, DEEP_VIOLET = 0x4A1FB0, NIGHT = 0x14082E, WHITE = 0xFFFFFF;

    static int colour(boolean gold) {
        return gold ? GOLD : VIOLET;
    }

    static int pale(boolean gold) {
        return gold ? PALE_GOLD : PALE_VIOLET;
    }

    static int deep(boolean gold) {
        return gold ? DEEP_GOLD : DEEP_VIOLET;
    }

    /** A mesh standing at {@code at}, turned by {@code yaw} radians, {@code scale} times its built size. */
    static Xform stand(Vec3 at, float yaw, float scale, float alpha) {
        return new Xform(at, new Quaternionf().rotationY(yaw), scale, alpha);
    }

    /** The same, hung upside down. */
    static Xform hang(Vec3 at, float yaw, float scale, float alpha) {
        return new Xform(at, new Quaternionf().rotationY(yaw).rotateX((float) Math.PI), scale, alpha);
    }

    /** A tumbling piece. */
    static Xform tumble(Vec3 at, float spinX, float spinY, float spinZ, float scale, float alpha) {
        return new Xform(at, new Quaternionf().rotationXYZ(spinX, spinY, spinZ), scale, alpha);
    }

    /**
     * A column of light from one point to another: a white heart, the realm's colour round it and its deep
     * shade laid under so that it reads against a bright sky.
     */
    static void pillar(Canvas canvas, Vec3 from, Vec3 to, float width, boolean gold, float alpha) {
        if (alpha <= 0.01F) {
            return;
        }
        ribbon(canvas, from, to, width * 1.9F, deep(gold), alpha * 0.55F, true);
        canvas.beam(from, to, width * 1.7F, Canvas.colour(colour(gold), alpha * 0.85F));
        canvas.beam(from, to, width * 0.65F, Canvas.colour(WHITE, alpha));
    }

    /** A flat strip between two points, turned to the camera, soft at its edges. */
    static void ribbon(Canvas canvas, Vec3 from, Vec3 to, float width, int rgb, float alpha, boolean veil) {
        Vec3 side = to.subtract(from).cross(canvas.eye().subtract(from));
        if (side.lengthSqr() < 1e-6) {
            return;
        }
        side = side.normalize().scale(width / 2);
        int solid = Canvas.colour(rgb, alpha), clear = Canvas.colour(rgb, 0);
        for (Vec3 edge : new Vec3[] {side, side.scale(-1)}) {
            if (veil) {
                canvas.veil(from, from.add(edge), to.add(edge), to, solid, clear, clear, solid);
            } else {
                canvas.quad(from, from.add(edge), to.add(edge), to, solid, clear, clear, solid);
            }
        }
    }

    /** Little lights flying out from a point and falling: {@code age} ticks since they burst. */
    static void sparks(Canvas canvas, Vec3 at, int seed, int count, float age, float life, float speed, int rgb) {
        if (age < 0 || age >= life) {
            return;
        }
        float left = 1 - age / life;
        for (int i = 0; i < count; i++) {
            double turn = i * 2.399963 + seed, rise = (i * 0.754877 + seed * 0.13) % 1 * 1.4 - 0.35;
            double reach = speed * (0.45 + (i * 0.569840) % 1 * 0.75);
            Vec3 way = new Vec3(Math.cos(turn), rise, Math.sin(turn)).normalize().scale(reach);
            float t = age;
            Vec3 p = at.add(way.scale(t)).add(0, -0.014 * t * t, 0);
            Vec3 back = p.subtract(way.scale(1.6)).add(0, 0.02 * t, 0);
            canvas.beam(back, p, 0.14F * left + 0.04F, Canvas.colour(rgb, left));
        }
    }

    /** A burst of shards of tower thrown outward, tumbling. */
    static void rubble(Canvas canvas, Mesh mesh, Vec3 at, int seed, int count, float age, float life, float speed,
            float size) {
        if (age < 0 || age >= life) {
            return;
        }
        float left = Math.min(1, (life - age) / (life * 0.35F));
        for (int i = 0; i < count; i++) {
            double turn = i * 2.399963 + seed, rise = (i * 0.754877) % 1 * 1.1 - 0.1;
            double reach = speed * (0.4 + (i * 0.569840) % 1 * 0.8);
            Vec3 p = at.add(Math.cos(turn) * reach * age, rise * reach * age - 0.018 * age * age,
                    Math.sin(turn) * reach * age);
            float spin = age * (0.12F + (i % 5) * 0.05F);
            float big = size * (0.6F + (i % 4) * 0.25F);
            // A piece about to fill the lens fades out of the way.
            float clear = (float) net.minecraft.util.Mth.clamp((canvas.eye().distanceTo(p) - big * 1.5) / (big * 2), 0,
                    1);
            canvas.solid(mesh, tumble(p, spin + i, spin * 0.7F, i * 1.7F, big, left * clear),
                    Canvas.colour(WHITE, 1) & 0xFFFFFF, 0.55F);
        }
    }

    private Fx() {}
}
