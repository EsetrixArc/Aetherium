package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class CameraPath {
    private static final float[] SPREAD = {-4, -2, 0, 2, 4};
    private static final float[] WEIGHT = {1, 3, 4, 3, 1};
    private final List<Take> takes = new ArrayList<>();

    public CameraPath(List<Key> keys, float baseFov) {
        int start = 0;
        for (int i = 1; i <= keys.size(); i++) {
            if (i == keys.size() || keys.get(i).cut) {
                takes.add(take(keys.subList(start, i), baseFov, start == 0, i == keys.size()));
                start = i;
            }
        }
    }

    private static Take take(List<Key> keys, float baseFov, boolean opening, boolean closing) {
        int n = keys.size();
        double[][] value = new double[n][];
        double[][] slope = new double[n][8];
        for (int i = 0; i < n; i++) {
            Key k = keys.get(i);
            value[i] = new double[]{k.from.x, k.from.y, k.from.z, k.look.x, k.look.y, k.look.z,
                    k.fov <= 0 ? baseFov : k.fov, k.roll};
        }
        if (n > 1) {
            int[][] groups = {{0, 1, 2}, {3, 4, 5}, {6}, {7}};
            for (int[] group : groups) {
                for (int i = 0; i < n; i++) {
                    double before = i > 0 ? speed(keys, value, i - 1, group) : -1;
                    double after = i < n - 1 ? speed(keys, value, i, group) : -1;
                    if (before < 0 || after < 0) {
                        boolean rest = before < 0 ? opening : closing;
                        int seg = before < 0 ? 0 : n - 2;
                        for (int c : group) {
                            slope[i][c] = rest ? 0 : 0.7 * chord(keys, value, seg, c);
                        }
                        continue;
                    }
                    double left = keys.get(i).at - keys.get(i - 1).at, right = keys.get(i + 1).at - keys.get(i).at;
                    double length = 0;
                    for (int c : group) {
                        slope[i][c] = (chord(keys, value, i - 1, c) * right + chord(keys, value, i, c) * left)
                                / Math.max(1e-6, left + right);
                        length += slope[i][c] * slope[i][c];
                    }
                    length = Math.sqrt(length);
                    double most = 2 * Math.min(before, after);
                    if (length > most) {
                        for (int c : group) {
                            slope[i][c] *= most / Math.max(1e-9, length);
                        }
                    }
                }
            }
        }
        return new Take(List.copyOf(keys), value, slope);
    }

    private static double chord(List<Key> keys, double[][] value, int segment, int c) {
        return (value[segment + 1][c] - value[segment][c])
                / Math.max(1, keys.get(segment + 1).at - keys.get(segment).at);
    }

    private static double speed(List<Key> keys, double[][] value, int segment, int[] group) {
        double sum = 0;
        for (int c : group) {
            double d = chord(keys, value, segment, c);
            sum += d * d;
        }
        return Math.sqrt(sum);
    }

    private static double[] raw(Take take, float time) {
        List<Key> keys = take.keys;
        int n = keys.size();
        float first = keys.getFirst().at, last = keys.getLast().at;
        double[] out = new double[8];
        if (time <= first) {
            for (int c = 0; c < 8; c++) {
                out[c] = take.value[0][c] + take.slope[0][c] * (time - first);
            }
            return out;
        }
        if (time >= last) {
            double drift = 20 * (1 - Math.exp(-(time - last) / 20));
            for (int c = 0; c < 8; c++) {
                out[c] = take.value[n - 1][c] + take.slope[n - 1][c] * drift;
            }
            return out;
        }
        int i = 0;
        while (i < n - 2 && keys.get(i + 1).at <= time) {
            i++;
        }
        double h = Math.max(1e-3, keys.get(i + 1).at - keys.get(i).at);
        double s = Mth.clamp((time - keys.get(i).at) / h, 0, 1), s2 = s * s, s3 = s2 * s;
        double a = 2 * s3 - 3 * s2 + 1, b = s3 - 2 * s2 + s, d = -2 * s3 + 3 * s2, e = s3 - s2;
        for (int c = 0; c < 8; c++) {
            out[c] = a * take.value[i][c] + b * h * take.slope[i][c] + d * take.value[i + 1][c]
                    + e * h * take.slope[i + 1][c];
        }
        return out;
    }

    public List<Float> cuts() {
        List<Float> out = new ArrayList<>();
        for (int i = 1; i < takes.size(); i++) {
            out.add(takes.get(i).begins());
        }
        return out;
    }

    public Pose at(float time) {
        Take take = takes.getFirst();
        for (Take each : takes) {
            if (each.begins() <= time) {
                take = each;
            }
        }
        double[] sum = new double[8];
        double total = 0;
        for (int i = 0; i < SPREAD.length; i++) {
            double[] v = raw(take, time + SPREAD[i]);
            for (int c = 0; c < 8; c++) {
                sum[c] += v[c] * WEIGHT[i];
            }
            total += WEIGHT[i];
        }
        for (int c = 0; c < 8; c++) {
            sum[c] /= total;
        }
        return new Pose(new Vec3(sum[0], sum[1], sum[2]), new Vec3(sum[3], sum[4], sum[5]), (float) sum[6],
                (float) sum[7]);
    }

    public record Key(float at, Vec3 from, Vec3 look, float fov, float roll, boolean cut) {
        public Key lens(float degrees) {
            return new Key(at, from, look, degrees, roll, cut);
        }

        public Key tilt(float degrees) {
            return new Key(at, from, look, fov, degrees, cut);
        }
    }

    public record Pose(Vec3 from, Vec3 look, float fov, float roll) {
    }

    private record Take(List<Key> keys, double[][] value, double[][] slope) {
        float begins() {
            return keys.getFirst().at;
        }
    }
}
