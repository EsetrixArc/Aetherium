package dev.amberkoukuro.mc.atherium.neo1_21_1.client.realm;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Mesh;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

/**
 * The shapes of the Twin Realm Astrolabe, all built once: suns and moons, stars and crescents, the brass of
 * the instrument, and the two skies it keeps. Sizes are for a length of one.
 */
final class RealmMeshes {
    private static final ResourceLocation ASTROLABE = Atherium.id("textures/entity/astrolabe.png");
    private static final ResourceLocation SUN_TEXTURE = Atherium.id("textures/entity/sun.png");
    private static final ResourceLocation MOON_TEXTURE = Atherium.id("textures/entity/moon.png");
    private static final ResourceLocation BRASS = Atherium.id("textures/entity/brass.png");
    private static final ResourceLocation DAY_SKY = Atherium.id("textures/entity/sky_day.png");
    private static final ResourceLocation NIGHT_SKY = Atherium.id("textures/entity/sky_night.png");

    /** The columns of the astrolabe's texture. */
    private static final int GOLD = 0, VIOLET = 1, LIGHT = 2, BRONZE = 3;

    /** Whole worlds, and halves of them (the half on the mesh's +X side). */
    static final Mesh SUN = ball(SUN_TEXTURE, false), MOON = ball(MOON_TEXTURE, false);
    static final Mesh SUN_HALF = ball(SUN_TEXTURE, true), MOON_HALF = ball(MOON_TEXTURE, true);
    /** A star with a point each way. */
    static final Mesh STAR_GOLD = star(GOLD), STAR_VIOLET = star(VIOLET);
    /** A splinter of crystal. */
    static final Mesh SHARD_GOLD = shard(GOLD), SHARD_VIOLET = shard(VIOLET);
    /** A sickle in the XY plane, its back towards -X. */
    static final Mesh CRESCENT_GOLD = crescent(GOLD), CRESCENT_VIOLET = crescent(VIOLET);
    /** A spear, point down. */
    static final Mesh LANCE_GOLD = lance(GOLD), LANCE_VIOLET = lance(VIOLET);
    /** A ruled brass ring lying flat, radius one. */
    static final Mesh ARMILLARY = armillary();
    /** A clock hand from its pivot at the origin to a length of one along +Y. */
    static final Mesh HAND_GOLD = hand(GOLD), HAND_VIOLET = hand(VIOLET);
    /** A cog, in the XY plane. */
    static final Mesh GEAR = gear();

    /** A piece of one of the skies: its shape about its own middle, and where that middle is on the globe. */
    record Panel(Mesh mesh, Vector3f centre) {}

    /** The two halves of the globe of Realm Collapse, radius one: day on +X, night on -X. */
    static final List<Panel> DAY = sky(DAY_SKY, -90), NIGHT = sky(NIGHT_SKY, 90);

    /** The astrolabe in the hand: what holds still, and the two rings that turn. A unit tall. */
    static final Mesh ASTROLABE_BODY = astrolabe(), RING_GOLD = ring(0.4F, 0.035F, GOLD), RING_VIOLET =
            ring(0.31F, 0.03F, VIOLET);

    /** One column of the astrolabe's texture: 0 gold, 1 violet, 2 light, 3 bronze. */
    private static float[] swatch(int k) {
        return new float[] {k * 0.25F + 0.01F, 0.01F, k * 0.25F + 0.24F, 0.99F};
    }

    private static Mesh.Corner at(float x, float y, float z, float[] region, float u, float v) {
        return Mesh.corner(x, y, z, region[0] + (region[2] - region[0]) * u, region[1] + (region[3] - region[1]) * v);
    }

    private static Mesh.Corner at(Vector3f p, float[] region, float u, float v) {
        return at(p.x, p.y, p.z, region, u, v);
    }

    // --- worlds -----------------------------------------------------------------

    private static Vector3f direction(double longitude, double latitude) {
        double c = Math.cos(latitude);
        return new Vector3f((float) (c * Math.cos(longitude)), (float) Math.sin(latitude),
                (float) (c * Math.sin(longitude)));
    }

