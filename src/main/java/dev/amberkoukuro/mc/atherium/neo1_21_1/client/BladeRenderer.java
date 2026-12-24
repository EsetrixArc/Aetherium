package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** The Hollow King's Blade in hand: the same mesh he swings, standing upright from the grip. */
class BladeRenderer extends BlockEntityWithoutLevelRenderer {
    private static final ResourceLocation WHITE = Atherium.id("textures/item/white.png");

    BladeRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        // The mesh points forward from his fist: tip it upright, then bring the grip to the origin.
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.translate(-0.63, -1.255, 0);
        for (CreatureRig.Part part : CreatureRig.of("hollow_king").parts()) {
            if (part.name().equals("sword")) {
                CreatureRenderer.emit(part, pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE)), 255,
                        light, overlay);
            }
        }
        pose.popPose();
    }
}
