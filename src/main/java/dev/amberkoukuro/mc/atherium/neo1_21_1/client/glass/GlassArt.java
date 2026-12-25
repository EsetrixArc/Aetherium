package dev.amberkoukuro.mc.atherium.neo1_21_1.client.glass;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class GlassArt {
    static final int SILVER = 0xD8ECFF, BLUE = 0x88C8FF, BLACK = 0x04060C;

    private GlassArt() {
    }

    static void pane(Canvas canvas, Vec3 centre, Vec3 right, Vec3 up, float alpha, float time, boolean framed) {
        Vec3 a = centre.subtract(right).add(up), b = centre.subtract(right).subtract(up);
        Vec3 c = centre.add(right).subtract(up), d = centre.add(right).add(up);
        int dark = Canvas.colour(BLACK, alpha * 0.25F);
        canvas.veil(a, b, c, d, dark, dark, dark, dark);
        int low = Canvas.colour(BLUE, alpha * 0.1F), high = Canvas.colour(SILVER, alpha * 0.34F);
        canvas.quad(a, b, c, d, high, low, low, high);
        float at = (time * 0.012F + (float) centre.x) % 1.6F - 0.3F;
        if (at > 0 && at < 1) {
            Vec3 top = a.lerp(d, at), bottom = b.lerp(c, Math.max(0, at - 0.25F));
            canvas.beam(top, bottom, (float) right.length() * 0.14F, Canvas.colour(0xFFFFFF, alpha * 0.4F));
        }
        if (framed) {
            float w = (float) Math.max(0.025, right.length() * 0.06);
            Vec3[] corners = {a, b, c, d};
            for (int i = 0; i < 4; i++) {
                int hue = Mth.hsvToRgb(((i * 0.25F + time * 0.01F) % 1 + 1) % 1, 0.35F, 1);
                canvas.beam(corners[i], corners[(i + 1) % 4], w, Canvas.colour(hue, alpha));
            }
        }
    }

    static void standing(Canvas canvas, Vec3 foot, float yaw, float width, float height, float alpha, float time) {
        Vec3 right = Vec3.directionFromRotation(0, yaw + 90).scale(width / 2);
        pane(canvas, foot.add(0, height / 2, 0), right, new Vec3(0, height / 2, 0), alpha, time, true);
    }

    static void splinter(Canvas canvas, Vec3 at, Vec3 way, float length, float alpha) {
        Vec3 to = canvas.eye().subtract(at).normalize();
        Vec3 side = way.cross(to);
        side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize().scale(length * 0.14);
        Vec3 tip = at.add(way.scale(length * 0.6)), tail = at.subtract(way.scale(length * 0.4));
        int bright = Canvas.colour(0xFFFFFF, alpha), pale = Canvas.colour(BLUE, alpha * 0.6F);
        canvas.quad(tip, at.add(side), tail, at.subtract(side), bright, pale, pale, bright);
        canvas.beam(tail.subtract(way.scale(length)), tail, length * 0.07F, Canvas.colour(BLUE, alpha * 0.5F));
    }
}
