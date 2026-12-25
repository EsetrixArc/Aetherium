package dev.amberkoukuro.mc.atherium.neo1_21_1.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ManaHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;

public final class Trim {
    private static final int WIDTH = 200, STEP = 23, TOP = 12, DROP = 24;
    private static int bottom;

    private Trim() {
    }

    public static int takeBottom() {
        int lowest = bottom;
        bottom = 0;
        return lowest;
    }

    private static boolean ours(Component name) {
        return name.getContents() instanceof TranslatableContents words && words.getKey().contains(".atherium.");
    }

    public static void bossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        var boss = event.getBossEvent();
        if (!ours(boss.getName())) {
            return;
        }
        event.setCanceled(true);
        GuiGraphics graphics = event.getGuiGraphics();
        int x = graphics.guiWidth() / 2 - WIDTH / 2, y = event.getY() + 3;
        int drop = event.getY() == TOP && ManaHud.showing() && x < ManaHud.RIGHT + 2 ? DROP : 0;
        y += drop;
        if (x < ManaHud.RIGHT + 2) {
            ManaHud.keepLeftOf(x - 3);
        }
        event.setIncrement(STEP + drop);
        bottom = event.getY() == TOP ? y + 10 : Math.max(bottom, y + 10);
        int colour = switch (boss.getColor()) {
            case PINK -> 0xE0509A;
            case BLUE -> 0x3C8CF0;
            case RED -> 0xC8303C;
            case GREEN -> 0x50A850;
            case YELLOW -> 0xD8B840;
            case PURPLE -> 0x8A48D8;
            case WHITE -> 0xD8D8E0;
        };
        int inner = x + 9, length = WIDTH - 18, full = Math.round(length * boss.getProgress());
        graphics.fill(inner, y + 2, inner + length, y + 6, 0xFF1C1018);
        graphics.fill(inner, y + 2, inner + full, y + 6, 0xFF000000 | colour);
        graphics.fill(inner, y + 2, inner + full, y + 3, 0x60FFFFFF);
        graphics.fill(inner, y + 5, inner + full, y + 6, 0x50000000);
        Rpg.sprite(graphics, "boss", x, y - 2, WIDTH, 12);
        var font = Minecraft.getInstance().font;
        graphics.drawCenteredString(font, boss.getName(), graphics.guiWidth() / 2, y - 11, Rpg.GOLD);
        RenderSystem.disableBlend();
    }

    public static void tooltip(RenderTooltipEvent.Color event) {
        var stack = event.getItemStack();
        if (stack.isEmpty() || !BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(Atherium.MODID)) {
            return;
        }
        boolean grand = stack.getRarity() == Rarity.EPIC;
        event.setBorderStart(grand ? 0xFFC8A0FF : 0xFFE8C468);
        event.setBorderEnd(grand ? 0xFF54309A : 0xFF6E4A1A);
        event.setBackgroundStart(0xF4261812);
        event.setBackgroundEnd(0xF4140C0A);
    }
}
