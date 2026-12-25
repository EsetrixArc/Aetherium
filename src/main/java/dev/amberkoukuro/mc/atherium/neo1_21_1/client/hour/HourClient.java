package dev.amberkoukuro.mc.atherium.neo1_21_1.client.hour;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.hour.HourAbility;
import dev.amberkoukuro.mc.atherium.neo1_21_1.hour.HourMove;
import dev.amberkoukuro.mc.atherium.neo1_21_1.hour.ThirteenthHour;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Stasis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

import static dev.amberkoukuro.mc.atherium.neo1_21_1.client.hour.HourArt.*;

public final class HourClient extends FormClient {
    public static final HourClient KIT = new HourClient();
    private static final String[] NUMERALS = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI",
            "XII", "XIII"};
    private final Map<Integer, Map<Integer, Integer>> clocks = new HashMap<>();
    private final Map<Integer, Float> midnights = new HashMap<>();
    private final Map<Integer, Integer> strokes = new HashMap<>();
    private float strokeAt = -100, thirteenthAt = -100;

    private HourClient() {
        super(ThirteenthHour.KIT, BRASS);
    }

    private static Cutscene.Script scene(Vec3 at, float yaw) {
        Vec3 head = at.add(0, 1.6, 0);
        return Cutscene.Script.facing(yaw)
                .title(20, Component.translatable("ability.atherium.midnight"), BRASS)
                .shot(10, at, 2.2, 1.2, 1.4, head.subtract(0, 0.4, 0)).lens(38)
                .shot(ThirteenthHour.STOPS_AT, at, -3, 2, 2, head).lens(56)
                .shot(34, at, -7, 0, 16, at).lens(86).tilt(6)
                .shot(ThirteenthHour.CUTSCENE - 2, at, -9, -3, 5, head).lens(66);
    }

    private static void flat(Canvas canvas, Vec3 from, Vec3 way, float length, float width, int colour) {
        Vec3 side = new Vec3(-way.z, 0, way.x).scale(width / 2);
        Vec3 tip = from.add(way.scale(length));
        canvas.quad(from.add(side), from.subtract(side), tip, tip, colour, colour, colour, colour);
    }

    private static void cracks(Canvas canvas, LivingEntity e, float partial, float time, int stroke) {
        Vec3 middle = e.getPosition(partial).add(0, e.getBbHeight() / 2, 0);
        Vec3 to = canvas.eye().subtract(middle).normalize();
        Vec3 right = new Vec3(0, 1, 0).cross(to).normalize(), up = to.cross(right).normalize();
        double w = e.getBbWidth() * 0.55, h = e.getBbHeight() * 0.5;
        for (int i = 0; i < stroke; i++) {
            double a = i * 2.399963;
            Vec3 from = middle.add(to.scale(e.getBbWidth() * 0.6))
                    .add(right.scale(Math.cos(a) * w * 0.5)).add(up.scale(Math.sin(a * 1.3) * h * 0.7));
            Vec3 mid = from.add(right.scale(Math.cos(a + 1) * w * 0.6)).add(up.scale(Math.sin(a + 1) * h * 0.35));
            Vec3 end = mid.add(right.scale(Math.cos(a - 0.4) * w * 0.5)).add(up.scale(Math.sin(a - 0.4) * h * 0.4));
            int gold = Canvas.colour(0xFFD858, 0.7F + 0.3F * (float) Math.sin(time * 0.4 + i));
            canvas.beam(from, mid, 0.06F, gold);
            canvas.beam(mid, end, 0.04F, gold);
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
            case ThirteenthHour.MOVE_CUE -> move(cue);
            case ThirteenthHour.CLOCKS_CUE -> {
                Map<Integer, Integer> owed = new HashMap<>();
                for (int i = 0; i + 1 < cue.entities().length; i += 2) {
                    owed.put(cue.entity(i), cue.entity(i + 1));
                }
                clocks.put(caster, owed);
            }
            case ThirteenthHour.TOLL_CUE -> {
                for (int id : cue.entities()) {
                    effects.add(new Toll(id));
                }
            }
            case ThirteenthHour.REWIND_CUE -> effects.add(new Rewound(cue.origin(), cue.point(0)));
            case ThirteenthHour.STOP_CUE -> {
                for (int id : cue.entities()) {
                    Stasis.hold(level, id);
                }
            }
            case ThirteenthHour.RESUME_CUE -> {
                for (int id : cue.entities()) {
                    Stasis.release(level, id);
                }
            }
            case ThirteenthHour.MIDNIGHT_CUE -> {
                float now = SpellClock.now();
                midnights.put(caster, now);
                strokes.remove(caster);
                effects.put("midnight", caster, new Midnight(cue.origin(), now));
                root(caster, ThirteenthHour.CUTSCENE);
                Cutscene.play(cue, scene(cue.origin(), cue.yaw()), ThirteenthHour.CUTSCENE);
            }
            case ThirteenthHour.BELL_CUE -> {
                strokes.put(caster, cue.value());
                if (caster == Minecraft.getInstance().player.getId()) {
                    strokeAt = SpellClock.now();
                }
                effects.add(new Ripple(cue.origin(), 10 + cue.value() * 1.2F));
                ScreenFx.shake(cue.origin(), 0.2F + cue.value() * 0.05F);
            }
            case ThirteenthHour.LAND_CUE -> {
                midnights.remove(caster);
                Midnight m = effects.get("midnight", caster);
                if (m != null) {
                    m.end();
                }
                for (int id : cue.entities()) {
                    effects.add(new Toll(id));
                }
                effects.add(new Ripple(cue.origin(), (float) ThirteenthHour.MIDNIGHT_RADIUS));
                ScreenFx.flash(cue.origin(), 0xFFE8A0, 0.7F);
                ScreenFx.shake(cue.origin(), 1.6F);
            }
            case ThirteenthHour.THIRTEENTH_CUE -> {
                effects.add(new Thirteenth(cue.origin(), cue.entities()));
                if (caster == Minecraft.getInstance().player.getId()) {
                    thirteenthAt = SpellClock.now();
                }
            }
            default -> {
            }
        }
    }

    private void move(Cue cue) {
        boolean echo = cue.duration() > 0 && cue.value() != HourMove.STOPPED_WATCH.ordinal();
        switch (HourMove.values()[cue.value()]) {
            case SECOND_HAND -> effects.add(new Sweep(cue.origin(), cue.point(0), echo));
            case PENDULUM -> effects.add(new Pendulum(cue.origin(), cue.yaw(), echo));
            case MAINSPRING -> effects.add(new Spring(cue.origin(), echo));
            case STOPPED_WATCH -> effects.add(new Pocket(cue.origin(), cue.duration()));
            default -> {
            }
        }
    }

    @Override
    protected void ended(int caster) {
        clocks.remove(caster);
        midnights.remove(caster);
        Midnight m = effects.get("midnight", caster);
        if (m != null) {
            m.end();
        }
    }

    @Override
    protected void forget() {
        clocks.clear();
        midnights.clear();
        strokes.clear();
        strokeAt = thirteenthAt = -100;
    }

    @Override
    protected void drawForm(Canvas canvas, Player player, Holder holder, float time, float partial, float grown,
                            boolean own, boolean inTheWay) {
        Vec3 feet = player.getPosition(partial);
        var level = Minecraft.getInstance().level;
        float radius = 2.6F * Xform.out(grown);
        canvas.projectedSeal(level, Canvas.CIRCLE_INNER, feet, radius, time * 0.012F, DEEP, BRASS, 0.75F * grown);
        Vec3 look = player.getViewVector(partial).multiply(1, 0, 1);
        if (look.lengthSqr() > 1e-4) {
            Vec3 way = look.normalize();
            Vec3 middle = feet.add(0, 0.08, 0);
            flat(canvas, middle, way, radius * 0.95F, 0.2F, Canvas.colour(IVORY, 0.85F * grown));
            double slow = time * 0.05;
            flat(canvas, middle, new Vec3(Math.cos(slow), 0, Math.sin(slow)), radius * 0.6F, 0.28F,
                    Canvas.colour(BRASS, 0.7F * grown));
        }
        if (!own) {
            Vec3 right = Vec3.directionFromRotation(0, player.getPreciseBodyRotation(partial) + 90);
            HourArt.face(canvas, feet.add(right.scale(0.5)).add(0, 0.9, 0), 0.2F, 12, grown, time, false);
        }
    }

    @Override
    public void draw(Canvas canvas, float time, float partial) {
        super.draw(canvas, time, partial);
        Minecraft mc = Minecraft.getInstance();
        clocks.forEach((caster, owed) -> owed.forEach((id, hours) -> {
            if (mc.level.getEntity(id) instanceof LivingEntity e && e.isAlive()) {
                Vec3 at = e.getPosition(partial).add(0, e.getBbHeight() + 0.75, 0);
                float far = (float) canvas.eye().distanceTo(at);
                float size = Math.max(0.45F, far * 0.034F);
                HourArt.face(canvas, at, size, hours, 1, time, hours >= 12);
                Float since = midnights.get(caster);
                if (since != null) {
                    cracks(canvas, e, partial, time, strokes.getOrDefault(caster, 0));
                }
            }
        }));
        LocalPlayer player = mc.player;
        if (player != null && formed(player.getId()) && holds(player) && status(5) != 0 && !Cutscene.filming()) {
            Vec3 past = new Vec3(status(6) / 16.0, status(7) / 16.0, status(8) / 16.0);
            double away = past.distanceTo(player.position());
            if (away > 2.5) {
                float alpha = (float) Math.min(0.5, (away - 2.5) / 8);
                HourArt.ghost(canvas, past, alpha, 0x80C0FF);
                canvas.groundRing(mc.level, past, 0.6F, 0.15F, 0.1F, 0x80C0FF, alpha);
            }
        }
    }

    @Override
    protected void formHud(GuiGraphics graphics, LocalPlayer player, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (Cutscene.filming()) {
            return;
        }
        numeral(graphics, partial);
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        float since = sinceStatus(partial);
        int y = h - 84;
        float overtime = status(2) - since, bell = status(3) - since, standing = status(4) - since;
        if (overtime > 0) {
            graphics.drawCenteredString(mc.font, Component.translatable("hud.atherium.hour.overtime",
                    (int) Math.ceil(overtime / 20)), w / 2, y, IVORY);
            y -= 11;
        }
        if (standing > 0) {
            graphics.drawCenteredString(mc.font, Component.translatable("hud.atherium.hour.midnight",
                    (int) Math.ceil(standing / 20)), w / 2, y, 0xA8C0FF);
        } else if (bell > 0) {
            graphics.drawCenteredString(mc.font, Component.translatable("hud.atherium.hour.bell",
                    keyLabel(HourAbility.THIRTEENTH_BELL.ordinal()), (int) Math.ceil(bell / 20)), w / 2, y, BRASS);
        }
    }

    private void numeral(GuiGraphics graphics, float partial) {
        Minecraft mc = Minecraft.getInstance();
        float now = SpellClock.time(partial);
        boolean thirteen = now - thirteenthAt < 50;
        float age = now - (thirteen ? thirteenthAt : strokeAt);
        if (age < 0 || age > (thirteen ? 50 : 14)) {
            return;
        }
        String text = NUMERALS[thirteen ? 13 : Math.min(12, strokes.getOrDefault(mc.player.getId(), 0))];
        float scale = thirteen ? 7 - 2 * Math.min(1, age / 8) : 5 - 1.5F * Math.min(1, age / 6);
        int alpha = (int) (230 * Math.max(0.05F, 1 - age / (thirteen ? 50 : 14)));
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(graphics.guiWidth() / 2F, graphics.guiHeight() / 3F, 0);
        pose.scale(scale, scale, 1);
        graphics.drawCenteredString(mc.font, text, 0, -4, alpha << 24 | (thirteen ? 0xFF6050 : 0xFFE8A0));
        pose.popPose();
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

    private static final class Sweep extends Once {
        private final Vec3 from, at;
        private final int rgb;
        private final boolean late;

        Sweep(Vec3 from, Vec3 at, boolean echo) {
            super(echo ? 17 : 14);
            this.from = from;
            this.at = at;
            this.rgb = echo ? 0x80B0FF : IVORY;
            this.late = echo;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start - (late ? 3 : 0);
            if (age < 0) {
                return;
            }
            Vec3 to = from.subtract(at).normalize();
            Vec3 right = new Vec3(0, 1, 0).cross(to).normalize(), up = to.cross(right).normalize();
            float fade = 1 - Xform.ramp(age, 8, 14);
            canvas.hoop(at, to, 1.7F, 0.1F, 0, DEEP, BRASS, 0.7F * fade);
            double angle = -0.6 + Xform.out(Xform.ramp(age, 0, 9)) * Math.PI * 2;
            for (int i = 0; i < 6; i++) {
                HourArt.hand(canvas, at, HourArt.around(right, up, angle - i * 0.16), 1.9F, 0.22F, rgb,
                        fade * (1 - i / 6F));
            }
            canvas.beam(from.add(0, -0.3, 0), at, 0.08F * fade, Canvas.colour(rgb, 0.6F * fade));
        }
    }

    private static final class Pendulum extends Once {
        private final Vec3 from, way;
        private final int rgb;

        Pendulum(Vec3 from, float yaw, boolean echo) {
            super(28);
            this.from = from;
            this.way = Vec3.directionFromRotation(0, yaw);
            this.rgb = echo ? 0x80B0FF : BRASS;
        }

        private static double angle(float age) {
            return -Math.cos(Math.max(0, age - 2) / 10 * Math.PI);
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start;
            float fade = Math.min(Xform.ramp(age, 0, 3), 1 - Xform.ramp(age, 22, 28));
            double half = ThirteenthHour.SWING / 2;
            double length = half / Math.sin(1.0) + 0.5;
            Vec3 pivot = from.add(way.scale(half)).add(0, length + 0.8, 0);
            for (int i = 0; i < 5; i++) {
                double a = angle(age - i * 0.7F);
                Vec3 bob = pivot.add(way.scale(Math.sin(a) * length)).add(0, -Math.cos(a) * length, 0);
                float alpha = fade * (i == 0 ? 1 : 0.35F * (1 - i / 5F));
                Vec3 face = canvas.eye().subtract(bob).normalize();
                Vec3 right = new Vec3(0, 1, 0).cross(face).normalize(), up = face.cross(right).normalize();
                canvas.hoop(bob, face, 1.5F, 0.35F, 0, DEEP, rgb, alpha);
                canvas.hoop(bob, face, 0.85F, 0.12F, time * 0.2F, DEEP, IVORY, alpha);
                HourArt.disc(canvas, bob, right, up, 1.25F, Canvas.colour(DEEP, alpha * 0.8F));
                if (i == 0) {
                    canvas.beam(pivot, bob, 0.16F, Canvas.colour(rgb, alpha));
                    canvas.sprite(bob, 2.4F, Canvas.colour(rgb, alpha * 0.45F));
                }
            }
            canvas.sprite(pivot, 0.8F, Canvas.colour(IVORY, fade));
        }
    }

    private static final class Spring extends Once {
        private final Vec3 centre;
        private final int rgb;

        Spring(Vec3 centre, boolean echo) {
            super(18);
            this.centre = centre;
            this.rgb = echo ? 0x80B0FF : BRASS;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start;
            float out = age < 5 ? 0.25F - age * 0.03F : 0.1F + 0.9F * Xform.out(Xform.ramp(age, 5, 12));
            float fade = 1 - Xform.ramp(age, 11, 18);
            float reach = (float) ThirteenthHour.SPRING_RADIUS * out;
            for (int coil = 0; coil < 3; coil++) {
                Vec3 last = null;
                for (int i = 0; i <= 48; i++) {
                    double k = i / 48.0;
                    double a = k * Math.PI * 4 + coil * Math.PI * 2 / 3 + age * 0.25;
                    Vec3 at = centre.add(Math.cos(a) * reach * k, 0.5 + coil * 0.35 + Math.sin(k * 14) * 0.12,
                            Math.sin(a) * reach * k);
                    if (last != null) {
                        canvas.beam(last, at, (float) (0.05 + 0.1 * k), Canvas.colour(rgb, fade));
                    }
                    last = at;
                }
            }
            if (age > 5) {
                canvas.groundRing(Minecraft.getInstance().level, centre, reach, 0.8F, 0.8F, rgb, fade);
            }
        }
    }

    private static final class Pocket extends Once {
        private final Vec3 at;
        private final float length;

        Pocket(Vec3 at, int length) {
            super(length + 6);
            this.at = at;
            this.length = length;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start;
            float grown = Xform.out(Xform.ramp(age, 0, 5)), fade = 1 - Xform.ramp(age, length, length + 6);
            float radius = (float) ThirteenthHour.POCKET_RADIUS * grown;
            canvas.sphere(at, Math.max(0.1F, radius), Canvas.colour(NIGHT, 0), Canvas.colour(0x6090FF, 0.28F * fade));
            canvas.hoop(at, new Vec3(0, 1, 0), radius, 0.12F, 0, NIGHT, 0x80A8FF, fade);
            HourArt.face(canvas, at.add(0, radius * 0.75, 0), 0.6F, 3, fade, 0, false);
        }
    }

    private static final class Toll extends Once {
        private final int entity;
        private Vec3 at;

        Toll(int entity) {
            super(26);
            this.entity = entity;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start;
            Minecraft mc = Minecraft.getInstance();
            Entity e = mc.level.getEntity(entity);
            if (e != null) {
                at = e.getPosition(partial);
            }
            if (at == null) {
                return;
            }
            double height = e == null ? 1.8 : e.getBbHeight();
            float fade = Math.min(Xform.ramp(age, 0, 3), 1 - Xform.ramp(age, 18, 26));
            HourArt.bell(canvas, at.add(0, height + 2.6, 0), 1.2F, Math.sin(age * 0.55) * 0.5 * fade, fade);
            float struck = Xform.ramp(age, 8, 22);
            if (age > 8) {
                canvas.beam(at.add(0, height + 1.4, 0), at, 0.5F * (1 - struck), Canvas.colour(0xFFE8A0, 1 - struck));
                canvas.ring(at.add(0, 0.15, 0), 0.4F + 3 * Xform.out(struck), 0.4F, BRASS, 1 - struck);
                canvas.sphere(at.add(0, height / 2, 0), 0.3F + 1.6F * Xform.out(struck),
                        Canvas.colour(0xFFF0C0, 0), Canvas.colour(0xFFD860, 0.6F * (1 - struck)));
            }
        }
    }

    private static final class Rewound extends Once {
        private final Vec3 from, to;

        Rewound(Vec3 from, Vec3 to) {
            super(20);
            this.from = from;
            this.to = to;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start;
            float fade = 1 - age / 20;
            for (int i = 0; i <= 8; i++) {
                float k = i / 8F;
                HourArt.ghost(canvas, from.lerp(to, k), fade * (0.15F + 0.6F * k), 0x80C0FF);
            }
            canvas.beam(from.add(0, 1, 0), to.add(0, 1, 0), 0.1F * fade, Canvas.colour(0xC0E0FF, fade));
            canvas.hoop(to.add(0, 1, 0), new Vec3(0, 1, 0), 0.4F + age * 0.08F, 0.12F, -age, NIGHT, 0x80C0FF, fade);
        }
    }

    private static final class Ripple extends Once {
        private final Vec3 centre;
        private final float reach;

        Ripple(Vec3 centre, float reach) {
            super(14);
            this.centre = centre;
            this.reach = reach;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float k = (time - start) / 14;
            canvas.groundRing(Minecraft.getInstance().level, centre, Math.max(0.2F, reach * Xform.out(k)), 1.2F, 1.2F,
                    0xFFD870, 1 - k);
        }
    }

    private static final class Midnight implements Effect {
        private final Vec3 centre;
        private final float start;
        private float endedAt = -1;

        Midnight(Vec3 centre, float start) {
            this.centre = centre;
            this.start = start;
        }

        void end() {
            if (endedAt < 0) {
                endedAt = SpellClock.now();
            }
        }

        @Override
        public boolean finished(float time) {
            return endedAt > 0 ? time - endedAt > 14 : time - start > ThirteenthHour.RESUMES_AT + 40;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            var level = Minecraft.getInstance().level;
            float age = time - start;
            float out = endedAt < 0 ? 1 : Math.max(0, 1 - (time - endedAt) / 14);
            float snap = Xform.ramp(age, 4, ThirteenthHour.STOPS_AT);
            canvas.projectedSeal(level, Canvas.CIRCLE_OUTER, centre, 14 * Xform.out(Xform.ramp(age, 0, 16)), 0, DEEP,
                    BRASS, 0.8F * out);
            Vec3 middle = centre.add(0, 0.12, 0);
            double short_ = -Math.PI / 2 - 4 * (1 - Xform.out(snap)), long_ = -Math.PI / 2 - 9 * (1 - Xform.out(snap));
            flat(canvas, middle, new Vec3(Math.cos(short_), 0, Math.sin(short_)), 7, 0.9F,
                    Canvas.colour(BRASS, 0.85F * out));
            flat(canvas, middle, new Vec3(Math.cos(long_), 0, Math.sin(long_)), 12, 0.5F,
                    Canvas.colour(IVORY, 0.85F * out));
            float dead = Xform.ramp(age, ThirteenthHour.STOPS_AT - 6, ThirteenthHour.STOPS_AT + 4) * out;
            canvas.wash(0x60687C, 0.3F * dead);
            ScreenFx.fog(0x70788C, 0.45F * dead);
            if (dead > 0) {
                canvas.groundRing(level, centre, (float) ThirteenthHour.MIDNIGHT_RADIUS, 0.6F, 2, 0x90A8E0,
                        0.6F * dead);
            }
        }
    }

    private static final class Thirteenth extends Once {
        private final Vec3 centre;
        private final int[] owing;

        Thirteenth(Vec3 centre, int[] owing) {
            super(52);
            this.centre = centre;
            this.owing = owing;
        }

        @Override
        public void tick(ClientLevel level, float time) {
            if ((int) (time - start) == 30) {
                ScreenFx.flash(centre, 0xFF8070, 0.6F);
                ScreenFx.shake(centre, 1.8F);
            }
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start;
            float fade = 1 - Xform.ramp(age, 40, 52);
            canvas.wash(0x100008, 0.35F * Xform.ramp(age, 0, 12) * fade);
            canvas.projectedSeal(Minecraft.getInstance().level, Canvas.CIRCLE_INNER, centre, 6, -age * 0.03F,
                    0x500810, 0xFF6050, fade);
            float struck = Xform.ramp(age, 30, 44);
            for (int id : owing) {
                Entity e = Minecraft.getInstance().level.getEntity(id);
                if (e == null) {
                    continue;
                }
                Vec3 at = e.getPosition(partial);
                HourArt.bell(canvas, at.add(0, e.getBbHeight() + 3, 0), 1.5F, Math.sin(age * 0.4) * 0.4, fade);
                if (age >= 30) {
                    canvas.beam(at.add(0, 14, 0), at, 1.4F * (1 - struck), Canvas.colour(0xFF7060, 1 - struck));
                    canvas.ring(at.add(0, 0.15, 0), 0.5F + 4 * Xform.out(struck), 0.6F, 0xFF6050, 1 - struck);
                }
            }
        }
    }
}
