package dev.amberkoukuro.mc.atherium.neo1_21_1.stars;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public enum Figure {
    MERIDIAN("meridian", 6),
    SNARE("snare", 9),
    AEGIS("aegis", 12),
    NOVA("nova", 16),
    CORONA("corona", 18),
    POUR("pour", 22);

    public final String id;
    public final float mana;

    Figure(String id, float mana) {
        this.id = id;
        this.mana = mana;
    }

    public static Figure of(int stars) {
        return stars < 2 ? null : values()[Math.min(stars, 7) - 2];
    }

    public static Vec3 middle(List<Vec3> points) {
        Vec3 sum = Vec3.ZERO;
        for (Vec3 p : points) {
            sum = sum.add(p);
        }
        return sum.scale(1.0 / points.size());
    }

    public static List<Vec3> ordered(List<Vec3> points) {
        Vec3 c = middle(points);
        List<Vec3> sorted = new ArrayList<>(points);
        sorted.sort(Comparator.comparingDouble(p -> Math.atan2(p.z - c.z, p.x - c.x)));
        return sorted;
    }

    public static boolean even(List<Vec3> points) {
        if (points.size() < 3) {
            return false;
        }
        List<Vec3> ring = ordered(points);
        double least = Double.MAX_VALUE, most = 0;
        for (int i = 0; i < ring.size(); i++) {
            double side = ring.get(i).distanceTo(ring.get((i + 1) % ring.size()));
            least = Math.min(least, side);
            most = Math.max(most, side);
        }
        return least > 0.5 && most / least < 1.25;
    }

    public static boolean inside(List<Vec3> ring, Vec3 at) {
        boolean in = false;
        double low = Double.MAX_VALUE, high = -Double.MAX_VALUE;
        for (int i = 0, j = ring.size() - 1; i < ring.size(); j = i++) {
            Vec3 a = ring.get(i), b = ring.get(j);
            low = Math.min(low, a.y);
            high = Math.max(high, a.y);
            if (a.z > at.z != b.z > at.z && at.x < (b.x - a.x) * (at.z - a.z) / (b.z - a.z) + a.x) {
                in = !in;
            }
        }
        return in && at.y > low - 4 && at.y < high + 4;
    }
}
