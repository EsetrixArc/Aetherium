package dev.amberkoukuro.mc.atherium.neo1_21_1.client.ritual;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.ritual.Circle;
import dev.amberkoukuro.mc.atherium.neo1_21_1.ritual.Kind;
import dev.amberkoukuro.mc.atherium.neo1_21_1.ritual.Tier;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Random;

final class RiteVisual implements Effect {
    private static final int AFTER = 90;

    private final Vec3 floor;
    private final Tier tier;
    private final Kind kind;
    private final int rgb, deep;
    private final float start;
    private final int duration;
    private List<Vec3> pedestals = List.of();
    private float stability = 1, shown = 1, heard, ended = -1;
    private boolean success, struck;

    RiteVisual(Vec3 floor, Tier tier, Kind kind, int rgb, int age, int duration) {
        this.floor = floor;
        this.tier = tier;
        this.kind = kind;
        this.rgb = rgb;
        this.deep = darken(rgb, 0.55F);
        this.start = SpellClock.now() - age;
        this.duration = duration;
        this.heard = SpellClock.now();
    }

    private static int darken(int rgb, float k) {
        return (int) ((rgb >> 16 & 255) * k) << 16 | (int) ((rgb >> 8 & 255) * k) << 8 | (int) ((rgb & 255) * k);
    }

    void hear(Cue cue) {
        heard = SpellClock.now();
        pedestals = cue.points();
        stability = cue.value() / 1000F;
    }

    void end(boolean well) {
        if (ended < 0) {
            ended = SpellClock.now();
            success = well;
        }
    }

    boolean ended() {
        return ended >= 0;
    }

    @Override
    public boolean finished(float time) {
        return ended >= 0 ? time - ended > AFTER : time - heard > 40;
    }

    @Override
    public void tick(ClientLevel level, float time) {
        shown += (stability - shown) * 0.2F;
        if (ended >= 0 && !struck) {
            struck = true;
            Vec3 middle = floor.add(0, 2, 0);
            ScreenFx.flash(middle, success ? rgb : 0xE03028, success ? 0.55F : 0.7F, 0.86F);
            ScreenFx.shake(middle, success ? 0.4F * tier.ordinal() + 0.3F : 1.2F);
        }
        if (ended < 0 && time - start > duration - 60 && tier != Tier.LESSER) {
            ScreenFx.shake(floor, 0.25F);
        }
    }

