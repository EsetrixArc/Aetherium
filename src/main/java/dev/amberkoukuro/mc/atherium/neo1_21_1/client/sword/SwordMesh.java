package dev.amberkoukuro.mc.atherium.neo1_21_1.client.sword;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Mesh;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Xform;
import net.minecraft.world.phys.Vec3;

/**
 * One sword, a unit long along Y from pommel (-0.5) to point (0.5): a diamond-section crystal blade,
 * a winged guard with a gem, a wrapped grip and a pommel. Built once, drawn many times.
 */
final class SwordMesh {
    /** y, half width, half thickness. */
    private static final float[][] BLADE = {{-0.255F, 0.034F, 0.012F}, {-0.2F, 0.052F, 0.012F},
            {-0.1F, 0.040F, 0.011F}, {0.18F, 0.038F, 0.009F}, {0.36F, 0.033F, 0.008F}, {0.44F, 0.022F, 0.006F},
            {0.5F, 0, 0}};

    /** The guard's right half, from the middle of its top edge round to the middle of its bottom. */
    private static final float[][] GUARD = {{0, -0.245F}, {0.035F, -0.238F}, {0.075F, -0.22F}, {0.125F, -0.165F},
            {0.112F, -0.232F}, {0.078F, -0.272F}, {0.03F, -0.292F}, {0, -0.305F}};

    /** After the shapes it is built from: static fields are filled in order. */
    static final Mesh MESH = build();

    private static Mesh build() {
        Mesh.Builder mesh = Mesh.builder(Atherium.id("textures/entity/sword.png"));
        for (int i = 0; i + 1 < BLADE.length; i++) {
            float[] low = BLADE[i], high = BLADE[i + 1];
            // v runs from the point (0) to the guard (almost 1); u across the left half of the atlas.
            float v0 = (0.5F - low[0]) / 0.755F * 0.996F, v1 = (0.5F - high[0]) / 0.755F * 0.996F;
            float[][] ring = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
            float[] across = {0.498F, 0.25F, 0.002F, 0.25F};
            for (int k = 0; k < 4; k++) {
                int n = (k + 1) % 4;
                mesh.face(
                        corner(ring[k][0] * low[1], low[0], ring[k][1] * low[2], across[k], v0),
                        corner(ring[n][0] * low[1], low[0], ring[n][1] * low[2], across[n], v0),
                        corner(ring[n][0] * high[1], high[0], ring[n][1] * high[2], across[n], v1),
                        corner(ring[k][0] * high[1], high[0], ring[k][1] * high[2], across[k], v1));
            }
        }
        // The guard: two faces and the rim between them, mirrored.
        for (int side : new int[] {1, -1}) {
            for (int i = 0; i + 1 < GUARD.length; i++) {
                float x0 = GUARD[i][0] * side, y0 = GUARD[i][1], x1 = GUARD[i + 1][0] * side, y1 = GUARD[i + 1][1];
                for (float z : new float[] {0.016F, -0.016F}) {
                    mesh.face(corner(0, -0.27F, z, 0.75F, 0.12F), corner(x0, y0, z, 0.55F, 0.02F),
                            corner(x1, y1, z, 0.95F, 0.22F), corner(x1, y1, z, 0.95F, 0.22F));
                }
                mesh.face(corner(x0, y0, 0.016F, 0.6F, 0.01F), corner(x1, y1, 0.016F, 0.9F, 0.01F),
                        corner(x1, y1, -0.016F, 0.9F, 0.05F), corner(x0, y0, -0.016F, 0.6F, 0.05F));
            }
        }
        diamond(mesh, -0.268F, 0.022F, 0.03F, 0.025F, 0.56F, 0.945F);
        prism(mesh, -0.43F, -0.295F, 0.015F);
        diamond(mesh, -0.455F, 0.028F, 0.045F, 0.028F, 0.627F, 0.735F);
        return mesh.build();
    }

    /** An eight-faced jewel, textured from the square of the atlas at (u..u+0.375, v-0.06..v). */
    private static void diamond(Mesh.Builder mesh, float y, float x, float half, float z, float v0, float v1) {
        float[][] ring = {{x, 0}, {0, z}, {-x, 0}, {0, -z}};
        for (int end : new int[] {1, -1}) {
            for (int k = 0; k < 4; k++) {
                int n = (k + 1) % 4;
                Mesh.Corner point = corner(0, y + end * half, 0, 0.75F, v0);
                mesh.face(corner(ring[k][0], y, ring[k][1], 0.53F, v1), corner(ring[n][0], y, ring[n][1], 0.97F, v1),
                        point, point);
            }
        }
    }

    private static void prism(Mesh.Builder mesh, float from, float to, float radius) {
        for (int k = 0; k < 6; k++) {
            double a = Math.PI / 3 * k, b = Math.PI / 3 * (k + 1);
            float x0 = (float) Math.cos(a) * radius, z0 = (float) Math.sin(a) * radius;
            float x1 = (float) Math.cos(b) * radius, z1 = (float) Math.sin(b) * radius;
            float u0 = 0.52F + k * 0.07F, u1 = u0 + 0.07F;
            mesh.face(corner(x0, from, z0, u0, 0.49F), corner(x1, from, z1, u1, 0.49F), corner(x1, to, z1, u1, 0.26F),
                    corner(x0, to, z0, u0, 0.26F));
        }
    }

    private static Mesh.Corner corner(float x, float y, float z, float u, float v) {
        return Mesh.corner(x, y, z, u, v);
    }

    /** A sword with its halo. {@code glow} scales the light around it. */
    static void draw(Canvas canvas, Xform x, float glow) {
        if (x == null || x.alpha() <= 0.01F) {
            return;
        }
        canvas.mesh(MESH, x);
        float a = x.alpha() * glow;
        // A soft bloom along the blade, and a bright line down each edge.
        canvas.beam(x.at(-0.36F), x.at(0.62F), x.length() * 0.3F, Canvas.colour(Canvas.ICE, 0.33F * a));
        Vec3 across = x.across().scale(x.length() * 0.036F);
        for (int side : new int[] {-1, 1}) {
            Vec3 low = x.at(-0.22F).add(across.scale(side * 1.25)), mid = x.at(0.36F).add(across.scale(side * 0.85));
            Vec3 lip = across.scale(side * 0.45);
            int pale = Canvas.colour(Canvas.PALE, 0.55F * a), none = Canvas.colour(Canvas.ICE, 0);
            canvas.quad(low, mid, mid.add(lip), low.add(lip), pale, pale, none, none);
            canvas.quad(mid, x.at(0.5F), x.at(0.5F), mid.add(lip), pale, Canvas.colour(Canvas.PALE, 0.8F * a), none,
                    none);
        }
    }

    private SwordMesh() {}
}