    private static Mesh ball(ResourceLocation texture, boolean half) {
        Mesh.Builder mesh = Mesh.builder(texture);
        int rings = 12, slices = half ? 12 : 24;
        double from = half ? -Math.PI / 2 : 0, span = half ? Math.PI : Math.PI * 2;
        for (int i = 0; i < rings; i++) {
            double a = Math.PI * i / rings - Math.PI / 2, b = Math.PI * (i + 1) / rings - Math.PI / 2;
            for (int j = 0; j < slices; j++) {
                double c = from + span * j / slices, d = from + span * (j + 1) / slices;
                float u0 = (float) j / slices, u1 = (float) (j + 1) / slices, v0 = 1 - (float) i / rings,
                        v1 = 1 - (float) (i + 1) / rings;
                Vector3f p = direction(c, a).mul(0.5F), q = direction(d, a).mul(0.5F), r = direction(d, b).mul(0.5F),
                        s = direction(c, b).mul(0.5F);
                mesh.face(Mesh.corner(p.x, p.y, p.z, u0, v0), Mesh.corner(q.x, q.y, q.z, u1, v0),
                        Mesh.corner(r.x, r.y, r.z, u1, v1), Mesh.corner(s.x, s.y, s.z, u0, v1),
                        new Vector3f(p).add(r));
            }
        }
        if (half) {
            // The flat face where it was cut.
            int steps = 24;
            for (int i = 0; i < steps; i++) {
                double a = Math.PI * 2 * i / steps, b = Math.PI * 2 * (i + 1) / steps;
                float ac = (float) Math.cos(a) * 0.5F, as = (float) Math.sin(a) * 0.5F, bc = (float) Math.cos(b) * 0.5F,
                        bs = (float) Math.sin(b) * 0.5F;
                Mesh.Corner middle = Mesh.corner(0, 0, 0, 0.5F, 0.5F);
                mesh.face(middle, Mesh.corner(0, as, ac, 0.5F + ac, 0.5F + as),
                        Mesh.corner(0, bs, bc, 0.5F + bc, 0.5F + bs), middle, new Vector3f(-1, 0, 0));
            }
        }
        return mesh.build();
    }

    /** The globe runs from just under the ground to straight overhead. */
    private static List<Panel> sky(ResourceLocation texture, double firstLongitude) {
        List<Panel> panels = new ArrayList<>();
        int across = 6, up = 5, fine = 3;
        double low = -20, high = 90;
        for (int i = 0; i < across; i++) {
            for (int j = 0; j < up; j++) {
                double width = 180.0 / across, height = (high - low) / up;
                double west = i * width, south = low + j * height;
                Vector3f centre = direction(Math.toRadians(firstLongitude + west + width / 2),
                        Math.toRadians(south + height / 2));
                Mesh.Builder mesh = Mesh.builder(texture);
                for (int x = 0; x < fine; x++) {
                    for (int y = 0; y < fine; y++) {
                        Mesh.Corner[] corners = new Mesh.Corner[4];
                        int[][] order = {{x, y}, {x + 1, y}, {x + 1, y + 1}, {x, y + 1}};
                        for (int k = 0; k < 4; k++) {
                            double lon = west + width * order[k][0] / fine, lat = south + height * order[k][1] / fine;
                            Vector3f p = direction(Math.toRadians(firstLongitude + lon), Math.toRadians(lat))
                                    .sub(centre);
                            corners[k] = Mesh.corner(p.x, p.y, p.z, (float) inside(lon / 180),
                                    (float) inside((high - lat) / (high - low)));
                        }
                        mesh.face(corners[0], corners[1], corners[2], corners[3], centre);
                    }
                }
                panels.add(new Panel(mesh.build(), centre));
            }
        }
        return List.copyOf(panels);
    }

    /** Kept a hair inside the picture, so that one edge never shows the other. */
    private static double inside(double u) {
        return Math.max(0.003, Math.min(0.997, u));
    }

    // --- stars, shards and blades -------------------------------------------------

    /** A four-sided point from a square of half-width {@code wide} across {@code base} out to {@code tip}. */
    private static void point(Mesh.Builder mesh, Vector3f base, Vector3f tip, float wide, float[] uv) {
        Vector3f along = new Vector3f(tip).sub(base).normalize();
        Vector3f side = new Vector3f(along).cross(Math.abs(along.y) < 0.9F ? new Vector3f(0, 1, 0)
                : new Vector3f(1, 0, 0)).normalize().mul(wide);
        Vector3f other = new Vector3f(along).cross(side);
        Vector3f[] ring = {new Vector3f(base).add(side), new Vector3f(base).add(other), new Vector3f(base).sub(side),
                new Vector3f(base).sub(other)};
        Mesh.Corner end = at(tip, uv, 0.5F, 0);
        for (int k = 0; k < 4; k++) {
            Vector3f a = ring[k], b = ring[(k + 1) % 4];
            mesh.face(at(a, uv, 0, 1), at(b, uv, 1, 1), end, end,
                    new Vector3f(a).add(b).mul(0.5F).sub(base).add(new Vector3f(along).mul(wide * 0.4F)));
        }
    }

