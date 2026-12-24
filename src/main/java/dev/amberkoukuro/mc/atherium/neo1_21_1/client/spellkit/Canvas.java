package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Everything the kits draw in one frame, in world coordinates. It is gathered first and drawn by kind,
 * because a shared buffer can only hold one kind at a time: wash, then models, then mist, then light.
 *
 * <p>Additive light ({@code quad}, {@code sprite}, {@code beam}) burns to white against a bright sky. Put
 * a see-through layer of a deep colour under it ({@code veil}, {@code seal}) if it must read by day.
 */
public final class Canvas {
    public static final ResourceLocation GLOW = Atherium.id("textures/effect/glow.png");
    public static final ResourceLocation CIRCLE_OUTER = Atherium.id("textures/effect/circle_outer.png");
    public static final ResourceLocation CIRCLE_INNER = Atherium.id("textures/effect/circle_inner.png");
    public static final ResourceLocation CLOUD = Atherium.id("textures/effect/cloud.png");

    public static final int ICE = 0x8CCBFF, PALE = 0xE8F6FF, GOLD = 0xFFD27A, VIOLET = 0xB89CFF;
    /** The same hues deep enough to show against a bright sky or pale stone. */
    public static final int DEEP_ICE = 0x2670E0, DEEP_GOLD = 0xD08408, DEEP_VIOLET = 0x6440D8;

    private record Model(Mesh mesh, Xform at) {}

    private record Picture(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int colour) {}

    private record Shape(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int ab, int bb, int cb, int db) {}

    private record Solid(Mesh mesh, Xform at, int rgb, float glow) {}

    private record Sky(int top, int horizon, int bottom, float alpha) {}

    /** How completely {@link #sky} has taken the sky over this frame, 0 to 1. */
    float skyAlpha() {
        return sky == null ? 0 : sky.alpha;
    }

    /** Which way the light that shades {@link #solid} meshes comes from. */
    private static final org.joml.Vector3f SUN = new org.joml.Vector3f(0.45F, 0.8F, -0.35F).normalize();

    private final Map<ResourceLocation, List<Solid>> solids = new LinkedHashMap<>();
    private Sky sky;

    private final Map<ResourceLocation, List<Model>> models = new LinkedHashMap<>();
    private final Map<RenderType, List<Picture>> mist = new LinkedHashMap<>();
    private final Map<RenderType, List<Picture>> lights = new LinkedHashMap<>();
    private final List<Shape> shapes = new ArrayList<>();
    private final List<Shape> veils = new ArrayList<>();
    private final Vec3 eye;
    private final Vec3 right, up;
    private float wash;
    private int washColour;

    Canvas(Camera camera) {
        eye = camera.getPosition();
        right = new Vec3(camera.getLeftVector()).scale(-1);
        up = new Vec3(camera.getUpVector());
    }

    /** ARGB from 0xRRGGBB and an alpha of 0 to 1. */
    public static int colour(int rgb, float alpha) {
        return FastColor.ARGB32.color((int) (Mth.clamp(alpha, 0, 1) * 255), rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255);
    }

    /** Where the camera is. */
    public Vec3 eye() {
        return eye;
    }

    boolean empty() {
        return models.isEmpty() && mist.isEmpty() && lights.isEmpty() && shapes.isEmpty() && veils.isEmpty()
                && wash <= 0 && solids.isEmpty() && sky == null;
    }

    /** A mesh placed by {@code at}. Nothing if that is null or faded out. */
    public void mesh(Mesh mesh, Xform at) {
        if (at != null && at.alpha() > 0.01F) {
            models.computeIfAbsent(mesh.texture(), t -> new ArrayList<>()).add(new Model(mesh, at));
        }
    }

    /**
     * A mesh that fog and darkness cannot touch, for things huge or far off. {@code rgb} tints it; {@code glow}
     * (0 to 1) is how bright its unlit side stays.
     */
    public void solid(Mesh mesh, Xform at, int rgb, float glow) {
        if (at != null && at.alpha() > 0.01F) {
            solids.computeIfAbsent(mesh.texture(), t -> new ArrayList<>()).add(new Solid(mesh, at, rgb, glow));
        }
    }

