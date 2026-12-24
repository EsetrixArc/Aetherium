package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A full-bright model built in code, one unit long along Y from -0.5 to 0.5 so that an {@link Xform}
 * can place it. Draw it with {@link Canvas#mesh}, or in the hand with {@link MeshItemRenderer}.
 */
public final class Mesh {
    public record Corner(Vector3f at, float u, float v) {}

    private record Face(Corner a, Corner b, Corner c, Corner d, Vector3f normal) {}

    private final ResourceLocation texture;
    private final List<Face> faces;

    private Mesh(ResourceLocation texture, List<Face> faces) {
        this.texture = texture;
        this.faces = faces;
    }

    public ResourceLocation texture() {
        return texture;
    }

    public void emit(VertexConsumer consumer, PoseStack.Pose pose, int colour) {
        for (Face face : faces) {
            vertex(consumer, pose, face.a, face.normal, colour);
            vertex(consumer, pose, face.b, face.normal, colour);
            vertex(consumer, pose, face.c, face.normal, colour);
            vertex(consumer, pose, face.d, face.normal, colour);
        }
    }

    /**
     * For {@link Canvas#solid}: texture and colour only, each face shaded here by how it meets the light, so
     * that no fog or block light touches it. {@code glow} is how bright an unlit face stays.
     */
    void emitShaded(VertexConsumer consumer, Matrix4f matrix, Quaternionf turn, int rgb, float alpha, Vector3f light,
            float glow) {
        Vector3f n = new Vector3f();
        for (Face face : faces) {
            turn.transform(face.normal, n);
            float lit = glow + (1 - glow) * Math.max(0, n.dot(light));
            int colour = (int) (alpha * 255) << 24 | (int) ((rgb >> 16 & 255) * lit) << 16
                    | (int) ((rgb >> 8 & 255) * lit) << 8 | (int) ((rgb & 255) * lit);
            for (Corner c : new Corner[] {face.a, face.b, face.c, face.d}) {
                consumer.addVertex(matrix, c.at.x, c.at.y, c.at.z).setUv(c.u, c.v).setColor(colour);
            }
        }
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, Corner c, Vector3f n, int colour) {
        consumer.addVertex(pose.pose(), c.at.x, c.at.y, c.at.z).setColor(colour).setUv(c.u, c.v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, n.x, n.y, n.z);
    }

    public static Corner corner(float x, float y, float z, float u, float v) {
        return new Corner(new Vector3f(x, y, z), u, v);
    }

    public static Builder builder(ResourceLocation texture) {
        return new Builder(texture);
    }

    public static final class Builder {
        private final ResourceLocation texture;
        private final List<Face> faces = new ArrayList<>();

        private Builder(ResourceLocation texture) {
            this.texture = texture;
        }

        /** A four-cornered face, lit as facing away from the Y axis. Repeat a corner for a triangle. */
        public Builder face(Corner a, Corner b, Corner c, Corner d) {
            Vector3f normal = new Vector3f(c.at).sub(a.at).cross(new Vector3f(d.at).sub(b.at));
            if (normal.lengthSquared() < 1e-12F) {
                normal = new Vector3f(b.at).sub(a.at).cross(new Vector3f(c.at).sub(a.at));
            }
            normal.normalize();
            float outward = normal.x * (a.at.x + c.at.x) + normal.z * (a.at.z + c.at.z);
            if (outward < 0) {
                normal.negate();
            }
            faces.add(new Face(a, b, c, d, normal));
            return this;
        }

        /** A face whose outward direction is given, for shapes that are not wrapped round the Y axis. */
        public Builder face(Corner a, Corner b, Corner c, Corner d, Vector3f normal) {
            faces.add(new Face(a, b, c, d, new Vector3f(normal).normalize()));
            return this;
        }

        /**
         * An axis-aligned box. Its four sides show the rectangle {@code side} of the texture and its two ends
         * the rectangle {@code end}, each as {@code u0, v0, u1, v1}.
         */
        public Builder box(float x0, float y0, float z0, float x1, float y1, float z1, float[] side, float[] end) {
            float[][] ring = {{x0, z0}, {x1, z0}, {x1, z1}, {x0, z1}};
            Vector3f[] out = {new Vector3f(0, 0, -1), new Vector3f(1, 0, 0), new Vector3f(0, 0, 1),
                    new Vector3f(-1, 0, 0)};
            for (int i = 0; i < 4; i++) {
                float[] p = ring[i], q = ring[(i + 1) % 4];
                face(corner(p[0], y1, p[1], side[0], side[1]), corner(p[0], y0, p[1], side[0], side[3]),
                        corner(q[0], y0, q[1], side[2], side[3]), corner(q[0], y1, q[1], side[2], side[1]), out[i]);
            }
            for (float y : new float[] {y0, y1}) {
                face(corner(x0, y, z0, end[0], end[1]), corner(x0, y, z1, end[0], end[3]),
                        corner(x1, y, z1, end[2], end[3]), corner(x1, y, z0, end[2], end[1]),
                        new Vector3f(0, y == y1 ? 1 : -1, 0));
            }
            return this;
        }

        /** A four-sided roof from a rectangle at {@code y} to a point {@code rise} above its middle. */
        public Builder roof(float x0, float z0, float x1, float z1, float y, float rise, float[] uv) {
            float cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
            float[][] ring = {{x0, z0}, {x1, z0}, {x1, z1}, {x0, z1}};
            for (int i = 0; i < 4; i++) {
                float[] p = ring[i], q = ring[(i + 1) % 4];
                Corner tip = corner(cx, y + rise, cz, (uv[0] + uv[2]) / 2, uv[1]);
                Vector3f normal = new Vector3f((p[0] + q[0]) / 2 - cx, Math.max(x1 - x0, z1 - z0) / 2,
                        (p[1] + q[1]) / 2 - cz);
                face(corner(p[0], y, p[1], uv[0], uv[3]), corner(q[0], y, q[1], uv[2], uv[3]), tip, tip, normal);
            }
            return this;
        }

        public Mesh build() {
            return new Mesh(texture, List.copyOf(faces));
        }
    }
}
