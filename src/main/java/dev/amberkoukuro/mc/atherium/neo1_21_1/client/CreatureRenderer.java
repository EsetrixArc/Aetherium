package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Creature;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.CreatureType;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.KingEncounter;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Draws a creature's parts and moves each one according to the animation its rig names. */
class CreatureRenderer extends EntityRenderer<Creature> {
    private static final ResourceLocation WHITE = Atherium.id("textures/item/white.png");
    /** Glow before ghost: the glow writes no depth, so a ghost drawn first would hide what is inside it. */
    private static final String[] LAYERS = {"solid", "glow", "ghost"};

    /** Everything the animations read, worked out once a frame. */
    private record Motion(float time, float walk, float stride, float headYaw, float pitch, float attack,
            Creature.Action action, CreatureType type, float seated, float dying, float march, float swing) {}

    CreatureRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(Creature entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers,
            int light) {
        CreatureType creature = entity.creature();
        float body = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot);
        Motion motion = new Motion(entity.tickCount + partial + entity.getId() * 13,
                Math.min(1, entity.walkAnimation.speed(partial)), entity.walkAnimation.position(partial) * 0.66F,
                Mth.wrapDegrees(Mth.rotLerp(partial, entity.yHeadRotO, entity.yHeadRot) - body),
                Mth.lerp(partial, entity.xRotO, entity.getXRot()), Mth.sin(entity.getAttackAnim(partial) * Mth.PI),
                entity.action(), creature, Mth.lerp(partial, entity.seatedO, entity.seated),
                creature == CreatureType.HOLLOW_KING && entity.deathTime > 0 ? entity.deathTime + partial : 0,
                entity.stage() == KingEncounter.Stage.WALKING
                        ? Math.min(1, entity.walkAnimation.speed(partial) * 3) : 0,
                entity.getAttackAnim(partial));
        CreatureRig rig = CreatureRig.of(creature.id());
        boolean king = creature == CreatureType.HOLLOW_KING;
        int overlay = OverlayTexture.pack(0, entity.hurtTime > 0
                || entity.deathTime > 0 && (!king || entity.deathTime < 12));

        pose.pushPose();
        if (creature.flies()) {
            pose.translate(0, 0.06F * Mth.sin(motion.time * 0.09F), 0);
        }
        pose.mulPose(Axis.YP.rotationDegrees(180 - body));
        if (king) {
            // Sinking onto the throne, or to his knees and then into the ground.
            float kneel = progress(motion.dying, 0, 35);
            float tread = Math.abs(Mth.sin(motion.stride * KING_PACE)) * 0.07F * Math.min(1, motion.walk * 2);
            pose.translate(0, tread - 0.6F * motion.seated - 0.55F * kneel - 2.4F * progress(motion.dying, 72, 118), 0);
        } else if (entity.deathTime > 0) {
            pose.mulPose(Axis.ZP.rotationDegrees(Math.min(90, (entity.deathTime + partial) * 6)));
        }
        float scale = entity.modelScale();
        pose.scale(scale, scale, scale);
        for (String layer : LAYERS) {
            VertexConsumer buffer = null;
            for (int i = 0; i < rig.parts().size(); i++) {
                CreatureRig.Part part = rig.parts().get(i);
                if (!part.layer().equals(layer)) {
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
                if (animate(rig, i, motion, pose)) {
                    emit(part, pose.last(), buffer, layer.equals("ghost") ? 130 : 255,
                            layer.equals("glow") ? LightTexture.FULL_BRIGHT : light, overlay);
                }
                pose.popPose();
            }
        }
        pose.popPose();
        super.render(entity, yaw, partial, pose, buffers, light);
    }

    static void emit(CreatureRig.Part part, PoseStack.Pose pose, VertexConsumer buffer, int alpha, int light,
            int overlay) {
        float[] v = part.vertices();
        float[] n = part.normals();
        for (int face = 0; face < part.colors().length; face++) {
            int argb = alpha << 24 | part.colors()[face];
            for (int corner = 0; corner < 4; corner++) {
                int o = face * 12 + corner * 3;
                buffer.addVertex(pose, v[o], v[o + 1], v[o + 2])
                        .setColor(argb)
                        .setUv(0.5F, 0.5F)
                        .setOverlay(overlay)
                        .setLight(light)
                        .setNormal(pose, n[face * 3], n[face * 3 + 1], n[face * 3 + 2]);
            }
        }
    }

