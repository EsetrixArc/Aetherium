package dev.amberkoukuro.mc.atherium.neo1_21_1.client.deck;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.deck.Card;
import dev.amberkoukuro.mc.atherium.neo1_21_1.deck.FoolsDeck;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class DeckClient extends FormClient {
    public static final DeckClient KIT = new DeckClient();

    private static final int IVORY = 0xF4E8CC, CRIMSON = 0xC02840, TARNISH = 0xC8A048, PALE = 0xFFF4D8;
    private static final ResourceLocation BACK = picture("back"), BLANK = picture("fool");

    private int cursor;
    private boolean swallow, jumped, jumpWas;
    private int airborne;
    private Card.Reading reading;
    private float readingAt, fortuneAt;
    private int fortune;

    private DeckClient() {
        super(FoolsDeck.KIT, TARNISH);
        NeoForge.EVENT_BUS.addListener(this::scroll);
    }

    private static ResourceLocation picture(String name) {
        return Atherium.id("textures/gui/deck/card_" + name + ".png");
    }

    private static ResourceLocation face(int card) {
        return card < 0 || card >= Card.values().length ? BACK : picture(Card.values()[card].id());
    }

    private static void card(GuiGraphics graphics, ResourceLocation texture, int x, int y, int w, int h) {
        graphics.blit(texture, x, y, w, h, 0, 0, 48, 72, 48, 72);
    }

    private static void right(GuiGraphics graphics, Component text, int x, int y, int colour) {
        var font = Minecraft.getInstance().font;
        graphics.drawString(font, text, x - font.width(text), y, colour);
    }

    private static Vec3 across(Canvas canvas, Vec3 at, float half) {
        Vec3 face = canvas.eye().subtract(at).multiply(1, 0, 1).normalize();
        return new Vec3(face.z, 0, -face.x).scale(half);
    }

    private static void standing(Canvas canvas, ResourceLocation texture, Vec3 at, float size, float alpha) {
        canvas.picture(texture, at, across(canvas, at, size * 0.67F), new Vec3(0, size, 0),
                Canvas.colour(0xFFFFFF, alpha), false);
    }

    private static void block(Canvas canvas, Vec3 at, double half, double tall, int rgb, float alpha) {
        if (alpha <= 0.01F) {
            return;
        }
        int top = shade(rgb, 1.15F, alpha), one = shade(rgb, 0.85F, alpha), two = shade(rgb, 0.62F, alpha);
        double x0 = at.x - half, x1 = at.x + half, y0 = at.y - tall, y1 = at.y + tall, z0 = at.z - half,
                z1 = at.z + half;
        canvas.quad(new Vec3(x0, y1, z0), new Vec3(x0, y1, z1), new Vec3(x1, y1, z1), new Vec3(x1, y1, z0), top, top,
                top, top);
        canvas.quad(new Vec3(x0, y0, z0), new Vec3(x1, y0, z0), new Vec3(x1, y1, z0), new Vec3(x0, y1, z0), one, one,
                one, one);
        canvas.quad(new Vec3(x0, y0, z1), new Vec3(x1, y0, z1), new Vec3(x1, y1, z1), new Vec3(x0, y1, z1), one, one,
                one, one);
        canvas.quad(new Vec3(x0, y0, z0), new Vec3(x0, y0, z1), new Vec3(x0, y1, z1), new Vec3(x0, y1, z0), two, two,
                two, two);
        canvas.quad(new Vec3(x1, y0, z0), new Vec3(x1, y0, z1), new Vec3(x1, y1, z1), new Vec3(x1, y1, z0), two, two,
                two, two);
    }

    private static int shade(int rgb, float by, float alpha) {
        int r = Math.min(255, (int) ((rgb >> 16 & 255) * by)), g = Math.min(255, (int) ((rgb >> 8 & 255) * by));
        return Canvas.colour(r << 16 | g << 8 | Math.min(255, (int) ((rgb & 255) * by)), alpha);
    }

    private boolean choosing() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && formed(player.getId()) && holds(player) && status(7) > 0;
    }

    private int offered() {
        int n = 0;
        while (n < 6 && status(9 + n) >= 0) {
            n++;
        }
        return n;
    }

    private void scroll(InputEvent.MouseScrollingEvent event) {
        if (choosing() && Minecraft.getInstance().screen == null && event.getScrollDeltaY() != 0) {
            event.setCanceled(true);
            cursor = Math.floorMod(cursor - (int) Math.signum(event.getScrollDeltaY()), Math.max(1, offered()));
        }
    }

    @Override
    public void attackDown() {
        swallow = choosing();
        if (swallow) {
            int at = Math.min(cursor, offered() - 1), after = status(8) ^ 1 << at;
            send(FoolsDeck.PICK + at);
            for (int i = 1; i < offered() && (after & 1 << at) != 0; i++) {
                int next = (at + i) % offered();
                if ((after & 1 << next) == 0) {
                    cursor = next;
                    break;
                }
            }
        } else {
            super.attackDown();
        }
    }

    @Override
    public void attack(boolean held) {
        if (!swallow) {
            super.attack(held);
        }
    }

    @Override
    protected void formTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        boolean jump = mc.options.keyJump.isDown();
        if (player.onGround()) {
            jumped = false;
            airborne = 0;
        } else {
            airborne++;
        }
        if (jump && !jumpWas && airborne > 2 && !jumped && formed(player.getId()) && !player.getAbilities().flying
                && !player.isInWater() && !player.isFallFlying() && mc.screen == null) {
            jumped = true;
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x, 0.55, v.z);
            send(FoolsDeck.JUMP);
        }
        jumpWas = jump;
    }

    @Override
    protected void scene(Cue cue) {
        int caster = cue.caster();
        switch (cue.name()) {
            case FoolsDeck.CARD_CUE -> {
                int packed = cue.value();
                Card card = Card.values()[packed & 31];
                boolean reversed = (packed & FoolsDeck.REVERSED) != 0, world = (packed & FoolsDeck.WORLD) != 0;
                if (!world) {
                    effects.add(new Drawn(cue.point(0), cue.yaw(), card, reversed));
                }
                Play play = new Play(cue, card, reversed);
                if (cue.duration() > 60) {
                    effects.put("card" + card.ordinal(), caster, play);
                } else {
                    effects.add(play);
                }
            }
            case FoolsDeck.FLICK_CUE -> effects.add(new Flicked(cue.origin(), cue.points()));
            case FoolsDeck.READING_CUE -> {
                reading = Card.Reading.values()[cue.value()];
                readingAt = SpellClock.now();
                ScreenFx.flash(cue.origin(), PALE, 0.35F);
                effects.add(new Ring(cue.origin(), 6, TARNISH, 20));
            }
            case FoolsDeck.SHUFFLE_CUE -> effects.add(new Shuffled(caster));
            case FoolsDeck.JUMP_CUE -> effects.add(new Ribbon(cue.origin(), cue.yaw()));
            case FoolsDeck.COIN_CUE -> effects.add(new Coin(caster, cue.value() == 1));
            case FoolsDeck.FOOL_CUE -> {
                fortune = cue.value();
                fortuneAt = SpellClock.now() + 20;
                effects.add(new Fool(cue.origin(), cue.yaw(), cue.value()));
            }
            case FoolsDeck.WORLD_CUE -> {
                effects.put("world", caster, new World(cue.origin()));
                root(caster, FoolsDeck.CUTSCENE);
                Cutscene.play(cue, Cutscene.Script.facing(cue.yaw())
                                .title(30, Component.translatable("hud.atherium.deck.world"), TARNISH)
                                .shot(10, cue.origin(), 2.6, 1.4, 0.4, cue.origin().add(0, 1.4, 0)).lens(48)
                                .shot(36, cue.origin(), -10, 5, 6, cue.origin().add(0, 3, 0)).lens(76)
                                .shot(FoolsDeck.CUTSCENE - 2, cue.origin(), -13, 2, -2, cue.origin().add(0, 10, 0)).lens(86).tilt(-5),
                        FoolsDeck.CUTSCENE);
            }
            case FoolsDeck.WREATH_CUE -> {
                effects.remove("world", caster);
                effects.add(new Shatter(cue.origin()));
                ScreenFx.flash(cue.origin(), PALE, 0.8F);
                ScreenFx.shake(cue.origin(), 2);
            }
            case FoolsDeck.STOP_CUE -> ended(caster);
            default -> {
            }
        }
    }

    @Override
    protected void ended(int caster) {
        for (Card card : Card.values()) {
            effects.remove("card" + card.ordinal(), caster);
        }
        effects.remove("world", caster);
    }

    @Override
    protected void forget() {
        reading = null;
        cursor = 0;
    }

    @Override
    protected void drawForm(Canvas canvas, Player player, Holder holder, float time, float partial, float grown,
                            boolean own, boolean inTheWay) {
        if (own) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Vec3 feet = player.getPosition(partial);
        float yaw = player.getPreciseBodyRotation(partial);
        Vec3 ahead = Vec3.directionFromRotation(0, yaw), right = new Vec3(-ahead.z, 0, ahead.x);
        boolean mine = player == mc.player;
        boolean hidden = mine && status(6) != 0;
        float out = Xform.out(grown);
        for (int i = 0; i < FoolsDeck.HAND; i++) {
            boolean front = i == 0;
            Vec3 at = feet.add(0, 1.5 + Math.sin(time * 0.07 + i * 2) * 0.06 - (front ? 0 : 0.12 * i), 0)
                    .add(right.scale((0.95 + i * 0.42) * out * (inTheWay ? 1.3 : 1)))
                    .add(ahead.scale((front ? 0.35 : 0.1 - i * 0.12) * out));
            float size = (front ? 0.36F : 0.27F) * out;
            Vec3 face = canvas.eye().subtract(at).multiply(1, 0, 1).normalize();
            Vec3 across = new Vec3(face.z, 0, -face.x).scale(size * 0.67), up = new Vec3(0, size, 0);
            if (front) {
                canvas.sprite(at, size * 3.2F, Canvas.colour(TARNISH, 0.28F * grown));
            }
            canvas.picture(mine && !hidden ? face(status(3 + i)) : BACK, at, across, up,
                    Canvas.colour(0xFFFFFF, grown), false);
        }
        for (int i = 0; i < 9; i++) {
            double wave = Math.sin(time * 0.12 - i * 0.6);
            Vec3 at = feet.add(ahead.scale(-(0.45 + i * 0.28) * out))
                    .add(right.scale(wave * 0.12 * i)).add(0, 0.55 - i * 0.045 + wave * 0.06, 0);
            float size = (0.17F - i * 0.011F) * out;
            Vec3 across = right.scale(size * 0.67), up = ahead.scale(size).add(0, wave * size * 0.3, 0);
            canvas.picture(BACK, at, across, up, Canvas.colour(0xFFFFFF, grown * (1 - i / 10F)), false);
        }
    }

    @Override
    protected void formHud(GuiGraphics graphics, LocalPlayer player, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (Cutscene.filming()) {
            return;
        }
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        float now = SpellClock.now();
        float since = sinceStatus(partial);
        boolean hidden = status(6) != 0;
        int x = w - 50, y = h - 98;
        for (int i = FoolsDeck.HAND - 1; i >= 0; i--) {
            ResourceLocation texture = hidden ? BACK : face(status(3 + i));
            if (i == 0) {
                graphics.fill(x - 2, y - 2, x + 42, y + 62, 0xFFC8A048);
                card(graphics, texture, x, y, 40, 60);
            } else {
                card(graphics, texture, x - i * 30, y + 18, 28, 42);
            }
        }
        for (int i = 0; i < FoolsDeck.MOST_FATE; i++) {
            int px = x - 58 + i * 10, py = y + 66;
            graphics.fill(px, py, px + 8, py + 4, i < status(2) ? 0xFFE8C060 : 0x60403028);
        }
        int front = status(3);
        if (!hidden && front >= 0 && holds(player)) {
            String id = Card.values()[front].id();
            right(graphics, Component.translatable("card.atherium." + id), w - 8, y - 22, IVORY);
            right(graphics, Component.translatable("card.atherium." + id + ".line"), w - 8, y - 12, 0xB0A890);
        }
        if (status(17) >= 0) {
            right(graphics, Component.translatable("hud.atherium.deck.next"), x - 108, y + 36, IVORY);
            for (int i = 0; i < 3 && status(17 + i) >= 0; i++) {
                card(graphics, face(status(17 + i)), x - 104 + i * 14, y + 26, 16, 24);
            }
        }
        float journey = status(15) - since;
        if (journey > 0) {
            right(graphics, Component.translatable("hud.atherium.deck.journey", (int) Math.ceil(journey / 20)), w - 8,
                    y - 34, TARNISH);
        } else if (status(16) > 0) {
            String[] flags = {"doubled", "fizzles", "twice"};
            right(graphics, Component.translatable("hud.atherium.deck." + flags[status(16) - 1]), w - 8, y - 34,
                    status(16) == 2 ? 0x909090 : TARNISH);
        }
        if (status(7) > 0) {
            choice(graphics, w, h);
        }
        if (reading != null && now - readingAt < 50) {
            graphics.drawCenteredString(mc.font, Component.translatable("hud.atherium.deck.reading",
                    Component.translatable("hud.atherium.deck." + reading.id())), w / 2, h / 2 - 48, TARNISH);
        }
        if (now > fortuneAt && now - fortuneAt < 50) {
            String[] names = {"journey_won", "jackpot", "fall"};
            graphics.drawCenteredString(mc.font, Component.translatable("hud.atherium.deck." + names[fortune]), w / 2,
                    h / 2 - 36, fortune == 2 ? CRIMSON : TARNISH);
        }
    }

    private void choice(GuiGraphics graphics, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        int n = offered(), picked = status(8);
        cursor = Math.min(cursor, Math.max(0, n - 1));
        int left = w / 2 - n * 23, y = h / 2 + 8;
        for (int i = 0; i < n; i++) {
            boolean taken = (picked & 1 << i) != 0;
            int x = left + i * 46 + 3, lift = i == cursor ? -6 : 0;
            if (i == cursor || taken) {
                graphics.fill(x - 2, y - 2 + lift, x + 42, y + 62 + lift, taken ? 0xFFC02840 : 0xFFE8C060);
            }
            card(graphics, face(status(9 + i)), x, y + lift, 40, 60);
        }
        if (n > 0 && status(9 + cursor) >= 0) {
            String id = Card.values()[status(9 + cursor)].id();
            graphics.drawCenteredString(mc.font, Component.translatable("card.atherium." + id), w / 2, y + 68, IVORY);
            graphics.drawCenteredString(mc.font, Component.translatable("card.atherium." + id + ".line"), w / 2,
                    y + 78, 0xB0A890);
        }
        graphics.drawCenteredString(mc.font, Component.translatable("hud.atherium.deck.choose",
                status(7) - Integer.bitCount(picked)), w / 2, y - 18, TARNISH);
    }

    private abstract static class Once implements Effect {
        final float start = SpellClock.now();
        private final float length;

        Once(float length) {
            this.length = length;
        }

        @Override
        public boolean finished(float time) {
            return time - start > length;
        }
    }

    private static final class Drawn extends Once {
        private final Vec3 from;
        private final float yaw;
        private final Card card;
        private final boolean reversed;

        Drawn(Vec3 eye, float yaw, Card card, boolean reversed) {
            super(18);
            this.from = eye;
            this.yaw = yaw;
            this.card = card;
            this.reversed = reversed;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start, k = Xform.out(Math.min(1, age / 8));
            float burn = Xform.ramp(age, 8, 18);
            Vec3 at = from.add(Vec3.directionFromRotation(0, yaw).scale(0.6 + k * 1.4)).add(0, 0.35 * k, 0);
            float size = 0.5F;
            Vec3 across = across(canvas, at, size * 0.67F);
            Vec3 up = new Vec3(0, reversed ? -size : size, 0);
            canvas.picture(picture(card.id()), at, across, up, Canvas.colour(0xFFFFFF, 1 - burn), false);
            canvas.sprite(at, size * 3, Canvas.colour(reversed ? CRIMSON : TARNISH, 0.5F * (1 - burn)));
            if (burn > 0) {
                Random random = new Random(card.ordinal() * 31L);
                for (int i = 0; i < 24; i++) {
                    double side = random.nextDouble() * 2 - 1;
                    double rise = -size + 2 * size * burn + random.nextDouble() * burn * 0.9;
                    Vec3 ember = at.add(across.scale(side)).add(0, rise, 0);
                    canvas.sprite(ember, 0.11F * (1 - burn) + 0.03F,
                            Canvas.colour(i % 3 == 0 ? PALE : 0xFF7028, 1 - burn * 0.7F));
                }
            }
        }
    }

    private static final class Play extends Once {
        private final Card card;
        private final boolean reversed;
        private final int caster;
        private final Vec3 at;
        private final float yaw, length;
        private final int[] on;
        private boolean landed;

        Play(Cue cue, Card card, boolean reversed) {
            super(Math.max(20, cue.duration()) + 8);
            this.card = card;
            this.reversed = reversed;
            this.caster = cue.caster();
            this.at = cue.origin();
            this.yaw = cue.yaw();
            this.length = Math.max(20, cue.duration());
            this.on = cue.entities().clone();
        }

        private static void heart(Canvas canvas, Vec3 at, float size, float alpha) {
            Vec3 side = across(canvas, at, size);
            Vec3 point = at.add(0, -size, 0);
            for (int s : new int[]{-1, 1}) {
                Vec3 lobe = at.add(side.scale(s * 0.9)).add(0, size * 0.35, 0);
                canvas.beam(point, lobe, size * 0.35F, Canvas.colour(0xFF5080, alpha));
                canvas.beam(lobe, at, size * 0.35F, Canvas.colour(0xFF5080, alpha));
            }
        }

        private static void lion(Canvas canvas, Vec3 at, float big, float shut, float alpha) {
            Vec3 side = across(canvas, at, 1);
            int gold = 0xFFB038;
            for (int i = 0; i < 18; i++) {
                double a = i * Math.PI / 9;
                Vec3 way = side.scale(Math.cos(a)).add(0, Math.sin(a), 0);
                double reach = i % 2 == 0 ? 2.0 : 1.6;
                canvas.beam(at.add(way.scale(1.05 * big)), at.add(way.scale(reach * big)), 0.24F * big,
                        Canvas.colour(gold, alpha * 0.8F));
            }
            double gape = (1 - shut) * 0.75 + 0.1;
            for (int jaw : new int[]{-1, 1}) {
                for (int i = 0; i < 5; i++) {
                    double x = (i - 2) * 0.32;
                    Vec3 root = at.add(side.scale(x * big)).add(0, jaw * (gape + 0.45 - Math.abs(x) * 0.2) * big, 0);
                    canvas.beam(root, root.add(0, -jaw * 0.45 * big, 0), 0.14F * big, Canvas.colour(PALE, alpha));
                }
                canvas.sprite(at.add(side.scale(jaw * 0.55 * big)).add(0, 0.8 * big, 0), 0.4F * big,
                        Canvas.colour(0xFFF0A0, alpha));
            }
        }

        private static void chain(Canvas canvas, Vec3 a, Vec3 b, float age, float alpha) {
            double length = a.distanceTo(b);
            int links = (int) Math.max(2, length / 0.35);
            for (int i = 0; i < links; i++) {
                double k = (i + 0.15) / links, m = (i + 0.85) / links;
                Vec3 sag = new Vec3(0, -Math.sin(k * Math.PI) * 0.4, 0);
                canvas.beam(a.lerp(b, k).add(sag), a.lerp(b, m).add(sag), i % 2 == 0 ? 0.18F : 0.09F,
                        Canvas.colour(i % 2 == 0 ? 0xB02030 : 0x702028, alpha));
            }
        }

        @Override
        public void tick(ClientLevel level, float time) {
            if (!landed && time - start >= 12) {
                landed = true;
                switch (card) {
                    case TOWER -> {
                        ScreenFx.shake(at, reversed ? 2 : 1);
                        ScreenFx.flash(at, 0xE0B080, 0.3F);
                    }
                    case SUN -> ScreenFx.flash(at, 0xFFE8A0, reversed ? 0.45F : 0.25F);
                    case JUDGEMENT -> ScreenFx.flash(at, PALE, 0.5F);
                    case DEATH -> ScreenFx.shake(at, 0.7F);
                    default -> {
                    }
                }
            }
        }

        private List<Vec3> targets(float partial) {
            ClientLevel level = Minecraft.getInstance().level;
            List<Vec3> found = new ArrayList<>();
            for (int id : on) {
                Entity e = level.getEntity(id);
                if (e != null && e.isAlive()) {
                    found.add(e.getPosition(partial).add(0, e.getBbHeight() / 2, 0));
                }
            }
            return found;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            ClientLevel level = Minecraft.getInstance().level;
            float age = time - start;
            float fade = Math.min(Xform.ramp(age, 0, 5), 1 - Xform.ramp(age, length, length + 8));
            Entity owner = level.getEntity(caster);
            Vec3 self = owner == null ? at : owner.getPosition(partial);
            boolean within = owner != null && owner == Minecraft.getInstance().getCameraEntity()
                    && Minecraft.getInstance().options.getCameraType().isFirstPerson();
            switch (card) {
                case MAGICIAN -> {
                    Vec3 top = self.add(0, 2.7, 0);
                    Vec3 side = across(canvas, top, 1);
                    Vec3 last = null;
                    for (int i = 0; i <= 40; i++) {
                        double a = i * Math.PI / 20 + age * 0.15;
                        Vec3 p = top.add(side.scale(Math.sin(a) * 0.8)).add(0, Math.sin(a * 2) * 0.22, 0);
                        if (last != null) {
                            canvas.beam(last, p, 0.09F, Canvas.colour(i % 2 == 0 ? CRIMSON : PALE, fade));
                        }
                        last = p;
                    }
                }
                case PRIESTESS -> {
                    float k = Xform.out(Math.min(1, age / 24));
                    canvas.groundRing(level, self, 2 + 24 * k, 1.2F, 0.7F, 0xC0D0FF, 1 - k);
                    canvas.sprite(self.add(0, 2.8, 0), 1.6F * fade, Canvas.colour(0xC0D0FF, fade));
                }
                case EMPRESS -> {
                    canvas.projectedSeal(level, Canvas.CIRCLE_INNER, at, 5, age * 0.01F, 0x184818, 0x70E070,
                            0.7F * fade);
                    float grow = Xform.out(Xform.ramp(age, 0, 10));
                    for (Vec3 foe : targets(partial)) {
                        Vec3 foot = foe.add(0, -foe.y + Math.floor(foe.y), 0);
                        for (int v = 0; v < 3; v++) {
                            Vec3 last = null;
                            for (int i = 0; i <= 12; i++) {
                                double a = i * 0.55 + v * 2.1;
                                double r = 0.75 - i * 0.02;
                                Vec3 p = foot.add(Math.cos(a) * r, i * 0.17 * grow, Math.sin(a) * r);
                                if (last != null) {
                                    canvas.beam(last, p, 0.16F - i * 0.008F, Canvas.colour(0x40B048, fade));
                                }
                                last = p;
                            }
                        }
                    }
                }
                case EMPEROR -> {
                    Vec3 ahead = Vec3.directionFromRotation(0, owner instanceof Player p ? p.yBodyRot : yaw);
                    Vec3 side = new Vec3(-ahead.z, 0, ahead.x);
                    Vec3 back = self.subtract(ahead.scale(0.55));
                    float up = Xform.out(Xform.ramp(age, 0, 8));
                    for (int s : new int[]{-1, 1}) {
                        block(canvas, back.add(side.scale(0.62 * s)).add(0, 0.55 * up, 0), 0.18, 0.55 * up, 0x8A8078, fade);
                        block(canvas, back.add(side.scale(0.62 * s)).add(0, 1.8 * up, 0), 0.14, 0.7 * up, 0x9A9088, fade);
                        canvas.sprite(back.add(side.scale(0.62 * s)).add(0, 2.6 * up, 0), 0.5F,
                                Canvas.colour(TARNISH, fade));
                    }
                    canvas.beam(back.add(side.scale(-0.62)).add(0, 2.3 * up, 0),
                            back.add(side.scale(0.62)).add(0, 2.3 * up, 0), 0.22F, Canvas.colour(TARNISH, fade));
                    canvas.groundRing(level, self, 1.4F, 0.25F, 0.5F, TARNISH, fade);
                    if (reversed) {
                        float pulse = age % 10 / 10;
                        canvas.groundRing(level, self, 1 + 4 * pulse, 0.5F, 0.8F, CRIMSON, (1 - pulse) * fade);
                    }
                }
                case HIEROPHANT -> {
                    for (int i = 0; i < 6; i++) {
                        double a = i * Math.PI / 3 + age * 0.04;
                        Vec3 p = self.add(Math.cos(a) * 1.1, 0, Math.sin(a) * 1.1);
                        canvas.beam(p, p.add(0, within ? 0.5 : 2.6, 0), 0.09F, Canvas.colour(TARNISH, 0.5F * fade));
                    }
                    canvas.hoop(self.add(0, 2.4, 0), new Vec3(0, 1, 0), 0.55F, 0.09F, age * 0.05F, 0x604800, 0xFFE080,
                            fade);
                }
                case LOVERS -> {
                    List<Vec3> two = targets(partial);
                    if (two.size() == 2) {
                        Vec3 last = null;
                        for (int i = 0; i <= 16; i++) {
                            double k = i / 16.0;
                            Vec3 p = two.get(0).lerp(two.get(1), k)
                                    .add(0, Math.sin(k * Math.PI) * 0.6 + Math.sin(k * 12 - age * 0.3) * 0.08, 0);
                            if (last != null) {
                                canvas.beam(last, p, 0.1F, Canvas.colour(0xFF5080, fade));
                            }
                            last = p;
                        }
                        two.forEach(p -> heart(canvas, p.add(0, 1.2, 0), 0.28F, fade));
                    }
                }
                case CHARIOT -> {
                    if (owner != null) {
                        Vec3 back = owner.getPosition(partial).subtract(owner.getDeltaMovement().scale(4));
                        for (int i = 0; i < 4; i++) {
                            double h = 0.3 + i * 0.45;
                            canvas.beam(back.add(0, h, 0), self.add(0, h, 0), 0.22F,
                                    Canvas.colour(i % 2 == 0 ? TARNISH : CRIMSON, fade * 0.8F));
                        }
                        if (!within) {
                            canvas.sprite(self.add(0, 1, 0), 2.2F, Canvas.colour(TARNISH, 0.45F * fade));
                        }
                    }
                }
                case STRENGTH -> {
                    Vec3 bite = targets(partial).stream().findFirst().orElse(at);
                    float big = length > 60 ? 0 : reversed ? 1.5F : 1;
                    if (big > 0) {
                        lion(canvas, bite, big, Xform.ramp(age, 2, 9), fade);
                    } else if (owner != null) {
                        double a = age * 0.12;
                        lion(canvas, self.add(Math.cos(a) * 2.6, 0.9, Math.sin(a) * 2.6), 0.6F, 0.2F, fade);
                    }
                }
                case HERMIT -> {
                    Vec3 lamp = self.add(0, 2.5 + Math.sin(age * 0.1) * 0.1, 0);
                    canvas.sprite(lamp, 1.1F, Canvas.colour(0xFFE0A0, 0.6F * fade * Math.max(0, 1 - age / 30)));
                    canvas.sprite(lamp, 0.35F, Canvas.colour(PALE, fade * Math.max(0, 1 - age / 30)));
                    canvas.groundRing(level, self, 0.6F + age % 20 / 20, 0.12F, 0.3F, 0x808890, 0.35F * fade);
                }
                case WHEEL -> {
                    Vec3 middle = self.add(0, 3.2, 0);
                    Vec3 side = across(canvas, middle, 1);
                    float turn = age * 0.5F * (1 - Xform.ramp(age, 8, 26) * 0.9F);
                    Vec3 last = null;
                    for (int i = 0; i <= 24; i++) {
                        double a = i * Math.PI / 12 + turn;
                        Vec3 p = middle.add(side.scale(Math.cos(a))).add(0, Math.sin(a), 0);
                        if (last != null) {
                            canvas.beam(last, p, 0.11F, Canvas.colour(TARNISH, fade));
                        }
                        if (i % 3 == 0) {
                            canvas.beam(middle, p, 0.06F, Canvas.colour(i % 6 == 0 ? CRIMSON : PALE, fade));
                        }
                        last = p;
                    }
                }
                case JUSTICE -> {
                    Vec3 high = self.add(0, 3, 0);
                    Vec3 side = across(canvas, high, 0.9F);
                    canvas.beam(high.subtract(side), high.add(side), 0.1F, Canvas.colour(TARNISH, fade));
                    canvas.beam(high.add(0, 0.5, 0), high.add(0, -0.3, 0), 0.1F, Canvas.colour(TARNISH, fade));
                    for (int s : new int[]{-1, 1}) {
                        Vec3 end = high.add(side.scale(s));
                        canvas.ring(end.add(0, -0.6, 0), 0.32F, 0.06F, TARNISH, fade);
                        canvas.beam(end, end.add(0, -0.6, 0), 0.04F, Canvas.colour(PALE, fade));
                    }
                    for (Vec3 foe : targets(partial)) {
                        canvas.beam(high, high.lerp(foe, Xform.ramp(age, 4, 9)), 0.14F, Canvas.colour(PALE, fade));
                    }
                }
                case HANGED_MAN -> {
                    for (Vec3 foe : targets(partial)) {
                        canvas.beam(foe.add(0, 0.8, 0), foe.add(0, 7, 0), 0.07F, Canvas.colour(0xD0B070, fade));
                        canvas.hoop(foe.add(0, 0.7, 0), new Vec3(0, 1, 0), 0.4F, 0.07F, age * 0.05F, 0x503810,
                                0xE8C880, fade);
                    }
                    canvas.projectedSeal(level, Canvas.CIRCLE_INNER, at, reversed ? 7 : 4, -age * 0.01F, 0x281858,
                            0x9878E0, 0.5F * fade);
                }
                case DEATH -> {
                    float sweep = Xform.ramp(age, 4, 12);
                    Vec3 side = across(canvas, at, 1);
                    Vec3 last = null;
                    for (int i = 0; i <= 20; i++) {
                        double k = i / 20.0;
                        if (k > sweep) {
                            break;
                        }
                        double a = Math.PI * (0.9 - k * 1.1);
                        Vec3 p = at.add(side.scale(Math.cos(a) * 2.2)).add(0, Math.sin(a) * 1.6 - 0.4, 0);
                        if (last != null) {
                            float thick = (float) Math.sin(k * Math.PI) * 0.55F + 0.05F;
                            canvas.beam(last, p, thick, Canvas.colour(0x9040C0, fade));
                            canvas.beam(last, p, thick * 0.3F, Canvas.colour(PALE, fade));
                        }
                        last = p;
                    }
                }
                case TEMPERANCE -> {
                    Vec3 about = within ? self.add(Vec3.directionFromRotation(0, owner.getYRot()).scale(3))
                            : self;
                    for (int s = 0; s < 2; s++) {
                        Vec3 last = null;
                        for (int i = 0; i <= 20; i++) {
                            double a = i * 0.45 + age * 0.3 + s * Math.PI, r = 1.4 * (1 - i / 22.0);
                            Vec3 p = about.add(Math.cos(a) * r, 2.6 - i * 0.09, Math.sin(a) * r);
                            if (last != null) {
                                canvas.beam(last, p, 0.1F, Canvas.colour(s == 0 ? 0x50A0FF : CRIMSON,
                                        fade * (i / 20F)));
                            }
                            last = p;
                        }
                    }
                }
                case DEVIL -> {
                    List<Vec3> bound = targets(partial);
                    for (int i = 0; i < bound.size(); i++) {
                        chain(canvas, bound.get(i), bound.get((i + 1) % bound.size()), age, fade);
                        if (reversed && owner != null) {
                            double k = (age * 0.08 + i * 0.3) % 1;
                            Vec3 p = bound.get(i).lerp(self.add(0, 1, 0), k);
                            canvas.sprite(p, 0.35F, Canvas.colour(0xFF3040, fade));
                        }
                    }
                }
                case TOWER -> tower(canvas, level, age);
                case STAR -> {
                    Vec3 high = self.add(0, 3.1, 0);
                    Vec3 side = across(canvas, high, 1);
                    float shine = Math.max(0, 1 - age / 60);
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4;
                        double reach = i % 2 == 0 ? 1.1 : 0.55;
                        canvas.beam(high, high.add(side.scale(Math.cos(a) * reach)).add(0, Math.sin(a) * reach, 0),
                                0.14F, Canvas.colour(PALE, shine * fade));
                    }
                    canvas.sprite(high, 1.5F, Canvas.colour(0x90C8FF, shine * fade));
                    for (int i = 0; i < 12; i++) {
                        double k = (age * 0.03 + i / 12.0) % 1, a = i * 2.4;
                        canvas.sprite(self.add(Math.cos(a) * 0.9, 2.6 - k * 2.4, Math.sin(a) * 0.9), 0.14F,
                                Canvas.colour(0xB0E0FF, fade * (float) (1 - k)));
                    }
                }
                case MOON -> {
                    Vec3 high = at.add(0, 6, 0);
                    Vec3 side = across(canvas, high, 1);
                    Vec3 last = null;
                    for (int i = 0; i <= 24; i++) {
                        double a = Math.PI * 0.5 + i / 24.0 * Math.PI;
                        Vec3 p = high.add(side.scale(Math.cos(a) * 1.8)).add(0, Math.sin(a) * 1.8, 0);
                        if (last != null) {
                            float thick = (float) Math.sin(i / 24.0 * Math.PI) * 0.7F + 0.05F;
                            canvas.beam(last, p, thick, Canvas.colour(0xC8C0FF, fade));
                        }
                        last = p;
                    }
                    canvas.sprite(high, 7, Canvas.colour(0x6050C0, 0.3F * fade));
                    for (Vec3 foe : targets(partial)) {
                        canvas.sprite(foe.add(Math.cos(age * 0.2) * 0.4, 1.2, Math.sin(age * 0.2) * 0.4), 0.3F,
                                Canvas.colour(0xC8A0FF, fade));
                    }
                }
                case SUN -> {
                    float gather = Xform.ramp(age, 0, 8), burst = Xform.ramp(age, 8, 20);
                    Vec3 heart = at.add(0, 1, 0);
                    float size = reversed ? 2 : 1.3F;
                    if (age < 8) {
                        canvas.sprite(heart.add(0, 4 * (1 - gather), 0), size * 2 * gather, Canvas.colour(0xFFD040, 1));
                    } else {
                        float left = 1 - burst;
                        canvas.sphere(heart, 0.4F + 5.5F * Xform.out(burst), Canvas.colour(0xFFF0C0, 0.18F * left),
                                Canvas.colour(0xFFA020, 0.4F * left));
                        for (int i = 0; i < 16; i++) {
                            double a = i * Math.PI / 8;
                            Vec3 ray = new Vec3(Math.cos(a), 0.2 + 0.5 * (i % 3), Math.sin(a)).normalize();
                            canvas.beam(heart, heart.add(ray.scale(8 * Xform.out(burst))), size * 0.3F * left,
                                    Canvas.colour(0xFFE070, left));
                        }
                        canvas.groundRing(level, at, 6 * Xform.out(burst), 1, 1.4F, 0xFFC040, left);
                    }
                }
                case JUDGEMENT -> {
                    float call = Xform.ramp(age, 0, 14), struck = Xform.ramp(age, 14, 34);
                    canvas.seal(Canvas.CIRCLE_OUTER, at.add(0, 10, 0), 6 * Xform.out(call), age * 0.02F, 0x605018, PALE,
                            0.8F * (1 - struck));
                    for (Vec3 foe : targets(partial)) {
                        Vec3 sky = foe.add(0, 10, 0);
                        if (age < 14) {
                            canvas.beam(sky, sky.lerp(foe, call * 0.4), 0.06F, Canvas.colour(PALE, call));
                        } else {
                            canvas.beam(sky, foe.add(0, -1, 0), 1.3F * (1 - struck), Canvas.colour(TARNISH, 1 - struck));
                            canvas.beam(sky, foe.add(0, -1, 0), 0.5F * (1 - struck), Canvas.colour(0xFFFFFF, 1 - struck));
                        }
                    }
                }
            }
        }

        private void tower(Canvas canvas, ClientLevel level, float age) {
            float radius = reversed ? 5 : 3;
            canvas.groundRing(level, at, radius, 0.4F, 0.6F, CRIMSON, Math.min(1, age / 4) * (1 - Xform.ramp(age, 12, 18)));
            Random random = new Random(Double.doubleToLongBits(at.x + at.z * 31));
            int count = reversed ? 60 : 26;
            for (int i = 0; i < count; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * radius;
                double delay = random.nextDouble() * 5 + (reversed ? i * 0.06 : 0);
                double drop = Math.max(0, 1 - (age - delay) / 8);
                if (age < delay) {
                    continue;
                }
                double size = 0.25 + random.nextDouble() * 0.3;
                Vec3 p = at.add(Math.cos(a) * r, size + drop * drop * 12, Math.sin(a) * r);
                block(canvas, p, size, size, i % 4 == 0 ? 0x6A5A50 : 0x8A7E72,
                        1 - Xform.ramp(age, 24, 34));
            }
            float quake = Xform.ramp(age, 12, 30);
            if (age >= 12) {
                canvas.groundRing(level, at, radius * (1 + quake), 1.4F, 1.6F, 0xD0A070, 1 - quake);
            }
        }
    }

    private static final class Flicked extends Once {
        private final Vec3 from;
        private final List<Vec3> to;

        Flicked(Vec3 from, List<Vec3> to) {
            super(10);
            this.from = from.add(0, -0.25, 0);
            this.to = to;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start;
            double k = Math.min(1, age / 4);
            for (int i = 0; i < to.size(); i++) {
                Vec3 end = to.get(i);
                Vec3 p = from.lerp(end, k);
                Vec3 way = end.subtract(from).normalize();
                Vec3 side = way.cross(new Vec3(0, 1, 0)).normalize();
                double spin = age * 1.4 + i;
                if (age < 4) {
                    canvas.picture(BACK, p, side.scale(Math.cos(spin) * 0.11), way.scale(0.17), Canvas.colour(0xFFFFFF, 1),
                            false);
                    canvas.beam(from.lerp(end, Math.max(0, k - 0.3)), p, 0.07F, Canvas.colour(PALE, 0.7F));
                } else {
                    float fade = 1 - (age - 4) / 6;
                    canvas.ring(end, 0.6F * (1 - fade) + 0.1F, 0.12F, PALE, fade);
                }
            }
        }
    }

    private static final class Ring extends Once {
        private final Vec3 at;
        private final float reach;
        private final int colour, lasts;

        Ring(Vec3 at, float reach, int colour, int lasts) {
            super(lasts);
            this.at = at;
            this.reach = reach;
            this.colour = colour;
            this.lasts = lasts;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float k = (time - start) / lasts;
            canvas.groundRing(Minecraft.getInstance().level, at, reach * Xform.out(k) + 0.1F, 0.8F, 1.2F, colour, 1 - k);
        }
    }

    private static final class Shuffled extends Once {
        private final int caster;

        Shuffled(int caster) {
            super(16);
            this.caster = caster;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            Entity owner = Minecraft.getInstance().level.getEntity(caster);
            if (owner == null) {
                return;
            }
            float age = time - start, fade = 1 - Xform.ramp(age, 10, 16);
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6 + age * 0.45;
                Vec3 p = owner.getPosition(partial).add(Math.cos(a) * 1.1, 0.9 + Math.sin(i * 1.7 + age * 0.3) * 0.25,
                        Math.sin(a) * 1.1);
                Vec3 side = new Vec3(-Math.sin(a), 0, Math.cos(a));
                canvas.picture(BACK, p, side.scale(0.1), new Vec3(0, 0.15, 0), Canvas.colour(0xFFFFFF, fade), false);
            }
        }
    }

    private static final class Ribbon extends Once {
        private final Vec3 at;
        private final float yaw;

        Ribbon(Vec3 at, float yaw) {
            super(12);
            this.at = at;
            this.yaw = yaw;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float k = (time - start) / 12;
            Vec3 ahead = Vec3.directionFromRotation(0, yaw), side = new Vec3(-ahead.z, 0, ahead.x);
            canvas.picture(BACK, at.add(0, -0.05 - k * 0.4, 0), side.scale(0.6), ahead.scale(0.9),
                    Canvas.colour(0xFFFFFF, 1 - k), false);
        }
    }

    private static final class Coin extends Once {
        private final int caster;
        private final boolean heads;

        Coin(int caster, boolean heads) {
            super(32);
            this.caster = caster;
            this.heads = heads;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            Entity owner = Minecraft.getInstance().level.getEntity(caster);
            if (owner == null) {
                return;
            }
            float age = time - start, fade = 1 - Xform.ramp(age, 26, 32);
            float fly = Math.min(1, age / 18);
            boolean within = owner == Minecraft.getInstance().getCameraEntity()
                    && Minecraft.getInstance().options.getCameraType().isFirstPerson();
            Vec3 at = within ? owner.getEyePosition(partial).add(owner.getViewVector(partial).scale(2.6))
                    .add(0, Math.sin(fly * Math.PI) * 0.7, 0)
                    : owner.getPosition(partial).add(0, 2.4 + Math.sin(fly * Math.PI) * 1.2, 0);
            double spin = age < 18 ? age * 1.1 : 0;
            Vec3 side = across(canvas, at, 0.3F);
            int colour = age < 18 || heads ? 0xFFD050 : 0x787068;
            Vec3 last = null;
            for (int i = 0; i <= 20; i++) {
                double a = i * Math.PI / 10;
                Vec3 p = at.add(side.scale(Math.cos(a))).add(0, Math.sin(a) * 0.3 * Math.abs(Math.cos(spin)), 0);
                if (last != null) {
                    canvas.beam(last, p, 0.09F, Canvas.colour(colour, fade));
                }
                last = p;
            }
            canvas.sprite(at, 0.6F, Canvas.colour(colour, fade * (age >= 18 && heads ? 1 : 0.4F)));
        }
    }

    private static final class Fool extends Once {
        private final Vec3 at;
        private final float yaw;
        private final int fortune;

        Fool(Vec3 at, float yaw, int fortune) {
            super(44);
            this.at = at;
            this.yaw = yaw;
            this.fortune = fortune;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start, fade = 1 - Xform.ramp(age, 34, 44);
            Vec3 ahead = Vec3.directionFromRotation(0, yaw);
            Vec3 card = at.add(ahead.scale(2.6)).add(0, 2.3, 0);
            standing(canvas, BLANK, card, 0.65F * Xform.out(Math.min(1, age / 8)), fade);
            float open = Xform.out(Xform.ramp(age, 2, 20));
            Vec3 side = new Vec3(-ahead.z, 0, ahead.x);
            Random random = new Random(91);
            Vec3 last = null;
            for (int i = -7; i <= 7; i++) {
                Vec3 p = at.add(ahead.scale(0.5 + random.nextDouble() * 0.4)).add(side.scale(i * 0.4)).add(0, 0.03, 0);
                if (last != null) {
                    canvas.beam(last, p, 0.14F * open, Canvas.colour(PALE, fade));
                    canvas.beam(last, last.add(0, -2.5 * open, 0), 0.05F, Canvas.colour(0x8090B0, fade * 0.6F));
                }
                last = p;
            }
            if (age >= 20) {
                float k = Xform.ramp(age, 20, 40);
                int colour = fortune == 0 ? 0x90D0FF : fortune == 1 ? 0xFFD850 : 0xD02030;
                canvas.sphere(at.add(0, 1, 0), 0.3F + 4 * Xform.out(k), Canvas.colour(colour, 0),
                        Canvas.colour(colour, 0.55F * (1 - k)));
                canvas.groundRing(Minecraft.getInstance().level, at, 5 * Xform.out(k) + 0.1F, 1, 1.4F, colour, 1 - k);
                if (fortune == 1) {
                    for (int i = 0; i < 40; i++) {
                        double a = i * 2.4, r = 0.5 + i % 5 * 0.4, fall = (age - 20) * 0.12 + i % 7 * 0.3;
                        canvas.sprite(at.add(Math.cos(a) * r, 4.5 - fall, Math.sin(a) * r), 0.18F,
                                Canvas.colour(0xFFD850, 1 - k));
                    }
                }
            }
        }
    }

    private static final class World implements Effect {
        private final float start = SpellClock.now();
        private final Vec3 centre;

        World(Vec3 centre) {
            this.centre = centre;
        }

        @Override
        public boolean finished(float time) {
            return time - start > FoolsDeck.CUTSCENE + 20 * FoolsDeck.WORLD_GAP + 40;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            ClientLevel level = Minecraft.getInstance().level;
            float age = time - start;
            float in = Xform.ramp(age, 0, 30);
            var player = Minecraft.getInstance().player;
            float within = (float) Math.clamp((44 - player.position().distanceTo(centre)) / 8, 0, 1);
            canvas.sky(0x604018, 0xF0C060, 0x302008, 0.85F * in * within);
            canvas.wash(0xF0B030, 0.1F * in * within);
            int played = (int) Math.max(0, (age - FoolsDeck.CUTSCENE) / FoolsDeck.WORLD_GAP) + 1;
            Card[] cards = Card.values();
            for (int i = 0; i < cards.length; i++) {
                float out = Xform.out(Xform.ramp(age, 10 + i, 30 + i));
                if (out <= 0 || age > FoolsDeck.CUTSCENE && i < played - 1) {
                    continue;
                }
                double a = i * Math.PI * 2 / cards.length + age * 0.012;
                Vec3 p = centre.add(Math.cos(a) * 9 * out, 1.5 + 2.5 * out + Math.sin(age * 0.08 + i) * 0.2,
                        Math.sin(a) * 9 * out);
                standing(canvas, BACK, p, 0.75F, out);
                canvas.sprite(p, 2, Canvas.colour(TARNISH, 0.3F * out));
            }
            Vec3 high = centre.add(0, 14, 0);
            float wide = 9 * Xform.out(Xform.ramp(age, 20, 55));
            if (wide > 0.1F) {
                canvas.seal(Canvas.CIRCLE_OUTER, high, wide * 0.8F, age * 0.006F, 0x604808, 0xFFE090, 0.85F);
                for (int i = 0; i < 64; i++) {
                    double a = i * Math.PI / 32 + age * 0.004;
                    double r = wide + (i % 2 == 0 ? 0.6 : -0.3);
                    Vec3 leaf = high.add(Math.cos(a) * r, Math.sin(i * 1.3) * 0.2, Math.sin(a) * r);
                    Vec3 next = high.add(Math.cos(a + 0.16) * wide, 0, Math.sin(a + 0.16) * wide);
                    canvas.beam(leaf, next, 0.5F, Canvas.colour(i % 8 == 0 ? CRIMSON : 0xD8A830, 0.9F));
                }
                for (int i = 0; i < 4; i++) {
                    double a = i * Math.PI / 2 - age * 0.02;
                    Vec3 p = high.add(Math.cos(a) * wide * 1.3, 0, Math.sin(a) * wide * 1.3);
                    canvas.sprite(p, 3, Canvas.colour(PALE, 0.7F));
                }
            }
            canvas.groundRing(level, centre, wide * 1.6F + 0.1F, 0.6F, 0.9F, TARNISH, in * 0.8F);
        }
    }

    private static final class Shatter extends Once {
        private final Vec3 centre;

        Shatter(Vec3 centre) {
            super(30);
            this.centre = centre;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start, k = age / 30, fade = 1 - k;
            Random random = new Random(7);
            for (int i = 0; i < 80; i++) {
                double a = i * Math.PI / 40, speed = 0.3 + random.nextDouble() * 0.8;
                Vec3 from = centre.add(Math.cos(a) * 9, 14, Math.sin(a) * 9);
                Vec3 p = from.add(Math.cos(a) * speed * age * 0.5, -age * age * 0.012 * speed, Math.sin(a) * speed * age * 0.5);
                canvas.beam(p, p.add(0, 0.5 + random.nextDouble(), 0), 0.2F, Canvas.colour(i % 6 == 0 ? CRIMSON : TARNISH, fade));
            }
            canvas.beam(centre, centre.add(0, 30, 0), 5 * fade, Canvas.colour(TARNISH, 0.6F * fade));
            canvas.beam(centre, centre.add(0, 30, 0), 1.8F * fade, Canvas.colour(0xFFFFFF, fade));
            canvas.groundRing(Minecraft.getInstance().level, centre, 24 * Xform.out(k) + 0.1F, 2.4F, 2.5F, PALE, fade);
        }
    }
}
