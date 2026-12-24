package dev.amberkoukuro.mc.atherium.neo1_21_1.client.realm;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ClientKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Effect;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ScreenFx;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Xform;
import dev.amberkoukuro.mc.atherium.neo1_21_1.realm.Realms;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * Zero Hour. Time stops. The astrolabe's dial opens under the caster and a clock stands in the sky; a hand
 * as long as a street sweeps across everything ahead, leaving a mark on whatever it passes, and when the
 * hour strikes every mark goes off at once.
 */
final class ZeroHourVisual implements Effect {
    private static final int OPENS = Realms.ZERO_OPENS, CUT = Realms.ZERO_CUT;
    /** The hand starts across, and has crossed. */
    static final int SWEEP = 96, SWEPT = 120;
    private static final double REACH = Realms.ZERO_REACH, ARC = Math.toRadians(40);
    /** Where the clock stands in the sky. */
    static final double CLOCK_AHEAD = 54, CLOCK_HIGH = 25;
    private static final float CLOCK = 19;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private final Vec3 from, way, side, clock;
    private final int[] caught;
    /** When the hand passed each of the caught, or 0, and where each was last seen. */
    private final float[] marked;
    private final Vec3[] where;
    private final float start;
    private int ticked = -1;

    ZeroHourVisual(Cue cue, float start) {
        this.from = cue.origin();
        this.way = cue.point(0);
        this.side = new Vec3(-way.z, 0, way.x);
        this.clock = from.add(way.scale(CLOCK_AHEAD)).add(0, CLOCK_HIGH, 0);
        this.caught = cue.entities().clone();
        this.marked = new float[caught.length];
        this.where = new Vec3[caught.length];
        this.start = start;
    }

    @Override
    public boolean finished(float time) {
        return time - start > Realms.ZERO_LENGTH + 20;
    }

    /** A level direction {@code angle} radians to the right of straight ahead. */
    private Vec3 toward(double angle) {
        return way.scale(Math.cos(angle)).add(side.scale(Math.sin(angle)));
    }

    /** Where the great hand points: wound back to the left, then drawn across to the right. */
    private static double hand(float age) {
        if (age < SWEEP) {
            return -ARC * Xform.ease((age - 68) / (SWEEP - 72F));
        }
        return -ARC + 2 * ARC * Xform.ease((age - SWEEP) / (float) (SWEPT - SWEEP));
    }

    private static float dusk(float age) {
        return Xform.ramp(age, 0, 14) * (1 - Xform.ramp(age, CUT + 26, CUT + 64));
    }

    @Override
    public void tick(ClientLevel level, float time) {
        int age = (int) (time - start);
        float dusk = dusk(age);
        if (dusk > 0) {
            ScreenFx.fog(0x1A2A5C, dusk * 0.75F);
        }
        if (age >= SWEEP && age < CUT) {
            double at = hand(age);
            for (int i = 0; i < caught.length; i++) {
                if (marked[i] == 0 && where[i] != null) {
                    Vec3 to = where[i].subtract(from);
                    double angle = Mth.clamp(Math.atan2(to.dot(side), to.dot(way)), -ARC, ARC - 0.02);
                    if (at >= angle) {
                        marked[i] = age;
                        ScreenFx.shake(where[i], 0.5F);
                    }
                }
            }
        }
        var random = level.random;
        for (int t = ticked + 1; t <= age; t++) {
            if (t == OPENS) {
                ScreenFx.shake(from, 1.2F);
            }
            if (t == CUT) {
                ScreenFx.flash(from.add(way.scale(18)), 0xF2F0FF, 1, 0.9F);
                ScreenFx.shake(from, 5.5F);
                for (int i = 0; i < 160; i++) {
                    Vec3 at = from.add(toward((random.nextDouble() * 2 - 1) * ARC)
                            .scale(3 + random.nextDouble() * (REACH - 3)));
                    level.addParticle(i % 3 == 0 ? ParticleTypes.END_ROD : ParticleTypes.REVERSE_PORTAL, at.x,
                            at.y + random.nextDouble() * 3, at.z, random.nextGaussian() * 0.1,
                            random.nextDouble() * 0.2, random.nextGaussian() * 0.1);
                }
            }
            if (t == CUT + 8 || t == CUT + 16) {
                ScreenFx.shake(from.add(way.scale(20)), 2);
            }
        }
        ticked = age;
    }

