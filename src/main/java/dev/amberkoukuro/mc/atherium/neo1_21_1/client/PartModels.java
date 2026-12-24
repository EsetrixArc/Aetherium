package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Draws the part models made by assets-src/generate.py. */
final class PartModels {
    static ModelResourceLocation location(String name) {
        return ModelResourceLocation.standalone(Atherium.id("part/" + name));
    }

    static void draw(String name, PoseStack pose, VertexConsumer buffer, int rgb, float brightness,
            int light, int overlay) {
        draw(name, pose, buffer, rgb, brightness, 1, light, overlay);
    }

    static void draw(String name, PoseStack pose, VertexConsumer buffer, int rgb, float brightness, float alpha,
            int light, int overlay) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(location(name));
        float r = Math.min(1, ((rgb >> 16) & 255) / 255F * brightness);
        float g = Math.min(1, ((rgb >> 8) & 255) / 255F * brightness);
        float b = Math.min(1, (rgb & 255) / 255F * brightness);
        RandomSource random = RandomSource.create(42);
        draw(model.getQuads(null, null, random, ModelData.EMPTY, null), pose, buffer, r, g, b, alpha, light, overlay);
        for (Direction side : Direction.values()) {
            draw(model.getQuads(null, side, random, ModelData.EMPTY, null), pose, buffer, r, g, b, alpha, light, overlay);
        }
    }

    private static void draw(List<BakedQuad> quads, PoseStack pose, VertexConsumer buffer, float r, float g, float b,
            float alpha, int light, int overlay) {
        for (BakedQuad quad : quads) {
            buffer.putBulkData(pose.last(), quad, r, g, b, alpha, light, overlay, true);
        }
    }

    private PartModels() {}
}
