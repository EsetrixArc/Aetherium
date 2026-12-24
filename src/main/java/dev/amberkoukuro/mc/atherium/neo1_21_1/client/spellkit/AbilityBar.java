package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Ability;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** The row of ability icons beside the hotbar, with cooldowns and key names. */
public final class AbilityBar {
    public static final ResourceLocation LAYER = Atherium.id("spell_hud");
    private static final int ICON = 20, STEP = 23;

    /** Beside the hotbar, clear of the hand and whatever is in it. */
    public static int left(GuiGraphics graphics) {
        // Room for five on narrow screens.
        return Math.min(graphics.guiWidth() / 2 + 100, graphics.guiWidth() - 5 * STEP);
    }

    public static int top(GuiGraphics graphics) {
        return graphics.guiHeight() - ICON - 2;
    }

    static void draw(GuiGraphics graphics, ClientKit kit, float partial) {
        var font = net.minecraft.client.Minecraft.getInstance().font;
        int left = left(graphics), top = top(graphics);
        for (int i = 0; i < kit.kit.abilities().size(); i++) {
            Ability ability = kit.kit.abilities().get(i);
            int x = left + i * STEP;
            graphics.fill(x - 2, top - 2, x + ICON + 2, top + ICON + 2, 0x90101830);
            // Without blending the soft glow round an icon is drawn as a solid disc.
            RenderSystem.enableBlend();
            graphics.blit(kit.icon(ability), x, top, ICON, ICON, 0, 0, 32, 32, 32, 32);
            RenderSystem.disableBlend();
            float cooling = kit.cooldownLeft(i, partial);
            if (cooling > 0) {
                int covered = (int) Math.ceil(ICON * Math.min(1, cooling / ability.cooldown()));
                graphics.fill(x, top + ICON - covered, x + ICON, top + ICON, 0xB0000010);
                graphics.drawCenteredString(font, String.valueOf((int) Math.ceil(cooling / 20)), x + ICON / 2,
                        top + 3, 0xFFFFFF);
            }
            Component key = kit.keyLabel(i);
            graphics.drawString(font, key, x + ICON + 1 - font.width(key), top + ICON - 7, 0xE8F0FF);
        }
    }

    private AbilityBar() {}
}