    @Override
    public void draw(Canvas canvas, float time, float partial) {
        if (ended >= 0) {
            float after = time - ended;
            if (success) {
                finish(canvas, time, after);
            } else {
                broken(canvas, after);
            }
            return;
        }
        float age = time - start;
        float p = Mth.clamp(age / duration, 0, 1);
        float appear = Xform.ease(Xform.ramp(age, 0, 25));
        float gather = Xform.ease(Xform.ramp(age, duration - 60, duration));
        float flicker = 1 - (1 - shown) * 0.55F * Math.abs(Mth.sin(time * 1.7F) * Mth.sin(time * 0.53F));
        float alpha = appear * flicker;
        float radius = tier.radius + 0.5F;
        Vec3 ground = floor.add(0, 0.08, 0);
        float turn = time * 0.012F + gather * gather * 4;

        canvas.seal(Canvas.CIRCLE_OUTER, ground, radius * 1.12F * appear, turn, deep, rgb, 0.9F * alpha);
        canvas.seal(Canvas.CIRCLE_INNER, ground.add(0, 0.02, 0), radius * (0.35F + 0.3F * p) * appear, -turn * 1.8F,
                deep, rgb, (0.5F + 0.5F * p) * alpha);
        canvas.curtain(ground, radius * appear, 0.35F + 1.1F * p + 1.5F * gather, deep, (0.1F + 0.12F * p) * alpha);
        canvas.ring(ground, radius * appear, 0.35F, rgb, 0.4F * alpha);

        Vec3 apex = apex(p, gather, time);
        float woven = Xform.ramp(age, 20, 60) * alpha;
        for (Vec3 pedestal : pedestals) {
            Vec3 top = pedestal.add(0, 1.0, 0);
            thread(canvas, top, apex, time, 0.07F + 0.08F * p, woven * 0.7F);
            canvas.beam(top, floor.add(0, 0.15, 0), 0.08F, Canvas.colour(rgb, 0.4F * woven));
            canvas.sprite(top, 0.9F, Canvas.colour(rgb, 0.5F * woven));
        }
        ClientLevel level = Minecraft.getInstance().level;
        int i = 0;
        for (int[] at : tier.pillars()) {
            BlockPos base = Circle.stands(level, BlockPos.containing(floor).offset(at[0], 0, at[1]));
            Vec3 top = Vec3.atBottomCenterOf(base).add(0, tier.pillarHeight + 0.15, 0);
            float lit = Xform.ramp(age, 30 + i * 8, 60 + i * 8) * alpha;
            canvas.sprite(top, 1.3F + 0.3F * Mth.sin(time * 0.2F + i), Canvas.colour(rgb, 0.85F * lit));
            thread(canvas, top, apex, time + i * 7, 0.1F + 0.14F * p, lit * (0.45F + 0.55F * p));
            canvas.hoop(top.add(0, 0.1, 0), new Vec3(0, 1, 0), 0.55F, 0.12F, -time * 0.1F, deep, rgb, lit * 0.8F);
            i++;
        }

        float heart = 0.6F + 1.4F * p + 2 * gather;
        canvas.sphere(apex, 0.12F + 0.25F * p + 0.45F * gather, Canvas.colour(0xFFFFFF, 0.85F * woven),
                Canvas.colour(rgb, 0.1F * woven));
        canvas.sprite(apex, heart * 2.2F, Canvas.colour(rgb, 0.45F * woven));
        for (int h = 0; h < 1 + tier.ordinal(); h++) {
            double a = time * (0.03 + 0.017 * h) + h * 2.1;
            Vec3 axis = new Vec3(Math.sin(a) * 0.8, Math.cos(a * 0.7), Math.cos(a) * 0.8);
            canvas.hoop(apex, axis, (0.7F + 0.45F * h) * (1 + gather * 0.6F) * appear, 0.09F, (float) a * 2, deep,
                    rgb, 0.85F * woven);
        }

        Random random = new Random(41);
        int motes = 24 + 28 * tier.ordinal();
        for (int m = 0; m < motes; m++) {
            double angle = random.nextDouble() * Math.PI * 2 + time * 0.02, offset = random.nextDouble();
            double rise = (offset + time * (0.006 + 0.006 * random.nextDouble()) * (1 + gather)) % 1;
            double out = radius * (1 - rise * rise);
            Vec3 at = floor.add(Math.cos(angle) * out, rise * (apex.y - floor.y) + 0.1, Math.sin(angle) * out);
            canvas.sprite(at, 0.12F + 0.1F * (float) random.nextDouble(),
                    Canvas.colour(rgb, alpha * Mth.sin((float) (rise * Math.PI)) * (0.35F + 0.65F * p)));
        }

        if (gather > 0) {
            column(canvas, 6 + 40 * gather, 0.2F + 1.1F * gather, gather * alpha);
        }
        if (shown < 0.6F) {
            cracks(canvas, radius, (0.6F - shown) / 0.6F * appear);
        }
    }

    private Vec3 apex(float p, float gather, float time) {
        return floor.add(0, 2.6 + tier.ordinal() * 0.9 * p + gather * 0.8 + Mth.sin(time * 0.07F) * 0.12, 0);
    }

    private void thread(Canvas canvas, Vec3 from, Vec3 to, float time, float width, float alpha) {
        if (alpha <= 0.01F) {
            return;
        }
        Vec3 last = from;
        for (int i = 1; i <= 8; i++) {
            double t = i / 8.0;
            Vec3 next = from.lerp(to, t).add(0, Math.sin(t * Math.PI) * 0.5, 0);
            canvas.beam(last, next, width, Canvas.colour(rgb, alpha * 0.8F));
            last = next;
        }
        double bead = (time * 0.035) % 1;
        canvas.sprite(from.lerp(to, bead).add(0, Math.sin(bead * Math.PI) * 0.5, 0), width * 5,
                Canvas.colour(0xFFFFFF, alpha));
    }

    private void column(Canvas canvas, double height, float width, float alpha) {
        Vec3 foot = floor.add(0, 0.1, 0), top = floor.add(0, height, 0);
        canvas.beam(foot, top, width * 2.6F, Canvas.colour(rgb, 0.3F * alpha));
        canvas.beam(foot, top, width, Canvas.colour(rgb, 0.7F * alpha));
        canvas.beam(foot, top, width * 0.35F, Canvas.colour(0xFFFFFF, 0.8F * alpha));
    }

