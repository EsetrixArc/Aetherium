package dev.amberkoukuro.mc.atherium.neo1_21_1.client.realm;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Effect;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ScreenFx;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Xform;
import dev.amberkoukuro.mc.atherium.neo1_21_1.realm.Realms;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Realm Collapse. The brass of the astrolabe rises round the battlefield, the two skies it keeps swing shut
 * over it from either side, day and night, the sun and moon meet overhead, and the whole globe is crushed
 * to a point and breaks.
 */
final class CollapseVisual implements Effect {
    private static final int IMPACT = Realms.COLLAPSE_IMPACT, CRUSH = Realms.COLLAPSE_CRUSH;
    /** When the two halves meet. */
    static final int SHUT = 100;
    private static final double RADIUS = Realms.COLLAPSE_RADIUS;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    final Vec3 centre;
    private final Vec3 way, side;
    /** Turns the globe so that day lies to the caster's right and night to their left. */
    private final Quaternionf facing;
    private final float start;
    private int ticked = -1;

    CollapseVisual(Cue cue, float start) {
        this.centre = cue.origin();
        Vec3 flat = centre.subtract(cue.point(0)).multiply(1, 0, 1);
        this.way = flat.lengthSqr() < 1 ? Vec3.directionFromRotation(0, cue.yaw()) : flat.normalize();
        this.side = new Vec3(-way.z, 0, way.x);
        this.facing = new Quaternionf().rotationY((float) Math.atan2(-side.z, side.x));
        this.start = start;
    }

    @Override
    public boolean finished(float time) {
        return time - start > Realms.COLLAPSE_LENGTH + 30;
    }

    @Override
    public void tick(ClientLevel level, float time) {
        int age = (int) (time - start);
        float dusk = dusk(age);
        if (dusk > 0) {
            ScreenFx.fog(0x1A1040, dusk * 0.8F);
        }
        for (int t = ticked + 1; t <= age; t++) {
            if (t == 16 || t == 32) {
                ScreenFx.shake(centre, 1.1F);
            }
            if (t == SHUT) {
                ScreenFx.flash(centre, 0xFFF4DC, 0.55F, 0.86F);
                ScreenFx.shake(centre, 4);
            }
            if (t == IMPACT) {
                ScreenFx.flash(centre, 0xFFF8F0, 1, 0.93F);
                ScreenFx.shake(centre, 6.5F);
            }
            if (t == IMPACT + 10 || t == IMPACT + 20) {
                ScreenFx.shake(centre, 2.6F);
            }
        }
        ticked = age;
        if (age > CRUSH && age < IMPACT) {
            ScreenFx.shake(centre, 0.3F + 1.8F * Xform.in((age - CRUSH) / (float) (IMPACT - CRUSH)));
        }
        var random = level.random;
        if (age > 30 && age < IMPACT + 30) {
            for (int i = 0; i < 6; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = 4 + random.nextDouble() * 24;
                level.addParticle(age < IMPACT ? ParticleTypes.END_ROD : ParticleTypes.LARGE_SMOKE,
                        centre.x + Math.cos(a) * r, centre.y + 0.3, centre.z + Math.sin(a) * r, 0,
                        age < IMPACT ? 0.12 : 0.06, 0);
            }
        }
    }

    private static float dusk(float age) {
        return Xform.ramp(age, 2, 30) * (1 - Xform.ramp(age, Realms.COLLAPSE_LENGTH - 46, Realms.COLLAPSE_LENGTH - 4));
    }

    /** How big the globe is: whole until the crush, then quickly almost nothing. */
    private static float radius(float age) {
        return (float) (RADIUS - (RADIUS - 2.5) * Xform.in((age - CRUSH) / (float) (IMPACT - CRUSH)));
    }

    @Override
    public void draw(Canvas canvas, float time, float partial) {
        float age = time - start;
        float dusk = dusk(age);
        canvas.sky(0x04020E, 0x231552, 0x05030C, dusk * 0.96F);
        canvas.wash(0x100828, dusk * 0.18F);
        if (age < IMPACT + 40) {
            dial(canvas, age);
        }
        if (age >= 10 && age < IMPACT) {
            rings(canvas, age);
            skies(canvas, age);
        }
        if (age >= 110 && age < IMPACT) {
            eclipse(canvas, age);
        }
        if (age >= CRUSH && age < IMPACT) {
            crush(canvas, age);
        }
        if (age >= IMPACT) {
            burst(canvas, age - IMPACT);
        }
    }

