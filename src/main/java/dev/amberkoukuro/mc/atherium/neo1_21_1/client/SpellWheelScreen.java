package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ui.Rpg;
import dev.amberkoukuro.mc.atherium.neo1_21_1.network.ClientMagic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.network.SelectSpellPayload;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Spell;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

class SpellWheelScreen extends Screen {
    private static final int PER_PAGE = 8;
    private static final float INNER = 34, OUTER = 94;

    private final List<Spell> spells;
    private int page;
    private int hovered = -1;

    SpellWheelScreen() {
        super(Component.translatable("screen.atherium.wheel"));
        spells = ClientMagic.get().known.stream().map(Spell::byId).filter(Objects::nonNull).toList();
        page = Math.max(0, spells.indexOf(Spell.byId(ClientMagic.get().selected))) / PER_PAGE;
    }

    private static String seconds(int ticks) {
        return ticks % 20 == 0 ? Integer.toString(ticks / 20)
                : String.format(Locale.ROOT, "%.1f", ticks / 20F);
    }

    private static void sector(GuiGraphics graphics, float cx, float cy, float inner, float outer, int index,
                               int count, int argb) {
        var matrix = graphics.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int steps = Math.max(4, 48 / count);
        double span = Math.PI * 2 / count;
        double gap = count == 1 ? 0 : 0.015;
        double start = span * index - span / 2 + gap;
        double step = (span - gap * 2) / steps;
        for (int i = 0; i < steps; i++) {
            double a = start + step * i, b = a + step;
            float[][] corners = {{inner, (float) a}, {outer, (float) a}, {outer, (float) b}, {inner, (float) b}};
            for (float[] corner : corners) {
                buffer.addVertex(matrix, cx + Mth.sin(corner[1]) * corner[0], cy - Mth.cos(corner[1]) * corner[0], 0)
                        .setColor(argb);
            }
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.enableCull();
    }

    private int pages() {
        return Math.max(1, Mth.positiveCeilDiv(spells.size(), PER_PAGE));
    }

    private List<Spell> visible() {
        return spells.subList(page * PER_PAGE, Math.min(spells.size(), (page + 1) * PER_PAGE));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        List<Spell> shown = visible();
        int cx = width / 2, cy = Math.max(105, Math.min(height / 2 - 8, height - 134));
        double dx = mouseX - cx, dy = mouseY - cy;
        hovered = -1;
        if (dx * dx + dy * dy > 18 * 18 && !shown.isEmpty()) {
            double turn = (Math.atan2(dx, -dy) / (Math.PI * 2) + 1 + 0.5 / shown.size()) % 1;
            hovered = (int) (turn * shown.size());
        }
        sector(graphics, cx, cy, 0, OUTER, 0, 1, 0xA0140B05);
        for (int i = 0; i < shown.size(); i++) {
            Spell spell = shown.get(i);
            boolean selected = spell.id().equals(ClientMagic.get().selected);
            int colour = i == hovered ? 0xD8000000 | Rpg.onPage(spell.school.color) & 0xFFFFFF
                    : selected ? 0xD85A3E1C : 0xD0241710;
            sector(graphics, cx, cy, INNER, OUTER, i, shown.size(), colour);
        }
        sector(graphics, cx, cy, 0, INNER, 0, 1, 0xE0140D0A);
        Rpg.sprite(graphics, "wheel", cx - 104, cy - 104, 208, 208);
        for (int i = 0; i < shown.size(); i++) {
            Spell spell = shown.get(i);
            double angle = Math.PI * 2 * i / shown.size();
            int x = (int) Math.round(cx + Math.sin(angle) * (INNER + OUTER) / 2);
            int y = (int) Math.round(cy - Math.cos(angle) * (INNER + OUTER) / 2);
            Rpg.medallion(graphics, x - 16, y - 16, i == hovered || spell.id().equals(ClientMagic.get().selected));
            RenderSystem.enableBlend();
            graphics.blit(spell.icon(), x - 10, y - 10, 0, 0, 20, 20, 20, 20);
        }
        Spell label = hovered >= 0 ? shown.get(hovered) : Spell.byId(ClientMagic.get().selected);
        if (label != null) {
            RenderSystem.enableBlend();
            graphics.blit(label.icon(), cx - 16, cy - 16, 0, 0, 32, 32, 32, 32);
            Component what = label.implemented() ? Component.empty()
                    .append(label.school.displayName().copy().withColor(label.school.color))
                    .append("  ")
                    .append(Component.translatable("screen.atherium.wheel.cost", Math.round(label.cost()),
                            seconds(label.cooldownTicks())).withColor(Rpg.CREAM & 0xFFFFFF))
                    : Component.translatable("screen.atherium.stub").withColor(Rpg.DIM & 0xFFFFFF);
            int w = Math.max(font.width(label.displayName()), font.width(what)) + 24;
            int y = Math.min(cy + 107, height - 28);
            Rpg.plate(graphics, cx - w / 2, y, w, 26);
            graphics.drawCenteredString(font, label.displayName(), cx, y + 4, Rpg.GOLD);
            graphics.drawCenteredString(font, what, cx, y + 15, Rpg.CREAM);
        }
        if (pages() > 1) {
            graphics.drawCenteredString(font, page + 1 + "/" + pages(), cx, cy + 18, Rpg.DIM);
        }
    }

    private void choose() {
        if (hovered >= 0) {
            PacketDistributor.sendToServer(new SelectSpellPayload(visible().get(hovered).id()));
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.4F));
        }
        onClose();
    }

    @Override
    public boolean keyReleased(int key, int scan, int modifiers) {
        if (ClientEvents.WHEEL.matches(key, scan)) {
            choose();
            return true;
        }
        return super.keyReleased(key, scan, modifiers);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        choose();
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        page = Math.floorMod(page - (int) Math.signum(scrollY), pages());
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