    /** Two points back to back: a jewel drawn out. */
    private static void bicone(Mesh.Builder mesh, float y, float wide, float above, float below, float[] uv) {
        Vector3f middle = new Vector3f(0, y, 0);
        point(mesh, middle, new Vector3f(0, y + above, 0), wide, uv);
        point(mesh, middle, new Vector3f(0, y - below, 0), wide, uv);
    }

    private static Mesh star(int colour) {
        Mesh.Builder mesh = Mesh.builder(ASTROLABE);
        Vector3f zero = new Vector3f();
        float[][] long_ = {{1, 0, 0, 0.36F}, {-1, 0, 0, 0.36F}, {0, 1, 0, 0.5F}, {0, -1, 0, 0.5F}, {0, 0, 1, 0.36F},
                {0, 0, -1, 0.36F}};
        for (float[] d : long_) {
            point(mesh, zero, new Vector3f(d[0], d[1], d[2]).mul(d[3]), 0.075F, swatch(colour));
        }
        for (int x : new int[] {-1, 1}) {
            for (int y : new int[] {-1, 1}) {
                for (int z : new int[] {-1, 1}) {
                    point(mesh, zero, new Vector3f(x, y, z).normalize().mul(0.2F), 0.06F, swatch(LIGHT));
                }
            }
        }
        return mesh.build();
    }

    private static Mesh shard(int colour) {
        Mesh.Builder mesh = Mesh.builder(ASTROLABE);
        bicone(mesh, -0.08F, 0.12F, 0.58F, 0.42F, swatch(colour));
        return mesh.build();
    }

    private static Mesh crescent(int colour) {
        Mesh.Builder mesh = Mesh.builder(ASTROLABE);
        float[] uv = swatch(colour), edge = swatch(LIGHT);
        int steps = 28;
        float thick = 0.022F;
        Vector3f[] out = new Vector3f[steps + 1], in = new Vector3f[steps + 1];
        for (int i = 0; i <= steps; i++) {
            float s = (float) i / steps;
            double a = Math.toRadians(52 + 256 * s);
            float wide = 0.21F * (float) Math.pow(Math.max(0, Math.sin(Math.PI * s)), 0.8);
            out[i] = new Vector3f((float) Math.cos(a) * 0.5F, (float) Math.sin(a) * 0.5F, 0);
            in[i] = new Vector3f((float) Math.cos(a) * (0.5F - wide), (float) Math.sin(a) * (0.5F - wide), 0);
        }
        for (int i = 0; i < steps; i++) {
            for (float z : new float[] {thick, -thick}) {
                mesh.face(at(out[i].x, out[i].y, z, uv, 0, 0), at(out[i + 1].x, out[i + 1].y, z, uv, 1, 0),
                        at(in[i + 1].x, in[i + 1].y, z, uv, 1, 1), at(in[i].x, in[i].y, z, uv, 0, 1),
                        new Vector3f(0, 0, Math.signum(z)));
            }
            mesh.face(at(out[i].x, out[i].y, thick, edge, 0, 0), at(out[i + 1].x, out[i + 1].y, thick, edge, 1, 0),
                    at(out[i + 1].x, out[i + 1].y, -thick, edge, 1, 0.3F), at(out[i].x, out[i].y, -thick, edge, 0, 0.3F),
                    new Vector3f(out[i]).add(out[i + 1]));
            mesh.face(at(in[i].x, in[i].y, thick, uv, 0, 1), at(in[i + 1].x, in[i + 1].y, thick, uv, 1, 1),
                    at(in[i + 1].x, in[i + 1].y, -thick, uv, 1, 0.7F), at(in[i].x, in[i].y, -thick, uv, 0, 0.7F),
                    new Vector3f(in[i]).add(in[i + 1]).negate());
        }
        return mesh.build();
    }

    private static Mesh lance(int colour) {
        Mesh.Builder mesh = Mesh.builder(ASTROLABE);
        bicone(mesh, 0.16F, 0.065F, 0.34F, 0.66F, swatch(colour));
        bicone(mesh, 0.16F, 0.03F, 0.2F, 0.6F, swatch(LIGHT));
        for (int k : new int[] {-1, 1}) {
            point(mesh, new Vector3f(k * 0.05F, 0.14F, 0), new Vector3f(k * 0.2F, 0.4F, 0), 0.028F, swatch(colour));
            point(mesh, new Vector3f(0, 0.14F, k * 0.05F), new Vector3f(0, 0.4F, k * 0.2F), 0.028F, swatch(colour));
        }
        return mesh.build();
    }

