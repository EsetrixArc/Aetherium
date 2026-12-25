package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.Random;

public final class AstralSky extends DimensionSpecialEffects {
    private static final int STARS = 2200;
    private static final float FAR = 100;

    private final Vec3[] stars = new Vec3[STARS];
    private final float[] sizes = new float[STARS];
    private final int[] colours = new int[STARS];

    public AstralSky() {
        super(Float.NaN, true, SkyType.NONE, false, false);
        Random random = new Random(8128);
        int[] tints = {0xFFFFFF, 0xCFE4FF, 0x9FD8FF, 0xC8B0FF, 0xFFE4C8};
        for (int i = 0; i < STARS; i++) {
            stars[i] = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            sizes[i] = 0.1F + 0.36F * (float) Math.pow(random.nextFloat(), 5);
            colours[i] = tints[random.nextInt(tints.length)];
        }
    }

    private static int colour(int rgb, float alpha) {
        return (int) (Mth.clamp(alpha, 0, 1) * 255) << 24 | rgb;
    }

    private static void vertex(BufferBuilder buffer, Matrix4f view, Vec3 at, int colour) {
        buffer.addVertex(view, (float) at.x, (float) at.y, (float) at.z).setColor(colour);
    }

    private static void disc(BufferBuilder buffer, Matrix4f view, Vec3 way, float radius, int middle, int edge,
                             int sides) {
        Vec3 centre = way.scale(FAR);
        Vec3 right = way.cross(Math.abs(way.y) < 0.95 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
        Vec3 up = right.cross(way);
        for (int i = 0; i < sides; i++) {
            double a = Math.PI * 2 * i / sides, b = Math.PI * 2 * (i + 1) / sides;
            Vec3 p = centre.add(right.scale(Math.cos(a) * radius)).add(up.scale(Math.sin(a) * radius));
            Vec3 q = centre.add(right.scale(Math.cos(b) * radius)).add(up.scale(Math.sin(b) * radius));
            vertex(buffer, view, centre, middle);
            vertex(buffer, view, p, edge);
            vertex(buffer, view, q, edge);
            vertex(buffer, view, centre, middle);
        }
    }

    private static void dust(BufferBuilder buffer, Matrix4f view) {
        Random random = new Random(77);
        Vec3 u = new Vec3(1, 0.25, 0).normalize(), v = new Vec3(-0.15, 0.6, 0.78).normalize();
        for (int i = 0; i < 90; i++) {
            double a = Math.PI * 2 * i / 90 + random.nextDouble() * 0.05;
            Vec3 way = u.scale(Math.cos(a)).add(v.scale(Math.sin(a)))
                    .add((random.nextDouble() - 0.5) * 0.16, (random.nextDouble() - 0.5) * 0.16,
                            (random.nextDouble() - 0.5) * 0.16).normalize();
            int rgb = random.nextInt(3) == 0 ? 0x2A5CA8 : random.nextBoolean() ? 0x5A2AA0 : 0x3A2482;
            disc(buffer, view, way, 8 + random.nextFloat() * 14, colour(rgb, 0.19F), colour(rgb, 0), 10);
        }
    }

    private static void world(BufferBuilder buffer, Matrix4f view) {
        Vec3 way = new Vec3(0.55, 0.3, -0.78).normalize();
        Vec3 lit = way.add(0.035, 0.028, 0).normalize();
        disc(buffer, view, way, 19, colour(0x6A48C0, 0.3F), colour(0x6A48C0, 0), 32);
        disc(buffer, view, lit, 11.6F, colour(0xB8D8FF, 1), colour(0x8A6CE0, 1), 40);
        disc(buffer, view, way, 11.6F, colour(0x07040F, 1), colour(0x0E0920, 1), 40);
        Vec3 centre = way.scale(FAR - 1);
        Vec3 right = way.cross(new Vec3(0.25, 1, 0)).normalize(), up = right.cross(way).scale(0.28).add(way.scale(0.1));
        for (int i = 0; i < 64; i++) {
            double a = Math.PI * 2 * i / 64, b = Math.PI * 2 * (i + 1) / 64;
            if (i % 17 < 2 || Math.sin(a) > 0.1 && Math.abs(Math.cos(a)) < 0.62) {
                continue;
            }
            Vec3 p = right.scale(Math.cos(a)).add(up.scale(Math.sin(a))), q = right.scale(Math.cos(b))
                    .add(up.scale(Math.sin(b)));
            vertex(buffer, view, centre.add(p.scale(16)), colour(0x9A7CF0, 0.75F));
            vertex(buffer, view, centre.add(p.scale(20)), colour(0x9A7CF0, 0));
            vertex(buffer, view, centre.add(q.scale(20)), colour(0x9A7CF0, 0));
            vertex(buffer, view, centre.add(q.scale(16)), colour(0x9A7CF0, 0.75F));
        }
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 colour, float brightness) {
        return new Vec3(0.05, 0.03, 0.1);
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return false;
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partial, Matrix4f view, Camera camera,
                             Matrix4f projection, boolean foggy, Runnable setupFog) {
        if (foggy) {
            return true;
        }
        setupFog.run();
        float time = ticks + partial;
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,
                DefaultVertexFormat.POSITION_COLOR);
        dust(buffer, view);
        for (int i = 0; i < STARS; i++) {
            if (i % 131 == 0 && ((int) (time / 160) + i / 131) % 7 == 0) {
                continue;
            }
            float shine = 0.65F + 0.35F * Mth.sin(time * 0.04F + i * 2.399F);
            disc(buffer, view, stars[i], sizes[i], colour(colours[i], shine), colour(colours[i], shine), 4);
        }
        world(buffer, view);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        return true;
    }
}
