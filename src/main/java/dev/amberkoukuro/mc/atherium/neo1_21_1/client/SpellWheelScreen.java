package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import dev.amberkoukuro.mc.atherium.neo1_21_1.network.ClientMagic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.network.SelectSpellPayload;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Spell;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/** Hold the key, point at a spell, let go. Scroll to turn the page. */
class SpellWheelScreen extends Screen {
    private static final int PER_PAGE = 8;
    private static final float INNER = 34, OUTER = 92;

    private final List<Spell> spells;
    private int page;
    private int hovered = -1;

    SpellWheelScreen() {
        super(Component.translatable("screen.atherium.wheel"));
        spells = ClientMagic.get().known.stream().map(Spell::byId).filter(Objects::nonNull).toList();
        page = Math.max(0, spells.indexOf(Spell.byId(ClientMagic.get().selected))) / PER_PAGE;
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
        float cx = width / 2F, cy = height / 2F;
        double dx = mouseX - cx, dy = mouseY - cy;
        hovered = -1;
        if (dx * dx + dy * dy > 18 * 18 && !shown.isEmpty()) {
            // Sector 0 is centred at the top, going clockwise.
            double turn = (Math.atan2(dx, -dy) / (Math.PI * 2) + 1 + 0.5 / shown.size()) % 1;
            hovered = (int) (turn * shown.size());
        }
        for (int i = 0; i < shown.size(); i++) {
            Spell spell = shown.get(i);
            boolean selected = spell.id().equals(ClientMagic.get().selected);
            int colour = i == hovered ? 0xE0000000 | spell.school.color
                    : selected ? 0xC0304468 : 0xB0101420;
            sector(graphics, cx, cy, i, shown.size(), colour);
            double angle = Math.PI * 2 * i / shown.size();
            int x = (int) (cx + Math.sin(angle) * (INNER + OUTER) / 2);
            int y = (int) (cy - Math.cos(angle) * (INNER + OUTER) / 2);
            graphics.blit(spell.icon(), x - 12, y - 12, 0, 0, 24, 24, 24, 24);
        }
        Spell label = hovered >= 0 ? shown.get(hovered) : Spell.byId(ClientMagic.get().selected);
        if (label != null) {
            graphics.drawCenteredString(font, label.displayName(), (int) cx, (int) cy - 9, 0xFFFFFF);
            graphics.drawCenteredString(font, label.implemented() ? label.school.displayName()
                    : Component.translatable("screen.atherium.stub"), (int) cx, (int) cy + 2, label.school.color);
        }
        if (pages() > 1) {
            graphics.drawCenteredString(font, Component.translatable("screen.atherium.page", page + 1, pages()),
                    (int) cx, (int) (cy - OUTER - 12), 0xAAAAAA);
        }
    }

    private static void sector(GuiGraphics graphics, float cx, float cy, int index, int count, int argb) {
        var matrix = graphics.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int steps = Math.max(4, 48 / count);
        double span = Math.PI * 2 / count;
        double start = span * index - span / 2 + 0.015;
        double step = (span - 0.03) / steps;
        for (int i = 0; i < steps; i++) {
            double a = start + step * i, b = a + step;
            float[][] corners = {{INNER, (float) a}, {OUTER, (float) a}, {OUTER, (float) b}, {INNER, (float) b}};
            for (float[] corner : corners) {
                buffer.addVertex(matrix, cx + Mth.sin(corner[1]) * corner[0], cy - Mth.cos(corner[1]) * corner[0], 0)
                        .setColor(argb);
            }
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.enableCull();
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
        // Keep the world clear behind the wheel.
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