    // --- brass ----------------------------------------------------------------------

    private static Mesh armillary() {
        Mesh.Builder mesh = Mesh.builder(BRASS);
        int steps = 96;
        float out = 1, in = 0.962F, half = 0.012F;
        for (int i = 0; i < steps; i++) {
            double a = Math.PI * 2 * i / steps, b = Math.PI * 2 * (i + 1) / steps;
            float ac = (float) Math.cos(a), as = (float) Math.sin(a), bc = (float) Math.cos(b), bs = (float) Math.sin(b);
            float u0 = (i % 2) * 0.5F, u1 = u0 + 0.5F;
            for (float y : new float[] {half, -half}) {
                mesh.face(Mesh.corner(ac * out, y, as * out, u0, 0), Mesh.corner(bc * out, y, bs * out, u1, 0),
                        Mesh.corner(bc * in, y, bs * in, u1, 1), Mesh.corner(ac * in, y, as * in, u0, 1),
                        new Vector3f(0, Math.signum(y), 0));
            }
            for (float r : new float[] {out, in}) {
                Vector3f normal = new Vector3f(ac + bc, 0, as + bs).mul(r == out ? 1 : -1);
                mesh.face(Mesh.corner(ac * r, half, as * r, u0, 0), Mesh.corner(bc * r, half, bs * r, u1, 0),
                        Mesh.corner(bc * r, -half, bs * r, u1, 1), Mesh.corner(ac * r, -half, as * r, u0, 1), normal);
            }
        }
        return mesh.build();
    }

    private static Mesh hand(int colour) {
        Mesh.Builder mesh = Mesh.builder(ASTROLABE);
        float[] uv = swatch(colour), dark = swatch(BRONZE);
        // Shaft, head and counterweight.
        point(mesh, new Vector3f(0, 0.04F, 0), new Vector3f(0, 0.9F, 0), 0.02F, uv);
        bicone(mesh, 0.82F, 0.05F, 0.18F, 0.1F, uv);
        bicone(mesh, 0.82F, 0.022F, 0.14F, 0.07F, swatch(LIGHT));
        point(mesh, new Vector3f(0, 0, 0), new Vector3f(0, -0.16F, 0), 0.03F, dark);
        // The boss it turns on.
        int steps = 20;
        for (int i = 0; i < steps; i++) {
            double a = Math.PI * 2 * i / steps, b = Math.PI * 2 * (i + 1) / steps;
            float ac = (float) Math.cos(a), as = (float) Math.sin(a), bc = (float) Math.cos(b), bs = (float) Math.sin(b);
            for (float z : new float[] {0.012F, -0.012F}) {
                mesh.face(at(ac * 0.07F, as * 0.07F, z, uv, 0, 0), at(bc * 0.07F, bs * 0.07F, z, uv, 1, 0),
                        at(bc * 0.04F, bs * 0.04F, z, uv, 1, 1), at(ac * 0.04F, as * 0.04F, z, uv, 0, 1),
                        new Vector3f(0, 0, Math.signum(z)));
            }
        }
        return mesh.build();
    }

    private static Mesh gear() {
        Mesh.Builder mesh = Mesh.builder(ASTROLABE);
        float[] uv = swatch(GOLD), dark = swatch(BRONZE);
        int teeth = 12, steps = teeth * 4;
        float thick = 0.04F;
        for (int i = 0; i < steps; i++) {
            double a = Math.PI * 2 * i / steps, b = Math.PI * 2 * (i + 1) / steps;
            float ac = (float) Math.cos(a), as = (float) Math.sin(a), bc = (float) Math.cos(b), bs = (float) Math.sin(b);
            float r = i % 4 < 2 ? 0.5F : 0.4F, in = 0.27F;
            for (float z : new float[] {thick, -thick}) {
                mesh.face(at(ac * r, as * r, z, uv, 0, 0), at(bc * r, bs * r, z, uv, 1, 0),
                        at(bc * in, bs * in, z, uv, 1, 1), at(ac * in, as * in, z, uv, 0, 1),
                        new Vector3f(0, 0, Math.signum(z)));
            }
            mesh.face(at(ac * r, as * r, thick, dark, 0, 0), at(bc * r, bs * r, thick, dark, 1, 0),
                    at(bc * r, bs * r, -thick, dark, 1, 1), at(ac * r, as * r, -thick, dark, 0, 1),
                    new Vector3f(ac + bc, as + bs, 0));
        }
        return mesh.build();
    }

