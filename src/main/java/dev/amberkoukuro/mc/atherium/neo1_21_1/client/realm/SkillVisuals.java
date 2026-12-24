package dev.amberkoukuro.mc.atherium.neo1_21_1.client.realm;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ClientKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Effect;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ScreenFx;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Xform;
import dev.amberkoukuro.mc.atherium.neo1_21_1.realm.Realms;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** The three skills: Inversion, Heaven's Gate and the moment of ascension. */
final class SkillVisuals {
    private static ClientLevel level() {
        return Minecraft.getInstance().level;
    }

    /** The ground's weight turned upside down, then returned all at once. */
    static final class Inversion implements Effect {
        private final Vec3 centre;
        private final int[] caught;
        private final float start;
        private boolean slammed;

        Inversion(Cue cue, float start) {
            this.centre = cue.origin();
            this.caught = cue.entities().clone();
            this.start = start;
        }

        @Override
        public boolean finished(float time) {
            return time - start > Realms.INVERSION_END + 20;
        }

        @Override
        public void tick(ClientLevel level, float time) {
            float age = time - start;
            var random = level.random;
            if (age < Realms.INVERSION_SLAM) {
                for (int i = 0; i < 6; i++) {
                    double a = random.nextDouble() * Math.PI * 2;
                    double r = Math.sqrt(random.nextDouble()) * Realms.INVERSION_RADIUS;
                    level.addParticle(ParticleTypes.REVERSE_PORTAL, centre.x + Math.cos(a) * r,
                            centre.y + 0.1, centre.z + Math.sin(a) * r, 0, 0.35, 0);
                }
            }
            if (!slammed && age >= Realms.INVERSION_SLAM + 6) {
                slammed = true;
                ScreenFx.shake(centre, 2.2F);
                ScreenFx.flash(centre, 0xF4E8FF, 0.3F);
                for (int i = 0; i < 90; i++) {
                    double a = random.nextDouble() * Math.PI * 2;
                    double r = Math.sqrt(random.nextDouble()) * Realms.INVERSION_RADIUS;
                    level.addParticle(ParticleTypes.POOF, centre.x + Math.cos(a) * r, centre.y + 0.2,
                            centre.z + Math.sin(a) * r, 0, 0.12, 0);
                }
            }
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start, radius = (float) Realms.INVERSION_RADIUS;
            float there = Xform.ramp(age, 0, 8) * (1 - Xform.ramp(age, Realms.INVERSION_END, Realms.INVERSION_END + 18));
            float grow = Xform.out(age / 10);
            canvas.seal(Canvas.CIRCLE_OUTER, centre.add(0, 0.08, 0), radius * grow, age * 0.025F, Fx.DEEP_VIOLET,
                    Fx.VIOLET, there);
            canvas.seal(Canvas.CIRCLE_INNER, centre.add(0, 0.1, 0), radius * 0.55F * grow, -age * 0.05F, Fx.DEEP_VIOLET,
                    Fx.PALE_VIOLET, there);
            canvas.groundRing(level(), centre, radius * grow, 1.6F, 0.9F, Fx.VIOLET, there);
            float rising = there * (1 - Xform.ramp(age, Realms.INVERSION_SLAM - 8, Realms.INVERSION_SLAM));
            // Streaks of weight falling the wrong way.
            for (int i = 0; i < 46; i++) {
                double a = i * 2.399963, r = Math.sqrt((i * 0.618034) % 1) * radius;
                float life = (age * 0.055F + i * 0.377F) % 1;
                Vec3 at = centre.add(Math.cos(a) * r, life * 11, Math.sin(a) * r);
                canvas.beam(at, at.add(0, 1.4, 0), 0.09F, Canvas.colour(Fx.VIOLET,
                        rising * (float) Math.sin(life * Math.PI)));
            }
            for (int id : caught) {
                Vec3 at = ClientKit.tracked(id, null, partial);
                if (at == null) {
                    continue;
                }
                canvas.hoop(at, new Vec3(Math.sin(age * 0.1 + id), 1, Math.cos(age * 0.13 + id)), 1.15F, 0.22F,
                        age * 0.2F, Fx.DEEP_VIOLET, Fx.VIOLET, there);
                canvas.beam(new Vec3(at.x, centre.y, at.z), at, 0.18F, Canvas.colour(Fx.VIOLET, 0.6F * rising));
            }
            // The golden ceiling, and what comes down from it.
            float ceiling = Xform.ramp(age, Realms.INVERSION_HANG - 16, Realms.INVERSION_HANG)
                    * (1 - Xform.ramp(age, Realms.INVERSION_SLAM + 8, Realms.INVERSION_SLAM + 22));
            double drop = Xform.in((age - Realms.INVERSION_SLAM) / 6);
            Vec3 top = centre.add(0, 13 - 11.5 * drop, 0);
            canvas.seal(Canvas.CIRCLE_OUTER, top, radius * 0.95F, -age * 0.06F, Fx.DEEP_GOLD, Fx.GOLD, ceiling);
            canvas.seal(Canvas.CIRCLE_INNER, top.add(0, 0.05, 0), radius * 0.5F, age * 0.09F, Fx.DEEP_GOLD,
                    Fx.PALE_GOLD, ceiling);
            if (age >= Realms.INVERSION_SLAM && age < Realms.INVERSION_SLAM + 16) {
                float alpha = 1 - Xform.ramp(age, Realms.INVERSION_SLAM + 5, Realms.INVERSION_SLAM + 16);
                canvas.curtain(centre, radius, 9, Fx.DEEP_GOLD, alpha * 0.3F);
                for (int i = 0; i < 9; i++) {
                    double a = i * 2.399963, r = Math.sqrt((i + 0.5) / 9) * radius * 0.85;
                    Vec3 at = centre.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                    Fx.pillar(canvas, at.add(0, 13, 0), at, 0.75F, i % 3 != 0, alpha * 0.7F);
                }
                float out = (age - Realms.INVERSION_SLAM) / 16;
                canvas.groundRing(level(), centre, radius * (0.4F + Xform.out(out)), 2.5F, 0.8F, Fx.GOLD,
                        alpha * 0.8F);
            }
        }
    }

