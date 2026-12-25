package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Canvas {
    public static final ResourceLocation GLOW = Atherium.id("textures/effect/glow.png");
    public static final ResourceLocation CIRCLE_OUTER = Atherium.id("textures/effect/circle_outer.png");
    public static final ResourceLocation CIRCLE_INNER = Atherium.id("textures/effect/circle_inner.png");
    public static final ResourceLocation CLOUD = Atherium.id("textures/effect/cloud.png");

    public static final int ICE = 0x8CCBFF, PALE = 0xE8F6FF, GOLD = 0xFFD27A, VIOLET = 0xB89CFF;
    public static final int DEEP_ICE = 0x2670E0, DEEP_GOLD = 0xD08408, DEEP_VIOLET = 0x6440D8;
    private static final Vector3f SUN = new Vector3f(0.45F, 0.8F, -0.35F).normalize();
    private static final double CLIMB = 2.01, DROP = 16, SOLID_DROP = 3;
    private final Map<RenderType, List<Corner>> stains = new LinkedHashMap<>(), gleams = new LinkedHashMap<>();
    private final Map<ResourceLocation, List<Solid>> solids = new LinkedHashMap<>();
    private final Map<ResourceLocation, List<Model>> models = new LinkedHashMap<>();
    private final Map<RenderType, List<Picture>> mist = new LinkedHashMap<>();
    private final Map<RenderType, List<Picture>> lights = new LinkedHashMap<>();
    private final List<Shape> shapes = new ArrayList<>();
    private final List<Shape> veils = new ArrayList<>();
    private final Vec3 eye;
    private final Vec3 right, up;
    private Sky sky;
    private float wash;
    private int washColour;

    Canvas(Camera camera) {
        eye = camera.getPosition();
        right = new Vec3(camera.getLeftVector()).scale(-1);
        up = new Vec3(camera.getUpVector());
    }

    public static int colour(int rgb, float alpha) {
        return FastColor.ARGB32.color((int) (Mth.clamp(alpha, 0, 1) * 255), rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255);
    }

    private static Vec3 onSphere(int ring, int slice, int rings, int slices) {
        double lat = Math.PI * ring / rings - Math.PI / 2, lon = Math.PI * 2 * slice / slices;
        return new Vec3(Math.cos(lat) * Math.cos(lon), Math.sin(lat), Math.cos(lat) * Math.sin(lon));
    }

    private static int shade(Vec3 normal, Vec3 toEye, int core, int rim) {
        float facing = (float) Math.abs(normal.dot(toEye));
        return FastColor.ARGB32.lerp(facing * facing, rim, core);
    }

    public static double groundY(Level level, double x, double z, double near) {
        var at = new BlockPos.MutableBlockPos();
        for (int y = Mth.floor(near) + 8; y > near - 16; y--) {
            at.set(Mth.floor(x), y, Mth.floor(z));
            var state = level.getBlockState(at);
            if (!state.getCollisionShape(level, at).isEmpty()) {
                return y + state.getCollisionShape(level, at).max(Direction.Axis.Y);
            }
        }
        return near;
    }

    private static boolean full(Level level, BlockPos pos) {
        return level.getBlockState(pos).isCollisionShapeFullBlock(level, pos);
    }

    private static void edge(Vec3 centre, float radius, double cos, double sin, List<Corner> into, Vec3 from, Vec3 to,
                             double low, double outX, double outZ, int lit, int under) {
        Vec3 a = from.add(outX, 0, outZ), b = to.add(outX, 0, outZ);
        cut(centre, radius, cos, sin, into, a, lit, b, lit, new Vec3(b.x, low, b.z), under, new Vec3(a.x, low, a.z),
                under);
    }

    private static void cut(Vec3 centre, float radius, double cos, double sin, List<Corner> into, Vec3 a, int ac,
                            Vec3 b, int bc, Vec3 c, int cc, Vec3 d, int dc) {
        List<Corner> shape = List.of(onPicture(centre, radius, cos, sin, a, ac),
                onPicture(centre, radius, cos, sin, b, bc), onPicture(centre, radius, cos, sin, c, cc),
                onPicture(centre, radius, cos, sin, d, dc));
        for (int side = 0; side < 4 && !shape.isEmpty(); side++) {
            List<Corner> kept = new ArrayList<>(8);
            for (int i = 0; i < shape.size(); i++) {
                Corner from = shape.get(i), to = shape.get((i + 1) % shape.size());
                float in = inside(from, side), next = inside(to, side);
                if (in >= 0) {
                    kept.add(from);
                }
                if (in >= 0 != next >= 0) {
                    kept.add(from.toward(to, in / (in - next)));
                }
            }
            shape = kept;
        }
        for (int i = 1; i + 1 < shape.size(); i += 2) {
            into.add(shape.get(0));
            into.add(shape.get(i));
            into.add(shape.get(i + 1));
            into.add(shape.get(Math.min(i + 2, shape.size() - 1)));
        }
    }

    private static Corner onPicture(Vec3 centre, float radius, double cos, double sin, Vec3 at, int colour) {
        double x = at.x - centre.x, z = at.z - centre.z;
        return new Corner(at, (float) ((x * cos + z * sin) / radius + 1) / 2,
                (float) ((z * cos - x * sin) / radius + 1) / 2, colour);
    }

    private static float inside(Corner corner, int side) {
        return switch (side) {
            case 0 -> corner.u;
            case 1 -> 1 - corner.u;
            case 2 -> corner.v;
            default -> 1 - corner.v;
        };
    }

    float skyAlpha() {
        return sky == null ? 0 : sky.alpha;
    }

    public Vec3 eye() {
        return eye;
    }

    boolean empty() {
        return models.isEmpty() && mist.isEmpty() && lights.isEmpty() && shapes.isEmpty() && veils.isEmpty()
                && wash <= 0 && solids.isEmpty() && sky == null && stains.isEmpty() && gleams.isEmpty();
    }

    public void mesh(Mesh mesh, Xform at) {
        if (at != null && at.alpha() > 0.01F) {
            models.computeIfAbsent(mesh.texture(), t -> new ArrayList<>()).add(new Model(mesh, at));
        }
    }

    public void solid(Mesh mesh, Xform at, int rgb, float glow) {
        if (at != null && at.alpha() > 0.01F) {
            solids.computeIfAbsent(mesh.texture(), t -> new ArrayList<>()).add(new Solid(mesh, at, rgb, glow));
        }
    }

    public void sky(int top, int horizon, int bottom, float alpha) {
        if (alpha > 0.01F && (sky == null || alpha > sky.alpha)) {
            sky = new Sky(top, horizon, bottom, Math.min(1, alpha));
        }
    }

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

    public void picture(ResourceLocation texture, Vec3 centre, Vec3 across, Vec3 up, int colour, boolean light) {
        if ((colour >>> 24) == 0) {
            return;
        }
        RenderType type = light ? SpellRenderTypes.light(texture) : SpellRenderTypes.mist(texture);
        (light ? lights : mist).computeIfAbsent(type, t -> new ArrayList<>()).add(new Picture(
                centre.subtract(across).add(up), centre.subtract(across).subtract(up), centre.add(across).subtract(up),
                centre.add(across).add(up), colour));
    }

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
            for (float side : new float[]{-width / 2, width / 2}) {
                Vec3 p0 = centre.add(p.scale(radius)), q0 = centre.add(q.scale(radius));
                Vec3 p1 = centre.add(p.scale(radius + side)), q1 = centre.add(q.scale(radius + side));
                quad(p0, p1, q1, q0, colour(rgb, alpha), colour(rgb, 0), colour(rgb, 0), colour(rgb, alpha));
                if (deep != 0) {
                    veil(p0, p1, q1, q0, colour(deep, alpha), colour(deep, 0), colour(deep, 0), colour(deep, alpha));
                }
            }
        }
    }

    public void groundRing(Level level, Vec3 centre, float radius, float width,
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

    public void wash(int rgb, float alpha) {
        if (alpha > wash) {
            wash = alpha;
            washColour = rgb;
        }
    }

    public void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int ab, int bb, int cb, int db) {
        shapes.add(new Shape(a, b, c, d, ab, bb, cb, db));
    }

    public void veil(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int ab, int bb, int cb, int db) {
        veils.add(new Shape(a, b, c, d, ab, bb, cb, db));
    }

    public void sprite(Vec3 at, float size, int colour) {
        Vec3 r = right.scale(size / 2), u = up.scale(size / 2);
        lights.computeIfAbsent(SpellRenderTypes.light(GLOW), t -> new ArrayList<>()).add(
                new Picture(at.subtract(r).add(u), at.subtract(r).subtract(u), at.add(r).subtract(u), at.add(r).add(u),
                        colour));
    }

    public void beam(Vec3 from, Vec3 to, float width, int colour) {
        Vec3 side = to.subtract(from).cross(eye.subtract(from));
        if (side.lengthSqr() < 1e-6) {
            return;
        }
        side = side.normalize().scale(width / 2);
        lights.computeIfAbsent(SpellRenderTypes.light(GLOW), t -> new ArrayList<>()).add(
                new Picture(from.add(side), from.subtract(side), to.subtract(side), to.add(side), colour));
    }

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

    public void seal(ResourceLocation texture, Vec3 centre, float radius, float angle, int deep, int bright,
                     float alpha) {
        flat(texture, centre, radius, angle, colour(deep, alpha), false);
        flat(texture, centre, radius, angle, colour(bright, alpha * 0.4F), true);
    }

    public void projectedSeal(Level level, ResourceLocation texture, Vec3 feet, float radius,
                              float angle, int deep, int bright, float alpha) {
        if (radius <= 0.01F || alpha <= 0.01F) {
            return;
        }
        List<Corner> laid = project(level, feet, radius, angle);
        List<Corner> stain = stains.computeIfAbsent(SpellRenderTypes.mist(texture), t -> new ArrayList<>());
        List<Corner> gleam = gleams.computeIfAbsent(SpellRenderTypes.light(texture), t -> new ArrayList<>());
        for (Corner corner : laid) {
            stain.add(corner.tinted(deep, alpha));
            gleam.add(corner.tinted(bright, alpha * 0.4F));
        }
    }

    private List<Corner> project(Level level, Vec3 centre, float radius, float angle) {
        List<Corner> into = new ArrayList<>();
        double cos = Math.cos(angle), sin = Math.sin(angle), span = radius * (Math.abs(cos) + Math.abs(sin));
        double lift = 0.004 + eye.distanceTo(centre) * 0.00015;
        var pos = new BlockPos.MutableBlockPos();
        var next = new BlockPos.MutableBlockPos();
        for (int x = Mth.floor(centre.x - span); x <= Mth.floor(centre.x + span); x++) {
            for (int z = Mth.floor(centre.z - span); z <= Mth.floor(centre.z + span); z++) {
                for (int y = Mth.floor(centre.y + CLIMB); y >= Mth.floor(centre.y - DROP) - 1; y--) {
                    var state = level.getBlockState(pos.set(x, y, z));
                    if (state.isAir() || state.getCollisionShape(level, pos).isEmpty()) {
                        continue;
                    }
                    boolean floor = false;
                    for (var box : state.getShape(level, pos).toAabbs()) {
                        double top = y + box.maxY;
                        if (top > centre.y + CLIMB || top < centre.y - DROP
                                || box.maxY >= 1 && full(level, next.set(x, y + 1, z))) {
                            continue;
                        }
                        floor |= box.minX <= 0 && box.maxX >= 1 && box.minZ <= 0 && box.maxZ >= 1;
                        float near = (float) Mth.clamp((DROP - (centre.y - top)) / (DROP - SOLID_DROP), 0, 1);
                        int lit = colour(0xFFFFFF, near), under = colour(0xFFFFFF, near * 0.35F);
                        double x0 = x + box.minX, x1 = x + box.maxX, z0 = z + box.minZ, z1 = z + box.maxZ;
                        double up = top + lift, low = y + box.minY;
                        Vec3 a = new Vec3(x0, up, z0), b = new Vec3(x0, up, z1), c = new Vec3(x1, up, z1),
                                d = new Vec3(x1, up, z0);
                        cut(centre, radius, cos, sin, into, a, lit, b, lit, c, lit, d, lit);
                        if (box.minX > 0 || !full(level, next.set(x - 1, y, z))) {
                            edge(centre, radius, cos, sin, into, a, b, low, -lift, 0, lit, under);
                        }
                        if (box.maxX < 1 || !full(level, next.set(x + 1, y, z))) {
                            edge(centre, radius, cos, sin, into, c, d, low, lift, 0, lit, under);
                        }
                        if (box.minZ > 0 || !full(level, next.set(x, y, z - 1))) {
                            edge(centre, radius, cos, sin, into, d, a, low, 0, -lift, lit, under);
                        }
                        if (box.maxZ < 1 || !full(level, next.set(x, y, z + 1))) {
                            edge(centre, radius, cos, sin, into, b, c, low, 0, lift, lit, under);
                        }
                    }
                    if (floor) {
                        break;
                    }
                }
            }
        }
        return into;
    }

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
        mist.values().forEach(list -> list.sort(Comparator.comparingDouble(
                (Picture p) -> p.a.add(p.c).scale(0.5).distanceToSqr(eye)).reversed()));
        laid(pose, buffers, stains);
        pictures(pose, buffers, mist);
        shapes(pose, buffers, SpellRenderTypes.VEIL, veils);
        laid(pose, buffers, gleams);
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

    private void point(VertexConsumer consumer, Matrix4f matrix, Vec3 p, int colour) {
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

    private void corner(VertexConsumer consumer, Matrix4f matrix, Vec3 p, float u, float v, int colour) {
        consumer.addVertex(matrix, (float) (p.x - eye.x), (float) (p.y - eye.y), (float) (p.z - eye.z)).setUv(u, v)
                .setColor(colour);
    }

    private void laid(PoseStack pose, MultiBufferSource.BufferSource buffers, Map<RenderType, List<Corner>> byType) {
        var matrix = pose.last().pose();
        byType.forEach((type, list) -> {
            VertexConsumer consumer = buffers.getBuffer(type);
            for (Corner c : list) {
                corner(consumer, matrix, c.at, c.u, c.v, c.colour);
            }
            buffers.endBatch(type);
        });
    }

    private void dome(PoseStack pose, MultiBufferSource.BufferSource buffers) {
        VertexConsumer consumer = buffers.getBuffer(SpellRenderTypes.SKY);
        var matrix = pose.last().pose();
        float radius = Math.min(220, Minecraft.getInstance().gameRenderer.getDepthFar() * 0.75F);
        int rings = 16, slices = 32;
        for (int i = 0; i < rings; i++) {
            for (int j = 0; j < slices; j++) {
                for (int[] corner : new int[][]{{i, j}, {i + 1, j}, {i + 1, j + 1}, {i, j + 1}}) {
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

    private void shade(PoseStack pose, MultiBufferSource.BufferSource buffers) {
        VertexConsumer consumer = buffers.getBuffer(SpellRenderTypes.SHADE);
        int colour = colour(washColour, wash);
        for (Axis axis : new Axis[]{Axis.YP, Axis.XP}) {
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

    private record Model(Mesh mesh, Xform at) {
    }

    private record Picture(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int colour) {
    }

    private record Shape(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int ab, int bb, int cb, int db) {
    }

    private record Solid(Mesh mesh, Xform at, int rgb, float glow) {
    }

    private record Sky(int top, int horizon, int bottom, float alpha) {
    }

    private record Corner(Vec3 at, float u, float v, int colour) {
        Corner toward(Corner to, float t) {
            return new Corner(at.lerp(to.at, t), Mth.lerp(t, u, to.u), Mth.lerp(t, v, to.v),
                    FastColor.ARGB32.lerp(t, colour, to.colour));
        }

        Corner tinted(int rgb, float alpha) {
            return new Corner(at, u, v, Canvas.colour(rgb, alpha * (colour >>> 24) / 255F));
        }
    }
}
