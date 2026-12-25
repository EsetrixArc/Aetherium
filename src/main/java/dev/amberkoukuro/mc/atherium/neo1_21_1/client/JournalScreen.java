package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.Entropy;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ui.Rpg;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ui.RpgButton;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ui.RpgTab;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.CreatureType;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.MagicData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.School;
import dev.amberkoukuro.mc.atherium.neo1_21_1.network.ClientMagic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.network.ShowCirclePayload;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Inquiry;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Milestone;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Progress;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Stage;
import dev.amberkoukuro.mc.atherium.neo1_21_1.ritual.Ritual;
import dev.amberkoukuro.mc.atherium.neo1_21_1.ritual.Rituals;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Spell;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;

class JournalScreen extends Screen {
    private static final int WIDTH = 344;
    private static final int CHART = 52;
    private static final int[] WANDER = {4, -4, 3, -5, 0};
    private static final int MARGIN = 18, TEXT = WIDTH - 2 * MARGIN;
    private static final String[] STEPS = {"signs", "research", "disrupt", "confront"};
    private static final float MASTERED = 6;
    private static Page page = Page.PATH;
    private final List<Show> buttons = new ArrayList<>();
    private Stage looking;
    private int scroll, contentHeight;
    private int left, top, bottom;
    private ItemStack hovered = ItemStack.EMPTY;

    JournalScreen() {
        super(Component.translatable("item.atherium.research_journal"));
        looking = Progress.stage(ClientMagic.get());
    }

    private static Component sheet(String what) {
        return Component.translatable("screen.atherium.journal.sheet." + what);
    }

    @Override
    protected void init() {
        int h = Math.min(258, height - 22);
        left = width / 2 - WIDTH / 2;
        top = Math.max(14, (height - h) / 2 + 6);
        bottom = top + h;
        int x = left + 12;
        for (Page each : Page.values()) {
            addRenderableWidget(new RpgTab(x, top + 13, 55, 18,
                    Component.translatable("screen.atherium.journal." + each.name().toLowerCase(Locale.ROOT)),
                    () -> page == each, button -> {
                page = each;
                scroll = 0;
                setFocused(null);
            }));
            x += 56;
        }
        var compendium = new RpgButton(left + WIDTH - 96, top + 12, 84, 17,
                Component.translatable("screen.atherium.compendium"),
                button -> minecraft.setScreen(new CompendiumScreen(null)));
        if (!CompendiumScreen.unlocked()) {
            compendium.active = false;
            compendium.setTooltip(Tooltip.create(Component.translatable("message.atherium.compendium.locked")));
        }
        addRenderableWidget(compendium);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        graphics.fill(0, 0, width, height, 0x90000000);
        Rpg.window(graphics, left, top, WIDTH, bottom - top);
        Rpg.page(graphics, left + 8, top + 29, WIDTH - 16, bottom - top - 37);
    }

    private int from() {
        return top + 36;
    }

    private int to() {
        return bottom - 14;
    }

    private int listTop() {
        return page == Page.PATH ? from() + CHART + 6 : from();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        super.render(graphics, mouseX, mouseY, partial);
        Rpg.banner(graphics, font, title, width / 2, top - 11);
        hovered = ItemStack.EMPTY;
        buttons.clear();
        if (page == Page.PATH) {
            constellation(graphics, from());
        }
        int from = listTop(), to = to();
        graphics.enableScissor(left + 12, from, left + WIDTH - 12, to);
        int y = from + 2 - scroll;
        y = switch (page) {
            case PATH -> stage(graphics, y);
            case RITUALS -> rituals(graphics, y, mouseX, mouseY >= from && mouseY < to ? mouseY : -100);
            case POWERS -> powers(graphics, y);
            case NOTES -> notes(graphics, y);
        };
        graphics.disableScissor();
        contentHeight = y + scroll - from;
        scroll = Mth.clamp(scroll, 0, Math.max(0, contentHeight - (to - from)));
        Rpg.scrollbar(graphics, left + WIDTH - 16, from, to - from, scroll, to - from, contentHeight);
        if (!hovered.isEmpty()) {
            graphics.renderTooltip(font, hovered, mouseX, mouseY);
        }
    }

