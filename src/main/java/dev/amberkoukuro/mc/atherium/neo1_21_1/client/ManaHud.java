package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.item.FocusItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.network.ClientMagic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.network.ClientMana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.network.ManaSyncPayload;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Spell;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** Draws the mana bar from the art made by ConceptMarkdown/Textures/Animated/generateManabar.py. */
final class ManaHud {
    private static final ResourceLocation BACKGROUND = Atherium.id("textures/gui/mana_background.png");
    private static final ResourceLocation FILL = Atherium.id("textures/gui/mana_loop_sheet.png");
    private static final ResourceLocation FRAME = Atherium.id("textures/gui/mana_frame.png");

    private static final int WIDTH = 162, HEIGHT = 28;
    private static final int FILL_X = 28, FILL_Y = 6, FILL_WIDTH = 128, FILL_HEIGHT = 16;
    private static final int FRAMES = 16, FRAME_MILLIS = 80, EDGE = 3;
    private static final int X = 4, Y = 4;

    static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        ManaSyncPayload state = ClientMana.get();
        if (state == null || minecraft.player == null || minecraft.options.hideGui
                || minecraft.player.isSpectator()) {
            return;
        }
        screenEffects(graphics, state);
        boolean holdingWand = minecraft.player.getMainHandItem().getItem() instanceof FocusItem
                || minecraft.player.getOffhandItem().getItem() instanceof FocusItem;
        boolean lens = minecraft.player.getMainHandItem().is(ModItems.stack("aether_lens").getItem())
                || minecraft.player.getOffhandItem().is(ModItems.stack("aether_lens").getItem());
        // Stay out of the way when there is nothing to report.
        if (!holdingWand && !lens && !state.shield() && state.mana() >= state.max() && state.entropy() <= 0) {
            return;
        }

        RenderSystem.enableBlend();
        graphics.blit(BACKGROUND, X, Y, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
        drawFill(graphics, Mth.clamp(state.mana() / state.max(), 0, 1));
        graphics.blit(FRAME, X, Y, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);

        graphics.drawCenteredString(minecraft.font, Mth.floor(state.mana()) + " / " + Mth.floor(state.max()),
                X + FILL_X + FILL_WIDTH / 2, Y + FILL_Y + 4, 0xFFFFFF);

        int row = Y + HEIGHT + 2;
        Spell spell = Spell.byId(ClientMagic.get().selected);
        if (holdingWand && spell != null) {
            graphics.blit(spell.icon(), X, row, 0, 0, 16, 16, 16, 16);
            graphics.drawString(minecraft.font, spell.displayName(), X + 20, row + 4, 0xAFD7FF);
            row += 18;
        }
        if (state.entropy() > 0) {
            graphics.fill(X, row, X + 82, row + 6, 0xFF0B0D16);
            graphics.fill(X + 1, row + 1, X + 1 + Math.round(state.entropy() * 0.8F), row + 5, 0xFF8A5CD8);
            graphics.drawString(minecraft.font, Component.translatable("hud.atherium.entropy",
                    Math.round(state.entropy())), X + 86, row - 1, 0xC8A0FF);
            row += 11;
        }
        if (lens) {
            graphics.drawString(minecraft.font, Component.translatable("message.atherium.aether",
                    Math.round(state.aether() * 100)), X, row, 0x8FD0FF);
            row += 11;
        }
        if (state.shield()) {
            graphics.blit(Spell.MANA_SHIELD.icon(), X, row, 0, 0, 16, 16, 16, 16);
            graphics.drawString(minecraft.font, Component.translatable("hud.atherium.shield_up"),
                    X + 20, row + 4, 0x82BEFA);
        }
        RenderSystem.disableBlend();
    }

    /** Edge tint for high Entropy (purple) and overcasting (red). Can be turned off. */
    private static void screenEffects(GuiGraphics graphics, ManaSyncPayload state) {
        if (!ClientConfig.SCREEN_EFFECTS.get()) {
            return;
        }
        int colour = ClientEvents.OVERCAST.isDown() ? 0x60C02030
                : state.entropy() >= 50 ? ((int) (state.entropy() - 30) << 24) | 0x5020A0 : 0;
        if (colour != 0) {
            int w = graphics.guiWidth(), h = graphics.guiHeight(), edge = 14;
            graphics.fill(0, 0, w, edge, colour);
            graphics.fill(0, h - edge, w, h, colour);
            graphics.fill(0, edge, edge, h - edge, colour);
            graphics.fill(w - edge, edge, w, h - edge, colour);
        }
    }

    /** Drawn row by row so the leading edge of a part-full bar ripples. */
    private static void drawFill(GuiGraphics graphics, float amount) {
        if (amount <= 0) {
            return;
        }
        long frame = (System.currentTimeMillis() / FRAME_MILLIS) % FRAMES;
        float phase = frame / (float) FRAMES;
        for (int row = 0; row < FILL_HEIGHT; row++) {
            float wave = amount >= 1 ? 0 : EDGE * Mth.sin(Mth.TWO_PI * (row / (float) FILL_HEIGHT + phase));
            int width = Mth.clamp(Math.round(amount * FILL_WIDTH + wave), 1, FILL_WIDTH);
            graphics.blit(FILL, X + FILL_X, Y + FILL_Y + row, 0, frame * FILL_HEIGHT + row,
                    width, 1, FILL_WIDTH, FILL_HEIGHT * FRAMES);
        }
    }

    private ManaHud() {}
}
