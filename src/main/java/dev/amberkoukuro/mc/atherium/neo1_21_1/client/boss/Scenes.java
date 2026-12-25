package dev.amberkoukuro.mc.atherium.neo1_21_1.client.boss;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.BossKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.LeviathanFight;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

final class Scenes {
    private Scenes() {
    }

    private static Component name(BossKit.Style style) {
        return Component.translatable("entity.atherium." + switch (style) {
            case SLEEPER -> "sleeper_below";
            case BEYOND -> "one_beyond";
            case ARCHITECT -> "pale_architect";
            case LEVIATHAN -> "astral_leviathan";
            default -> "starless_mother";
        });
    }

    static void arrive(ClientKit kit, Cue cue) {
        BossKit.Style style = BossClient.style(cue.value());
        Vec3 centre = cue.origin();
        kit.effects.add(new Arrival(style, centre, cue.duration()));
        if (style == BossKit.Style.LEVIATHAN) {
            Cutscene.play(cue, descent(cue, centre).title(100, name(style), style.bright), cue.duration());
            return;
        }
        Cutscene.play(cue, Cutscene.Script.facing(cue.yaw())
                .shot(20, centre, -24, 0, 13, centre.add(0, 3, 0)).lens(78)
                .shot(56, centre, -15, 10, 5, centre.add(0, 3, 0)).lens(62)
                .shot(84, centre, -8, -4, 2, centre.add(0, 2.4, 0)).lens(48).tilt(-4)
                .shot(cue.duration() - 10, centre, -9, -3, 3, centre.add(0, 2.2, 0)).lens(54)
                .title(62, name(style), style.bright), cue.duration());
    }

    static void death(ClientKit kit, Cue cue) {
        BossKit.Style style = BossClient.style(cue.value());
        Vec3 at = cue.origin();
        if (style == BossKit.Style.LEVIATHAN) {
            kit.effects.add(LeviathanLateFx.lastLight(cue));
            Vec3 core = at.add(0, 2.1, 0);
            Cutscene.play(cue, Cutscene.Script.facing(cue.yaw())
                            .shot(14, at, -17, 7, 3, core).lens(70)
                            .shot(48, at, -15, -8, 4, core).lens(66).tilt(4)
                            .shot(92, at, -9, -4, 1, core).lens(46).tilt(-3)
                            .shot(116, at, -30, 0, 9, core).lens(84)
                            .shot(150, at, -24, 4, -0.5, at.add(0, 16, 0)).lens(88)
                            .shot(176, at, -13, 5, 2, at.add(0, 12, 0)).lens(68)
                            .shot(cue.duration() - 10, at, -7, 3, 0.5, at.add(0, -2.4, 0)).lens(56)
                            .title(112, Component.translatable("cutscene.atherium.falls", name(style)), style.bright),
                    cue.duration());
            return;
        }
        kit.effects.add(new Passing(style, at));
        Cutscene.play(cue, Cutscene.Script.facing(cue.yaw())
                        .shot(12, at, -9, 3, 3, at.add(0, 2, 0)).lens(60)
                        .shot(52, at, -5, -6, 3.5, at.add(0, 2.5, 0)).lens(48).tilt(5)
                        .shot(78, at, -13, -3, 7, at.add(0, 3, 0)).lens(82)
                        .shot(cue.duration() - 8, at, -16, 0, 8, at.add(0, 2, 0)).lens(70)
                        .title(68, Component.translatable("cutscene.atherium.falls", name(style)), style.bright),
                cue.duration());
    }

    private static Cutscene.Script descent(Cue cue, Vec3 centre) {
        Cutscene.Script script = Cutscene.Script.facing(cue.yaw());
        float length = cue.duration();
        for (int at : new int[]{1, 20, 40, 60, 80, 98}) {
            Vec3 head = centre.add(LeviathanFight.descent(at / length));
            script.shot(at, centre, -20 - at * 0.1, 0, 2.5, head).lens(at < 40 ? 62 : 70);
        }
        Vec3 under = centre.add(LeviathanFight.descent(0.86).multiply(0.34, 0, 0.34)).add(0, 3.5, 0);
        for (int at : new int[]{99, 114, 128, 142}) {
            Vec3 head = centre.add(LeviathanFight.descent(at / length));
            if (at == 99) {
                script.cut(at, under, 0, 0, 0, head).lens(78);
            } else {
                script.shot(at, under, 0, 0, 0, head).lens(74);
            }
        }
        return script;
    }

    private static final class Arrival implements Effect {
        private final BossKit.Style style;
        private final Vec3 centre;
        private final int duration;
        private final float start = SpellClock.now();
        private boolean landed;

        Arrival(BossKit.Style style, Vec3 centre, int duration) {
            this.style = style;
            this.centre = centre;
            this.duration = duration;
        }

        @Override
        public boolean finished(float time) {
            return time - start > duration + 20;
        }

