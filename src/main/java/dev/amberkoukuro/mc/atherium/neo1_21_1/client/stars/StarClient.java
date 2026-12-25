package dev.amberkoukuro.mc.atherium.neo1_21_1.client.stars;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.stars.Figure;
import dev.amberkoukuro.mc.atherium.neo1_21_1.stars.StarAbility;
import dev.amberkoukuro.mc.atherium.neo1_21_1.stars.StarCartographer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static dev.amberkoukuro.mc.atherium.neo1_21_1.client.stars.StarArt.*;

public final class StarClient extends FormClient {
    public static final StarClient KIT = new StarClient();
    private static final String[] BEASTS = {"hunter", "scales", "serpent"};
    private final Map<Integer, List<Point>> skies = new HashMap<>();
    private final Map<Integer, Float> born = new HashMap<>();

    private StarClient() {
        super(StarCartographer.KIT, AZURE);
    }

    private static Cutscene.Script scene(Vec3 at, float yaw, int kind) {
        Vec3 ahead = Vec3.directionFromRotation(0, yaw);
        Vec3 sky = at.add(ahead.scale(6)).add(0, 15, 0);
        return Cutscene.Script.facing(yaw)
                .title(44, Component.translatable("hud.atherium.stars." + BEASTS[kind]), GOLD)
                .shot(14, at, 3, 1.5, 0.6, at.add(0, 2.5, 0)).lens(50)
                .shot(40, at, -12, 4, 2, sky).lens(82)
                .shot(StarCartographer.CUTSCENE - 2, at, -18, -2, 4, sky.subtract(0, 4, 0)).lens(72).tilt(-3);
    }

    private static void pip(GuiGraphics graphics, int x, int y, boolean lit) {
        int colour = lit ? 0xFFF4F8FF : 0x50809AC0;
        graphics.fill(x - 3, y, x + 4, y + 1, colour);
        graphics.fill(x, y - 3, x + 1, y + 4, colour);
        if (lit) {
            graphics.fill(x - 1, y - 1, x + 2, y + 2, colour);
        }
    }

