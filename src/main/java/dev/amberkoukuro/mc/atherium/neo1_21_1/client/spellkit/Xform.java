package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Where one model is: its middle, which way it points (the mesh's +Y) and faces (+Z), how long it is in
 * blocks and how solid. With the easing functions that animations are written in.
 */
public record Xform(Vec3 pos, Quaternionf rot, float length, float alpha) {
    /** Pointing along {@code along}, its flat turned towards {@code face} as nearly as that allows. */
    public static Xform of(Vec3 pos, Vec3 along, Vec3 face, double length) {
        Vector3f y = along.toVector3f();
        if (y.lengthSquared() < 1e-8F) {
            y.set(0, 1, 0);
        }
        y.normalize();
        Vector3f z = face.toVector3f();
        z.sub(new Vector3f(y).mul(z.dot(y)));
        if (z.lengthSquared() < 1e-6F) {
            z.set(Math.abs(y.x) < 0.9F ? 1 : 0, 0, Math.abs(y.x) < 0.9F ? 0 : 1);
            z.sub(new Vector3f(y).mul(z.dot(y)));
        }
        z.normalize();
        Vector3f x = new Vector3f(y).cross(z);
        Quaternionf rot = new Matrix3f(x, y, z).getNormalizedRotation(new Quaternionf());
        return new Xform(pos, rot, (float) length, 1);
    }

    /** By the far end rather than the middle. */
    public static Xform tip(Vec3 tip, Vec3 along, Vec3 face, double length) {
        return of(tip.subtract(along.normalize().scale(length / 2)), along, face, length);
    }

    public Xform mix(Xform to, float k) {
        k = Mth.clamp(k, 0, 1);
        return new Xform(pos.lerp(to.pos, k), new Quaternionf(rot).slerp(to.rot, k), Mth.lerp(k, length, to.length),
                Mth.lerp(k, alpha, to.alpha));
    }

    public Xform shifted(Vec3 by) {
        return new Xform(pos.add(by), rot, length, alpha);
    }

    public Xform fade(float by) {
        return new Xform(pos, rot, length, alpha * Mth.clamp(by, 0, 1));
    }

    /** A point along the model's axis: -0.5 is one end, 0.5 the other. */
    public Vec3 at(float along) {
        Vector3f v = rot.transform(new Vector3f(0, along * length, 0));
        return pos.add(v.x, v.y, v.z);
    }

    /** The model's own sideways axis. */
    public Vec3 across() {
        return new Vec3(rot.transform(new Vector3f(1, 0, 0)));
    }

    public static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Fast away, gentle arrival. */
    public static float out(float t) {
        t = 1 - Mth.clamp(t, 0, 1);
        return 1 - t * t * t;
    }

    /** Gathering speed. */
    public static float in(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t;
    }

    /** 0 before {@code from}, 1 after {@code to}, smooth between. */
    public static float ramp(float t, float from, float to) {
        return ease((t - from) / (to - from));
    }
}