    @Override
    public void draw(Canvas canvas, float time, float partial) {
        float age = time - start;
        float dusk = dusk(age);
        canvas.sky(0x03051A, 0x20397A, 0x04060F, dusk * 0.93F);
        canvas.wash(0x0A1440, dusk * 0.3F);
        for (int i = 0; i < caught.length; i++) {
            where[i] = ClientKit.tracked(caught[i], where[i], partial);
        }
        frozen(canvas, age);
        dial(canvas, age);
        if (age >= OPENS && age < CUT + 3) {
            face(canvas, age);
        }
        if (age >= 68 && age < CUT + 6) {
            sweep(canvas, age);
        }
        marks(canvas, age);
        if (age >= CUT) {
            strike(canvas, age - CUT);
        }
    }

    /** Dust hanging in the air where time left it. */
    private void frozen(Canvas canvas, float age) {
        float there = Xform.ramp(age, 6, 20) * (1 - Xform.ramp(age, CUT + 6, CUT + 30));
        if (there <= 0.01F) {
            return;
        }
        float since = Math.max(0, age - CUT);
        for (int i = 0; i < 130; i++) {
            double a = ((i * 0.618034) % 1 * 2 - 1) * ARC * 1.3, r = 2 + Math.sqrt((i * 0.754877) % 1) * REACH;
            double h = Math.max(0.1, 0.4 + (i * 0.569840) % 1 * 9 - 0.025 * since * since);
            Vec3 at = from.add(toward(a).scale(r)).add(0, h, 0);
            boolean gold = i % 3 != 0;
            canvas.sprite(at, i % 9 == 0 ? 0.45F : 0.18F, Canvas.colour(Fx.pale(gold), there * 0.85F));
        }
    }

    /** The dial on the ground, centred on the caster. */
    private void dial(Canvas canvas, float age) {
        float grow = Xform.out((age - 26) / 22), there = grow * (1 - Xform.ramp(age, CUT + 18, CUT + 48));
        if (there <= 0.01F) {
            return;
        }
        float reach = (float) REACH * grow;
        canvas.seal(Canvas.CIRCLE_OUTER, from.add(0, 0.08, 0), reach, age * 0.004F, Fx.DEEP_GOLD, Fx.GOLD,
                there * 0.85F);
        canvas.seal(Canvas.CIRCLE_INNER, from.add(0, 0.1, 0), reach * 0.42F, -age * 0.012F, Fx.DEEP_VIOLET, Fx.VIOLET,
                there);
        for (int i = 0; i < 60; i++) {
            double a = i * Math.PI / 30;
            boolean hour = i % 5 == 0;
            Vec3 out = toward(a);
            canvas.beam(from.add(out.scale(reach * (hour ? 0.86 : 0.93))).add(0, 0.2, 0),
                    from.add(out.scale(reach * 0.98)).add(0, 0.2, 0), hour ? 0.8F : 0.25F,
                    Canvas.colour(Fx.PALE_GOLD, there * 0.85F));
            if (hour) {
                Vec3 at = from.add(out.scale(reach));
                canvas.beam(at, at.add(0, 3.5 * grow, 0), 0.45F, Canvas.colour(Fx.VIOLET, there * 0.8F));
                canvas.sprite(at.add(0, 3.8 * grow, 0), 1.6F, Canvas.colour(Fx.PALE_VIOLET, there));
            }
        }
    }