    private void cracks(Canvas canvas, float radius, float amount) {
        Random random = new Random(7);
        for (int i = 0; i < 9; i++) {
            double angle = i * Math.PI * 2 / 9 + random.nextDouble() * 0.4;
            Vec3 last = floor.add(0, 0.12, 0);
            for (int s = 1; s <= 5; s++) {
                double a = angle + (random.nextDouble() - 0.5) * 0.45, out = radius * s / 5.0 * amount;
                Vec3 next = floor.add(Math.cos(a) * out, 0.12, Math.sin(a) * out);
                canvas.beam(last, next, 0.16F, Canvas.colour(0xFF3A2A, amount));
                last = next;
            }
        }
    }

    private void finish(Canvas canvas, float time, float after) {
        float fade = 1 - Xform.ramp(after, 30, AFTER);
        float out = Xform.out(Xform.ramp(after, 0, 40));
        float radius = tier.radius + 0.5F;
        Vec3 ground = floor.add(0, 0.08, 0);
        ClientLevel level = Minecraft.getInstance().level;
        Vec3 apex = apex(1, 1, time);

        canvas.seal(Canvas.CIRCLE_OUTER, ground, radius * (1.12F + 0.5F * out), time * 0.03F, deep, rgb,
                0.75F * fade);
        canvas.groundRing(level, floor, radius + out * (6 + 6 * tier.ordinal()), 1.0F, 0.6F, deep,
                0.8F * (1 - Xform.ramp(after, 8, 40)));
        float shrink = 1 - Xform.ramp(after, 6, 30);
        if (kind != Kind.METEOR && shrink > 0) {
            column(canvas, 48, (0.3F + tier.ordinal() * 0.6F) * shrink, 0.7F * shrink);
        }
        canvas.sprite(apex, 9 * (1 - Xform.ramp(after, 0, 14)), Canvas.colour(0xFFFFFF, 1 - Xform.ramp(after, 0, 14)));

        Random random = new Random(19);
        switch (kind) {
            case CLEAR_WEATHER -> {
                Vec3 sun = apex.add(0, out * 14, 0);
                canvas.sphere(sun, 0.6F + out, Canvas.colour(0xFFFFF0, fade), Canvas.colour(rgb, 0.2F * fade));
                canvas.sprite(sun, 5 + out * 8, Canvas.colour(rgb, 0.6F * fade));
                for (int i = 0; i < 12; i++) {
                    double a = i * Math.PI / 6 + time * 0.02;
                    canvas.beam(sun, sun.add(Math.cos(a) * 9 * out, Math.sin(a) * 9 * out, 0), 0.3F,
                            Canvas.colour(rgb, 0.5F * fade));
                }
            }
            case STORM -> {
                for (int i = 0; i < 26; i++) {
                    double a = random.nextDouble() * Math.PI * 2, far = out * (3 + random.nextDouble() * 10);
                    Vec3 at = floor.add(Math.cos(a) * far, 8 + out * 6 + random.nextDouble() * 3,
                            Math.sin(a) * far);
                    canvas.puff(Canvas.CLOUD, at, 5 + 3 * out, i, Canvas.colour(0x2A3048, 0.7F * fade));
                }
                if (((int) after) % 7 < 2 && after < 50) {
                    bolt(canvas, apex.add(0, 16, 0), apex, (long) after / 7, fade);
                }
            }
            case SANCTIFY -> {
                for (int i = 0; i < 3; i++) {
                    float wave = Xform.out(Xform.ramp(after, i * 9, i * 9 + 40));
                    canvas.hoop(floor.add(0, 1 + i * 1.3, 0), new Vec3(0, 1, 0), radius + wave * 20, 0.45F, 0, deep,
                            rgb, (1 - wave) * 0.55F);
                }
            }
            case FORGET -> {
                for (int i = 0; i < 70; i++) {
                    double a = random.nextDouble() * Math.PI * 2, far = 0.5 + out * random.nextDouble() * 9;
                    Vec3 at = apex.add(Math.cos(a) * far, out * random.nextDouble() * 5 - 1, Math.sin(a) * far);
                    canvas.sprite(at, 0.25F, Canvas.colour(rgb, fade * (float) random.nextDouble()));
                }
            }
            case BLOOM -> {
                float reach = radius + Xform.ramp(after, 0, 80) * 12;
                canvas.groundRing(level, floor, reach, 2, 0.4F, rgb, fade);
                for (int i = 0; i < 90; i++) {
                    double a = random.nextDouble() * Math.PI * 2, far = Math.sqrt(random.nextDouble()) * reach;
                    double x = floor.x + Math.cos(a) * far, z = floor.z + Math.sin(a) * far;
                    double y = Canvas.groundY(level, x, z, floor.y) + 0.2 + (after * 0.03 + i * 0.17) % 1.6;
                    canvas.sprite(new Vec3(x, y, z), 0.22F,
                            Canvas.colour(i % 4 == 0 ? 0xF8B8D0 : rgb, fade * 0.9F));
                }
            }
            case ATTUNE -> {
                for (int i = 0; i < 5; i++) {
                    float drop = Xform.ramp(after, i * 6, i * 6 + 30);
                    canvas.hoop(floor.add(0, 7 * (1 - drop) + 0.3 + i * 0.05, 0), new Vec3(0, 1, 0),
                            2.6F - drop * 1.5F, 0.28F, i + time * 0.08F, deep, rgb, fade * (drop > 0 ? 1 : 0));
                }
            }
            case METEOR -> {
                float rise = Xform.ramp(after, 0, 18);
                column(canvas, 40 + 180 * rise, 1.6F * (1 - Xform.ramp(after, 24, 60)),
                        1 - Xform.ramp(after, 24, 60));
                Vec3 star = floor.add(0, 90, 0);
                float glint = Xform.ramp(after, 16, 24) * (1 - Xform.ramp(after, 30, 60));
                canvas.sprite(star, 34 * glint, Canvas.colour(0xFFF0D0, glint));
                canvas.beam(star.add(-30 * glint, 0, 0), star.add(30 * glint, 0, 0), 1.4F,
                        Canvas.colour(rgb, glint));
                canvas.beam(star.add(0, 0, -30 * glint), star.add(0, 0, 30 * glint), 1.4F,
                        Canvas.colour(rgb, glint));
            }
            case SUMMON -> {
                for (int i = 0; i < 40; i++) {
                    double a = random.nextDouble() * Math.PI * 2 + after * 0.12, far = radius * (1 - out * 0.8);
                    Vec3 at = floor.add(Math.cos(a) * far, random.nextDouble() * 5 * out, Math.sin(a) * far);
                    canvas.puff(Canvas.CLOUD, at, 1.6F, i, Canvas.colour(0x200818, 0.7F * fade));
                    canvas.sprite(at, 0.3F, Canvas.colour(rgb, fade));
                }
            }
            case DAWN -> {
                float rise = Xform.out(Xform.ramp(after, 0, 70));
                Vec3 sun = floor.add(22, -2 + rise * 20, 0);
                canvas.sphere(sun, 2.2F, Canvas.colour(0xFFF8E0, fade), Canvas.colour(rgb, 0.3F * fade));
                canvas.sprite(sun, 16, Canvas.colour(rgb, 0.55F * fade));
                for (int i = 0; i < 9; i++) {
                    double a = i * Math.PI / 8;
                    double reach = 6 + 5 * Mth.sin(time * 0.08F + i);
                    canvas.beam(sun, sun.add(0, Math.sin(a) * reach * rise, Math.cos(a) * reach * rise), 0.45F,
                            Canvas.colour(0xFFD890, 0.45F * fade));
                }
                canvas.groundRing(level, floor, radius + Xform.ramp(after, 0, 60) * 30, 3, 0.8F, rgb,
                        0.6F * fade);
            }
            case DUSK -> {
                Vec3 moon = floor.add(0, 18 - out * 6, 0);
                canvas.sprite(moon, 7, Canvas.colour(rgb, 0.45F * fade));
                for (int i = 0; i <= 14; i++) {
                    double a = -Math.PI * 0.62 + Math.PI * 1.24 * i / 14;
                    float thick = 0.25F + 0.6F * Mth.cos((float) (a / 1.24));
                    canvas.sprite(moon.add(Math.cos(a) * 2.4, Math.sin(a) * 2.4, 0), thick * 1.5F,
                            Canvas.colour(0xE8ECFF, fade));
                }
                for (int i = 0; i < 70; i++) {
                    double a = random.nextDouble() * Math.PI * 2, b = random.nextDouble() * Math.PI / 2;
                    Vec3 at = floor.add(Math.cos(a) * Math.cos(b) * 16, 3 + Math.sin(b) * 16,
                            Math.sin(a) * Math.cos(b) * 16);
                    float lit = Xform.ramp(after, i / 3F, i / 3F + 8);
                    canvas.sprite(at, 0.3F, Canvas.colour(0xDCE4FF, fade * lit * (0.6F + 0.4F
                            * Mth.sin(time * 0.3F + i))));
                }
            }
            case WARD -> {
                float wide = Xform.out(Xform.ramp(after, 0, 45)) * 32;
                for (int i = 0; i < 6; i++) {
                    double up = i * Math.PI / 13;
                    canvas.hoop(floor.add(0, Math.sin(up) * wide * 0.6, 0), new Vec3(0, 1, 0),
                            (float) (Math.cos(up) * wide), 0.3F, i + time * 0.02F, deep, rgb, 0.6F * fade);
                }
                canvas.groundRing(level, floor, wide, 2, 2.5F, rgb, fade);
            }
            case RECALL -> {
                for (int i = 0; i < 60; i++) {
                    float fall = Xform.ramp(after, i * 0.5F, i * 0.5F + 30);
                    double a = i * 0.7 + fall * 6, far = 3.5 * (1 - fall) + 0.2;
                    Vec3 at = floor.add(Math.cos(a) * far, 16 * (1 - fall) + 0.6, Math.sin(a) * far);
                    canvas.sprite(at, 0.35F, Canvas.colour(i % 5 == 0 ? 0xFFFFFF : rgb, fade * (fall > 0 ? 1 : 0)));
                }
                float kindle = Xform.ramp(after, 24, 40);
                canvas.sphere(floor.add(0, 1.2, 0), 0.7F * kindle, Canvas.colour(0xFFFFFF, 0.7F * fade * kindle),
                        Canvas.colour(rgb, 0.15F * fade * kindle));
            }
            case DREAM -> {
                float wide = radius + Xform.out(Xform.ramp(after, 0, 70)) * 30;
                canvas.groundRing(level, floor, wide, 3, 3, rgb, 0.9F * fade);
                canvas.groundRing(level, floor, wide * 0.65F, 1.5F, 1.2F, rgb, 0.5F * fade);
                for (int i = 0; i < 220; i++) {
                    double a = random.nextDouble() * Math.PI * 2, far = Math.sqrt(random.nextDouble()) * wide;
                    double drift = (random.nextDouble() + time * 0.006) % 1;
                    double x = floor.x + Math.cos(a) * far + Math.sin(time * 0.05 + i) * 0.5,
                            z = floor.z + Math.sin(a) * far;
                    canvas.sprite(new Vec3(x, floor.y + 9 * (1 - drift), z), 0.22F,
                            Canvas.colour(i % 6 == 0 ? 0xFFFFFF : rgb, fade * Mth.sin((float) (drift * Math.PI))));
                }
            }
            case SKYROCK -> {
                Vec3 isle = floor.add(0, 26, 0);
                canvas.beam(floor, isle, 1.4F * fade + 0.2F, Canvas.colour(rgb, 0.3F * fade));
                for (int i = 0; i < 4; i++) {
                    float turn = Xform.ramp(after, i * 8, i * 8 + 30);
                    canvas.hoop(isle.add(0, -i * 1.6, 0), new Vec3(0, 1, 0), 8 - i * 1.6F, 0.35F,
                            time * 0.04F + i, deep, rgb, fade * turn);
                }
                canvas.groundRing(level, floor, radius + out * 7, 1.5F, 1.5F, 0xC8A878, 1 - Xform.ramp(after, 10, 50));
                for (int i = 0; i < 46; i++) {
                    double a = random.nextDouble() * Math.PI * 2, far = 1 + random.nextDouble() * 7;
                    double climb = Xform.ramp(after, (float) random.nextDouble() * 30,
                            40 + (float) random.nextDouble() * 45);
                    Vec3 at = floor.add(Math.cos(a) * far * (1 - climb * 0.4), climb * (19 + random.nextDouble() * 6),
                            Math.sin(a) * far * (1 - climb * 0.4));
                    canvas.beam(at.add(0, -0.7, 0), at, 0.22F, Canvas.colour(0x9A8060, fade));
                    canvas.sprite(at, 0.45F, Canvas.colour(i % 3 == 0 ? rgb : 0xC8B090, 0.8F * fade));
                }
            }
            case BARGAIN -> {
                float open = Xform.ramp(after, 0, 16) * (1 - Xform.ramp(after, 45, 75));
                for (int i = 0; i < 24; i++) {
                    double a = i * Math.PI / 12 + time * 0.09;
                    double far = radius * (0.4 + out * 0.8);
                    canvas.sprite(floor.add(Math.cos(a) * far, 0.6 + Math.abs(Math.sin(a * 3 + time * 0.2)),
                            Math.sin(a) * far), 0.3F, Canvas.colour(i % 2 == 0 ? rgb : 0xFFF0B0, fade));
                }
                Vec3 left = floor.add(-1.1, 0, 0), right = floor.add(1.1, 0, 0), crown = floor.add(0, 4.2, 0);
                int gold = Canvas.colour(rgb, open);
                canvas.beam(left, left.add(0, 3, 0), 0.18F, gold);
                canvas.beam(right, right.add(0, 3, 0), 0.18F, gold);
                canvas.beam(left.add(0, 3, 0), crown, 0.18F, gold);
                canvas.beam(right.add(0, 3, 0), crown, 0.18F, gold);
                canvas.sprite(floor.add(0, 2, 0), 4.5F, Canvas.colour(rgb, 0.3F * open));
            }
            case VIGIL -> {
                Vec3 moon = floor.add(0, 11, 0);
                canvas.sphere(moon, 0.4F + 1.8F * out, Canvas.colour(0xF0F4FF, 0.9F * fade),
                        Canvas.colour(rgb, 0.25F * fade));
                canvas.sprite(moon, 12 * out, Canvas.colour(rgb, 0.4F * fade));
                canvas.hoop(moon, new Vec3(0.2, 1, 0.1), 3.4F * out, 0.15F, time * 0.05F, deep, rgb, fade);
                for (int i = 0; i < 90; i++) {
                    double a = random.nextDouble() * Math.PI * 2, far = Math.sqrt(random.nextDouble()) * radius * 1.4;
                    double drop = (random.nextDouble() + after * 0.025) % 1;
                    Vec3 at = floor.add(Math.cos(a) * far, 10 * (1 - drop), Math.sin(a) * far);
                    canvas.beam(at.add(0, 0.6, 0), at, 0.05F, Canvas.colour(0xDCE6FF, fade * out));
                }
            }
            default -> {
                for (int i = 0; i < 40; i++) {
                    double a = random.nextDouble() * Math.PI * 2, b = random.nextDouble() * Math.PI - Math.PI / 2;
                    Vec3 at = apex.add(new Vec3(Math.cos(a) * Math.cos(b), Math.sin(b), Math.sin(a) * Math.cos(b))
                            .scale(out * 4));
                    canvas.sprite(at, 0.3F, Canvas.colour(rgb, fade));
                }
            }
        }
    }

