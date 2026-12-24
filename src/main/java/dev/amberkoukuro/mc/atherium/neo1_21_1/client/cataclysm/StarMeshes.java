package dev.amberkoukuro.mc.atherium.neo1_21_1.client.cataclysm;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Mesh;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

/** The falling star and the staff that calls it. */
final class StarMeshes {
    private static final ResourceLocation METEOR_TEXTURE = Atherium.id("textures/entity/meteor.png");
    private static final ResourceLocation STAFF_TEXTURE = Atherium.id("textures/entity/starfall.png");

    /** A lumpy ball of rock split by fire, radius about one. */
    static final Mesh METEOR = meteor(1, 26, 36);
    /** A rougher, cheaper one for the pieces that fly off it. */
    static final Mesh CHUNK = meteor(4, 8, 11);
    /** The Cataclysm Staff, a unit long, ember at the top. */
    static final Mesh STAFF = staff();

    private static Mesh meteor(int seed, int rings, int slices) {
        Mesh.Builder mesh = Mesh.builder(METEOR_TEXTURE);
        Vector3f[][] p = new Vector3f[rings + 1][slices + 1];
        for (int i = 0; i <= rings; i++) {
            double lat = Math.PI * i / rings - Math.PI / 2;
            for (int j = 0; j <= slices; j++) {
                double lon = Math.PI * 2 * (j % slices) / slices;
                float x = (float) (Math.cos(lat) * Math.cos(lon)), y = (float) Math.sin(lat),
                        z = (float) (Math.cos(lat) * Math.sin(lon));
                p[i][j] = new Vector3f(x, y, z).mul(lumps(x, y, z, seed));
            }
        }
        for (int i = 0; i < rings; i++) {
            for (int j = 0; j < slices; j++) {
                float u0 = (float) j / slices, u1 = (float) (j + 1) / slices;
                float v0 = (float) i / rings, v1 = (float) (i + 1) / rings;
                Vector3f a = p[i][j], b = p[i + 1][j], c = p[i + 1][j + 1], d = p[i][j + 1];
                Vector3f normal = new Vector3f(c).sub(a).cross(new Vector3f(d).sub(b));
                if (normal.lengthSquared() < 1e-8F) {
                    normal.set(a);
                }
                if (normal.dot(a) + normal.dot(c) < 0) {
                    normal.negate();
                }
                mesh.face(corner(a, u0, v0), corner(b, u0, v1), corner(c, u1, v1), corner(d, u1, v0), normal);
            }
        }
        return mesh.build();
    }

    /** How far out the surface lies in a direction: a few waves of different sizes. */
    private static float lumps(float x, float y, float z, int seed) {
        double big = Math.sin(x * 2.3 + seed) * Math.sin(y * 2.7 + seed * 2) * Math.sin(z * 2.1 + seed * 3);
        double mid = Math.sin(x * 5.1 + y * 1.3 + seed) * Math.sin(y * 4.7 - z * 1.1) * Math.sin(z * 5.7 + x + seed);
        double small = Math.sin(x * 11 + seed) * Math.sin(y * 13) * Math.sin(z * 12 + seed);
        return (float) (1 + big * 0.24 + mid * 0.14 + small * 0.07);
    }

    private static Mesh.Corner corner(Vector3f at, float u, float v) {
        return Mesh.corner(at.x, at.y, at.z, u, v);
    }

    // --- the staff ------------------------------------------------------------------

    private static float[] swatch(int k) {
        return new float[] {k * 0.25F + 0.01F, 0.01F, k * 0.25F + 0.24F, 0.99F};
    }

    private static Mesh staff() {
        Mesh.Builder mesh = Mesh.builder(STAFF_TEXTURE);
        float[] wood = swatch(0), gold = swatch(1), ember = swatch(2), char_ = swatch(3);
        // Two strands of dark wood twisted round each other.
        for (int strand = 0; strand < 2; strand++) {
            for (int i = 0; i < 26; i++) {
                float y = -0.5F + i * 0.03F;
                double a = i * 0.55 + strand * Math.PI;
                float x = (float) Math.cos(a) * 0.012F, z = (float) Math.sin(a) * 0.012F;
                mesh.box(x - 0.015F, y, z - 0.015F, x + 0.015F, y + 0.034F, z + 0.015F, strand == 0 ? wood : char_, wood);
            }
        }
        for (float y : new float[] {-0.5F, -0.2F, -0.05F, 0.24F}) {
            mesh.box(-0.036F, y, -0.036F, 0.036F, y + 0.028F, 0.036F, gold, gold);
        }
        mesh.roof(-0.03F, -0.03F, 0.03F, 0.03F, -0.5F, -0.055F, gold);
        // The cage: four prongs that swell out round the ember and close over it.
        float[] out = {0.03F, 0.07F, 0.105F, 0.115F, 0.1F, 0.065F, 0.03F};
        float[][] dir = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
        for (float[] d : dir) {
            for (int i = 0; i < out.length; i++) {
                float y = 0.26F + i * 0.035F, x = d[0] * out[i], z = d[1] * out[i];
                mesh.box(x - 0.016F, y, z - 0.016F, x + 0.016F, y + 0.042F, z + 0.016F, gold, gold);
            }
        }
        mesh.box(-0.04F, 0.48F, -0.04F, 0.04F, 0.5F, 0.04F, gold, gold);
        mesh.roof(-0.03F, -0.03F, 0.03F, 0.03F, 0.5F, 0.07F, gold);
        // The ember, and dark flakes caught in its pull.
        gem(mesh, 0, 0.375F, 0, 0.07F, 0.085F, ember);
        gem(mesh, 0.14F, 0.43F, 0.05F, 0.022F, 0.03F, char_);
        gem(mesh, -0.13F, 0.33F, -0.07F, 0.018F, 0.024F, char_);
        gem(mesh, -0.05F, 0.52F, 0.13F, 0.015F, 0.022F, ember);
        return mesh.build();
    }

    private static void gem(Mesh.Builder mesh, float x, float y, float z, float r, float half, float[] uv) {
        float[][] ring = {{r, 0}, {0, r}, {-r, 0}, {0, -r}};
        for (int end : new int[] {1, -1}) {
            for (int k = 0; k < 4; k++) {
                float[] a = ring[k], b = ring[(k + 1) % 4];
                Mesh.Corner tip = Mesh.corner(x, y + end * half, z, (uv[0] + uv[2]) / 2, end > 0 ? uv[1] : uv[3]);
                mesh.face(Mesh.corner(x + a[0], y, z + a[1], uv[0], (uv[1] + uv[3]) / 2),
                        Mesh.corner(x + b[0], y, z + b[1], uv[2], (uv[1] + uv[3]) / 2), tip, tip,
                        new Vector3f(a[0] + b[0], end * r, a[1] + b[1]));
            }
        }
    }

    private StarMeshes() {}
}