    private static float progress(float time, float from, float to) {
        return Mth.clamp((time - from) / (to - from), 0, 1);
    }

    private static final float KING_PACE = 0.6F;

    /**
     * The King's arm as {shoulder, elbow, wrist}. Positive swings forward; the blade's angle above
     * level is the sum of the three for the sword arm.
     */
    private static float[] kingArm(Motion m, float kneel, boolean right) {
        float breath = Mth.sin(m.time * 0.05F) * 0.03F;
        float sway = Mth.cos(m.stride * KING_PACE) * Math.min(1, m.walk * 2);
        float[] pose = right
                // On guard, blade raised ahead of him.
                ? new float[] {0.25F + breath, 0.95F, -0.45F}
                : new float[] {0.05F + sway * 0.45F + breath, 0.3F, 0};
        if (right) {
            // Marching with the blade laid back over his shoulder.
            blend(pose, m.march, 0.3F, 1.75F, 0.4F);
        }
        if (m.action == Creature.Action.WINDUP) {
            blend(pose, 1, right ? 2.55F : 1.9F, right ? 0.45F : 0.7F, right ? -0.25F : 0);
        } else if (m.swing > 0 && right) {
            // Up fast, then all the way through.
            float raise = progress(m.swing, 0, 0.3F) * (1 - progress(m.swing, 0.3F, 0.5F));
            float cut = progress(m.swing, 0.3F, 0.55F) * (1 - progress(m.swing, 0.75F, 1));
            blend(pose, raise, 2.4F, 0.6F, -0.3F);
            blend(pose, cut, 0.9F, 0.25F, -1.3F);
        }
        // Seated or kneeling, the sword stands point down under his hand.
        float rest = Math.max(m.seated, kneel);
        blend(pose, rest, right ? 0.35F : 0.3F, right ? 1.05F : 1.1F, right ? -2.95F : 0);
        return pose;
    }

    private static void blend(float[] pose, float amount, float shoulder, float elbow, float wrist) {
        pose[0] = Mth.lerp(amount, pose[0], shoulder);
        pose[1] = Mth.lerp(amount, pose[1], elbow);
        pose[2] = Mth.lerp(amount, pose[2], wrist);
    }

