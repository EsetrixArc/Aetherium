package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.PedestalEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;

class PedestalRenderer implements BlockEntityRenderer<PedestalEntity> {
    private static float smooth(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    @Override
    public void render(PedestalEntity pedestal, float partial, PoseStack pose, MultiBufferSource buffers, int light,
                       int overlay) {
        if (pedestal.item().isEmpty() || pedestal.getLevel() == null) {
            return;
        }
        long now = pedestal.getLevel().getGameTime();
        pose.pushPose();
        float scale = 1;
        BlockPos focus = pedestal.channel();
        if (focus == null) {
            pose.translate(0.5, 1.15, 0.5);
        } else {
            float t = now - pedestal.channelStart() + partial, length = pedestal.channelLength();
            double x = pedestal.getBlockPos().getX() - focus.getX(), z = pedestal.getBlockPos().getZ() - focus.getZ();
            double start = Math.atan2(z, x), reach = Math.sqrt(x * x + z * z);
            float rise = smooth(t / 40), drawn = smooth((t - 40) / Math.max(1, length - 100)),
                    gather = smooth((t - (length - 40)) / 40);
            float turning = Math.max(0, t - 40);
            double angle = start + 0.16 * turning * turning / length;
            double radius = Mth.lerp(drawn, reach, Math.min(reach, 0.9)) * (1 - gather);
            double height = Mth.lerp(rise, 1.15F, 2.2F) + drawn * 0.6 + gather * 0.8
                    + Math.sin(t * 0.1 + start) * 0.08 * rise;
            pose.translate(Math.cos(angle) * radius - x + 0.5, height + focus.getY() - pedestal.getBlockPos().getY(),
                    Math.sin(angle) * radius - z + 0.5);
            scale = (1 + 0.4F * rise) * (1 - smooth((t - (length - 8)) / 8));
            light = LightTexture.FULL_BRIGHT;
        }
        pose.scale(scale, scale, scale);
        pose.mulPose(Axis.YP.rotationDegrees((now % 360 + partial) * 2));
        Minecraft.getInstance().getItemRenderer().renderStatic(pedestal.item(), ItemDisplayContext.GROUND, light,
                overlay, pose, buffers, pedestal.getLevel(), 0);
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(PedestalEntity pedestal) {
        return new AABB(pedestal.getBlockPos()).inflate(pedestal.channel() == null ? 0 : 8);
    }
}
