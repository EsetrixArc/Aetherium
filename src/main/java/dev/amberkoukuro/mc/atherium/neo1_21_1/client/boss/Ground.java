package dev.amberkoukuro.mc.atherium.neo1_21_1.client.boss;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

final class Ground {
    private Ground() {
    }

    static Vec3 on(ClientLevel level, double x, double z, double near) {
        return new Vec3(x, Canvas.groundY(level, x, z, near) + 0.07, z);
    }

    static void patch(Canvas canvas, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int deep, int bright, float fill, float glow) {
        int under = Canvas.colour(deep, fill);
        canvas.veil(a, b, c, d, under, under, under, under);
        if (glow > 0.01F) {
            int over = Canvas.colour(bright, glow);
            canvas.quad(a, b, c, d, over, over, over, over);
        }
    }

    static void disc(Canvas canvas, ClientLevel level, Vec3 centre, float radius, int deep, int bright, float fill,
                     float glow) {
        if (radius <= 0.05F) {
            return;
        }
        int slices = Math.max(20, Math.min(72, (int) (radius * 7)));
        int bands = Math.max(1, Math.min(8, (int) Math.ceil(radius / 1.5F)));
        Vec3[] inner = new Vec3[slices + 1];
        for (int i = 0; i <= slices; i++) {
            inner[i] = on(level, centre.x, centre.z, centre.y);
        }
        for (int band = 1; band <= bands; band++) {
            double r = radius * band / (double) bands;
            Vec3[] outer = new Vec3[slices + 1];
            for (int i = 0; i <= slices; i++) {
                double a = Math.PI * 2 * i / slices;
                outer[i] = on(level, centre.x + Math.cos(a) * r, centre.z + Math.sin(a) * r, centre.y);
            }
            for (int i = 0; i < slices; i++) {
                patch(canvas, inner[i], outer[i], outer[i + 1], inner[i + 1], deep, bright, fill, glow);
            }
            inner = outer;
        }
    }

    static void strip(Canvas canvas, ClientLevel level, Vec3 from, Vec3 to, float half, int deep, int bright,
                      float fill, float glow) {
        Vec3 along = to.subtract(from).multiply(1, 0, 1);
        double length = along.length();
        if (length < 0.05) {
            return;
        }
        Vec3 aside = new Vec3(-along.z, 0, along.x).normalize().scale(half);
        int pieces = Math.max(1, (int) Math.ceil(length));
        Vec3 left = null, right = null;
        for (int i = 0; i <= pieces; i++) {
            Vec3 at = from.add(along.scale(i / (double) pieces));
            Vec3 l = on(level, at.x + aside.x, at.z + aside.z, from.y);
            Vec3 r = on(level, at.x - aside.x, at.z - aside.z, from.y);
            if (left != null) {
                patch(canvas, left, l, r, right, deep, bright, fill, glow);
            }
            left = l;
            right = r;
        }
    }

    static void edge(Canvas canvas, ClientLevel level, Vec3 from, Vec3 to, int rgb, float alpha) {
        strip(canvas, level, from, to, 0.08F, rgb, rgb, alpha, alpha * 0.8F);
    }
}