    /** The astrolabe's face, laid out under everyone. */
    private void dial(Canvas canvas, float age) {
        float grow = Xform.out(age / 26), there = 1 - Xform.ramp(age, IMPACT + 10, IMPACT + 40);
        float r = (float) RADIUS * grow;
        canvas.seal(Canvas.CIRCLE_OUTER, centre.add(0, 0.08, 0), r, age * 0.012F, Fx.DEEP_GOLD, Fx.GOLD, there);
        canvas.seal(Canvas.CIRCLE_INNER, centre.add(0, 0.1, 0), r * 0.66F, -age * 0.02F, Fx.DEEP_VIOLET, Fx.VIOLET,
                there);
        canvas.seal(Canvas.CIRCLE_INNER, centre.add(0, 0.12, 0), r * 0.3F, age * 0.05F, Fx.DEEP_GOLD, Fx.PALE_GOLD,
                there);
        for (int i = 0; i < 48; i++) {
            double a = i * Math.PI / 24 + age * 0.004;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            canvas.beam(centre.add(out.scale(r * (i % 4 == 0 ? 0.86 : 0.93))).add(0, 0.2, 0),
                    centre.add(out.scale(r * 0.99)).add(0, 0.2, 0), i % 4 == 0 ? 0.5F : 0.22F,
                    Canvas.colour(Fx.PALE_GOLD, there * 0.8F));
        }
    }

    /** Three great brass rings, turning faster and faster about the field. */
    private void rings(Canvas canvas, float age) {
        float grow = Xform.out((age - 12) / 32);
        if (grow <= 0.01F) {
            return;
        }
        float spin = 0.012F * age + 0.00024F * age * age;
        float size = radius(age) * 1.05F * grow;
        float[] tilt = {1.45F, 0.95F, -0.55F};
        for (int i = 0; i < 3; i++) {
            Quaternionf turn = new Quaternionf().rotationY((float) (i * Math.PI / 3) + spin * (i == 1 ? -0.4F : 0.3F))
                    .rotateZ(tilt[i] + (float) Math.sin(spin * 0.7F + i) * 0.2F).rotateY(spin * (i + 1));
            canvas.solid(RealmMeshes.ARMILLARY, new Xform(centre, turn, size, 1), 0xFFFFFF, 0.82F);
        }
    }

    /** Day from the right and night from the left, standing open and then shut. */
    private void skies(Canvas canvas, float age) {
        float there = Xform.ramp(age, 44, 56);
        if (there <= 0.01F) {
            return;
        }
        float open = 1 - Xform.in((age - 50) / (SHUT - 50F));
        float size = radius(age);
        for (int s : new int[] {1, -1}) {
            // Each half starts off to its own side and leaning away, like the two sides of a locket.
            Quaternionf turn = new Quaternionf().rotationAxis(s * open * 1.15F, way.toVector3f()).mul(facing);
            Vec3 middle = centre.add(side.scale(s * open * 42));
            List<RealmMeshes.Panel> panels = s > 0 ? RealmMeshes.DAY : RealmMeshes.NIGHT;
            for (RealmMeshes.Panel panel : panels) {
                Vector3f c = turn.transform(new Vector3f(panel.centre())).mul(size);
                canvas.solid(panel.mesh(), new Xform(middle.add(c.x, c.y, c.z), turn, size, there), 0xFFFFFF, 0.94F);
            }
            // The lit edge where the globe was parted.
            Vector3f axis = turn.transform(new Vector3f(1, 0, 0));
            float rim = age < SHUT ? 1 : 1 - 0.55F * Xform.ramp(age, SHUT, SHUT + 16);
            canvas.hoop(middle, new Vec3(axis.x, axis.y, axis.z), size * 1.005F, 0.9F, 0, 0,
                    s > 0 ? Fx.GOLD : Fx.VIOLET, there * rim);
        }
    }