    private int starX(int i) {
        return left + MARGIN + 30 + i * (TEXT - 60) / 4;
    }

    private int starY(int i, int from) {
        return from + 19 + WANDER[i];
    }

    private void constellation(GuiGraphics graphics, int from) {
        MagicData data = ClientMagic.get();
        Stage reached = Progress.stage(data);
        Stage[] stages = Stage.values();
        Rpg.sprite(graphics, "starchart", left + MARGIN, from, TEXT, CHART);
        var scatter = new Random(9);
        for (int i = 0; i < 70; i++) {
            int x = left + MARGIN + 4 + scatter.nextInt(TEXT - 8), y = from + 4 + scatter.nextInt(CHART - 18);
            graphics.fill(x, y, x + 1, y + 1, scatter.nextInt(4) == 0 ? 0xFFB8C8F0 : 0xFF46527E);
        }
        for (int i = 1; i < stages.length; i++) {
            boolean lit = i <= reached.ordinal();
            int ax = starX(i - 1), ay = starY(i - 1, from), bx = starX(i), by = starY(i, from);
            int length = bx - ax;
            for (int dot = 7; dot < length - 6; dot += lit ? 2 : 5) {
                int x = ax + dot, y = ay + (by - ay) * dot / length;
                graphics.fill(x, y, x + 1, y + 1, lit ? 0xFFF2D27A : 0xFF4E5680);
            }
        }
        float pulse = 0.5F + 0.5F * Mth.sin((System.currentTimeMillis() % 2000) / 2000F * Mth.TWO_PI);
        for (Stage stage : stages) {
            int i = stage.ordinal(), x = starX(i), y = starY(i, from);
            boolean lit = i <= reached.ordinal();
            int colour = 0xFF000000 | (lit ? stage.color : 0x55608A);
            int arm = stage == reached ? 6 + Math.round(pulse * 2) : 5;
            graphics.fill(x - 2, y - 2, x + 3, y + 3, colour);
            graphics.fill(x, y - arm, x + 1, y + arm + 1, colour);
            graphics.fill(x - arm, y, x + arm + 1, y + 1, colour);
            if (stage == looking) {
                graphics.renderOutline(x - 10, y - 10, 21, 21, Rpg.GOLD);
            }
            graphics.drawCenteredString(font, stage.displayName(), x, from + 39,
                    stage == looking ? Rpg.GOLD : lit ? 0xFFD8D0F0 : 0xFF7C84AC);
        }
    }

    private int stage(GuiGraphics graphics, int y) {
        MagicData data = ClientMagic.get();
        List<Milestone> deeds = Milestone.of(looking);
        long done = deeds.stream().filter(m -> Progress.done(data, m)).count();
        int x = left + MARGIN;
        Rpg.write(graphics, font, Component.translatable("screen.atherium.journal.opens"), x, y, Rpg.TITLE);
        Component count = Component.translatable("screen.atherium.journal.done", done, deeds.size());
        Rpg.write(graphics, font, count, x + TEXT - font.width(count), y, Rpg.FADED);
        y = wrapped(graphics, Component.translatable("stage.atherium." + looking.id() + ".full"), x, y + 11, TEXT,
                Rpg.INK) + 4;
        Rpg.divider(graphics, x, y, TEXT);
        y += 7;
        for (Milestone deed : deeds) {
            boolean finished = Progress.done(data, deed);
            Rpg.seal(graphics, x, y - 2, finished);
            Rpg.write(graphics, font, deed.title(), x + 17, y, finished ? Rpg.GOOD : Rpg.TITLE);
            y = wrapped(graphics, Component.translatable("milestone.atherium." + deed.id() + ".how"), x + 17,
                    y + 11, TEXT - 17, finished ? Rpg.FADED : Rpg.INK) + 5;
        }
        return y;
    }

