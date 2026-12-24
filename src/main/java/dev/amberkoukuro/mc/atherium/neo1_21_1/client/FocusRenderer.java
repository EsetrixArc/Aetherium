package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.CrystalShape;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusAttachment;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusFrame;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusParts;
import dev.amberkoukuro.mc.atherium.neo1_21_1.item.FocusItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.item.PartItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModComponents;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Assembles a wand, staff or sceptre from its parts and animates them. */
class FocusRenderer extends BlockEntityWithoutLevelRenderer {
    private static final float CAST_TICKS = 10;

    FocusRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        if (stack.getItem() instanceof PartItem part) {
            loosePart(part, PartItem.parts(stack), pose, buffers, light, overlay);
            return;
        }
        if (!(stack.getItem() instanceof FocusItem focus)) {
            return;
        }
        FocusParts parts = focus.parts(stack);
        FocusFrame.Kind kind = parts.frame().kind;
        Minecraft minecraft = Minecraft.getInstance();
        float now = (minecraft.level == null ? 0 : minecraft.level.getGameTime() % 24000)
                + minecraft.getTimer().getGameTimeDeltaPartialTick(false);
        // Component sync puts the cast time on the stack, so everyone sees the same animation.
        Long lastCast = stack.get(ModComponents.LAST_CAST);
        float cast = 0;
        if (lastCast != null && minecraft.level != null) {
            float age = minecraft.level.getGameTime() - lastCast
                    + minecraft.getTimer().getGameTimeDeltaPartialTick(false);
            cast = age >= 0 && age < CAST_TICKS ? 1 - age / CAST_TICKS : 0;
        }