    /** Inside the globe, the sun and the moon climb their own skies and meet at the top. */
    private void eclipse(Canvas canvas, float age) {
        float climb = Xform.ease((age - 112) / 34), there = Xform.ramp(age, 110, 118);
        float size = radius(age);
        double lift = Math.toRadians(24 + 66 * climb);
        Vec3 sun = centre.add(side.scale(Math.cos(lift) * size * 0.86)).add(0, Math.sin(lift) * size * 0.86, 0);
        // The moon arrives a little below, so that from the ground it covers the sun.
        Vec3 moon = centre.add(side.scale(-Math.cos(lift) * size * 0.82)).add(0, Math.sin(lift) * size * 0.82, 0);
        float whole = size / (float) RADIUS;
        float dark = Xform.ramp(age, 136, 146);
        int shade = dark > 0.5F ? 0x1C1238 : 0xFFFFFF;
        canvas.solid(RealmMeshes.SUN, Fx.stand(sun, age * 0.05F, 6.4F * whole, there), 0xFFFFFF, 0.95F);
        canvas.solid(RealmMeshes.MOON, Fx.stand(moon, -age * 0.03F, 6.6F * whole, there), shade, 0.85F);
        canvas.sprite(sun, 15 * whole, Canvas.colour(Fx.GOLD, there * 0.45F * (1 - dark)));
        canvas.sprite(moon, 12 * whole, Canvas.colour(Fx.VIOLET, there * 0.4F * (1 - dark)));
        if (dark > 0.01F) {
            canvas.hoop(sun, UP, 4.6F * whole, 2.6F * whole, 0, 0, Fx.PALE_GOLD, dark);
            canvas.hoop(sun, UP, 6.5F * whole, 1.2F * whole, 0, 0, Fx.VIOLET, dark * 0.7F);
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12 + age * 0.015;
                double far = (i % 3 == 0 ? 14 : i % 2 == 0 ? 10 : 8) * whole;
                Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                canvas.beam(sun.add(out.scale(4.4 * whole)), sun.add(out.scale(far)), 0.35F,
                        Canvas.colour(Fx.PALE_GOLD, dark * 0.75F));
            }
        }
    }

    /** Everything near is drawn in towards the middle as the globe shuts on it. */
    private void crush(Canvas canvas, float age) {
        float k = (age - CRUSH) / (IMPACT - CRUSH);
        Vec3 heart = centre.add(0, 4, 0);
        for (int i = 0; i < 80; i++) {
            double a = i * 2.399963, rise = (i * 0.618034) % 1;
            Vec3 out = new Vec3(Math.cos(a) * (1 - rise * 0.7), rise, Math.sin(a) * (1 - rise * 0.7)).normalize();
            double life = (age * 0.09 + i * 0.377) % 1;
            double near = 2 + (1 - life) * (radius(age) + 16);
            canvas.beam(heart.add(out.scale(near + 5)), heart.add(out.scale(near)), 0.22F,
                    Canvas.colour(i % 2 == 0 ? Fx.PALE_GOLD : Fx.PALE_VIOLET, (float) Math.sin(life * Math.PI) * k));
        }
        canvas.sprite(heart, 4 + 14 * k, Canvas.colour(Fx.WHITE, k * k));
    }

    private void burst(Canvas canvas, float since) {
        var level = Minecraft.getInstance().level;
        Vec3 heart = centre.add(0, 4, 0);
        float out = Xform.out(since / 26), fade = 1 - Xform.ramp(since, 6, 40);
        canvas.sphere(heart, 3 + 40 * out, Canvas.colour(Fx.WHITE, fade * 0.16F), Canvas.colour(Fx.PALE_GOLD,
                fade * 0.6F));
        canvas.sprite(heart, 60 * (1 - since / 30), Canvas.colour(Fx.WHITE, 1 - Xform.ramp(since, 0, 18)));
        Vec3[] axes = {UP, new Vec3(0.5, 0.8, 0.2), new Vec3(-0.6, 0.7, -0.3)};
        for (int i = 0; i < 3; i++) {
            canvas.hoop(heart, axes[i], 4 + (60 - i * 10) * Xform.out(since / 38), 3.4F, 0,
                    i == 1 ? Fx.DEEP_VIOLET : Fx.DEEP_GOLD, i == 1 ? Fx.VIOLET : Fx.GOLD,
                    1 - Xform.ramp(since, 8, 40));
        }
        canvas.groundRing(level, centre, 3 + 52 * Xform.out(since / 30), 4, 2.6F, Fx.PALE_GOLD,
                1 - Xform.ramp(since, 8, 34));
        canvas.groundRing(level, centre, 1 + 36 * Xform.out(since / 34), 3, 1.4F, Fx.VIOLET,
                1 - Xform.ramp(since, 10, 38));
        Fx.pillar(canvas, heart, heart.add(0, 70, 0), 5 * (1 - since / 36), true, 1 - Xform.ramp(since, 4, 30));
        shatter(canvas, since, heart);
        stars(canvas, since);
        Fx.sparks(canvas, heart, 3, 90, since, 34, 1.5F, Fx.PALE_GOLD);
        Fx.sparks(canvas, heart, 11, 60, since, 40, 1.1F, Fx.PALE_VIOLET);
        Fx.rubble(canvas, RealmMeshes.SHARD_GOLD, heart, 1, 40, since, 60, 0.75F, 2.6F);
        Fx.rubble(canvas, RealmMeshes.SHARD_VIOLET, heart, 4, 40, since, 60, 0.7F, 2.6F);
        for (int i = 0; i < 16; i++) {
            double a = i * 2.399963, r = 6 + (i % 5) * 4 + since * 0.14;
            float alpha = Xform.ramp(since, 2, 8) * (1 - Xform.ramp(since, 22, 66)) * 0.5F;
            canvas.puff(RealmClient.SMOKE, centre.add(Math.cos(a) * r, 2 + (i % 3) * 2 + since * 0.08, Math.sin(a) * r),
                    5 + since * 0.1F, (float) a, Canvas.colour(i % 2 == 0 ? 0x3A2A60 : 0x8A6430, alpha));
        }
    }

    /** The pieces of both skies, flung out tumbling, and the rings that held them with them. */
    private void shatter(Canvas canvas, float since, Vec3 heart) {
        float left = 1 - Xform.ramp(since, 28, 66);
        if (left <= 0.01F) {
            return;
        }
        for (int s : new int[] {1, -1}) {
            List<RealmMeshes.Panel> panels = s > 0 ? RealmMeshes.DAY : RealmMeshes.NIGHT;
            for (int i = 0; i < panels.size(); i++) {
                RealmMeshes.Panel panel = panels.get(i);
                Vector3f c = facing.transform(new Vector3f(panel.centre()));
                double speed = 0.85 + ((i * 7 + (s > 0 ? 0 : 3)) % 11) * 0.11;
                double far = 3 + speed * since * 1.25 * (1 - since / 220);
                Vec3 at = heart.add(c.x * far, c.y * far - 0.006 * since * since, c.z * far);
                Vector3f axis = new Vector3f((float) Math.sin(i * 1.9), (float) Math.cos(i * 2.7),
                        (float) Math.sin(i * 0.8 + s)).normalize();
                Quaternionf turn = new Quaternionf().rotationAxis(since * (0.05F + (i % 5) * 0.016F), axis).mul(facing);
                canvas.solid(panel.mesh(), new Xform(at, turn, 11 + (i % 4) * 2.5F, left), 0xFFFFFF, 0.9F);
            }
        }
        for (int i = 0; i < 3; i++) {
            Quaternionf turn = new Quaternionf().rotationXYZ(i * 1.1F + since * 0.04F, i * 2F, since * 0.03F * (i - 1));
            canvas.solid(RealmMeshes.ARMILLARY, new Xform(heart, turn, 4 + since * (1.5F - i * 0.25F), left), 0xFFFFFF,
                    0.8F);
        }
    }

    /** What is left of both skies comes down as falling stars. */
    private void stars(Canvas canvas, float since) {
        for (int i = 0; i < 44; i++) {
            float t = since - 10 - (i % 11) * 3;
            double a = i * 2.399963, r = Math.sqrt((i * 0.618034) % 1) * 34;
            double height = 40 - t * 1.25;
            if (t < 0 || height < 0) {
                continue;
            }
            Vec3 at = centre.add(Math.cos(a) * r + height * 0.18, height, Math.sin(a) * r);
            boolean gold = i % 2 == 0;
            canvas.solid(gold ? RealmMeshes.STAR_GOLD : RealmMeshes.STAR_VIOLET,
                    Fx.tumble(at, since * 0.2F + i, since * 0.15F, i, 1.6F, 1), 0xFFFFFF, 0.9F);
            canvas.beam(at.add(1.1, 6, 0), at, 0.35F, Canvas.colour(Fx.colour(gold), 0.8F));
        }
    }
}
