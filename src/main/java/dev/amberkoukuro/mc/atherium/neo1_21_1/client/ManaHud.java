package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ui.Rpg;
import dev.amberkoukuro.mc.atherium.neo1_21_1.item.FocusItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.network.ClientMagic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.network.ClientMana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.network.ManaSyncPayload;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Spell;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class ManaHud {
    private static final ResourceLocation BACKGROUND = Atherium.id("textures/gui/mana_background.png");
    private static final ResourceLocation FILL = Atherium.id("textures/gui/mana_loop_sheet.png");
    private static final ResourceLocation FRAME = Atherium.id("textures/gui/mana_frame.png");

    private static final int WIDTH = 162, HEIGHT = 28;
    private static final int FILL_X = 28, FILL_Y = 6, FILL_WIDTH = 128, FILL_HEIGHT = 16;
    private static final int FRAMES = 16, FRAME_MILLIS = 80, EDGE = 3;
    private static final int X = 4, Y = 4;
    public static final int RIGHT = X + WIDTH;
    private static boolean shown;
    private static int bottom, limit = Integer.MAX_VALUE;

    private ManaHud() {
    }

    public static void keepLeftOf(int x) {
        limit = x;
    }

    public static int bottom() {
        return shown ? bottom : 0;
    }

    public static boolean showing() {
        return shown;
    }

    static void render(GuiGraphics graphics, DeltaTracker delta) {
        shown = false;
        int edge = limit;
        limit = Integer.MAX_VALUE;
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
        boolean spent = ClientMagic.get().count(Mana.SPENT) > 0;
        if (!spent && !holdingWand && !lens && !state.shield() && state.mana() >= state.max() && state.entropy() <= 0) {
            return;
        }
        shown = true;

        RenderSystem.enableBlend();
        graphics.blit(BACKGROUND, X, Y, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
        drawFill(graphics, Mth.clamp(state.mana() / state.max(), 0, 1));
        graphics.blit(FRAME, X, Y, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);

        graphics.drawCenteredString(minecraft.font, Mth.floor(state.mana()) + " / " + Mth.floor(state.max()),
                X + FILL_X + FILL_WIDTH / 2, Y + FILL_Y + 4, Rpg.CREAM);

        int row = Y + HEIGHT + 2;
        Spell spell = Spell.byId(ClientMagic.get().selected);
        if (holdingWand && spell != null) {
            row = skill(graphics, minecraft, spell, spell.displayName(), row, edge);
        }
        if (state.entropy() > 0) {
            Component words = Component.translatable("hud.atherium.entropy", Math.round(state.entropy()));
            int gauge = Mth.clamp(edge - X - minecraft.font.width(words) - 16, 24, 76);
            Rpg.plate(graphics, X, row, gauge + 16 + minecraft.font.width(words), 14);
            Rpg.gauge(graphics, X + 6, row + 5, gauge, 4, state.entropy() / 100,
                    state.entropy() >= 75 ? 0xC0404C : 0x9A60E0);
            graphics.drawString(minecraft.font, words, X + gauge + 11, row + 3, 0xFFD0B0F8);
            row += 16;
        }
        if (lens) {
            Rpg.tag(graphics, minecraft.font, Component.translatable("message.atherium.aether",
                    Math.round(state.aether() * 100)), X, row + 3, 0xFF9FD8F0);
            row += 16;
        }
        if (state.shield()) {
            row = skill(graphics, minecraft, Spell.MANA_SHIELD, Component.translatable("hud.atherium.shield_up"), row,
                    edge);
        }
        bottom = row;
        RenderSystem.disableBlend();
    }

    private static int skill(GuiGraphics graphics, Minecraft minecraft, Spell spell, Component name, int row,
                             int edge) {
        Rpg.socket(graphics, X, row);
        RenderSystem.enableBlend();
        graphics.blit(spell.icon(), X + 4, row + 4, 0, 0, 16, 16, 16, 16);
        String words = Rpg.fit(minecraft.font, name.getString(), Math.max(30, edge - X - 38));
        Rpg.tag(graphics, minecraft.font, Component.literal(words), X + 26, row + 8, Rpg.CREAM);
        return row + 26;
    }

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
}