    private int rituals(GuiGraphics graphics, int y, int mouseX, int mouseY) {
        var registry = minecraft.level.registryAccess().registryOrThrow(Rituals.REGISTRY);
        Stage reached = Progress.stage(ClientMagic.get());
        var sorted = registry.holders()
                .sorted(Comparator.<Holder.Reference<Ritual>>comparingInt(r -> r.value().tier().ordinal())
                        .thenComparingInt(r -> r.value().stage().ordinal())
                        .thenComparing(r -> r.key().location()))
                .toList();
        int x = left + MARGIN;
        for (var holder : sorted) {
            Ritual ritual = holder.value();
            boolean open = ritual.stage().ordinal() <= reached.ordinal();
            Rpg.write(graphics, font, Ritual.name(holder.key().location()), x, y, open ? Rpg.TITLE : Rpg.FADED);
            Component note = open ? ritual.tier().displayName()
                    : Component.translatable("screen.atherium.journal.locked", ritual.stage().displayName());
            Rpg.write(graphics, font, note, x + TEXT - font.width(note), y, open ? Rpg.ARCANE : Rpg.BAD);
            int at = x;
            for (var offering : ritual.offerings()) {
                ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(offering));
                Rpg.slot(graphics, at, y + 11);
                graphics.renderItem(stack, at + 1, y + 12);
                if (mouseX >= at && mouseX < at + 18 && mouseY >= y + 11 && mouseY < y + 29) {
                    hovered = stack;
                }
                at += 20;
            }
            int bx = x + TEXT - 96, by = y + 11;
            boolean over = mouseX >= bx && mouseX < bx + 96 && mouseY >= by && mouseY < by + 17;
            RpgButton.face(graphics, bx, by, 96, 17, Component.translatable("screen.atherium.journal.show"), true,
                    over);
            buttons.add(new Show(bx, by, holder));
            y = wrapped(graphics, Component.translatable("ritual.atherium." + holder.key().location().getPath()
                    + ".does"), x, y + 33, TEXT, Rpg.INK);
            if (!ritual.needs().isEmpty()) {
                var asks = Component.empty();
                for (String need : ritual.needs()) {
                    asks.append(Component.translatable("screen.atherium.journal.needs." + need)).append(" ");
                }
                y = wrapped(graphics, asks, x, y + 1, TEXT, Rpg.ARCANE);
            }
            y += 5;
            graphics.fill(x, y - 3, x + TEXT, y - 2, Rpg.RULE);
            y += 3;
        }
        return y;
    }

    private int powers(GuiGraphics graphics, int y) {
        MagicData data = ClientMagic.get();
        int x = left + MARGIN;
        for (CreatureType power : Inquiry.POWERS) {
            int step = Inquiry.step(data, power);
            boolean ended = step >= Inquiry.ENDED;
            String key = "power.atherium." + power.id();
            Rpg.write(graphics, font, Component.translatable("entity.atherium." + power.id()), x, y,
                    Rpg.onPage(power.secondary));
            Component state = ended ? Component.translatable("screen.atherium.journal.powers.ended")
                    : step == Inquiry.SIGNS ? Component.translatable("screen.atherium.journal.powers.unknown")
                    : Component.translatable("screen.atherium.journal.done", step, STEPS.length);
            Rpg.write(graphics, font, state, x + TEXT - font.width(state), y, ended ? Rpg.GOOD : Rpg.FADED);
            y += 13;
            for (int i = 0; i < STEPS.length && !ended; i++) {
                boolean done = i < step;
                int colour = done ? Rpg.GOOD : i == step ? Rpg.TITLE : Rpg.FADED;
                Rpg.seal(graphics, x + 4, y - 2, done);
                Rpg.write(graphics, font, Component.translatable("screen.atherium.journal.powers." + STEPS[i]),
                        x + 21, y, colour);
                y += 13;
                if (i == step) {
                    y = wrapped(graphics, Component.translatable(key + "." + STEPS[i]), x + 21, y - 2, TEXT - 21,
                            Rpg.INK) + 3;
                }
            }
            y = wrapped(graphics, Component.translatable("screen.atherium.journal.powers.reward",
                    Component.translatable(key + ".reward")), x + 4, y + 1, TEXT - 4, Rpg.ARCANE) + 5;
            graphics.fill(x, y - 3, x + TEXT, y - 2, Rpg.RULE);
            y += 3;
        }
        return y;
    }

    private int notes(GuiGraphics graphics, int y) {
        MagicData data = ClientMagic.get();
        int x = left + MARGIN;
        y = heading(graphics, "condition", y);
        String tier = Entropy.tier(data.entropy).name().toLowerCase(Locale.ROOT);
        Rpg.write(graphics, font, sheet("entropy"), x, y, Rpg.INK);
        Rpg.gauge(graphics, x + 116, y + 1, 120, 6, data.entropy / 100,
                data.entropy >= 75 ? 0xB0303C : data.entropy >= 25 ? 0x9A50C0 : 0x5A68C8);
        Rpg.write(graphics, font, Component.literal(Math.round(data.entropy) + " " + tier), x + 242, y, Rpg.FADED);
        y += 13;
        Rpg.write(graphics, font, sheet("forbidden"), x, y, Rpg.INK);
        Rpg.gauge(graphics, x + 116, y + 1, 120, 6, data.forbidden / 100F, 0x6A2A80);
        Rpg.write(graphics, font, Component.literal(String.valueOf(data.forbidden)), x + 242, y, Rpg.FADED);
        y += 13;
        Rpg.write(graphics, font, sheet("scars"), x, y, Rpg.INK);
        y = wrapped(graphics, data.scars.isEmpty() ? sheet("none")
                        : Component.literal(String.join(", ", data.scars)), x + 116, y, TEXT - 116,
                data.scars.isEmpty() ? Rpg.FADED : Rpg.BAD) + 6;
        y = heading(graphics, "schools", y);
        for (School school : School.values()) {
            boolean attuned = data.attuned.contains(school.id());
            long known = data.known.stream().map(Spell::byId).filter(s -> s != null && s.school == school).count();
            float affinity = data.affinity.getOrDefault(school.id(), 0F);
            Rpg.write(graphics, font, school.displayName(), x, y, Rpg.onPage(school.color));
            if (attuned) {
                int after = x + font.width(school.displayName()) + 4;
                Rpg.seal(graphics, after, y - 2, true);
                Rpg.write(graphics, font, sheet("attuned"), after + 15, y, Rpg.GOOD);
            }
            Component count = Component.translatable("screen.atherium.journal.sheet.known"
                    + (known == 1 ? ".one" : ""), known);
            Rpg.write(graphics, font, count, x + TEXT - font.width(count), y, Rpg.FADED);
            y += 13;
            Rpg.write(graphics, font, sheet("affinity"), x + 8, y, Rpg.FADED);
            Rpg.gauge(graphics, x + 116, y + 1, 120, 5, affinity / MASTERED, school.color);
            Rpg.write(graphics, font, Component.literal(String.format(Locale.ROOT, "%.1f", affinity)),
                    x + 242, y, Rpg.FADED);
            y = wrapped(graphics, Component.literal(school.mechanic), x + 8, y + 11, TEXT - 8, Rpg.INK) + 7;
        }
        return y;
    }

    private int heading(GuiGraphics graphics, String what, int y) {
        Rpg.write(graphics, font, sheet(what), left + MARGIN, y, Rpg.TITLE);
        Rpg.divider(graphics, left + MARGIN, y + 11, TEXT);
        return y + 18;
    }

    private int wrapped(GuiGraphics graphics, Component text, int x, int y, int w, int colour) {
        return Rpg.paragraph(graphics, font, text, x, y, w, colour);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (super.mouseClicked(x, y, button)) {
            return true;
        }
        if (page == Page.PATH) {
            for (Stage stage : Stage.values()) {
                if (Math.abs(x - starX(stage.ordinal())) < 30 && y >= from() && y < from() + CHART) {
                    looking = stage;
                    scroll = 0;
                    return true;
                }
            }
        }
        for (Show show : buttons) {
            if (x >= show.x && x < show.x + 96 && y >= show.y && y < show.y + 17 && y >= listTop() && y < to()) {
                PacketDistributor.sendToServer(new ShowCirclePayload(show.ritual.key().location()));
                onClose();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        scroll = Math.max(0, scroll - (int) Math.signum(scrollY) * 24);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private enum Page {PATH, RITUALS, POWERS, NOTES}

    private record Show(int x, int y, Holder.Reference<Ritual> ritual) {
    }
}