    // --- the astrolabe --------------------------------------------------------------

    private static Mesh astrolabe() {
        Mesh.Builder mesh = Mesh.builder(ASTROLABE);
        gem(mesh, 0, 0.08F, 0, 0.11F, 0.13F, swatch(LIGHT));
        // The sun above the orb, with its points.
        gem(mesh, 0, 0.29F, 0, 0.055F, 0.055F, swatch(GOLD));
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * i / 4;
            Vector3f way = new Vector3f((float) Math.cos(a), (float) Math.sin(a), 0);
            point(mesh, new Vector3f(way).mul(0.04F).add(0, 0.29F, 0), new Vector3f(way).mul(0.11F).add(0, 0.29F, 0),
                    0.012F, swatch(GOLD));
        }
        // The moon below it: a sickle of small jewels.
        for (int i = 0; i <= 6; i++) {
            double a = Math.toRadians(190 + i * 26.6);
            float fat = 0.014F + 0.018F * (float) Math.sin(Math.PI * i / 6);
            gem(mesh, (float) Math.cos(a) * 0.075F, -0.11F + (float) Math.sin(a) * 0.075F, 0, fat, fat,
                    swatch(VIOLET));
        }
        // The grip.
        mesh.box(-0.035F, -0.5F, -0.035F, 0.035F, -0.3F, 0.035F, swatch(BRONZE), swatch(BRONZE));
        mesh.box(-0.055F, -0.33F, -0.055F, 0.055F, -0.3F, 0.055F, swatch(GOLD), swatch(GOLD));
        mesh.box(-0.055F, -0.52F, -0.055F, 0.055F, -0.48F, 0.055F, swatch(GOLD), swatch(GOLD));
        gem(mesh, 0, -0.54F, 0, 0.04F, 0.05F, swatch(VIOLET));
        return mesh.build();
    }

    /** An eight-faced jewel. */
    private static void gem(Mesh.Builder mesh, float x, float y, float z, float r, float half, float[] uv) {
        float[][] ring = {{r, 0}, {0, r}, {-r, 0}, {0, -r}};
        for (int end : new int[] {1, -1}) {
            for (int k = 0; k < 4; k++) {
                float[] a = ring[k], b = ring[(k + 1) % 4];
                Mesh.Corner tip = at(x, y + end * half, z, uv, 0.5F, end > 0 ? 0 : 1);
                mesh.face(at(x + a[0], y, z + a[1], uv, 0, 0.5F), at(x + b[0], y, z + b[1], uv, 1, 0.5F), tip, tip,
                        new Vector3f(a[0] + b[0], end * r, a[1] + b[1]));
            }
        }
    }

    /** A flat band round the orb, in the XY plane, with four jewels on it. */
    private static Mesh ring(float radius, float width, int colour) {
        Mesh.Builder mesh = Mesh.builder(ASTROLABE);
        float[] uv = swatch(colour);
        int steps = 24;
        for (int i = 0; i < steps; i++) {
            double a = Math.PI * 2 * i / steps, b = Math.PI * 2 * (i + 1) / steps;
            float ac = (float) Math.cos(a), as = (float) Math.sin(a), bc = (float) Math.cos(b), bs = (float) Math.sin(b);
            float out = radius + width / 2, in = radius - width / 2;
            for (float z : new float[] {0.014F, -0.014F}) {
                mesh.face(at(ac * out, 0.08F + as * out, z, uv, 0, 0), at(bc * out, 0.08F + bs * out, z, uv, 1, 0),
                        at(bc * in, 0.08F + bs * in, z, uv, 1, 1), at(ac * in, 0.08F + as * in, z, uv, 0, 1),
                        new Vector3f(0, 0, Math.signum(z)));
            }
            mesh.face(at(ac * out, 0.08F + as * out, 0.014F, uv, 0, 0), at(bc * out, 0.08F + bs * out, 0.014F, uv, 1, 0),
                    at(bc * out, 0.08F + bs * out, -0.014F, uv, 1, 1), at(ac * out, 0.08F + as * out, -0.014F, uv, 0, 1),
                    new Vector3f(ac + bc, as + bs, 0));
        }
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2 * i + Math.PI / 4;
            gem(mesh, (float) Math.cos(a) * radius, 0.08F + (float) Math.sin(a) * radius, 0, 0.032F, 0.045F,
                    swatch(LIGHT));
        }
        return mesh.build();
    }

    private RealmMeshes() {}
}