    /** The clock in the sky, its hands running backwards until they are called to twelve. */
    private void face(Canvas canvas, float age) {
        float grow = Xform.out((age - OPENS) / 18), there = grow;
        float r = CLOCK * grow;
        int ink = Canvas.colour(0x0C0830, there * 0.72F);
        for (int i = 0; i < 40; i++) {
            Vec3 a = onFace(i * Math.PI / 20, r), b = onFace((i + 1) * Math.PI / 20, r);
            canvas.veil(clock, a, b, clock, ink, ink, ink, ink);
        }
        Quaternionf stand = new Quaternionf().rotationTo(new org.joml.Vector3f(0, 1, 0), way.toVector3f());
        canvas.solid(RealmMeshes.ARMILLARY,
                new Xform(clock, new Quaternionf(stand).rotateY(age * 0.01F), r * 1.08F, there), 0xFFFFFF, 0.9F);
        canvas.solid(RealmMeshes.ARMILLARY,
                new Xform(clock, new Quaternionf(stand).rotateY(-age * 0.025F), r * 0.56F, there), 0xFFFFFF, 0.9F);
        canvas.hoop(clock, way, r * 1.14F, 1.6F, 0, 0, Fx.VIOLET, there * 0.9F);
        canvas.hoop(clock, way, r * 0.98F, 0.7F, 0, 0, Fx.GOLD, there);
        for (int i = 0; i < 12; i++) {
            float wide = i % 3 == 0 ? 1.3F : 0.6F;
            canvas.beam(onFace(i * Math.PI / 6, r * (i % 3 == 0 ? 0.74F : 0.82F)), onFace(i * Math.PI / 6, r * 0.93F),
                    wide, Canvas.colour(Fx.PALE_GOLD, there));
        }
        // Spinning free, then wound home so that both point straight up as the hour strikes.
        float home = 1 - Xform.ease((age - (CUT - 30)) / 30);
        double minute = -(age - OPENS) * 0.24 * home, hour = -(age - OPENS) * 0.045 * home - home * 0.9;
        Vec3 towardsCaster = way.scale(-1);
        canvas.solid(RealmMeshes.HAND_GOLD,
                Xform.of(clock.subtract(way.scale(0.8)), upright(minute), towardsCaster, r * 0.92).fade(there),
                0xFFFFFF, 0.92F);
        canvas.solid(RealmMeshes.HAND_VIOLET,
                Xform.of(clock.subtract(way.scale(0.5)), upright(hour), towardsCaster, r * 0.64).fade(there), 0xFFFFFF,
                0.92F);
        canvas.sprite(clock.subtract(way.scale(1.2)), 5 * grow,
                Canvas.colour(Fx.PALE_GOLD, there * (0.5F + 0.5F * (1 - home))));
    }

    /** A direction in the plane of the clock, {@code angle} clockwise from straight up as the caster sees it. */
    private Vec3 upright(double angle) {
        return UP.scale(Math.cos(angle)).add(side.scale(Math.sin(angle)));
    }

    private Vec3 onFace(double angle, double radius) {
        return clock.add(upright(angle).scale(radius));
    }

    /** The great hand, and the light it drags behind it. */
    private void sweep(Canvas canvas, float age) {
        float grow = Xform.out((age - 68) / 14);
        // The hand is gone by the time it has crossed; what it lit stays until the strike.
        float there = grow * (1 - Xform.ramp(age, SWEPT - 3, SWEPT + 1));
        float lit = grow * (1 - Xform.ramp(age, CUT - 2, CUT + 6));
        double at = hand(age);
        Vec3 pivot = from.add(0, 1.15, 0), end = pivot.add(toward(at).scale(REACH * grow));
        if (there > 0.01F) {
            canvas.solid(RealmMeshes.HAND_GOLD, Xform.of(pivot, toward(at), UP, REACH * grow).fade(there), 0xFFFFFF,
                    0.92F);
            canvas.beam(pivot, end, 0.55F, Canvas.colour(Fx.PALE_GOLD, there));
            canvas.quad(pivot.add(0, -1, 0), end.add(0, -1, 0), end, pivot, Canvas.colour(Fx.GOLD, 0),
                    Canvas.colour(Fx.GOLD, 0), Canvas.colour(Fx.GOLD, there * 0.8F),
                    Canvas.colour(Fx.GOLD, there * 0.3F));
        }
        if (age < SWEEP) {
            return;
        }
        // What it has crossed stays lit, brightest just behind it.
        int steps = 24;
        float cooling = 1 - Xform.ramp(age, SWEPT, CUT);
        for (int i = 0; i < steps; i++) {
            double a = Mth.lerp((double) i / steps, -ARC, at), b = Mth.lerp((double) (i + 1) / steps, -ARC, at);
            float near = (float) i / steps, far = (float) (i + 1) / steps;
            int c0 = Canvas.colour(Fx.VIOLET, lit * 0.55F * near * near * cooling);
            int c1 = Canvas.colour(Fx.VIOLET, lit * 0.55F * far * far * cooling);
            Vec3 lift = new Vec3(0, 0.5, 0);
            canvas.quad(from.add(toward(a).scale(4)).add(lift), from.add(toward(a).scale(REACH)).add(lift),
                    from.add(toward(b).scale(REACH)).add(lift), from.add(toward(b).scale(4)).add(lift), c0, c0, c1, c1);
        }
        canvas.curtain(end, 1.2F, 6, Fx.PALE_GOLD, lit * cooling * 0.6F);
    }

