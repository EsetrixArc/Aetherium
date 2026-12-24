package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import dev.amberkoukuro.mc.atherium.neo1_21_1.block.PedestalEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.item.ItemDisplayContext;

class PedestalRenderer implements BlockEntityRenderer<PedestalEntity> {
    @Override
    public void render(PedestalEntity pedestal, float partial, PoseStack pose, MultiBufferSource buffers, int light,
            int overlay) {
        if (pedestal.item().isEmpty() || pedestal.getLevel() == null) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5, 1.15, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees((pedestal.getLevel().getGameTime() % 360 + partial) * 2));
        Minecraft.getInstance().getItemRenderer().renderStatic(pedestal.item(), ItemDisplayContext.GROUND, light,
                overlay, pose, buffers, pedestal.getLevel(), 0);
        pose.popPose();
    }
}