    @Override
    protected void scene(Cue cue) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        int caster = cue.caster();
        switch (cue.name()) {
            case StarCartographer.STARS_CUE -> {
                List<Point> points = new ArrayList<>();
                for (int i = 0; i < cue.points().size(); i++) {
                    Point p = new Point(cue.entity(i * 3), cue.point(i), cue.entity(i * 3 + 1),
                            cue.entity(i * 3 + 2) == 1);
                    points.add(p);
                    born.putIfAbsent(caster * 10000 + p.id, SpellClock.now());
                }
                skies.put(caster, points);
            }
            case StarCartographer.DRAW_CUE -> effects.add(new Drawn(cue));
            case StarCartographer.SHOOT_CUE -> effects.add(new Comet(cue.origin(), cue.point(0)));
            case StarCartographer.ERASE_CUE -> effects.add(new Gone(cue.points(), cue.value() == 1));
            case StarCartographer.ORBIT_CUE -> effects.put("orbit", caster, new Orbit(caster, cue.duration()));
            case StarCartographer.CHART_CUE -> effects.put("chart", caster, new Chart(cue.origin(), cue.duration()));
            case StarCartographer.STEP_CUE -> {
                effects.add(new Comet(cue.origin().add(0, 1, 0), cue.point(0).add(0, 1, 0)));
                ScreenFx.shake(cue.point(0), 0.4F);
            }
            case StarCartographer.REDRAW_CUE -> effects.put("redraw", caster, new Overhead(caster, cue.duration()));
            case StarCartographer.FLARE_CUE -> {
                ScreenFx.flash(cue.origin(), WHITE, 0.6F);
                effects.add(new Flare(cue.origin(), 16));
            }
            case StarCartographer.CONSTELLATION_CUE -> {
                effects.put("figure", caster, new Sky(cue.origin(), cue.yaw(), cue.value()));
                root(caster, StarCartographer.CUTSCENE);
                Cutscene.play(cue, scene(cue.origin(), cue.yaw(), cue.value()), StarCartographer.CUTSCENE);
            }
            case StarCartographer.STRIKE_CUE -> effects.add(new Strike(cue.origin(), cue.value()));
            default -> {
            }
        }
    }

    @Override
    protected void ended(int caster) {
        skies.remove(caster);
    }

    @Override
    protected void forget() {
        skies.clear();
        born.clear();
    }

    @Override
    protected void formTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || !formed(player.getId()) || !player.getAbilities().flying || player.isCreative()) {
            return;
        }
        Vec3 from = player.position();
        var hit = mc.level.clip(new ClipContext(from, from.add(0, -24, 0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.ANY, player));
        double height = hit.getType() == HitResult.Type.MISS ? 24 : from.y - hit.getLocation().y;
        Vec3 v = player.getDeltaMovement();
        if (height > 4.2) {
            player.setDeltaMovement(v.x, Math.min(v.y, -Math.min(0.25, (height - 4) * 0.12)), v.z);
        } else if (height > 3.8 && v.y > 0) {
            player.setDeltaMovement(v.x, 0, v.z);
        }
    }

    @Override
    public void draw(Canvas canvas, float time, float partial) {
        super.draw(canvas, time, partial);
        Minecraft mc = Minecraft.getInstance();
        skies.forEach((caster, points) -> {
            boolean mine = mc.player != null && caster == mc.player.getId();
            List<Vec3> at = new ArrayList<>(), pinned = new ArrayList<>();
            for (Point p : points) {
                Vec3 where = p.shown(time, partial);
                at.add(where);
                float grown = Xform.out(Math.min(1, (time - born.getOrDefault(caster * 10000 + p.id, 0F)) / 6));
                float far = (float) canvas.eye().distanceTo(where);
                float size = Math.max(p.fixed ? 0.7F : 0.42F, far * (p.fixed ? 0.035F : 0.022F)) * grown;
                StarArt.star(canvas, where, size, time * (p.fixed ? 0.02F : 0.05F) + p.id, p.fixed ? GOLD : AZURE, 1);
                if (p.fixed) {
                    canvas.hoop(where, new Vec3(0, 1, 0), size * 1.6F, 0.06F, time * 0.06F, 0, GOLD, 0.7F);
                }
            }
            if (mine && at.size() >= 2) {
                List<Vec3> ring = Figure.ordered(at);
                int colour = Figure.even(at) ? GOLD : AZURE;
                for (int i = 0; i < (ring.size() == 2 ? 1 : ring.size()); i++) {
                    Vec3 a = ring.get(i), b = ring.get((i + 1) % ring.size());
                    for (int k = 0; k < 10; k += 2) {
                        canvas.beam(a.lerp(b, k / 10.0), a.lerp(b, (k + 1) / 10.0), 0.03F,
                                Canvas.colour(colour, 0.45F));
                    }
                }
            }
        });
    }

    @Override
    protected void drawForm(Canvas canvas, Player player, Holder holder, float time, float partial, float grown,
                            boolean own, boolean inTheWay) {
        Vec3 feet = player.getPosition(partial);
        canvas.projectedSeal(Minecraft.getInstance().level, Canvas.CIRCLE_INNER, feet, 2.2F * Xform.out(grown),
                -time * 0.008F, 0x283860, AZURE, 0.6F * grown);
        if (!own && !inTheWay) {
            Vec3 middle = feet.add(0, 1, 0);
            canvas.hoop(middle, new Vec3(Math.sin(time * 0.02), 0.4, Math.cos(time * 0.02)), 1.1F * grown, 0.05F,
                    time * 0.04F, 0x604810, BRASS, 0.8F * grown);
            canvas.hoop(middle, new Vec3(Math.cos(time * 0.03), -0.6, Math.sin(time * 0.03)), 1.3F * grown, 0.04F,
                    -time * 0.03F, 0x604810, BRASS, 0.6F * grown);
        }
    }

    @Override
    protected void formHud(GuiGraphics graphics, LocalPlayer player, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (Cutscene.filming()) {
            return;
        }
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        int loose = status(2), most = status(3);
        float since = sinceStatus(partial);
        for (int i = 0; i < most; i++) {
            pip(graphics, w / 2 - most * 5 + i * 10 + 5, h - 86, i < loose);
        }
        int y = h - 100;
        List<Point> points = skies.getOrDefault(player.getId(), List.of());
        Figure figure = Figure.of(points.size());
        if (figure != null) {
            boolean gold = Figure.even(points.stream().map(p -> p.where(partial)).toList());
            float cost = status(4) - since > 0 ? figure.mana / 2 : figure.mana;
            graphics.drawCenteredString(mc.font, Component.translatable("hud.atherium.stars.figure",
                            Component.translatable("hud.atherium.stars." + figure.id), Math.round(cost)), w / 2, y,
                    gold ? GOLD : WHITE);
            y -= 11;
        }
        if (status(4) - since > 0) {
            graphics.drawCenteredString(mc.font, Component.translatable("hud.atherium.stars.chart",
                    (int) Math.ceil((status(4) - since) / 20)), w / 2, y, AZURE);
            y -= 11;
        }
        if (status(5) - since > 0) {
            graphics.drawCenteredString(mc.font, Component.translatable("hud.atherium.stars.redraw",
                    (int) Math.ceil((status(5) - since) / 20)), w / 2, y, GOLD);
        }
        if (status(6) != 0) {
            graphics.drawCenteredString(mc.font, Component.translatable("hud.atherium.stars.north",
                    keyLabel(StarAbility.FIXED_POINT.ordinal())), w / 2, h - 112, GOLD);
        }
    }

    private record Point(int id, Vec3 at, int in, boolean fixed) {
        Vec3 where(float partial) {
            Entity e = in < 0 ? null : Minecraft.getInstance().level.getEntity(in);
            return e == null ? at : e.getPosition(partial).add(0, e.getBbHeight() / 2, 0);
        }

        Vec3 shown(float time, float partial) {
            Entity e = in < 0 ? null : Minecraft.getInstance().level.getEntity(in);
            if (e == null) {
                return at;
            }
            double a = time * 0.09 + id * 2.4, r = e.getBbWidth() / 2 + 0.4;
            return where(partial).add(Math.cos(a) * r, Math.sin(time * 0.07 + id) * 0.2, Math.sin(a) * r);
        }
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
        private final List<Vec3> ring;
        private final Vec3 middle;
        private final Figure figure;
        private final int colour;
        private final float yaw, spread;
        private boolean struck;

        Drawn(Cue cue) {
            super(lasts(Figure.values()[cue.value() & 7]));
            this.ring = cue.points();
            this.middle = cue.origin();
            this.figure = Figure.values()[cue.value() & 7];
            this.colour = (cue.value() & 8) != 0 ? GOLD : (cue.value() & 16) != 0 ? 0xC0A0FF : AZURE;
            this.yaw = cue.yaw();
            this.spread = (float) ring.stream().mapToDouble(p -> Math.hypot(p.x - middle.x, p.z - middle.z))
                    .average().orElse(3);
        }

        private static float lasts(Figure figure) {
            return switch (figure) {
                case AEGIS, CORONA -> 128;
                case SNARE -> 70;
                default -> 40;
            };
        }

        @Override
        public void tick(ClientLevel level, float time) {
            int age = (int) (time - start);
            if (!struck && age >= (figure == Figure.NOVA || figure == Figure.POUR ? 14 : 6)) {
                struck = true;
                ScreenFx.shake(middle, figure == Figure.NOVA || figure == Figure.POUR ? 1.3F : 0.5F);
                if (figure == Figure.NOVA) {
                    ScreenFx.flash(middle, colour, 0.5F);
                }
            }
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            var level = Minecraft.getInstance().level;
            float age = time - start;
            float fade = 1 - Xform.ramp(age, lasts(figure) - 12, lasts(figure));
            int n = ring.size(), edges = n == 2 ? 1 : n;
            for (int i = 0; i < edges; i++) {
                float k = Xform.ramp(age, i * 1.0F, i * 1.0F + 3);
                if (k > 0) {
                    Vec3 a = ring.get(i), b = ring.get((i + 1) % n);
                    StarArt.line(canvas, a, a.lerp(b, k), 0.07F, colour, fade);
                }
            }
            for (Vec3 p : ring) {
                StarArt.star(canvas, p, 0.6F, age * 0.1F, colour, fade);
            }
            switch (figure) {
                case MERIDIAN -> {
                    float surge = Xform.ramp(age, 5, 8) * (1 - Xform.ramp(age, 16, 30));
                    Vec3 a = ring.get(0), b = ring.get(1);
                    canvas.beam(a, b, 1.6F * surge, Canvas.colour(colour, 0.6F * surge));
                    canvas.beam(a, b, 0.6F * surge, Canvas.colour(0xFFFFFF, surge));
                }
                case SNARE -> {
                    float up = Xform.out(Xform.ramp(age, 4, 12)) * 3;
                    for (int i = 0; i < n; i++) {
                        Vec3 a = ring.get(i), b = ring.get((i + 1) % n);
                        for (int k = 0; k <= 6; k++) {
                            Vec3 foot = a.lerp(b, k / 6.0);
                            StarArt.line(canvas, foot, foot.add(0, up, 0), 0.04F, colour, fade);
                        }
                        StarArt.line(canvas, a.add(0, up, 0), b.add(0, up, 0), 0.05F, colour, fade);
                        StarArt.line(canvas, a.add(0, up, 0), middle.add(0, up + 0.8, 0), 0.03F, colour, fade);
                    }
                }
                case AEGIS -> {
                    float up = Xform.out(Xform.ramp(age, 3, 12)) * 3.5F;
                    for (int i = 0; i < n; i++) {
                        Vec3 a = ring.get(i), b = ring.get((i + 1) % n);
                        int low = Canvas.colour(colour, 0.18F * fade), high = Canvas.colour(colour, 0.02F * fade);
                        canvas.quad(a, b, b.add(0, up, 0), a.add(0, up, 0), low, low, high, high);
                        for (int k = 1; k < 4; k++) {
                            double h = up * k / 4 + Math.sin(age * 0.15 + i + k) * 0.1;
                            canvas.beam(a.add(0, h, 0), b.add(0, h, 0), 0.025F,
                                    Canvas.colour(0xFFFFFF, 0.35F * fade));
                        }
                    }
                }
                case NOVA -> {
                    float gather = Xform.ramp(age, 0, 14);
                    if (age < 14) {
                        for (Vec3 p : ring) {
                            Vec3 at = p.lerp(middle.add(0, 1, 0), Xform.in(gather));
                            StarArt.star(canvas, at, 0.5F, age, colour, 1);
                            canvas.beam(p, at, 0.06F, Canvas.colour(colour, 0.6F));
                        }
                    } else {
                        float k = (age - 14) / 26, out = Math.max(0, 1 - k);
                        float radius = Math.max(4, spread + 2) * Xform.out(Math.min(1, k * 2));
                        canvas.sphere(middle.add(0, 1, 0), radius, Canvas.colour(0xFFFFFF, out * 0.08F),
                                Canvas.colour(colour, out * 0.35F));
                        canvas.groundRing(level, middle, radius * 1.15F, 1.4F, 1.6F, colour, out);
                        StarArt.star(canvas, middle.add(0, 1, 0), 3.5F * out, age * 0.2F, colour, out);
                    }
                }
                case CORONA -> {
                    float radius = Math.max(4, spread) * Xform.out(Xform.ramp(age, 2, 14));
                    canvas.projectedSeal(level, Canvas.CIRCLE_OUTER, middle, radius, age * 0.01F, 0x803000, 0xFFA850,
                            0.8F * fade);
                    canvas.groundRing(level, middle, radius, 0.6F, 1.4F, 0xFFB050, fade);
                    for (int i = 0; i < 16; i++) {
                        double a = i * Math.PI / 8 + age * 0.02;
                        Vec3 foot = middle.add(Math.cos(a) * radius, 0, Math.sin(a) * radius);
                        double tall = 0.8 + 0.7 * Math.abs(Math.sin(age * 0.17 + i * 1.9));
                        canvas.beam(foot, foot.add(0, tall, 0), 0.22F, Canvas.colour(0xFF9030, 0.7F * fade));
                    }
                }
                case POUR -> {
                    Vec3 way = Vec3.directionFromRotation(0, yaw), side = new Vec3(-way.z, 0, way.x);
                    float go = Xform.ramp(age, 14, 30);
                    if (age >= 14) {
                        double half = Math.max(4, spread);
                        for (int wave = 0; wave < 3; wave++) {
                            double ahead = (go * 18) - wave * 2.2;
                            if (ahead < 0) {
                                continue;
                            }
                            Vec3 last = null;
                            for (int i = -8; i <= 8; i++) {
                                double s = i / 8.0;
                                Vec3 p = middle.add(way.scale(ahead - s * s * 3)).add(side.scale(s * half))
                                        .add(0, 0.4 + (1 - s * s) * 2.2 * (1 - go * 0.5), 0);
                                if (last != null) {
                                    StarArt.line(canvas, last, p, 0.18F - wave * 0.04F, colour, fade * (1 - wave * 0.3F));
                                }
                                if (i % 4 == 0 && wave == 0) {
                                    StarArt.star(canvas, p, 0.7F, age * 0.3F + i, colour, fade);
                                }
                                last = p;
                            }
                        }
                    }
                }
            }
        }
    }

    private static final class Comet extends Once {
        private final Vec3 from, to;

        Comet(Vec3 from, Vec3 to) {
            super(16);
            this.from = from;
            this.to = to;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start;
            if (age < 6) {
                Vec3 head = from.lerp(to, Xform.in(age / 6));
                Vec3 tail = from.lerp(to, Math.max(0, Xform.in(age / 6) - 0.4F));
                canvas.beam(tail, head, 0.25F, Canvas.colour(AZURE, 0.8F));
                StarArt.star(canvas, head, 0.8F, age, AZURE, 1);
            } else {
                float k = (age - 6) / 10, fade = 1 - k;
                StarArt.star(canvas, to, 2.6F * Xform.out(k), age * 0.2F, WHITE, fade);
                canvas.ring(to, 2.5F * Xform.out(k), 0.3F, AZURE, fade);
            }
        }
    }

    private static final class Gone extends Once {
        private final List<Vec3> points;
        private final boolean falling;

        Gone(List<Vec3> points, boolean falling) {
            super(16);
            this.points = points;
            this.falling = falling;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start, fade = 1 - age / 16;
            for (Vec3 p : points) {
                if (falling) {
                    Vec3 at = p.add(0, -age * age * 0.03, 0);
                    canvas.beam(at.add(0, age * 0.15, 0), at, 0.12F, Canvas.colour(AZURE, fade));
                    StarArt.star(canvas, at, 0.5F, age, AZURE, fade);
                } else {
                    canvas.ring(p, 2 * (1 - Xform.out(age / 16)) + 0.1F, 0.2F, AZURE, fade);
                    StarArt.star(canvas, p, 1.2F * fade, -age * 0.4F, WHITE, fade);
                }
            }
        }
    }

    private static final class Orbit extends Once {
        private final int caster, length;

        Orbit(int caster, int length) {
            super(length);
            this.caster = caster;
            this.length = length;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            var level = Minecraft.getInstance().level;
            if (!(level.getEntity(caster) instanceof Player player)) {
                return;
            }
            float age = time - start;
            float fade = Math.min(Xform.ramp(age, 0, 8), 1 - Xform.ramp(age, length - 10, length));
            double now = level.getGameTime() + partial;
            for (int i = 0; i < 5; i++) {
                Vec3 last = null;
                for (int k = 6; k >= 0; k--) {
                    double a = (now - k * 0.5) * 0.3 + i * Math.PI * 2 / 5;
                    Vec3 at = player.getPosition(partial).add(Math.cos(a) * 3.5 * fade, 1, Math.sin(a) * 3.5 * fade);
                    if (last != null) {
                        canvas.beam(last, at, 0.14F * (1 - k / 7F), Canvas.colour(AZURE, fade * (1 - k / 7F)));
                    }
                    last = at;
                }
                StarArt.star(canvas, last, 0.55F, age * 0.2F + i, AZURE, fade);
            }
        }
    }

    private static final class Chart extends Once {
        private final Vec3 centre;
        private final int length;
        private final List<Vec3> field = new ArrayList<>();

        Chart(Vec3 centre, int length) {
            super(length);
            this.centre = centre;
            this.length = length;
            Random random = new Random(Double.doubleToLongBits(centre.x * 7 + centre.z));
            for (int i = 0; i < 120; i++) {
                double a = random.nextDouble() * Math.PI * 2, up = 0.15 + random.nextDouble() * 0.85;
                double flat = Math.sqrt(1 - up * up) * StarCartographer.CHART_RADIUS;
                field.add(centre.add(Math.cos(a) * flat, up * StarCartographer.CHART_RADIUS * 0.7 + 1,
                        Math.sin(a) * flat));
            }
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start;
            float fade = Math.min(Xform.ramp(age, 0, 16), 1 - Xform.ramp(age, length - 20, length));
            var player = Minecraft.getInstance().player;
            double away = player.position().distanceTo(centre);
            float within = (float) Math.clamp((StarCartographer.CHART_RADIUS + 4 - away) / 6, 0, 1);
            canvas.wash(0x050A28, 0.5F * fade * within);
            ScreenFx.fog(0x0C1440, 0.7F * fade * within);
            for (int i = 0; i < field.size(); i++) {
                float twinkle = 0.55F + 0.45F * (float) Math.sin(age * 0.15F + i * 2.1F);
                canvas.sprite(field.get(i), i % 11 == 0 ? 0.5F : 0.22F, Canvas.colour(WHITE, fade * twinkle));
            }
            canvas.groundRing(Minecraft.getInstance().level, centre,
                    (float) StarCartographer.CHART_RADIUS * Xform.out(Xform.ramp(age, 0, 16)), 0.3F, 0.5F, AZURE,
                    0.6F * fade);
        }
    }

    private static final class Overhead extends Once {
        private final int caster, length;

        Overhead(int caster, int length) {
            super(length);
            this.caster = caster;
            this.length = length;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            if (!(Minecraft.getInstance().level.getEntity(caster) instanceof Player player)) {
                return;
            }
            float age = time - start;
            float fade = Math.min(Xform.ramp(age, 0, 16), 1 - Xform.ramp(age, length - 12, length));
            Vec3 at = player.getPosition(partial).add(0, 7, 0);
            canvas.seal(Canvas.CIRCLE_OUTER, at, 5 * Xform.out(fade), age * 0.01F, 0x504020, GOLD, 0.45F * fade);
        }
    }

    private static final class Flare extends Once {
        private final Vec3 centre;
        private final float reach;

        Flare(Vec3 centre, float reach) {
            super(20);
            this.centre = centre;
            this.reach = reach;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float k = (time - start) / 20, fade = 1 - k;
            float radius = reach * Xform.out(k);
            canvas.sphere(centre.add(0, 1, 0), Math.max(0.2F, radius), Canvas.colour(GOLD, 0),
                    Canvas.colour(GOLD, 0.4F * fade));
            canvas.groundRing(Minecraft.getInstance().level, centre, Math.max(0.2F, radius), 1, 2, GOLD, fade);
        }
    }

    private static final class Sky extends Once {
        private static final float[][][] SHAPES = {
                {{0, 9}, {-2.5F, 6.5F}, {2.5F, 6.5F}, {0, 3}, {-3, -2}, {2.5F, -2.5F}, {6, 9}, {7, 5.5F}, {6, 2}},
                {{0, 9}, {0, -1}, {-6, 7}, {6, 7}, {-8, 2}, {-4, 2}, {4, 2}, {8, 2}},
                {{-9, -1}, {-6, 3}, {-3, 0}, {0, 4}, {3, 1}, {5, 6}, {3, 9}, {6, 10}, {8, 8}}};
        private static final int[][][] LINES = {
                {{0, 1}, {0, 2}, {1, 3}, {2, 3}, {3, 4}, {3, 5}, {2, 7}, {6, 7}, {7, 8}, {6, 8}},
                {{0, 1}, {2, 3}, {2, 4}, {2, 5}, {4, 5}, {3, 6}, {3, 7}, {6, 7}},
                {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 5}, {5, 6}, {6, 7}, {7, 8}}};
        private final Vec3 centre, right;
        private final int kind;

        Sky(Vec3 at, float yaw, int kind) {
            super(StarCartographer.CUTSCENE + 40);
            Vec3 ahead = Vec3.directionFromRotation(0, yaw);
            this.centre = at.add(ahead.scale(6)).add(0, 12, 0);
            this.right = new Vec3(-ahead.z, 0, ahead.x);
            this.kind = kind;
        }

        private Vec3 star(int i) {
            float[] p = SHAPES[kind][i];
            return centre.add(right.scale(p[0])).add(0, p[1], 0);
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start;
            float fade = 1 - Xform.ramp(age, StarCartographer.CUTSCENE + 20, StarCartographer.CUTSCENE + 40);
            canvas.wash(0x040824, 0.4F * Xform.ramp(age, 0, 14) * fade);
            for (int i = 0; i < SHAPES[kind].length; i++) {
                float lit = Xform.out(Xform.ramp(age, 12 + i * 3, 18 + i * 3));
                if (lit > 0) {
                    StarArt.star(canvas, star(i), 1.3F * lit, age * 0.04F + i, GOLD, fade);
                }
            }
            for (int i = 0; i < LINES[kind].length; i++) {
                float k = Xform.ramp(age, 30 + i * 3, 36 + i * 3);
                if (k > 0) {
                    Vec3 a = star(LINES[kind][i][0]), b = star(LINES[kind][i][1]);
                    StarArt.line(canvas, a, a.lerp(b, k), 0.16F, AZURE, fade);
                }
            }
        }
    }

    private static final class Strike extends Once {
        private final Vec3 at;
        private final int kind;
        private boolean hit;

        Strike(Vec3 at, int kind) {
            super(34);
            this.at = at;
            this.kind = kind;
        }

        @Override
        public void tick(ClientLevel level, float time) {
            if (!hit && time - start >= (kind == 2 ? 12 : 8)) {
                hit = true;
                ScreenFx.flash(at, kind == 0 ? GOLD : WHITE, 0.6F);
                ScreenFx.shake(at, kind == 1 ? 1.2F : 2);
            }
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            var level = Minecraft.getInstance().level;
            float age = time - start;
            float land = kind == 2 ? 12 : 8;
            float after = Math.max(0, age - land), fade = 1 - after / (34 - land);
            float reach = kind == 0 ? 3 : kind == 1 ? 8 : 20;
            canvas.groundRing(level, at, reach * (age < land ? 1 : 1 + after * 0.01F), 1, 0.8F,
                    kind == 0 ? GOLD : AZURE, age < land ? age / land : fade);
            if (age < land) {
                if (kind == 2) {
                    for (int i = 0; i < 60; i++) {
                        double a = i * 0.21 + age * 0.4;
                        double r = 20 * (1 - age / land * 0.7) * (i / 60.0 * 0.6 + 0.4);
                        StarArt.star(canvas, at.add(Math.cos(a) * r, 1.5, Math.sin(a) * r), 0.5F, i, AZURE, 1);
                    }
                } else {
                    Vec3 head = at.add(0, 22 * (1 - Xform.in(age / land)), 0);
                    canvas.beam(head.add(0, 7, 0), head, kind == 0 ? 0.5F : 1.4F,
                            Canvas.colour(kind == 0 ? GOLD : AZURE, 0.9F));
                    StarArt.star(canvas, head, kind == 0 ? 2 : 3, age * 0.3F, kind == 0 ? GOLD : AZURE, 1);
                }
            } else {
                int colour = kind == 0 ? GOLD : AZURE;
                canvas.beam(at.add(0, 24, 0), at, (kind == 0 ? 1.4F : 3) * fade, Canvas.colour(colour, 0.7F * fade));
                canvas.beam(at.add(0, 24, 0), at, (kind == 0 ? 0.5F : 1.2F) * fade, Canvas.colour(0xFFFFFF, fade));
                canvas.sphere(at.add(0, 1, 0), 0.3F + reach * 0.8F * Xform.out(after / 14),
                        Canvas.colour(colour, 0), Canvas.colour(colour, 0.45F * fade));
                canvas.groundRing(level, at, reach * Xform.out(after / 14), 1.6F, 2, colour, fade);
            }
        }
    }
}
