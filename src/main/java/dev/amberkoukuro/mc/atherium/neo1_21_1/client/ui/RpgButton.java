package dev.amberkoukuro.mc.atherium.neo1_21_1.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public class RpgButton extends Button {
    public RpgButton(int x, int y, int w, int h, Component label, OnPress press) {
        super(x, y, w, h, label, press, DEFAULT_NARRATION);
    }

    public static void face(GuiGraphics graphics, int x, int y, int w, int h, Component label, boolean active,
                            boolean over) {
        Rpg.sprite(graphics, !active ? "button_off" : over ? "button_hover" : "button", x, y, w, h);
        var font = Minecraft.getInstance().font;
        graphics.drawCenteredString(font, label, x + w / 2, y + (h - 8) / 2,
                !active ? Rpg.DIM : over ? Rpg.GOLD : Rpg.CREAM);
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        face(graphics, getX(), getY(), width, height, getMessage(), active, isHoveredOrFocused());
    }
}
