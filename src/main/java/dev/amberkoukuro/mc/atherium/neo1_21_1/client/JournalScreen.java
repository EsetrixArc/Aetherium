package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.Entropy;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.CreatureType;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Investigation;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.MagicData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.School;
import dev.amberkoukuro.mc.atherium.neo1_21_1.network.ClientMagic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Spell;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * A plain-text stand-in for the research journal and the constellation skill tree.
 * TODO: smudged unknown entries, margin notes, diagrams and the star map.
 */
class JournalScreen extends Screen {
    private record Line(Component text, int colour) {}

    private final List<Line> lines = new ArrayList<>();
    private int scroll;

    JournalScreen() {
        super(Component.translatable("item.atherium.research_journal"));
        MagicData data = ClientMagic.get();
        add("Entropy " + Math.round(data.entropy) + " (" + Entropy.tier(data.entropy).name().toLowerCase() + ")", 0xC8A0FF);
        add("Forbidden Knowledge " + data.forbidden, 0x9A70D0);
        add("Scars: " + (data.scars.isEmpty() ? "none" : String.join(", ", data.scars)), 0xD0A080);
        for (School school : School.values()) {
            boolean attuned = data.attuned.contains(school.id());
            long known = data.known.stream().map(Spell::byId).filter(s -> s != null && s.school == school).count();
            add("", 0);
            lines.add(new Line(Component.empty().append(school.displayName()).append(attuned ? "  [attuned]" : ""),
                    school.color));
            add("  " + school.mechanic, 0xAAAAAA);
            add("  Affinity " + String.format("%.1f", data.affinity.getOrDefault(school.id(), 0F))
                    + "    Spells known " + known, 0xDDDDDD);
        }
        add("", 0);
        add("Investigations", 0xFFFFFF);
        for (CreatureType type : CreatureType.values()) {
            if (type.kind == CreatureType.Kind.BOSS) {
                Investigation stage = Investigation.values()[data.count("boss." + type.id())];
                add("  " + type.id().replace('_', ' ') + ": " + stage.name().toLowerCase(), 0xC0C0C0);
            }
        }
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.translatable("screen.atherium.compendium"),
                button -> minecraft.setScreen(new CompendiumScreen(null)))
                .bounds(width / 2 + 210 < width ? width / 2 + 156 - 90 : width - 96, 2, 90, 16).build());
    }

    private void add(String text, int colour) {
        lines.add(new Line(Component.literal(text), colour));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        super.render(graphics, mouseX, mouseY, partial);
        int left = width / 2 - 150, top = 30, rows = (height - 60) / 11;
        graphics.fill(left - 8, top - 18, left + 308, height - 22, 0xE0181424);
        graphics.drawCenteredString(font, title, width / 2, top - 12, 0xFFE8C0);
        for (int i = 0; i < rows && i + scroll < lines.size(); i++) {
            Line line = lines.get(i + scroll);
            graphics.drawString(font, line.text(), left, top + i * 11, line.colour() | 0xFF000000);
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        graphics.fill(0, 0, width, height, 0x80000000);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        scroll = Mth.clamp(scroll - (int) Math.signum(scrollY) * 3, 0,
                Math.max(0, lines.size() - (height - 60) / 11));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
