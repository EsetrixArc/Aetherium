package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ui.Rpg;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Ability;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;

public final class AbilityBar {
    public static final ResourceLocation LAYER = Atherium.id("spell_hud");
    private static final int ICON = 20, STEP = 24, SPAN = 5 * STEP + 1;

    private AbilityBar() {
    }

    public static int left(GuiGraphics graphics) {
        var player = Minecraft.getInstance().player;
        int beside = player != null && player.getMainArm() == HumanoidArm.LEFT ? 124 : 100;
        return Math.min(graphics.guiWidth() / 2 + beside, graphics.guiWidth() - SPAN);
    }

    public static int top(GuiGraphics graphics) {
        return graphics.guiHeight() - ICON - 3;
    }

    public static void note(GuiGraphics graphics, Component text, int colour) {
        var font = Minecraft.getInstance().font;
        int x = Math.min(left(graphics) - 2, graphics.guiWidth() - font.width(text) - 14);
        Rpg.tag(graphics, font, text, x, top(graphics) - 14, colour);
    }

    static void draw(GuiGraphics graphics, ClientKit kit, float partial) {
        var font = Minecraft.getInstance().font;
        int left = left(graphics), top = top(graphics);
        for (int i = 0; i < kit.kit.abilities().size(); i++) {
            Ability ability = kit.kit.abilities().get(i);
            int x = left + i * STEP;
            Rpg.socket(graphics, x - 2, top - 2);
            RenderSystem.enableBlend();
            graphics.blit(kit.icon(ability), x, top, ICON, ICON, 0, 0, 32, 32, 32, 32);
            float cooling = kit.cooldownLeft(i, partial);
            if (cooling > 0) {
                int covered = (int) Math.ceil(ICON * Math.min(1, cooling / ability.cooldown()));
                graphics.fill(x, top + ICON - covered, x + ICON, top + ICON, 0xB8080408);
                graphics.drawCenteredString(font, String.valueOf((int) Math.ceil(cooling / 20)), x + ICON / 2,
                        top + 3, Rpg.CREAM);
            }
            Component key = kit.keyLabel(i);
            int w = font.width(key);
            graphics.fill(x + ICON - w, top + ICON - 8, x + ICON + 2, top + ICON + 1, 0xE0140B05);
            graphics.drawString(font, key, x + ICON + 1 - w, top + ICON - 7, Rpg.GOLD);
        }
        RenderSystem.disableBlend();
    }
}