    private void bolt(Canvas canvas, Vec3 from, Vec3 to, long seed, float alpha) {
        Random random = new Random(seed * 31 + 5);
        Vec3 last = from;
        for (int i = 1; i <= 9; i++) {
            Vec3 next = from.lerp(to, i / 9.0);
            if (i < 9) {
                next = next.add(random.nextGaussian() * 0.8, 0, random.nextGaussian() * 0.8);
            }
            canvas.beam(last, next, 0.35F, Canvas.colour(0xBFD4FF, alpha));
            last = next;
        }
    }

    private void broken(Canvas canvas, float after) {
        float fade = 1 - Xform.ramp(after, 10, 50);
        if (fade <= 0) {
            return;
        }
        float out = Xform.out(Xform.ramp(after, 0, 24));
        float radius = tier.radius + 0.5F;
        cracks(canvas, radius * 1.3F, fade);
        canvas.seal(Canvas.CIRCLE_OUTER, floor.add(0, 0.08, 0), radius * 1.12F, 0, 0x801810, 0xFF4030, fade);
        canvas.groundRing(Minecraft.getInstance().level, floor, radius + out * 6, 1.2F, 1.2F, 0xFF4030,
                1 - Xform.ramp(after, 6, 28));
        Random random = new Random(3);
        for (int i = 0; i < 36; i++) {
            double a = random.nextDouble() * Math.PI * 2, speed = 2 + random.nextDouble() * 6;
            double lift = 2 + random.nextDouble() * 4, t = after / 20.0;
            Vec3 at = floor.add(Math.cos(a) * speed * t, 2 + lift * t - 5 * t * t, Math.sin(a) * speed * t);
            Vec3 behind = at.add(-Math.cos(a) * 0.5, -(lift - 10 * t) * 0.08, -Math.sin(a) * 0.5);
            canvas.beam(behind, at, 0.14F, Canvas.colour(i % 3 == 0 ? 0xFFB070 : rgb, fade));
        }
    }
}