    /** A cross on everything the hand has passed, waiting; then the strokes themselves. */
    private void marks(Canvas canvas, float age) {
        float since = age - CUT;
        for (int i = 0; i < caught.length; i++) {
            Vec3 at = where[i];
            if (at == null || marked[i] == 0 || since > 26) {
                continue;
            }
            Vec3 up = side.add(UP).normalize(), down = side.subtract(UP).normalize();
            if (since < 0) {
                float grow = Xform.out((age - marked[i]) / 4);
                float beat = 0.8F + 0.2F * Mth.sin(age * 0.7F);
                double half = 1.5 * grow;
                for (Vec3 d : new Vec3[] {up, down}) {
                    canvas.beam(at.subtract(d.scale(half)), at.add(d.scale(half)), 0.24F,
                            Canvas.colour(Fx.WHITE, beat));
                    Fx.ribbon(canvas, at.subtract(d.scale(half)), at.add(d.scale(half)), 0.8F, Fx.DEEP_VIOLET, 0.8F,
                            true);
                }
                canvas.hoop(at, way, 1.5F * grow, 0.3F, age * 0.2F, 0, Fx.GOLD, beat);
            } else {
                float alpha = 1 - Xform.ramp(since, 6, 24);
                double half = 3 + 9 * Xform.out(since / 6);
                int n = 0;
                for (Vec3 d : new Vec3[] {up, down}) {
                    Vec3 a = at.subtract(d.scale(half)), b = at.add(d.scale(half));
                    canvas.beam(a, b, 1.1F * (1 - since / 28), Canvas.colour(n++ == 0 ? Fx.GOLD : Fx.VIOLET, alpha));
                    canvas.beam(a, b, 0.35F * (1 - since / 28), Canvas.colour(Fx.WHITE, alpha));
                }
                canvas.sprite(at, 6 * (1 - since / 28), Canvas.colour(Fx.WHITE, alpha));
                Fx.sparks(canvas, at, i * 7, 18, since, 18, 0.6F, Fx.PALE_GOLD);
            }
        }
    }

    /** The hour strikes: the ground ahead splits into light and the clock flies to pieces. */
    private void strike(Canvas canvas, float since) {
        float alpha = 1 - Xform.ramp(since, 4, 24);
        for (int i = 0; i < 15; i++) {
            double a = -ARC + 2 * ARC * i / 14;
            Vec3 near = from.add(toward(a).scale(4)).add(0, 0.3, 0);
            Vec3 far = from.add(toward(a).scale(4 + (REACH - 4) * Xform.out((since - i % 3) / 6))).add(0, 0.3, 0);
            boolean gold = i % 2 == 0;
            canvas.beam(near, far, 0.7F * (1 - since / 30), Canvas.colour(Fx.colour(gold), alpha));
            Vec3 foot = from.add(toward(a).scale(10 + (i * 11) % 32));
            Fx.pillar(canvas, foot, foot.add(0, 14, 0), 0.8F * (1 - since / 30), gold, alpha * 0.8F);
        }
        float wide = Xform.out(since / 16);
        canvas.hoop(clock, way, CLOCK * (1 + 1.4F * wide), 2.6F, 0, Fx.DEEP_GOLD, Fx.PALE_GOLD, alpha);
        canvas.sprite(clock, 46 * (1 - since / 26), Canvas.colour(Fx.WHITE, alpha));
        float left = 1 - Xform.ramp(since, 24, 60);
        if (left > 0.01F) {
            for (int i = 0; i < 30; i++) {
                double a = i * 2.399963, r = Math.sqrt((i + 0.5) / 30) * CLOCK;
                Vec3 out = upright(a);
                double fly = since * (0.35 + (i % 5) * 0.14);
                Vec3 at = clock.add(out.scale(r + fly)).add(way.scale(Math.sin(i * 1.7) * since * 0.35))
                        .add(0, -0.012 * since * since, 0);
                canvas.solid(RealmMeshes.GEAR,
                        Fx.tumble(at, since * 0.07F + i, since * 0.05F * (i % 3 - 1), since * 0.1F,
                                2.4F + (i % 4) * 1.4F, left), 0xFFFFFF, 0.85F);
            }
        }
        Fx.rubble(canvas, RealmMeshes.SHARD_VIOLET, clock, 5, 36, since, 50, 0.9F, 3.2F);
        Fx.rubble(canvas, RealmMeshes.SHARD_GOLD, clock, 8, 36, since, 50, 0.8F, 3.2F);
    }
}
