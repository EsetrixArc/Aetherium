package dev.amberkoukuro.mc.atherium.neo1_21_1.client.realm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Mesh;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class AstrolabeRenderer extends BlockEntityWithoutLevelRenderer {
    public AstrolabeRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    private static void emit(Mesh mesh, PoseStack pose, MultiBufferSource buffers) {
        mesh.emit(buffers.getBuffer(RenderType.entityTranslucentEmissive(mesh.texture())), pose.last(), -1);
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers,
                             int light, int overlay) {
        float turn = (System.currentTimeMillis() % 360_000) / 20F;
        pose.pushPose();
        pose.translate(0.5, 0.62, 0.5);
        emit(RealmMeshes.ASTROLABE_BODY, pose, buffers);
        pose.pushPose();
        pose.translate(0, 0.08, 0);
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        pose.mulPose(Axis.ZP.rotationDegrees(24));
        pose.translate(0, -0.08, 0);
        emit(RealmMeshes.RING_GOLD, pose, buffers);
        pose.popPose();
        pose.translate(0, 0.08, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(-30));
        pose.mulPose(Axis.XP.rotationDegrees(-turn * 1.6F));
        pose.translate(0, -0.08, 0);
        emit(RealmMeshes.RING_VIOLET, pose, buffers);
        pose.popPose();
    }
}