    /** Replaces the sky: one colour overhead, one at the horizon, one below. The strongest one wins. */
    public void sky(int top, int horizon, int bottom, float alpha) {
        if (alpha > 0.01F && (sky == null || alpha > sky.alpha)) {
            sky = new Sky(top, horizon, bottom, Math.min(1, alpha));
        }
    }

    /**
     * A see-through picture facing the camera and turned by {@code angle}: smoke, cloud, dust. It thins out
     * as the camera comes into it, so that a cutscene is never blinded.
     */
    public void puff(ResourceLocation texture, Vec3 at, float size, float angle, int colour) {
        float clear = (float) Mth.clamp((eye.distanceTo(at) - size * 0.4) / (size * 0.8), 0, 1);
        colour = (int) ((colour >>> 24) * clear) << 24 | colour & 0xFFFFFF;
        if (size <= 0.01F || (colour >>> 24) == 0) {
            return;
        }
        Vec3 r = right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle))).scale(size / 2);
        Vec3 u = up.scale(Math.cos(angle)).subtract(right.scale(Math.sin(angle))).scale(size / 2);
        mist.computeIfAbsent(SpellRenderTypes.mist(texture), t -> new ArrayList<>()).add(
                new Picture(at.subtract(r).add(u), at.subtract(r).subtract(u), at.add(r).subtract(u), at.add(r).add(u),
                        colour));
    }

    /** A glowing ball: {@code core} where it faces you, {@code rim} round its edge. */
    public void sphere(Vec3 centre, float radius, int core, int rim) {
        if (radius <= 0.01F) {
            return;
        }
        int rings = 10, slices = 20;
        Vec3 toEye = eye.subtract(centre).normalize();
        for (int i = 0; i < rings; i++) {
            for (int j = 0; j < slices; j++) {
                Vec3 a = onSphere(i, j, rings, slices), b = onSphere(i + 1, j, rings, slices);
                Vec3 c = onSphere(i + 1, j + 1, rings, slices), d = onSphere(i, j + 1, rings, slices);
                quad(centre.add(a.scale(radius)), centre.add(b.scale(radius)), centre.add(c.scale(radius)),
                        centre.add(d.scale(radius)), shade(a, toEye, core, rim), shade(b, toEye, core, rim),
                        shade(c, toEye, core, rim), shade(d, toEye, core, rim));
            }
        }
    }

    private static Vec3 onSphere(int ring, int slice, int rings, int slices) {
        double lat = Math.PI * ring / rings - Math.PI / 2, lon = Math.PI * 2 * slice / slices;
        return new Vec3(Math.cos(lat) * Math.cos(lon), Math.sin(lat), Math.cos(lat) * Math.sin(lon));
    }

    private static int shade(Vec3 normal, Vec3 toEye, int core, int rim) {
        float facing = (float) Math.abs(normal.dot(toEye));
        return FastColor.ARGB32.lerp(facing * facing, rim, core);
    }

    /**
     * A ring of light standing at any angle: its plane is square to {@code axis}. Bright in the middle of
     * {@code width}, fading to both edges. {@code deep} of 0 leaves out the see-through underlay.
     */
    public void hoop(Vec3 centre, Vec3 axis, float radius, float width, float turn, int deep, int rgb, float alpha) {
        if (alpha <= 0.01F || radius <= 0.01F) {
            return;
        }
        Vec3 n = axis.normalize();
        Vec3 u = n.cross(Math.abs(n.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize(), v = n.cross(u);
        int steps = 48;
        for (int i = 0; i < steps; i++) {
            double a = turn + Math.PI * 2 * i / steps, b = turn + Math.PI * 2 * (i + 1) / steps;
            Vec3 p = u.scale(Math.cos(a)).add(v.scale(Math.sin(a))), q = u.scale(Math.cos(b)).add(v.scale(Math.sin(b)));
            for (float side : new float[] {-width / 2, width / 2}) {
                Vec3 p0 = centre.add(p.scale(radius)), q0 = centre.add(q.scale(radius));
                Vec3 p1 = centre.add(p.scale(radius + side)), q1 = centre.add(q.scale(radius + side));
                quad(p0, p1, q1, q0, colour(rgb, alpha), colour(rgb, 0), colour(rgb, 0), colour(rgb, alpha));
                if (deep != 0) {
                    veil(p0, p1, q1, q0, colour(deep, alpha), colour(deep, 0), colour(deep, 0), colour(deep, alpha));
                }
            }
        }
    }

    /** The top of the ground at a column, looked for from a few blocks above {@code near}. */
    public static double groundY(net.minecraft.world.level.Level level, double x, double z, double near) {
        var at = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int y = Mth.floor(near) + 8; y > near - 16; y--) {
            at.set(Mth.floor(x), y, Mth.floor(z));
            var state = level.getBlockState(at);
            if (!state.getCollisionShape(level, at).isEmpty()) {
                return y + state.getCollisionShape(level, at).max(net.minecraft.core.Direction.Axis.Y);
            }
        }
        return near;
    }

    /** A ring that runs over the terrain, with a low wall of light on it {@code height} tall. */
    public void groundRing(net.minecraft.world.level.Level level, Vec3 centre, float radius, float width,
            float height, int rgb, float alpha) {
        if (alpha <= 0.01F || radius <= 0.1F) {
            return;
        }
        int steps = Math.max(32, Math.min(160, (int) (radius * 5)));
        Vec3 last = null, lastInner = null;
        for (int i = 0; i <= steps; i++) {
            double a = Math.PI * 2 * i / steps, c = Math.cos(a), s = Math.sin(a);
            double x = centre.x + c * radius, z = centre.z + s * radius;
            Vec3 at = new Vec3(x, groundY(level, x, z, centre.y) + 0.06, z);
            double in = Math.max(0, radius - width);
            Vec3 inner = new Vec3(centre.x + c * in, at.y, centre.z + s * in);
            if (last != null) {
                quad(lastInner, last, at, inner, colour(rgb, 0), colour(rgb, alpha), colour(rgb, alpha),
                        colour(rgb, 0));
                if (height > 0) {
                    quad(last, last.add(0, height, 0), at.add(0, height, 0), at, colour(rgb, alpha * 0.8F),
                            colour(rgb, 0), colour(rgb, 0), colour(rgb, alpha * 0.8F));
                }
            }
            last = at;
            lastInner = inner;
        }
    }

    /** Tints the whole world behind the effects: a darkening sky, frozen time. The strongest one wins. */
    public void wash(int rgb, float alpha) {
        if (alpha > wash) {
            wash = alpha;
            washColour = rgb;
        }
    }

    /** A glowing four-cornered shape, coloured (ARGB) at each corner. */
    public void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int ab, int bb, int cb, int db) {
        shapes.add(new Shape(a, b, c, d, ab, bb, cb, db));
    }

    /** Like {@link #quad}, but laid over what is behind it instead of added to it. */
    public void veil(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int ab, int bb, int cb, int db) {
        veils.add(new Shape(a, b, c, d, ab, bb, cb, db));
    }

    /** A soft light facing the camera. */
    public void sprite(Vec3 at, float size, int colour) {
        Vec3 r = right.scale(size / 2), u = up.scale(size / 2);
        lights.computeIfAbsent(SpellRenderTypes.light(GLOW), t -> new ArrayList<>()).add(
                new Picture(at.subtract(r).add(u), at.subtract(r).subtract(u), at.add(r).subtract(u), at.add(r).add(u),
                        colour));
    }

    /** A streak of light between two points, always turned broadside to the camera. */
    public void beam(Vec3 from, Vec3 to, float width, int colour) {
        Vec3 side = to.subtract(from).cross(eye.subtract(from));
        if (side.lengthSqr() < 1e-6) {
            return;
        }
        side = side.normalize().scale(width / 2);
        lights.computeIfAbsent(SpellRenderTypes.light(GLOW), t -> new ArrayList<>()).add(
                new Picture(from.add(side), from.subtract(side), to.subtract(side), to.add(side), colour));
    }

    /** A picture lying flat, turned by {@code angle} radians. */
    public void flat(ResourceLocation texture, Vec3 centre, float radius, float angle, int colour, boolean light) {
        if (radius <= 0.01F) {
            return;
        }
        double c = Math.cos(angle) * radius, s = Math.sin(angle) * radius;
        Vec3 x = new Vec3(c, 0, s), z = new Vec3(-s, 0, c);
        RenderType type = light ? SpellRenderTypes.light(texture) : SpellRenderTypes.mist(texture);
        (light ? lights : mist).computeIfAbsent(type, t -> new ArrayList<>()).add(new Picture(
                centre.subtract(x).subtract(z), centre.subtract(x).add(z), centre.add(x).add(z),
                centre.add(x).subtract(z), colour));
    }

    /**
     * A magic circle: its lines laid on in a deep colour so they read by day, with a fainter glow of the
     * bright one over them so they shine by night.
     */
    public void seal(ResourceLocation texture, Vec3 centre, float radius, float angle, int deep, int bright,
            float alpha) {
        flat(texture, centre, radius, angle, colour(deep, alpha), false);
        flat(texture, centre, radius, angle, colour(bright, alpha * 0.4F), true);
    }

    /** A flat ring of light, bright at {@code radius} and fading inwards over {@code width}. */
    public void ring(Vec3 centre, float radius, float width, int rgb, float alpha) {
        int steps = 64;
        float inner = Math.max(0, radius - width);
        for (int i = 0; i < steps; i++) {
            double a = Math.PI * 2 * i / steps, b = Math.PI * 2 * (i + 1) / steps;
            Vec3 p = new Vec3(Math.cos(a), 0, Math.sin(a)), q = new Vec3(Math.cos(b), 0, Math.sin(b));
            quad(centre.add(p.scale(inner)), centre.add(p.scale(radius)), centre.add(q.scale(radius)),
                    centre.add(q.scale(inner)), colour(rgb, 0), colour(rgb, alpha), colour(rgb, alpha),
                    colour(rgb, 0));
        }
    }

    /** A low wall of light standing on a circle. */
    public void curtain(Vec3 centre, float radius, float height, int rgb, float alpha) {
        int steps = 64;
        for (int i = 0; i < steps; i++) {
            double a = Math.PI * 2 * i / steps, b = Math.PI * 2 * (i + 1) / steps;
            Vec3 p = centre.add(Math.cos(a) * radius, 0, Math.sin(a) * radius);
            Vec3 q = centre.add(Math.cos(b) * radius, 0, Math.sin(b) * radius);
            quad(p, p.add(0, height, 0), q.add(0, height, 0), q, colour(rgb, alpha), colour(rgb, 0), colour(rgb, 0),
                    colour(rgb, alpha));
        }
    }

    void draw(PoseStack pose, MultiBufferSource.BufferSource buffers) {
        if (wash > 0) {
            shade(pose, buffers);
        }
        if (sky != null) {
            dome(pose, buffers);
        }
        solids.forEach((texture, list) -> {
            RenderType type = SpellRenderTypes.solid(texture);
            VertexConsumer consumer = buffers.getBuffer(type);
            for (Solid solid : list) {
                Xform x = solid.at;
                pose.pushPose();
                pose.translate(x.pos().x - eye.x, x.pos().y - eye.y, x.pos().z - eye.z);
                pose.mulPose(x.rot());
                pose.scale(x.length(), x.length(), x.length());
                solid.mesh.emitShaded(consumer, pose.last().pose(), x.rot(), solid.rgb, x.alpha(), SUN, solid.glow);
                pose.popPose();
            }
            buffers.endBatch(type);
        });
        models.forEach((texture, list) -> {
            RenderType type = RenderType.entityTranslucent(texture);
            VertexConsumer consumer = buffers.getBuffer(type);
            for (Model model : list) {
                Xform x = model.at;
                pose.pushPose();
                pose.translate(x.pos().x - eye.x, x.pos().y - eye.y, x.pos().z - eye.z);
                pose.mulPose(x.rot());
                pose.scale(x.length(), x.length(), x.length());
                model.mesh.emit(consumer, pose.last(), colour(0xFFFFFF, x.alpha()));
                pose.popPose();
            }
            buffers.endBatch(type);
        });
        // Smoke in front of smoke: farthest first.
        mist.values().forEach(list -> list.sort(java.util.Comparator.comparingDouble(
                (Picture p) -> p.a.add(p.c).scale(0.5).distanceToSqr(eye)).reversed()));
        pictures(pose, buffers, mist);
        shapes(pose, buffers, SpellRenderTypes.VEIL, veils);
        pictures(pose, buffers, lights);
        shapes(pose, buffers, SpellRenderTypes.GLOW, shapes);
    }

    private void shapes(PoseStack pose, MultiBufferSource.BufferSource buffers, RenderType type, List<Shape> list) {
        if (list.isEmpty()) {
            return;
        }
        VertexConsumer consumer = buffers.getBuffer(type);
        var matrix = pose.last().pose();
        for (Shape s : list) {
            point(consumer, matrix, s.a, s.ab);
            point(consumer, matrix, s.b, s.bb);
            point(consumer, matrix, s.c, s.cb);
            point(consumer, matrix, s.d, s.db);
        }
        buffers.endBatch(type);
    }

    private void point(VertexConsumer consumer, org.joml.Matrix4f matrix, Vec3 p, int colour) {
        consumer.addVertex(matrix, (float) (p.x - eye.x), (float) (p.y - eye.y), (float) (p.z - eye.z))
                .setColor(colour);
    }

    private void pictures(PoseStack pose, MultiBufferSource.BufferSource buffers,
            Map<RenderType, List<Picture>> byType) {
        var matrix = pose.last().pose();
        byType.forEach((type, list) -> {
            VertexConsumer consumer = buffers.getBuffer(type);
            for (Picture p : list) {
                corner(consumer, matrix, p.a, 0, 0, p.colour);
                corner(consumer, matrix, p.b, 0, 1, p.colour);
                corner(consumer, matrix, p.c, 1, 1, p.colour);
                corner(consumer, matrix, p.d, 1, 0, p.colour);
            }
            buffers.endBatch(type);
        });
    }

    private void corner(VertexConsumer consumer, org.joml.Matrix4f matrix, Vec3 p, float u, float v, int colour) {
        consumer.addVertex(matrix, (float) (p.x - eye.x), (float) (p.y - eye.y), (float) (p.z - eye.z)).setUv(u, v)
                .setColor(colour);
    }

    private void dome(PoseStack pose, MultiBufferSource.BufferSource buffers) {
        VertexConsumer consumer = buffers.getBuffer(SpellRenderTypes.SKY);
        var matrix = pose.last().pose();
        float radius = Math.min(220, net.minecraft.client.Minecraft.getInstance().gameRenderer.getDepthFar() * 0.75F);
        int rings = 16, slices = 32;
        for (int i = 0; i < rings; i++) {
            for (int j = 0; j < slices; j++) {
                for (int[] corner : new int[][] {{i, j}, {i + 1, j}, {i + 1, j + 1}, {i, j + 1}}) {
                    Vec3 d = onSphere(corner[0], corner[1], rings, slices);
                    float high = (float) Math.sqrt(Math.abs(d.y));
                    int rgb = FastColor.ARGB32.lerp(high, sky.horizon | 0xFF000000,
                            (d.y > 0 ? sky.top : sky.bottom) | 0xFF000000);
                    consumer.addVertex(matrix, (float) d.x * radius, (float) d.y * radius, (float) d.z * radius)
                            .setColor(colour(rgb, sky.alpha));
                }
            }
        }
        buffers.endBatch(SpellRenderTypes.SKY);
    }

    /** A box round the camera: one face of it lies over every pixel. */
    private void shade(PoseStack pose, MultiBufferSource.BufferSource buffers) {
        VertexConsumer consumer = buffers.getBuffer(SpellRenderTypes.SHADE);
        int colour = colour(washColour, wash);
        for (Axis axis : new Axis[] {Axis.YP, Axis.XP}) {
            for (int turn = 0; turn < 4; turn++) {
                if (axis == Axis.XP && turn % 2 == 0) {
                    continue;
                }
                pose.pushPose();
                pose.mulPose(axis.rotationDegrees(turn * 90));
                var matrix = pose.last().pose();
                consumer.addVertex(matrix, -5, -5, -5).setColor(colour);
                consumer.addVertex(matrix, -5, 5, -5).setColor(colour);
                consumer.addVertex(matrix, 5, 5, -5).setColor(colour);
                consumer.addVertex(matrix, 5, -5, -5).setColor(colour);
                pose.popPose();
            }
        }
        buffers.endBatch(SpellRenderTypes.SHADE);
    }
}
