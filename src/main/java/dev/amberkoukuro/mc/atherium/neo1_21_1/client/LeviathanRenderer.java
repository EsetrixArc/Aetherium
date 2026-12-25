package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Creature;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Leviathan;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

class LeviathanRenderer extends EntityRenderer<Creature> {
    private static final ResourceLocation WHITE = Atherium.id("textures/item/white.png");
    private static final String[] LAYERS = {"solid", "glow", "ghost"};
    private static final int FINS = 1 << 2 | 1 << 7 | 1 << 12 | 1 << 17 | 1 << 22;
    private static final float BREAKS = 95;

    LeviathanRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static void celestial(Leviathan body, float partial, PoseStack pose, MultiBufferSource buffers,
                                  int light, float chest) {
        double time = body.level().getGameTime() + (double) partial;
        float t = body.tickCount + partial, age = body.formAge + partial;
        float dying = body.deathTime > 0 ? body.deathTime + partial : 0;
        float born = Math.min(1, 0.15F + age / 24);
        int hurt = OverlayTexture.pack(0, body.hurtTime > 7);
        pose.pushPose();
        pose.translate(0, body.getBbHeight() / 2, 0);

        float pulled = Mth.clamp((dying - 40) / 60, 0, 1);
        if (dying < 100) {
            CreatureRig shard = CreatureRig.of("leviathan_shard");
            for (int i = 0; i < 18; i++) {
                double round = i * 2.4 + t * (i % 2 == 0 ? 0.008 : -0.006);
                double far = (8.5 + (i * 0.618 % 1) * 9) * born * (1 - pulled);
                double high = (-2.5 + (i * 0.37 % 1) * 8) * (1 - pulled) + 0.6 * Math.sin(t * 0.03 + i);
                pose.pushPose();
                pose.translate(Math.cos(round) * far, high, Math.sin(round) * far);
                pose.mulPose(Axis.YP.rotation(t * 0.02F + i));
                pose.mulPose(Axis.XP.rotation(t * 0.013F + i * 2));
                float size = (0.6F + (i * 0.23F % 1)) * (1 - pulled);
                pose.scale(size, size, size);
                draw(shard, new Motion(t, 0, 0, i), pose, buffers, light, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
        }

        for (int ring = 0; ring < Leviathan.RINGS; ring++) {
            if (dying > 0 ? dying >= 12 + ring * 11 : !body.ringWhole(ring)) {
                continue;
            }
            float grown = Mth.clamp((age - ring * 8) / 24, 0.01F, 1) * (1 + 0.012F * dying);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotation((float) Leviathan.ringTurn(ring, time)));
            pose.mulPose(Axis.XP.rotation((float) Leviathan.RING_TILT[ring]));
            pose.mulPose(Axis.YP.rotation((float) Leviathan.ringSpin(ring, time)));
            pose.scale(grown, grown, grown);
            draw(CreatureRig.of("leviathan_ring" + ring), new Motion(t, 0, 0, ring), pose, buffers, light,
                    OverlayTexture.NO_OVERLAY);
            pose.popPose();
            for (int k = 0; k < Leviathan.KNOTS; k++) {
                Vec3 at = Leviathan.knot(ring, k, time).scale(grown);
                pose.pushPose();
                pose.translate(at.x, at.y, at.z);
                pose.mulPose(Axis.YP.rotation((float) Math.atan2(at.x, at.z)));
                pose.scale(1.3F, 1.3F, 1.3F);
                draw(CreatureRig.of("leviathan_knot" + ring),
                        new Motion(t, 0, 0, ring, false, true, body.ringOpen(ring)), pose, buffers, light,
                        OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
        }

        if (dying < 104) {
            float size = 1.25F * born * (1 - 0.8F * Mth.clamp((dying - 40) / 64, 0, 1));
            float shudder = 0.3F * pulled;
            pose.translate(Mth.sin(t * 2.9F) * shudder, Mth.sin(t * 2.3F) * shudder, Mth.cos(t * 3.7F) * shudder);
            pose.scale(size, size, size);
            draw(CreatureRig.of("leviathan_heart"), new Motion(t + dying * pulled * 3, 0, Math.max(chest, pulled), 0),
                    pose, buffers, light, hurt);
        }
        pose.popPose();
    }

    private static void draw(CreatureRig rig, Motion motion, PoseStack pose, MultiBufferSource buffers, int light,
                             int overlay) {
        for (String layer : LAYERS) {
            VertexConsumer buffer = null;
            for (CreatureRig.Part part : rig.parts()) {
                if (!part.layer().equals(layer) || part.anim().equals("fin") && !motion.fins
                        || part.anim().equals("constellation") && !motion.stars
                        || part.anim().equals("open") && !motion.open
                        || part.anim().equals("sealed") && motion.open) {
                    continue;
                }
                if (buffer == null) {
                    buffer = buffers.getBuffer(switch (layer) {
                        case "glow" -> RenderType.eyes(WHITE);
                        case "ghost" -> RenderType.entityTranslucent(WHITE);
                        default -> RenderType.entityCutoutNoCull(WHITE);
                    });
                }
                pose.pushPose();
                animate(part, motion, pose);
                CreatureRenderer.emit(part, pose.last(), buffer, layer.equals("ghost") ? 120 : 255,
                        layer.equals("glow") ? LightTexture.FULL_BRIGHT : light, overlay);
                pose.popPose();
            }
        }
    }

    private static void animate(CreatureRig.Part part, Motion m, PoseStack pose) {
        float t = m.time, p = part.phase(), side = Math.signum(part.px());
        float rx = 0, ry = 0, rz = 0, tx = 0, ty = 0, s = 1;
        switch (part.anim()) {
            case "jaw" -> rx = -(0.08F + 0.04F * Mth.sin(t * 0.09F) + 0.62F * m.gape);
            case "gullet" -> s = 0.35F + 0.95F * m.gape + 0.06F * Mth.sin(t * 0.7F) * m.gape;
            case "fin" -> {
                rz = side * (Mth.sin(t * 0.09F - m.at * 0.6F) * 0.34F - 0.1F);
                s = m.at == 2 ? 1.65F : 1;
            }
            case "turn" -> ry = t * 0.012F * p;
            case "open" -> {
                s = 1 + 0.16F * Mth.sin(t * 0.35F);
                rz = t * 0.06F;
            }
            case "whisker" -> {
                ry = Mth.sin(t * 0.07F + p) * 0.18F;
                rx = Mth.cos(t * 0.05F + p) * 0.12F;
            }
            case "constellation" -> {
                rz = (m.at & 1) * Mth.PI + Mth.sin(m.at * 2.1F) * 0.45F;
                s = 1 + 0.02F * Mth.sin(t * 0.21F + m.at);
            }
            case "twinkle" -> s = 1 + 0.22F * Mth.sin(t * 0.17F + p);
            case "rib" -> {
                rz = side * m.chest * 1.25F;
                tx = side * m.chest * 0.25F;
                ty = m.chest * 0.2F;
            }
            case "heart" -> s = 0.75F + 0.3F * m.chest + (0.04F + 0.08F * m.chest) * Mth.sin(t * 0.25F);
            case "gyro" -> {
                ry = t * 0.05F + p;
                rx = Mth.sin(t * 0.031F + p) * 0.8F;
                s = 0.8F + 0.3F * m.chest;
            }
            case "fluke" -> rx = Mth.sin(t * 0.1F - 3) * 0.3F;
            default -> {
            }
        }
        if (rx != 0 || ry != 0 || rz != 0 || tx != 0 || ty != 0 || s != 1) {
            pose.translate(part.px() + tx, part.py() + ty, part.pz());
            if (ry != 0) {
                pose.mulPose(Axis.YP.rotation(ry));
            }
            if (rx != 0) {
                pose.mulPose(Axis.XP.rotation(rx));
            }
            if (rz != 0) {
                pose.mulPose(Axis.ZP.rotation(rz));
            }
            if (s != 1) {
                pose.scale(s, s, s);
            }
            pose.translate(-part.px(), -part.py(), -part.pz());
        }
    }

    @Override
    public void render(Creature entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers,
                       int light) {
        Leviathan body = (Leviathan) entity;
        float time = entity.tickCount + partial;
        float gape = Mth.lerp(partial, body.gapeO, body.gape), chest = Mth.lerp(partial, body.chestO, body.chest);
        float lit = entity.getHealth() / entity.getMaxHealth();
        float dying = entity.deathTime > 0 ? entity.deathTime + partial : 0;
        int glow = LightTexture.pack(Math.max(11, LightTexture.block(light)), LightTexture.sky(light));
        int calm = OverlayTexture.NO_OVERLAY;
        if (body.form() == Leviathan.CELESTIAL) {
            celestial(body, partial, pose, buffers, glow, chest);
            super.render(entity, yaw, partial, pose, buffers, light);
            return;
        }
        Vec3 origin = entity.getPosition(partial);
        float broken = body.form() == Leviathan.BREAKING ? body.formAge + partial : 0;

        for (int i = Leviathan.SEGMENTS - 1; i >= 0; i--) {
            if (dying > 8 + (Leviathan.SEGMENTS - i) * 2.6F
                    || broken > BREAKS * (Leviathan.SEGMENTS - i) / Leviathan.SEGMENTS) {
                continue;
            }
            double far = Leviathan.NECK + Leviathan.SPACING * i;
            Vec3 at = body.segment(i, partial);
            Vec3 way = body.along(far - 0.8, partial).subtract(body.along(far + 0.8, partial));
            float heading = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
            float rise = way.lengthSqr() < 1e-6 ? 0 : (float) Math.asin(Mth.clamp(way.normalize().y, -1, 1));
            boolean tail = i == Leviathan.SEGMENTS - 1;
            String rig = i == Leviathan.CORE ? "leviathan_core" : tail ? "leviathan_tail" : "leviathan_segment";
            float girth = tail ? 0.75F : Leviathan.girth(i);
            pose.pushPose();
            pose.translate(at.x - origin.x, at.y - origin.y, at.z - origin.z);
            pose.mulPose(Axis.YP.rotationDegrees(180 - heading));
            pose.mulPose(Axis.XP.rotation(rise));
            float swell = 1 + 0.035F * Mth.sin(time * 0.12F - i * 0.7F);
            pose.scale(girth * swell, girth * swell, tail ? girth : 1);
            if (broken > 0) {
                pose.translate(Mth.sin(time * 2.3F + i) * 0.18F, Mth.cos(time * 2.9F + i * 2) * 0.18F, 0);
            }
            draw(CreatureRig.of(rig), new Motion(time, gape, chest, i, (FINS >> i & 1) == 1,
                    i < lit * Leviathan.SEGMENTS, false), pose, buffers, glow, calm);
            pose.popPose();
        }

        float kept = 1 - Mth.clamp((broken - 80) / 15, 0, 1);
        if (dying < 82 && kept > 0) {
            float headYaw = Mth.rotLerp(partial, entity.yRotO, entity.getYRot());
            float pitch = Mth.lerp(partial, entity.xRotO, entity.getXRot());
            int hurt = OverlayTexture.pack(0, entity.hurtTime > 7);
            pose.pushPose();
            pose.translate(0, entity.getBbHeight() / 2, 0);
            pose.scale(kept, kept, kept);
            if (dying > 0) {
                float shudder = 0.25F * Math.min(1, dying / 60);
                pose.translate(Mth.sin(dying * 2.9F) * shudder, 0, Mth.cos(dying * 3.7F) * shudder);
                float gone = 1 - Mth.clamp((dying - 68) / 14, 0, 1);
                pose.scale(gone, gone, gone);
            }
            pose.mulPose(Axis.YP.rotationDegrees(180 - headYaw));
            pose.mulPose(Axis.XP.rotationDegrees(-pitch));
            draw(CreatureRig.of("astral_leviathan"), new Motion(time, dying > 0 || broken > 0 ? 1 : gape, chest, 0),
                    pose, buffers, glow, hurt);
            pose.popPose();
        }
        super.render(entity, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(Creature entity) {
        return WHITE;
    }

    private record Motion(float time, float gape, float chest, int at, boolean fins, boolean stars, boolean open) {
        Motion(float time, float gape, float chest, int at) {
            this(time, gape, chest, at, false, true, false);
        }
    }
}