        @Override
        public void tick(ClientLevel level, float time) {
            float age = time - start;
            float haze = style == BossKit.Style.LEVIATHAN ? 0.15F : 0.5F;
            ScreenFx.fog(style.deep, haze * (1 - Xform.ramp(age, duration - 20, duration)));
            if (age > 20 && age < duration) {
                ScreenFx.shake(centre, 0.08F + 0.3F * Xform.ramp(age, 20, duration));
            }
            if (!landed && age >= duration - 4) {
                landed = true;
                ScreenFx.flash(centre, style.bright, 0.8F, 0.9F);
                ScreenFx.shake(centre, 1.6F);
            }
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start;
            boolean pillar = style != BossKit.Style.LEVIATHAN;
            float gather = Xform.ramp(age, 0, duration - 4);
            float after = Xform.ramp(age, duration - 4, duration + 20);
            float alpha = Xform.ramp(age, 0, 12) * (1 - after);
            Vec3 ground = centre.add(0, 0.1, 0), top = centre.add(0, 40, 0);
            Vec3 foot = top.lerp(ground, Xform.in(age / 45));
            if (pillar) {
                canvas.beam(top, foot, 2.5F + 5 * gather, Canvas.colour(style.bright, 0.35F * alpha));
                canvas.beam(top, foot, 0.7F + 1.2F * gather, Canvas.colour(0xFFFFFF, 0.7F * alpha));
            }
            canvas.seal(Canvas.CIRCLE_OUTER, ground, 3 + 11 * Xform.out(gather), time * 0.04F, style.deep,
                    style.bright, alpha);
            canvas.seal(Canvas.CIRCLE_INNER, ground.add(0, 0.03, 0), 2 + 6 * Xform.out(gather), -time * 0.07F,
                    style.deep, style.bright, alpha);
            for (int i = 0; i < 3; i++) {
                float in = Xform.ramp(age, 18 + i * 14, 70 + i * 12);
                if (in > 0 && in < 1) {
                    canvas.hoop(centre.add(0, 2 + i * 1.6, 0), new Vec3(Math.sin(i * 2), 2.5, Math.cos(i * 2)),
                            16 * (1 - in) + 1, 0.5F, time * 0.05F, style.deep, style.bright, in * alpha);
                }
            }
            Vec3 heart = centre.add(0, 2.2, 0);
            float swell = Xform.in(Xform.ramp(age, 45, duration - 6));
            if (pillar) {
                canvas.sphere(heart, 0.2F + 2.6F * swell, Canvas.colour(style.deep, 0.1F * alpha),
                        Canvas.colour(style.bright, 0.75F * alpha * swell));
                canvas.sprite(heart, 2 + 9 * swell, Canvas.colour(style.bright, 0.55F * alpha));
            }
            if (after > 0) {
                canvas.hoop(heart, new Vec3(0, 1, 0), 2 + 20 * Xform.out(after), 1.4F, 0, style.deep, style.bright,
                        1 - after);
            }
        }
    }

    private static final class Passing implements Effect {
        private static final int BREAKS = 80, LASTS = 130;

        private final BossKit.Style style;
        private final Vec3 at;
        private final float start = SpellClock.now();
        private boolean broke;

        Passing(BossKit.Style style, Vec3 at) {
            this.style = style;
            this.at = at;
        }

        @Override
        public boolean finished(float time) {
            return time - start > LASTS;
        }

        @Override
        public void tick(ClientLevel level, float time) {
            float age = time - start;
            if (age < BREAKS) {
                ScreenFx.shake(at, 0.1F + 0.5F * age / BREAKS);
            } else if (!broke) {
                broke = true;
                ScreenFx.flash(at.add(0, 2, 0), 0xFFFFFF, 0.95F, 0.92F);
                ScreenFx.shake(at, 1.8F);
            }
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start;
            float p = Xform.ramp(age, 0, BREAKS);
            float after = Xform.ramp(age, BREAKS, LASTS);
            Vec3 heart = at.add(0, 1.6 + 2 * p, 0);
            Random random = new Random(17);
            for (int i = 0; i < 22; i++) {
                Vec3 way = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.6 + 0.2, random.nextGaussian())
                        .normalize();
                float from = i * (BREAKS - 16) / 22F;
                float out = Xform.out(Xform.ramp(age, from, from + 12)) * (1 - after);
                if (out > 0.01F) {
                    float wobble = 1 + 0.15F * Mth.sin(time * 0.9F + i);
                    canvas.beam(heart, heart.add(way.scale((3 + 7 * p) * out * wobble)), 0.55F * out,
                            Canvas.colour(style.bright, 0.75F * out));
                    canvas.beam(heart, heart.add(way.scale((2 + 4 * p) * out)), 0.2F * out,
                            Canvas.colour(0xFFFFFF, 0.9F * out));
                }
            }
            canvas.sprite(heart, 2 + 6 * p + 8 * after, Canvas.colour(style.bright, 0.7F * (1 - after)));
            if (age >= BREAKS) {
                float grown = Xform.out(after);
                canvas.sphere(heart, 1 + 13 * grown, Canvas.colour(style.bright, 0),
                        Canvas.colour(style.bright, 0.8F * (1 - after)));
                canvas.hoop(heart, new Vec3(0, 1, 0), 2 + 22 * grown, 1.6F, 0, style.deep, style.bright, 1 - after);
                canvas.seal(Canvas.CIRCLE_OUTER, at.add(0, 0.1, 0), 6 + 6 * grown, time * 0.02F, style.deep,
                        style.bright, 1 - after);
                Random motes = new Random(5);
                for (int i = 0; i < 60; i++) {
                    Vec3 way = new Vec3(motes.nextGaussian(), motes.nextGaussian(), motes.nextGaussian()).normalize();
                    Vec3 mote = heart.add(way.scale(2 + 9 * grown * (0.4 + motes.nextDouble())))
                            .add(0, 5 * after * after, 0);
                    canvas.sprite(mote, 0.45F, Canvas.colour(style.bright, 0.9F * (1 - after)));
                }
            }
        }
    }
}
