package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.RelicSword;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** The sword from the King's own model, driven into the ground. */
class RelicSwordRenderer extends EntityRenderer<RelicSword> {
    private static final ResourceLocation WHITE = Atherium.id("textures/item/white.png");

    RelicSwordRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(RelicSword entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers,
            int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - entity.getYRot()));
        pose.mulPose(Axis.ZP.rotationDegrees(7));
        // Stand the model's sword on the origin with the tip buried.
        // It is modelled pointing forward from his fist: tip it over, then centre the blade.
        pose.translate(0, 1.42, 0);
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.translate(-0.63, -1.255, 0);
        for (CreatureRig.Part part : CreatureRig.of("hollow_king").parts()) {
            if (part.name().equals("sword")) {
                CreatureRenderer.emit(part, pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE)), 255,
                        net.minecraft.client.renderer.LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
        }
        pose.popPose();
        super.render(entity, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(RelicSword entity) {
        return WHITE;
    }
}