        float headY = kind == FocusFrame.Kind.WAND ? 0.28F : 0.70F;
        float attachmentY = kind == FocusFrame.Kind.WAND ? 0.0F : 0.28F;
        VertexConsumer buffer = buffers.getBuffer(Sheets.cutoutBlockSheet());

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.XP.rotationDegrees(-14 * Mth.sin(cast * Mth.PI)));

        String shaft = "shaft_" + kind.name().toLowerCase();
        PartModels.draw(shaft, pose, buffer, 0xFFFFFF, 1, light, overlay);

        pose.pushPose();
        pose.translate(0, headY, 0);
        PartModels.draw("frame_" + parts.frame().id(), pose, buffer, 0xFFFFFF, 1, light, overlay);
        pose.popPose();

        // Inlays on wands and staffs shine in the crystal's colour, brighter while casting.
        if (kind != FocusFrame.Kind.SCEPTRE) {
            VertexConsumer shine = buffers.getBuffer(RenderType.eyes(InventoryMenu.BLOCK_ATLAS));
            float pulse = 0.75F + 0.15F * Mth.sin(now * 0.12F) + 0.8F * cast;
            PartModels.draw(shaft + "_glow", pose, shine, parts.color().rgb, pulse, light, overlay);
            pose.pushPose();
            pose.translate(0, headY, 0);
            PartModels.draw("frame_" + parts.frame().id() + "_glow", pose, shine, parts.color().rgb, pulse, light,
                    overlay);
            pose.popPose();
        }
        buffer = buffers.getBuffer(Sheets.cutoutBlockSheet());

        // The crystal floats and turns, and flares when a spell goes through it.
        float brightness = 1 + 0.6F * cast;
        int glow = LightTexture.FULL_BRIGHT;
        if (kind == FocusFrame.Kind.SCEPTRE) {
            int souls = stack.getOrDefault(ModComponents.SOULS, 0);
            // Dormant, Fed, Charged, Overflowing.
            brightness *= souls == 0 ? 0.45F : souls < 5 ? 0.7F : souls < 10 ? 1 : 1.2F + 0.3F * Mth.sin(now * 0.5F);
            glow = souls == 0 ? light : glow;
        }
        // Some sceptre heads fill their frame, so the crystal rides above them.
        float lift = switch (parts.frame()) {
            case CAGED_HEART, REAPER, WATCHER -> 0.46F;
            default -> 0.23F;
        };
        float turn = now * 2 + 360 * cast * cast;
        float swell = 1 + 0.15F * cast;
        pose.pushPose();
        pose.translate(0, headY + lift + 0.012F * Mth.sin(now * 0.1F), 0);
        crystal(parts, turn, swell, brightness, glow, pose, buffers, overlay);
        pose.popPose();
        if (parts.frame() == FocusFrame.TWIN) {
            pose.pushPose();
            pose.translate(0, kind == FocusFrame.Kind.WAND ? -0.71F : -0.96F, 0);
            pose.mulPose(Axis.XP.rotationDegrees(180));
            crystal(parts, turn, swell, brightness, glow, pose, buffers, overlay);
            pose.popPose();
        }

        attachment(parts.attachment(), attachmentY, now, cast, pose, buffer, light, overlay);
        pose.popPose();
    }

    /** A solid glowing heart inside a clear faceted shell. */
    private static void crystal(FocusParts parts, float turn, float swell, float brightness, int light,
            PoseStack pose, MultiBufferSource buffers, int overlay) {
        String model = "crystal_" + parts.shape().id();
        int rgb = parts.color().rgb;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        pose.scale(swell, swell, swell);
        // A shape with a hollow cannot hold a smaller copy of itself, so the crescent only shimmers.
        boolean hollow = parts.shape() == CrystalShape.CRESCENT;
        pose.pushPose();
        if (!hollow) {
            pose.mulPose(Axis.YP.rotationDegrees(-turn * 2));
            pose.scale(0.52F, 0.58F, 0.52F);
        }
        // A third of the way to white, so the heart reads as light rather than a second stone.
        int pale = FastColor.ARGB32.lerp(0.35F, rgb, 0xFFFFFF);
        // The eyes layer ignores lighting and shading, so the heart glows. A dormant sceptre dims it.
        PartModels.draw(model, pose, buffers.getBuffer(RenderType.eyes(InventoryMenu.BLOCK_ATLAS)), pale,
                (hollow ? 0.18F : 1) * Math.min(1, brightness), light, overlay);
        pose.popPose();
        PartModels.draw(model, pose, buffers.getBuffer(Sheets.translucentCullBlockSheet()), rgb, brightness * 1.45F,
                0.78F, light, overlay);
        if (!hollow) {
            // A faint bloom just outside the stone.
            pose.scale(1.1F, 1.06F, 1.1F);
            PartModels.draw(model, pose, buffers.getBuffer(RenderType.eyes(InventoryMenu.BLOCK_ATLAS)), rgb,
                    0.22F * Math.min(1, brightness), light, overlay);
        }
        pose.popPose();
    }

    /** A crystal, attachment or frame on its own, as it looks in the inventory. */
    private static void loosePart(PartItem item, FocusParts parts, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        VertexConsumer buffer = buffers.getBuffer(Sheets.cutoutBlockSheet());
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        switch (item.slot) {
            case CRYSTAL -> crystal(parts, 0, 1, 1, light, pose, buffers, overlay);
            case ATTACHMENT -> {
                if (parts.attachment() != FocusAttachment.NONE) {
                    PartModels.draw("attachment_" + parts.attachment().id(), pose, buffer, 0xFFFFFF, 1, light, overlay);
                }
            }
            case FRAME -> {
                // Staff and wand frames rise from their origin, so lower them to sit centred.
                pose.translate(0, parts.frame().kind == FocusFrame.Kind.SCEPTRE ? 0 : -0.2F, 0);
                PartModels.draw("frame_" + parts.frame().id(), pose, buffer, 0xFFFFFF, 1, light, overlay);
            }
        }
        pose.popPose();
    }

    private static void attachment(FocusAttachment attachment, float y, float now, float cast, PoseStack pose,
            VertexConsumer buffer, int light, int overlay) {
        if (attachment == FocusAttachment.NONE) {
            return;
        }
        pose.pushPose();
        pose.translate(0, y, 0);
        switch (attachment) {
            case RUNE_HALO -> pose.mulPose(Axis.YP.rotationDegrees(now * 4));
            case WINGS -> pose.scale(1 + 0.12F * Mth.sin(now * 0.2F) + 0.3F * cast, 1, 1);
            case LANTERN, CHAINED_SKULL, BLOOD_VIAL -> pose.mulPose(Axis.ZP.rotationDegrees(4 * Mth.sin(now * 0.12F)));
            case CLOTH_WRAPS, TORN_BANNER -> pose.mulPose(Axis.YP.rotationDegrees(8 * Mth.sin(now * 0.15F)));
            default -> {
            }
        }
        PartModels.draw("attachment_" + attachment.id(), pose, buffer, 0xFFFFFF, 1, light, overlay);
        pose.popPose();
    }
}
