package dev.amberkoukuro.mc.atherium.neo1_21_1.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;

public class RpgTab extends Button {
    private final BooleanSupplier open;

    public RpgTab(int x, int y, int w, int h, Component label, BooleanSupplier open, OnPress press) {
        super(x, y, w, h, label, press, DEFAULT_NARRATION);
        this.open = open;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        boolean on = open.getAsBoolean();
        int top = getY() - (on ? 2 : isHoveredOrFocused() ? 1 : 0);
        Rpg.sprite(graphics, on ? "tab_on" : "tab", getX(), top, width, height + (getY() - top));
        var font = Minecraft.getInstance().font;
        String words = font.plainSubstrByWidth(getMessage().getString(), width - 3);
        int x = getX() + (width - font.width(words)) / 2;
        graphics.drawString(font, words, x, top + 5, on ? Rpg.TITLE : Rpg.CREAM, !on);
    }
}
