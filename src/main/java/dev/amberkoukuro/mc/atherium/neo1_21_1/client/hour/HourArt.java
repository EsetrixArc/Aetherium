package dev.amberkoukuro.mc.atherium.neo1_21_1.client.hour;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import net.minecraft.world.phys.Vec3;

final class HourArt {
    static final int BRASS = 0xE8B858, IVORY = 0xFFF4D8, NIGHT = 0x283C90, DEEP = 0x7A5408;

    private HourArt() {
    }

    static void face(Canvas canvas, Vec3 centre, float radius, int hours, float alpha, float time, boolean due) {
        Vec3 to = canvas.eye().subtract(centre).normalize();
        Vec3 right = new Vec3(0, 1, 0).cross(to).normalize(), up = to.cross(right).normalize();
        disc(canvas, centre.subtract(to.scale(0.02)), right, up, radius * 1.05F,
                Canvas.colour(0x0C1030, alpha * 0.75F));
        canvas.hoop(centre, to, radius, radius * 0.14F, 0, DEEP, due ? 0xFFE070 : BRASS, alpha);
        for (int i = 1; i <= 12; i++) {
            Vec3 way = around(right, up, i * Math.PI / 6);
            boolean lit = i <= hours;
            canvas.beam(centre.add(way.scale(radius * 0.66)), centre.add(way.scale(radius * 0.9)),
                    radius * (lit ? 0.13F : 0.06F), Canvas.colour(lit ? due ? 0xFFF0A0 : BRASS : 0x8090C0,
                            alpha * (lit ? 1 : 0.5F)));
        }
        double at = hours * Math.PI / 6;
        hand(canvas, centre, around(right, up, at), radius * 0.72F, radius * 0.12F, IVORY, alpha);
        hand(canvas, centre, around(right, up, time * 0.4), radius * 0.5F, radius * 0.07F, BRASS, alpha * 0.8F);
        if (due) {
            for (int i = 0; i < 7; i++) {
                Vec3 way = around(right, up, i * 2.399963 + 0.4);
                Vec3 mid = centre.add(way.scale(radius * 0.8)).add(around(right, up, i * 1.7).scale(radius * 0.25));
                Vec3 end = centre.add(way.scale(radius * (1.45 + 0.2 * Math.sin(time * 0.3 + i))));
                int gold = Canvas.colour(0xFFD040, alpha * (0.6F + 0.4F * (float) Math.sin(time * 0.5 + i)));
                canvas.beam(centre.add(way.scale(radius * 0.3)), mid, radius * 0.07F, gold);
                canvas.beam(mid, end, radius * 0.05F, gold);
            }
        }
    }

    static Vec3 around(Vec3 right, Vec3 up, double angle) {
        return up.scale(Math.cos(angle)).add(right.scale(Math.sin(angle)));
    }

    static void disc(Canvas canvas, Vec3 centre, Vec3 right, Vec3 up, float radius, int colour) {
        for (int i = 0; i < 20; i++) {
            Vec3 a = centre.add(around(right, up, i * Math.PI / 10).scale(radius));
            Vec3 b = centre.add(around(right, up, (i + 1) * Math.PI / 10).scale(radius));
            canvas.veil(centre, a, b, centre, colour, colour, colour, colour);
        }
    }

    static void hand(Canvas canvas, Vec3 from, Vec3 way, float length, float width, int rgb, float alpha) {
        Vec3 to = canvas.eye().subtract(from).normalize();
        Vec3 side = way.cross(to);
        side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize().scale(width / 2);
        Vec3 a = from.add(side).subtract(way.scale(length * 0.18)), b = from.subtract(side).subtract(
                way.scale(length * 0.18));
        Vec3 tip = from.add(way.scale(length));
        int solid = Canvas.colour(rgb, alpha);
        canvas.veil(a, b, tip, tip, solid, solid, solid, solid);
        canvas.quad(a, b, tip, tip, Canvas.colour(rgb, alpha * 0.4F), Canvas.colour(rgb, alpha * 0.4F), solid, solid);
    }

    static void bell(Canvas canvas, Vec3 top, float size, double swing, float alpha) {
        Vec3 down = new Vec3(Math.sin(swing), -Math.cos(swing), 0);
        double[] wide = {0.12, 0.34, 0.42, 0.46, 0.52, 0.66, 0.82};
        for (int i = 0; i < wide.length; i++) {
            Vec3 at = top.add(down.scale(size * i * 0.17));
            canvas.hoop(at, down, size * (float) wide[i], size * 0.14F, 0, DEEP, BRASS, alpha);
        }
        canvas.beam(top.add(down.scale(size * 0.6)), top.add(down.scale(size * 1.35)), size * 0.07F,
                Canvas.colour(IVORY, alpha));
        canvas.sprite(top.add(down.scale(size * 1.35)), size * 0.28F, Canvas.colour(IVORY, alpha));
    }

    static void ghost(Canvas canvas, Vec3 feet, float alpha, int rgb) {
        int colour = Canvas.colour(rgb, alpha);
        Vec3 hips = feet.add(0, 0.75, 0), neck = feet.add(0, 1.45, 0);
        canvas.beam(feet.add(-0.18, 0, 0), hips, 0.07F, colour);
        canvas.beam(feet.add(0.18, 0, 0), hips, 0.07F, colour);
        canvas.beam(hips, neck, 0.09F, colour);
        canvas.beam(neck, feet.add(-0.45, 0.85, 0), 0.06F, colour);
        canvas.beam(neck, feet.add(0.45, 0.85, 0), 0.06F, colour);
        canvas.hoop(feet.add(0, 1.68, 0), canvas.eye().subtract(feet.add(0, 1.68, 0)), 0.22F, 0.06F, 0, 0, rgb, alpha);
    }
}