    /** A seal the size of a courtyard opens in the sky and fires into the ground beneath it. */
    static final class Gate implements Effect {
        private record Beam(Vec3 at, float born, int seed) {}

        private final Vec3 centre;
        private final float start;
        private final List<Beam> beams = new ArrayList<>();

        Gate(Cue cue, float start) {
            this.centre = cue.origin();
            this.start = start;
        }

        void fire(Vec3 at, float time) {
            beams.add(new Beam(at, time, beams.size()));
        }

        @Override
        public boolean finished(float time) {
            return time - start > Realms.GATE_TICKS + 20;
        }

        @Override
        public void tick(ClientLevel level, float time) {
            beams.removeIf(b -> time - b.born > 20);
            for (Beam b : beams) {
                if (time - b.born >= 4 && time - b.born < 5) {
                    ScreenFx.shake(b.at, 0.35F);
                    for (int i = 0; i < 6; i++) {
                        level.addParticle(ParticleTypes.END_ROD, b.at.x, b.at.y + 0.3, b.at.z,
                                level.random.nextGaussian() * 0.14, level.random.nextDouble() * 0.2,
                                level.random.nextGaussian() * 0.14);
                    }
                }
            }
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start;
            float there = Xform.ramp(age, 0, 10) * (1 - Xform.ramp(age, Realms.GATE_TICKS, Realms.GATE_TICKS + 18));
            float grow = Xform.out(age / (float) Realms.GATE_OPENS), radius = (float) Realms.GATE_RADIUS;
            Vec3 sky = centre.add(0, Realms.GATE_HEIGHT, 0);
            canvas.seal(Canvas.CIRCLE_OUTER, sky, radius * 1.15F * grow, age * 0.02F, Fx.DEEP_GOLD, Fx.GOLD, there);
            canvas.seal(Canvas.CIRCLE_INNER, sky.add(0, -0.4, 0), radius * 0.75F * grow, -age * 0.035F, Fx.DEEP_VIOLET,
                    Fx.VIOLET, there);
            canvas.seal(Canvas.CIRCLE_INNER, sky.add(0, -0.8, 0), radius * 0.36F * grow, age * 0.07F, Fx.DEEP_GOLD,
                    Fx.PALE_GOLD, there);
            canvas.sprite(sky.add(0, -1, 0), 12 * grow, Canvas.colour(Fx.PALE_GOLD, 0.35F * there));
            // A brass rim round it, with worlds running on the rail.
            canvas.solid(RealmMeshes.ARMILLARY, Fx.stand(sky.add(0, -0.6, 0), age * 0.012F, radius * 1.2F * grow, there),
                    0xFFFFFF, 0.85F);
            for (int i = 0; i < 8; i++) {
                double a = age * 0.03 + i * Math.PI / 4;
                Vec3 at = sky.add(Math.cos(a) * radius * 1.17 * grow, -0.6, Math.sin(a) * radius * 1.17 * grow);
                canvas.solid(i % 2 == 0 ? RealmMeshes.SUN : RealmMeshes.MOON,
                        Fx.stand(at, age * 0.05F + i, (i % 2 == 0 ? 2.4F : 1.9F) * grow, there), 0xFFFFFF, 0.88F);
                canvas.sprite(at, 3.4F * grow, Canvas.colour(Fx.colour(i % 2 == 0), 0.4F * there));
            }
            canvas.groundRing(level(), centre, radius * grow, 1.4F, 2.2F, Fx.GOLD, there * 0.8F);
            canvas.seal(Canvas.CIRCLE_OUTER, centre.add(0, 0.08, 0), radius * grow, -age * 0.015F, Fx.DEEP_GOLD,
                    Fx.GOLD, there * 0.7F);
            for (Beam b : beams) {
                float t = time - b.born;
                boolean gold = b.seed % 3 != 2;
                Vec3 from = sky.add((b.at.x - centre.x) * 0.45, -0.5, (b.at.z - centre.z) * 0.45);
                if (t < 4) {
                    canvas.beam(from, b.at, 0.3F, Canvas.colour(Fx.colour(gold), t / 4));
                    Fx.ribbon(canvas, from, b.at, 0.5F, Fx.deep(gold), t / 4, true);
                } else {
                    float alpha = 1 - Xform.ramp(t, 6, 15);
                    Fx.pillar(canvas, from, b.at, 2.4F * (1 - (t - 4) / 20), gold, alpha);
                    canvas.sprite(b.at.add(0, 0.4, 0), 5 * alpha, Canvas.colour(Fx.pale(gold), alpha));
                    canvas.ring(b.at.add(0, 0.1, 0), 3.4F * Xform.out((t - 4) / 8), 1.1F, Fx.colour(gold), alpha);
                }
            }
        }
    }

