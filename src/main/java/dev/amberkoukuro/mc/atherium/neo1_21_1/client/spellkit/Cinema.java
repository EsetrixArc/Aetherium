package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class Cinema {
    private static final ResourceLocation VIGNETTE = ResourceLocation.withDefaultNamespace("textures/misc/vignette.png");
    private static final float CARD = 62;

    private Cinema() {
    }

    public static int bars(GuiGraphics graphics, float open) {
        int height = Math.round(graphics.guiHeight() * 0.115F * Xform.ease(open));
        if (height > 0) {
            graphics.fill(0, 0, graphics.guiWidth(), height, 0xFF000000);
            graphics.fill(0, graphics.guiHeight() - height, graphics.guiWidth(), graphics.guiHeight(), 0xFF000000);
        }
        return height;
    }

    public static void vignette(GuiGraphics graphics, float strength) {
        if (strength <= 0.01F) {
            return;
        }
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        RenderSystem.enableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        float k = 0.85F * Mth.clamp(strength, 0, 1);
        graphics.setColor(k, k, k, 1);
        graphics.blit(VIGNETTE, 0, 0, -90, 0, 0, width, height, width, height);
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.defaultBlendFunc();
    }

    public static void dip(GuiGraphics graphics, float dark) {
        int alpha = (int) (255 * Mth.clamp(dark, 0, 1));
        if (alpha > 2) {
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), alpha << 24);
        }
    }

    public static void title(GuiGraphics graphics, Component title, int rgb, float since) {
        float alpha = Xform.ramp(since, 0, 9) * (1 - Xform.ramp(since, CARD - 14, CARD));
        if (alpha < 0.03F) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        String words = title.getString();
        float spread = 0.4F + 1.8F * Xform.out(since / CARD);
        float natural = font.width(words) + spread * (words.length() - 1);
        float scale = Math.min(2.6F, (graphics.guiWidth() - 40) / Math.max(1, natural));
        float x = graphics.guiWidth() / 2F, y = graphics.guiHeight() * 0.73F + 6 * (1 - Xform.out(since / 16));
        shade(graphics, x, y - 26, y + 24, Math.min(graphics.guiWidth() / 2F, natural * scale / 2 + 60), alpha);
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(scale, scale, 1);
        float at = -natural / 2;
        for (int i = 0; i < words.length(); i++) {
            String letter = words.substring(i, i + 1);
            float shown = alpha * Xform.ramp(since, i * 0.5F, i * 0.5F + 6);
            if (shown >= 0.03F) {
                text(graphics, font, letter, at, -9, rgb, shown);
            }
            at += font.width(letter) + spread;
        }
        pose.popPose();

        float grow = Xform.out(since / 18);
        rule(graphics, x, y + 5, Math.min(graphics.guiWidth() * 0.4F, natural * scale / 2 + 18) * grow, rgb, alpha);

        String key = title.getContents() instanceof TranslatableContents t ? t.getKey() + ".epithet" : null;
        float late = alpha * Xform.ramp(since, 10, 22);
        if (key != null && I18n.exists(key) && late >= 0.03F) {
            String line = I18n.get(key);
            text(graphics, font, "§o" + line, x - font.width("§o" + line) / 2F, y + 11, 0xE8E0D0, late);
        }
    }

    private static void shade(GuiGraphics graphics, float x, float top, float bottom, float half, float alpha) {
        int slices = 32;
        float mid = (top + bottom) / 2;
        for (int i = 0; i < slices; i++) {
            float from = -1 + 2F * i / slices, to = -1 + 2F * (i + 1) / slices;
            float across = Math.max(0, 1 - Math.abs((from + to) / 2));
            int a = (int) (120 * alpha * Xform.ease(across * 1.4F));
            if (a < 3) {
                continue;
            }
            int left = Math.round(x + from * half), right = Math.round(x + to * half);
            graphics.fillGradient(left, Math.round(top), right, Math.round(mid), 0, a << 24);
            graphics.fillGradient(left, Math.round(mid), right, Math.round(bottom), a << 24, 0);
        }
    }

    private static void text(GuiGraphics graphics, Font font, String words, float x, float y, int rgb, float alpha) {
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        int solid = (int) (alpha * 255) << 24;
        int edge = (int) (alpha * 110);
        if (edge >= 4) {
            for (int[] off : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}, {1, 1}}) {
                graphics.drawString(font, words, off[0], off[1], edge << 24, false);
            }
        }
        graphics.drawString(font, words, 0, 0, solid | rgb, false);
        pose.popPose();
    }

    private static void rule(GuiGraphics graphics, float x, float y, float half, int rgb, float alpha) {
        int cx = Math.round(x), cy = Math.round(y);
        int steps = 24;
        for (int i = 0; i < steps; i++) {
            int from = Math.round(6 + half * i / steps), to = Math.round(6 + half * (i + 1) / steps);
            int a = (int) (255 * alpha * (1 - i / (float) steps));
            if (a < 3 || to <= from) {
                continue;
            }
            graphics.fill(cx - to, cy, cx - from, cy + 1, a << 24 | rgb);
            graphics.fill(cx + from, cy, cx + to, cy + 1, a << 24 | rgb);
        }
        int a = (int) (255 * alpha) << 24;
        for (int row = -3; row <= 3; row++) {
            int w = 3 - Math.abs(row);
            graphics.fill(cx - w, cy + row, cx + w + 1, cy + row + 1, a | rgb);
        }
        graphics.fill(cx, cy - 1, cx + 1, cy + 1, a | 0xFFFFFF);
    }
}
