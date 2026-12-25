package dev.amberkoukuro.mc.atherium.neo1_21_1.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.SpellClock;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class Rpg {
    public static final int INK = 0xFF3B2A1A, FADED = 0xFF7E6846, TITLE = 0xFF7C1C20, ARCANE = 0xFF46307E,
            GOOD = 0xFF2F6428, BAD = 0xFF8A3060, RULE = 0x80764E22;
    public static final int CREAM = 0xFFF4E8CC, GOLD = 0xFFF2D27A, DIM = 0xFF9A8A70;

    private static final int PROMPT = 72;
    private static float messageUntil;

    static {
        NeoForge.EVENT_BUS.addListener((ClientChatReceivedEvent.System event) -> {
            if (event.isOverlay()) {
                messageUntil = SpellClock.now() + 60;
            }
        });
    }

    private Rpg() {
    }

    public static void prompt(GuiGraphics graphics, Font font, FormattedText text, int colour) {
        if (SpellClock.now() >= messageUntil) {
            hint(graphics, font, text, graphics.guiWidth() / 2, graphics.guiHeight() - PROMPT, colour);
        }
    }

    public static void sprite(GuiGraphics graphics, String name, int x, int y, int w, int h) {
        RenderSystem.enableBlend();
        graphics.blitSprite(Atherium.id("ui/" + name), x, y, w, h);
    }

    public static void window(GuiGraphics graphics, int x, int y, int w, int h) {
        sprite(graphics, "window", x, y, w, h);
    }

    public static void page(GuiGraphics graphics, int x, int y, int w, int h) {
        sprite(graphics, "parchment", x, y, w, h);
    }

    public static void plate(GuiGraphics graphics, int x, int y, int w, int h) {
        sprite(graphics, "plate", x, y, w, h);
    }

    public static void slot(GuiGraphics graphics, int x, int y) {
        sprite(graphics, "slot", x, y, 18, 18);
    }

    public static void socket(GuiGraphics graphics, int x, int y) {
        sprite(graphics, "socket", x, y, 24, 24);
    }

    public static void medallion(GuiGraphics graphics, int x, int y, boolean lit) {
        sprite(graphics, lit ? "medallion_on" : "medallion", x, y, 32, 32);
    }

    public static void seal(GuiGraphics graphics, int x, int y, boolean done) {
        sprite(graphics, done ? "seal" : "seal_empty", x, y, 12, 12);
    }

    public static void banner(GuiGraphics graphics, Font font, FormattedText title, int cx, int y) {
        int w = font.width(title) + 52;
        sprite(graphics, "banner", cx - w / 2, y, w, 20);
        FormattedCharSequence words = Language.getInstance().getVisualOrder(title);
        graphics.drawString(font, words, cx - font.width(words) / 2, y + 6, CREAM);
    }

    public static void divider(GuiGraphics graphics, int x, int y, int w) {
        graphics.fill(x, y, x + w, y + 1, RULE);
        graphics.fill(x + w / 8, y + 1, x + w - w / 8, y + 2, 0x40764E22);
        sprite(graphics, "gem", x + w / 2 - 3, y - 3, 7, 7);
    }

    public static void write(GuiGraphics graphics, Font font, FormattedText text, int x, int y, int colour) {
        graphics.drawString(font, Language.getInstance().getVisualOrder(text), x, y, colour,
                false);
    }

    public static String fit(Font font, String words, int w) {
        return font.width(words) <= w ? words
                : font.plainSubstrByWidth(words, w - font.width("...")).stripTrailing() + "...";
    }

    public static int paragraph(GuiGraphics graphics, Font font, FormattedText text, int x, int y, int w,
                                int colour) {
        for (FormattedCharSequence line : font.split(text, w)) {
            graphics.drawString(font, line, x, y, colour, false);
            y += 10;
        }
        return y;
    }

    public static void hint(GuiGraphics graphics, Font font, FormattedText text, int cx, int y, int colour) {
        FormattedCharSequence words = Language.getInstance().getVisualOrder(text);
        int w = font.width(words);
        plate(graphics, cx - w / 2 - 6, y - 3, w + 12, 14);
        graphics.drawString(font, words, cx - w / 2, y, colour);
    }

    public static void tag(GuiGraphics graphics, Font font, FormattedText text, int x, int y, int colour) {
        hint(graphics, font, text, x + 6 + font.width(text) / 2, y, colour);
    }

    public static void scrollbar(GuiGraphics graphics, int x, int y, int h, int offset, int visible, int total) {
        if (total <= visible || visible <= 0 || h < 20) {
            return;
        }
        graphics.fill(x + 2, y, x + 4, y + h, 0x50402810);
        int thumb = Math.max(12, h * visible / total);
        int at = y + Mth.clamp((h - thumb) * offset / (total - visible), 0, h - thumb);
        sprite(graphics, "scroll", x, at, 6, thumb);
    }

    public static void gauge(GuiGraphics graphics, int x, int y, int w, int h, float fraction, int colour) {
        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF140B05);
        graphics.fill(x, y, x + w, y + h, 0xFF2A1C14);
        int full = Math.round(w * Mth.clamp(fraction, 0, 1));
        graphics.fill(x, y, x + full, y + h, 0xFF000000 | colour);
        graphics.fill(x, y, x + full, y + 1, 0x60FFFFFF);
        graphics.fill(x, y + h - 1, x + full, y + h, 0x50000000);
    }

    public static int onPage(int colour) {
        int r = (colour >> 16 & 255) * 9 / 20, g = (colour >> 8 & 255) * 9 / 20, b = (colour & 255) * 9 / 20;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
}