    /** The moment of ascension: both realms wind round the caster, then burst outward. */
    static final class Ascend implements Effect {
        private final Vec3 centre;
        private final float start;
        private boolean burst;

        Ascend(Cue cue, float start) {
            this.centre = cue.origin();
            this.start = start;
        }

        @Override
        public boolean finished(float time) {
            return time - start > Realms.ASCENSION_CAST + 20;
        }

        @Override
        public void tick(ClientLevel level, float time) {
            if (!burst && time - start >= Realms.ASCENSION_BURST) {
                burst = true;
                ScreenFx.shake(centre, 2);
                ScreenFx.flash(centre, 0xFFF4DC, 0.55F, 0.85F);
            }
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start;
            float gather = Xform.ramp(age, 0, 8) * (1 - Xform.ramp(age, Realms.ASCENSION_BURST, Realms.ASCENSION_BURST + 8));
            // Two strands of light winding upwards.
            for (int strand = 0; strand < 2; strand++) {
                boolean gold = strand == 0;
                Vec3 last = null;
                for (int i = 0; i <= 40; i++) {
                    double h = i / 40.0;
                    double a = h * 9 + age * 0.35 + strand * Math.PI;
                    double r = 2.6 - 1.8 * Xform.ease(age / Realms.ASCENSION_BURST);
                    Vec3 at = centre.add(Math.cos(a) * r, h * 6, Math.sin(a) * r);
                    if (last != null) {
                        canvas.beam(last, at, 0.4F, Canvas.colour(Fx.colour(gold), gather * (float) (1 - h * 0.6)));
                        Fx.ribbon(canvas, last, at, 0.8F, Fx.deep(gold), gather * (float) (1 - h) * 0.6F, true);
                    }
                    last = at;
                }
            }
            canvas.seal(Canvas.CIRCLE_OUTER, centre.add(0, 0.08, 0), 6 * Xform.out(age / 14), age * 0.06F, Fx.DEEP_GOLD,
                    Fx.GOLD, 1 - Xform.ramp(age, Realms.ASCENSION_CAST - 10, Realms.ASCENSION_CAST + 6));
            canvas.seal(Canvas.CIRCLE_INNER, centre.add(0, 0.1, 0), 3.4F * Xform.out(age / 10), -age * 0.1F,
                    Fx.DEEP_VIOLET, Fx.VIOLET, 1 - Xform.ramp(age, Realms.ASCENSION_CAST - 10, Realms.ASCENSION_CAST + 6));
            float since = age - Realms.ASCENSION_BURST;
            if (since >= 0) {
                float alpha = 1 - Xform.ramp(since, 4, 22), size = Xform.out(since / 14);
                Fx.pillar(canvas, centre, centre.add(0, 40, 0), 2.2F * (1 - since / 36), true, alpha);
                canvas.sphere(centre.add(0, 1, 0), 1 + 11 * size, Canvas.colour(Fx.WHITE, 0),
                        Canvas.colour(Fx.GOLD, alpha * 0.3F));
                canvas.groundRing(level(), centre, 1 + 13 * size, 2, 1, Fx.GOLD, alpha * 0.8F);
                canvas.groundRing(level(), centre, 0.5F + 9 * size, 2, 0.8F, Fx.VIOLET, alpha);
                Fx.sparks(canvas, centre.add(0, 1.4, 0), 7, 50, since, 24, 0.7F, Fx.PALE_GOLD);
                Fx.rubble(canvas, RealmMeshes.SHARD_GOLD, centre.add(0, 1, 0), 2, 10, since, 26, 0.3F, 0.9F);
                Fx.rubble(canvas, RealmMeshes.SHARD_VIOLET, centre.add(0, 1, 0), 9, 10, since, 26, 0.3F, 0.9F);
            }
        }
    }

    private SkillVisuals() {}
}