    /** Applies the part's parents and then its own movement. Returns false if it should not be drawn. */
    private static boolean animate(CreatureRig rig, int index, Motion m, PoseStack pose) {
        CreatureRig.Part part = rig.parts().get(index);
        boolean visible = part.parent() < 0 || animate(rig, part.parent(), m, pose);
        float t = m.time, p = part.phase(), amp = part.amp(), walk = m.walk;
        float side = Math.signum(part.px());
        boolean windup = m.action == Creature.Action.WINDUP;
        boolean hidden = m.action == Creature.Action.HIDDEN;
        float rx = 0, ry = 0, rz = 0, tx = 0, ty = 0, tz = 0, sx = 1, sy = 1, sz = 1;
        switch (part.anim()) {
            case "head", "owl_head" -> {
                ry = -m.headYaw * Mth.DEG_TO_RAD;
                rx = -m.pitch * Mth.DEG_TO_RAD;
                if (part.anim().equals("owl_head")) {
                    ry += Mth.sin(t * 0.04F) * Mth.sin(t * 0.013F) * 1.6F;
                }
            }
            case "leg" -> rx = Mth.cos(m.stride + p) * 0.9F * walk * amp;
            case "spider" -> {
                ry = Mth.cos(m.stride * 1.4F + p) * 0.45F * walk;
                rz = Math.abs(Mth.sin(m.stride * 1.4F + p)) * 0.35F * walk * side;
            }
            case "arm", "heavy_arm" -> {
                rx = Mth.cos(m.stride + p + Mth.PI) * 0.6F * walk * amp + Mth.sin(t * 0.067F + p) * 0.05F
                        + m.attack * 1.5F;
                if (windup) {
                    rx += part.anim().equals("arm") ? 1.9F : 2.5F;
                }
                rz = side * (0.03F + Mth.sin(t * 0.05F) * 0.03F);
            }
            case "zombie_arm" -> rx = 1.4F + Mth.sin(t * 0.1F + p) * 0.1F + m.attack * 0.9F;
            case "wing" -> rz = side * Mth.sin(t * (m.type == CreatureType.MANA_MOTH ? 1.1F : 0.6F) + p)
                    * 0.65F * amp;
            case "tail" -> ry = Mth.sin(t * 0.11F + p) * 0.35F * amp + Mth.cos(m.stride) * 0.25F * walk;
            case "sway" -> {
                rz = Mth.sin(t * 0.08F + p) * 0.09F * amp;
                rx = Mth.sin(t * 0.06F) * 0.05F;
            }
            case "wave" -> {
                rx = Mth.sin(t * 0.09F + p) * 0.16F - m.attack * 0.4F - (windup ? 0.45F : 0);
                ry = Mth.cos(t * 0.07F + p) * 0.2F;
            }
            case "orbit" -> {
                ry = t * 0.04F * amp * (windup ? 3 : 1);
                if (m.action == Creature.Action.EXPOSED) {
                    ty = -1.3F;
                }
            }
            case "spin_y" -> ry = t * 0.05F * amp;
            case "spin_z" -> rz = t * 0.05F * amp * (windup ? 4 : 1);
            case "gyro" -> {
                ry = t * 0.03F + p;
                rx = Mth.sin(t * 0.021F + p) * 0.7F;
            }
            case "pulse" -> sx = sy = sz = 1 + 0.08F * Mth.sin(t * 0.12F + p) + (windup ? 0.25F : 0);
            case "breathe" -> sy = 1 + 0.012F * Mth.sin(t * 0.07F);
            case "jellypulse" -> {
                sx = sz = 1 + 0.07F * Mth.sin(t * 0.14F);
                sy = 1 - 0.07F * Mth.sin(t * 0.14F);
            }
            case "jaw" -> rx = -amp * (0.10F + 0.08F * Mth.sin(t * 0.1F) + m.attack * 0.6F + (windup ? 0.6F : 0));
            case "lid" -> rx = hidden ? 0 : 0.45F + 0.3F * Mth.sin(t * 0.25F) + m.attack * 0.6F;
            case "tongue" -> sz = sy = sx = hidden ? 0 : 1 + 0.1F * Mth.sin(t * 0.2F);
            case "blink", "blink_drift" -> {
                sy = hidden ? 0 : (t + p * 40) % 90 < 4 ? 0.1F : 1;
                if (part.anim().equals("blink_drift")) {
                    tx = Mth.sin(t * 0.04F + p) * 0.07F;
                    ty = Mth.cos(t * 0.05F + p * 1.7F) * 0.09F;
                }
            }
            case "drift" -> {
                tx = Mth.sin(t * 0.04F + p) * 0.07F;
                ty = Mth.cos(t * 0.05F + p * 1.7F) * 0.09F;
            }
            case "float" -> ty = Mth.sin(t * 0.08F + p) * 0.06F;
            case "sing" -> {
                ty = Mth.sin(t * 0.08F + p) * 0.06F;
                sy = windup ? 1.7F : 0.8F + 0.5F * Math.max(0, Mth.sin(t * 0.13F + p));
            }
            case "dangle" -> rx = Mth.sin(t * 0.1F) * 0.1F - walk * 0.6F;
            case "wobble" -> rz = Mth.sin(t * 0.12F) * 0.05F + Mth.sin(m.stride) * 0.06F * walk;
            case "robe" -> {
                rz = Mth.sin(m.stride) * 0.04F * walk;
                rx = -walk * 0.1F;
            }
            case "hover" -> ty = Mth.sin(t * 0.06F) * 0.05F + (windup ? 0.2F : 0);
            case "swing" -> {
                rz = Mth.sin(t * 0.09F + p) * 0.2F;
                rx = Mth.cos(t * 0.07F) * 0.1F + walk * 0.2F;
            }
            case "twist" -> ry = Mth.sin(t * 0.03F + p) * (windup ? 1.6F : 0.6F);
            case "flicker" -> visible &= (int) (t * 0.7F) % 5 != 0 || windup;
            case "slumber" -> ty = hidden ? -0.22F + Mth.sin(t * 0.03F) * 0.03F : Mth.sin(t * 0.08F) * 0.05F;
            case "lids" -> visible &= hidden;
            case "closing" -> visible &= !hidden;
            default -> {
            }
        }
        if (m.type == CreatureType.HOLLOW_KING) {
            float kneel = progress(m.dying, 0, 35);
            float low = Math.max(m.seated, kneel);
            boolean right = part.px() > 0;
            switch (part.anim()) {
                case "king_arm", "king_fore", "king_sword" -> {
                    float[] arm = kingArm(m, kneel, right);
                    int joint = part.anim().equals("king_arm") ? 0 : part.anim().equals("king_fore") ? 1 : 2;
                    rx = arm[joint];
                    rz = joint == 0 ? side * (0.07F + 0.1F * low) : 0;
                }
                case "king_leg", "king_shin" -> {
                    // A long, heavy stride: the knee only folds while the leg is coming forward.
                    float phase = m.stride * KING_PACE + (right ? 0 : Mth.PI);
                    float step = Math.min(1, walk * 2);
                    boolean knee = part.anim().equals("king_shin");
                    rx = knee ? -Math.max(0, -Mth.sin(phase)) * 0.95F * step : Mth.cos(phase) * 0.55F * step;
                    rx = Mth.lerp(m.seated, rx, knee ? -1.5F : 1.5F);
                    // One knee to the floor.
                    rx = Mth.lerp(kneel, rx, knee ? (right ? -1.5F : -1.6F) : (right ? 1.5F : 0));
                }
                case "king_tasset" -> rx = Mth.lerp(low, Math.abs(Mth.sin(m.stride * KING_PACE)) * 0.3F * walk, 1.45F);
                case "king_cape" -> {
                    rx = -(walk * 0.5F + Mth.sin(t * 0.06F) * 0.025F);
                    sy *= 1 - 0.3F * low;
                }
                default -> {
                }
            }
            switch (part.name()) {
                case "head" -> {
                    rx -= 0.2F * m.seated + 0.7F * kneel;
                    ry *= 1 - low;
                }
                case "crown", "jewels" -> {
                    // The crown slips off and hits the floor.
                    float fall = progress(m.dying, 24, 50);
                    ty -= 2.0F * fall * fall;
                    tz -= 0.8F * fall;
                    rz += 1.3F * fall;
                    rx -= 0.9F * fall;
                }
                default -> {
                    if (part.name().startsWith("spirit")) {
                        float free = progress(m.dying, 30, 120);
                        ry += free * free * 14;
                        ty += free * 3;
                        visible &= m.seated < 0.5F;
                    }
                }
            }
            if (part.name().equals("sword") && m.dying >= Creature.KING_SWORD_TICK) {
                visible = false;
            }
        }
        // The tortoise draws its head and legs into the shell.
        if (hidden && m.type == CreatureType.MOSS_TORTOISE
                && (part.anim().equals("head") || part.anim().equals("leg"))) {
            sx = sy = sz = 0.45F;
            rx = ry = 0;
            tx = -part.px() * 0.4F;
            tz = -part.pz() * 0.45F;
            ty = 0.06F;
        }
        pose.translate(part.px() + tx, part.py() + ty, part.pz() + tz);
        if (ry != 0) {
            pose.mulPose(Axis.YP.rotation(ry));
        }
        if (rx != 0) {
            pose.mulPose(Axis.XP.rotation(rx));
        }
        if (rz != 0) {
            pose.mulPose(Axis.ZP.rotation(rz));
        }
        if (sx != 1 || sy != 1 || sz != 1) {
            pose.scale(sx, sy, sz);
        }
        pose.translate(-part.px(), -part.py(), -part.pz());
        return visible && sx * sy * sz != 0;
    }

    @Override
    public ResourceLocation getTextureLocation(Creature entity) {
        return WHITE;
    }
}
