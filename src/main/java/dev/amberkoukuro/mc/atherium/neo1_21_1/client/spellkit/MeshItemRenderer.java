package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** An item that is a {@link Mesh}, so that what is held matches what flies. */
public final class MeshItemRenderer extends BlockEntityWithoutLevelRenderer {
    private final Mesh mesh;
    private final float length, grip;

    /**
     * @param length in blocks, before the item model's own display transforms
     * @param grip   how far below the mesh's middle it is held, as a share of its length
     */
    public MeshItemRenderer(Mesh mesh, float length, float grip) {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        this.mesh = mesh;
        this.length = length;
        this.grip = grip;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0.5 + grip * length, 0.5);
        pose.scale(length, length, length);
        mesh.emit(buffers.getBuffer(RenderType.entityTranslucent(mesh.texture())), pose.last(), -1);
        pose.popPose();
    }
}
