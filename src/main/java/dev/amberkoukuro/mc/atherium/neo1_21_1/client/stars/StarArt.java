package dev.amberkoukuro.mc.atherium.neo1_21_1.client.stars;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import net.minecraft.world.phys.Vec3;

final class StarArt {
    static final int WHITE = 0xF4F8FF, AZURE = 0x88B8FF, BRASS = 0xE8C060, GOLD = 0xFFD860, INK = 0x0A1030;

    private StarArt() {
    }

    static void star(Canvas canvas, Vec3 at, float size, float turn, int rgb, float alpha) {
        Vec3 to = canvas.eye().subtract(at).normalize();
        Vec3 right = new Vec3(0, 1, 0).cross(to).normalize(), up = to.cross(right).normalize();
        canvas.sprite(at, size * 1.3F, Canvas.colour(rgb, alpha * 0.45F));
        canvas.sprite(at, size * 0.5F, Canvas.colour(0xFFFFFF, alpha));
        for (int i = 0; i < 4; i++) {
            double a = turn + i * Math.PI / 2;
            Vec3 way = right.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
            canvas.beam(at.add(way.scale(size * 0.1)), at.add(way.scale(size * (i % 2 == 0 ? 1.5 : 1.0))),
                    size * 0.1F, Canvas.colour(rgb, alpha * 0.9F));
        }
    }

    static void line(Canvas canvas, Vec3 a, Vec3 b, float width, int rgb, float alpha) {
        canvas.beam(a, b, width * 3, Canvas.colour(rgb, alpha * 0.22F));
        canvas.beam(a, b, width, Canvas.colour(0xFFFFFF, alpha * 0.85F));
    }
}
