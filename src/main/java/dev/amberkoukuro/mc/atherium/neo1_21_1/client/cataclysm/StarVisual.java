package dev.amberkoukuro.mc.atherium.neo1_21_1.client.cataclysm;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.cataclysm.Cataclysms;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Effect;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ScreenFx;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Xform;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * Everything seen of Cataclysm: the sky curdling round an orange point, the star coming down, the ground
 * under it starting to glow, the blast, the wave, the fragments and the embers that hang about after.
 */
final class StarVisual implements Effect {
    private static final ResourceLocation SMOKE = Atherium.id("textures/effect/smoke.png");
    private static final int APPEARS = Cataclysms.METEOR_APPEARS, IMPACT = Cataclysms.IMPACT;
    private static final float RADIUS = 9;

    final Vec3 target, caster;
    /** Where in the sky it comes from. */
    final Vec3 origin;
    private final List<Vec3> fragments;
    private final float start;
    private ClientLevel level;
    /** The surface round the target, sampled before anything has happened to it. */
    private final List<Vec3> ground = new ArrayList<>();
    private int ticked = -1;

    StarVisual(Cue cue, float start, ClientLevel level) {
        this.target = cue.origin();
        this.caster = cue.point(0);
        this.fragments = cue.points().size() > 1 ? List.copyOf(cue.points().subList(1, cue.points().size())) : List.of();
        this.start = start;
        this.origin = origin(target, caster, cue.yaw());
        this.level = level;
        int reach = 17;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                if (x * x + z * z > reach * reach) {
                    continue;
                }
                double px = Mth.floor(target.x) + x, pz = Mth.floor(target.z) + z;
                double y = Canvas.groundY(level, px + 0.5, pz + 0.5, target.y);
                if (!level.getBlockState(BlockPos.containing(px, y - 0.01, pz)).isAir()) {
                    ground.add(new Vec3(px, y + 0.012, pz));
                }
            }
        }
    }

    /** High up and beyond the target, so that whoever called it watches it come at them. */
    static Vec3 origin(Vec3 target, Vec3 caster, float yaw) {
        Vec3 away = target.subtract(caster).multiply(1, 0, 1);
        away = away.lengthSqr() < 4 ? Vec3.directionFromRotation(0, yaw) : away.normalize();
        Vec3 side = new Vec3(-away.z, 0, away.x);
        return target.add(away.scale(62)).add(side.scale(-26)).add(0, 108, 0);
    }

    /** Where the star is: it starts slowly and ends very fast. */
    static Vec3 star(Vec3 origin, Vec3 target, float age) {
        float k = Mth.clamp((age - APPEARS) / (IMPACT - APPEARS), 0, 1);
        return origin.lerp(target.add(0, RADIUS * 0.6, 0), 0.25 * k + 0.75 * k * k * k);
    }

    float start() {
        return start;
    }

    @Override
    public boolean finished(float time) {
        return time - start > Cataclysms.EMBERS;
    }

    @Override
    public void tick(ClientLevel level, float time) {
        int age = (int) (time - start);
        float dusk = dusk(age);
        if (dusk > 0) {
            ScreenFx.fog(0x8A3414, dusk * 0.75F);
        }
        if (age > 90 && age < IMPACT) {
            ScreenFx.shake(star(origin, target, age), 0.2F + 1.8F * Xform.in((age - 90) / (float) (IMPACT - 90)));
        }
        var random = level.random;
        for (int t = ticked + 1; t <= age; t++) {
            if (t == IMPACT) {
                ScreenFx.flash(target, 0xFFFDF4, 1, 0.94F);
                ScreenFx.shake(target, 8);
                for (int i = 0; i < 200; i++) {
                    double a = random.nextDouble() * Math.PI * 2, r = random.nextDouble() * 14;
                    level.addParticle(i % 3 == 0 ? ParticleTypes.LAVA : ParticleTypes.LARGE_SMOKE,
                            target.x + Math.cos(a) * r, target.y + 1, target.z + Math.sin(a) * r, Math.cos(a) * 0.3,
                            random.nextDouble() * 0.5, Math.sin(a) * 0.3);
                }
            }
            for (int i = 0; i < fragments.size(); i++) {
                if (t == Cataclysms.landing(i)) {
                    ScreenFx.shake(fragments.get(i), 1.4F);
                    Vec3 at = fragments.get(i);
                    for (int k = 0; k < 16; k++) {
                        level.addParticle(ParticleTypes.LAVA, at.x, at.y + 0.3, at.z, 0, 0, 0);
                    }
                }
            }
        }
        ticked = age;
        // Embers and smoke over the wound, thinning as it cools.
        if (age > IMPACT && age < Cataclysms.EMBERS - 60) {
            float hot = 1 - (age - IMPACT) / (float) (Cataclysms.EMBERS - IMPACT);
            for (int i = 0; i < 1 + (int) (7 * hot); i++) {
                double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * 16;
                double x = target.x + Math.cos(a) * r, z = target.z + Math.sin(a) * r;
                double y = Canvas.groundY(level, x, z, target.y - 4);
                level.addParticle(random.nextInt(4) == 0 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.FLAME, x,
                        y + 0.2, z, 0, 0.02 + random.nextDouble() * 0.05, 0);
            }
        }
    }

    private static float dusk(float age) {
        return Xform.ramp(age, 4, 70) * (1 - Xform.ramp(age, IMPACT + 60, IMPACT + 130));
    }

    @Override
    public void draw(Canvas canvas, float time, float partial) {
        float age = time - start;
        float dusk = dusk(age);
        canvas.sky(0x1C0808, 0xF2701A, 0x1A0804, dusk * 0.9F);
        canvas.wash(0x2A0C04, dusk * 0.2F);
        if (age < IMPACT + 30) {
            vortex(canvas, age);
        }
        if (age >= APPEARS && age < IMPACT) {
            meteor(canvas, age);
        }
        if (age < IMPACT + 4) {
            heat(canvas, age);
        }
        if (age >= IMPACT) {
            blast(canvas, age - IMPACT);
            flying(canvas, age);
        }
        if (age > IMPACT + 20) {
            embers(canvas, age - IMPACT);
        }
    }

    /** Cloud winding round a point of orange light, and the light the staff sends up to it. */
    private void vortex(Canvas canvas, float age) {
        float there = Xform.ramp(age, 6, 40) * (1 - Xform.ramp(age, IMPACT - 30, IMPACT + 20));
        for (int arm = 0; arm < 5; arm++) {
            for (int i = 0; i < 26; i++) {
                float k = i / 25F;
                double far = 6 + k * 52;
                // The inside turns faster than the edge, so the arms keep winding up.
                double a = arm * Math.PI * 2 / 5 + k * 4.4 - age * (0.05 - k * 0.032);
                Vec3 at = origin.add(Math.cos(a) * far, Math.sin(i * 1.7 + arm) * 2 + k * 7, Math.sin(a) * far);
                int rgb = FastColor.ARGB32.lerp(Mth.clamp(k * 1.35F, 0, 1), 0xFFFF9A38, 0xFF2A1410);
                canvas.puff(SMOKE, at, (10 + k * 15) * Xform.out((age - 6 - i * 0.6F) / 24), (float) a + i,
                        Canvas.colour(rgb & 0xFFFFFF, there * 0.6F));
            }
        }
        float glow = Xform.ramp(age, 14, 44) * (1 - Xform.ramp(age, APPEARS + 40, APPEARS + 80));
        canvas.sprite(origin, 16 + 22 * Xform.ramp(age, 14, 50), Canvas.colour(0xFF8A20, glow));
        canvas.sprite(origin, 6 + (float) Math.sin(age * 0.5) * 1.5F, Canvas.colour(0xFFF2C0, glow));
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5 + age * 0.03;
            canvas.beam(origin, origin.add(Math.cos(a) * 22, Math.sin(i * 2.1) * 4, Math.sin(a) * 22), 1.4F,
                    Canvas.colour(0xFF9A30, glow * 0.6F));
        }
        // From the raised staff to the sky.
        float call = Xform.ramp(age, 8, 20) * (1 - Xform.ramp(age, 40, 60));
        Vec3 staff = caster.add(0, 2.9, 0);
        canvas.beam(staff, staff.lerp(origin, Xform.out((age - 8) / 22)), 0.7F, Canvas.colour(0xFFB040, call));
        canvas.sprite(staff, 2.6F * call, Canvas.colour(0xFFE0A0, call));
        canvas.seal(Canvas.CIRCLE_OUTER, caster.add(0, 0.08, 0), 4 * Xform.out((age - 2) / 18), age * 0.05F, 0xC04808,
                0xFF9A30, call);
        canvas.seal(Canvas.CIRCLE_INNER, caster.add(0, 0.1, 0), 2.4F * Xform.out(age / 16), -age * 0.09F, 0xC04808,
                0xFFD070, call);
    }

    private void meteor(Canvas canvas, float age) {
        Vec3 at = star(origin, target, age);
        Vec3 back = origin.subtract(target).normalize();
        float born = Xform.out((age - APPEARS) / 26);
        float radius = RADIUS * born;
        float speed = Xform.in((age - APPEARS) / (IMPACT - APPEARS));
        // Its tail: fire close in, smoke farther back.
        for (int i = 14; i >= 1; i--) {
            float t = i / 14F;
            Vec3 p = at.add(back.scale(radius * 0.6 + i * (2.4 + speed * 2.4)))
                    .add(Math.sin(age * 0.3 + i) * t * 2, Math.cos(age * 0.27 + i * 2) * t * 2, 0);
            int rgb = FastColor.ARGB32.lerp(Mth.clamp(t * 1.6F, 0, 1), 0xFFFF8A28, 0xFF2A1A18);
            canvas.puff(SMOKE, p, radius * (1.3F + t * 1.5F), age * 0.04F + i * 2,
                    Canvas.colour(rgb & 0xFFFFFF, (1 - t * 0.75F) * 0.85F * born));
        }
        double length = radius * (3 + speed * 5);
        canvas.beam(at, at.add(back.scale(length)), radius * 2.7F, Canvas.colour(0xFF5A10, 0.7F * born));
        canvas.beam(at, at.add(back.scale(length * 0.65)), radius * 1.7F, Canvas.colour(0xFFB030, 0.85F * born));
        float spin = age * 0.035F;
        canvas.solid(StarMeshes.METEOR, new Xform(at, new Quaternionf().rotationXYZ(spin, spin * 1.7F, spin * 0.6F),
                radius, 1), 0xFFFFFF, 0.82F);
        for (int i = 0; i < 9; i++) {
            double a = i * 2.399963 + age * 0.09;
            Vec3 orbit = at.add(Math.cos(a) * radius * 1.45, Math.sin(a * 0.7 + i) * radius * 1.1,
                    Math.sin(a) * radius * 1.45);
            canvas.solid(StarMeshes.CHUNK, new Xform(orbit, new Quaternionf().rotationXYZ(spin * 3 + i, i, spin * 2),
                    radius * (0.08F + (i % 3) * 0.04F), born), 0xFFFFFF, 0.7F);
        }
        // The fire it pushes ahead of itself.
        canvas.sphere(at.subtract(back.scale(radius * 0.16)), radius * 1.22F, Canvas.colour(0xFF7010, 0),
                Canvas.colour(0xFF8A18, 0.8F * born));
        for (int i = 0; i < 16; i++) {
            double a = i * 2.399963 + age * 0.21;
            Vec3 flame = at.add(Math.cos(a) * radius, Math.sin(a * 1.3) * radius, Math.sin(a) * radius)
                    .add(back.scale((age * 0.6 + i) % 6));
            canvas.sprite(flame, radius * 0.75F, Canvas.colour(i % 3 == 0 ? 0xFFE080 : 0xFF6A10, 0.65F * born));
        }
        canvas.sprite(at, radius * 5, Canvas.colour(0xFF7A18, 0.35F * born));
        // Heat shimmer: faint rings that ripple off it.
        for (int i = 0; i < 4; i++) {
            float life = (age * 0.05F + i * 0.25F) % 1;
            canvas.hoop(at.add(back.scale(life * radius * 3)), back, radius * (1.2F + life * 1.6F), radius * 0.16F,
                    age * 0.05F, 0, 0xFFD8A0, (1 - life) * 0.3F * born);
        }
    }

    /** The land under it beginning to glow. */
    private void heat(Canvas canvas, float age) {
        float near = Xform.in((age - 80) / (float) (IMPACT - 80));
        float ring = Xform.ramp(age, 50, 80);
        canvas.groundRing(level, target, (float) Cataclysms.BLAST, 1.8F, 0.9F, 0xFF7A18,
                ring * (0.45F + 0.3F * (float) Math.sin(age * 0.35)));
        canvas.groundRing(level, target, (float) Cataclysms.BLAST * (1 - (age * 0.025F) % 1), 1.2F, 0.4F, 0xFFB040,
                ring * 0.5F);
        if (near <= 0) {
            return;
        }
        for (Vec3 p : ground) {
            double far = Math.hypot(p.x + 0.5 - target.x, p.z + 0.5 - target.z);
            float fall = (float) Math.max(0, 1 - far / 18);
            float flicker = 0.7F + 0.3F * (float) Math.sin(age * 0.4 + p.x * 1.9 + p.z * 2.7);
            float alpha = near * fall * flicker * 0.85F;
            if (alpha < 0.03F) {
                continue;
            }
            int rgb = FastColor.ARGB32.lerp(Mth.clamp(near * fall * 1.4F, 0, 1), 0xFFC02800, 0xFFFFB040) & 0xFFFFFF;
            int c = Canvas.colour(rgb, alpha);
            canvas.quad(p, p.add(0, 0, 1), p.add(1, 0, 1), p.add(1, 0, 0), c, c, c, c);
        }
    }

    private void blast(Canvas canvas, float since) {
        // The fireball, swelling and then lifting as it cools.
        float swell = Xform.out(since / 18);
        float alpha = 1 - Xform.ramp(since, 14, 46);
        Vec3 heart = target.add(0, 4 + since * 0.22, 0);
        canvas.sphere(heart, 5 + 27 * swell, Canvas.colour(0xFFE090, alpha * 0.55F), Canvas.colour(0xFF4A08, alpha * 0.9F));
        canvas.sphere(heart, 3 + 17 * swell, Canvas.colour(0xFFFFFF, 1 - Xform.ramp(since, 6, 28)),
                Canvas.colour(0xFFC040, 0.8F * (1 - Xform.ramp(since, 6, 28))));
        canvas.sprite(heart, 110 * (1 - since / 60), Canvas.colour(0xFFE8B0, 1 - Xform.ramp(since, 3, 36)));
        float column = 1 - Xform.ramp(since, 6, 36);
        canvas.beam(target, target.add(0, 120, 0), 16 * column, Canvas.colour(0xFF8A20, column));
        canvas.beam(target, target.add(0, 120, 0), 6 * column, Canvas.colour(0xFFFFFF, column));
        // The wave over the land, matching what the server does to whatever it meets.
        float front = (float) Cataclysms.WAVE_REACH * since / Cataclysms.WAVE_TICKS;
        if (front < Cataclysms.WAVE_REACH + 12) {
            float fade = 1 - Xform.ramp(front, (float) Cataclysms.WAVE_REACH * 0.7F, (float) Cataclysms.WAVE_REACH + 10);
            canvas.groundRing(level, target, front, 4, 5, 0xFFE0A0, fade);
            canvas.groundRing(level, target, Math.max(0.2F, front - 4), 5, 2.4F, 0xFF6A10, fade * 0.8F);
            for (int i = 0; i < 56; i++) {
                double a = i * Math.PI * 2 / 56;
                double x = target.x + Math.cos(a) * front * 0.94, z = target.z + Math.sin(a) * front * 0.94;
                canvas.puff(SMOKE, new Vec3(x, Canvas.groundY(level, x, z, target.y) + 1.4, z), 3 + front * 0.08F,
                        (float) a + since * 0.05F, Canvas.colour(0x8A6A50, fade * 0.6F));
            }
        }
        // The pillar of smoke and its head.
        float smoke = Xform.ramp(since, 3, 10) * (1 - Xform.ramp(since, 110, 200));
        if (smoke > 0) {
            float rise = 34 * Xform.out(since / 70);
            for (int i = 0; i < 24; i++) {
                double a = i * 2.399963;
                double h = (i / 24.0) * rise;
                Vec3 at = target.add(Math.cos(a) * (2 + i % 3), h, Math.sin(a) * (2 + i % 3));
                int rgb = FastColor.ARGB32.lerp(Xform.ramp(since - i, 0, 40), 0xFFFF9030, 0xFF1C1212) & 0xFFFFFF;
                canvas.puff(SMOKE, at, 8 + since * 0.04F, (float) a + since * 0.01F, Canvas.colour(rgb, smoke * 0.9F));
            }
            float cap = 7 + 13 * Xform.out(since / 60);
            for (int i = 0; i < 34; i++) {
                double a = i * 2.399963, r = cap * Math.sqrt((i + 0.5) / 34);
                double h = rise + Math.cos(r / cap * Math.PI / 2) * 6 - 2 + Math.sin(since * 0.05 + i);
                Vec3 at = target.add(Math.cos(a) * r, h, Math.sin(a) * r);
                int rgb = FastColor.ARGB32.lerp(Xform.ramp(since - 12 + (float) r, 0, 50), 0xFFFFA038, 0xFF221616)
                        & 0xFFFFFF;
                canvas.puff(SMOKE, at, 9 + (i % 4) * 1.6F, (float) a - since * 0.008F, Canvas.colour(rgb, smoke * 0.9F));
            }
        }
        // Rock thrown out of the hole.
        float life = 56;
        if (since < life) {
            float left = 1 - Xform.ramp(since, life * 0.6F, life);
            for (int i = 0; i < 70; i++) {
                double a = i * 2.399963, out = 0.25 + (i * 0.569840 % 1) * 0.85, up = 0.6 + (i * 0.754877 % 1) * 1.1;
                Vec3 at = target.add(Math.cos(a) * out * since, up * since - 0.026 * since * since,
                        Math.sin(a) * out * since);
                if (at.y < target.y - 3) {
                    continue;
                }
                canvas.solid(StarMeshes.CHUNK, new Xform(at, new Quaternionf().rotationXYZ(since * 0.2F + i, i,
                        since * 0.13F), 0.35F + (i % 5) * 0.22F, left), 0xFFFFFF, 0.6F);
                if (i % 3 == 0) {
                    canvas.sprite(at, 1.6F, Canvas.colour(0xFF8A20, left));
                }
            }
        }
    }

    /** The pieces that arc out and come down after. */
    private void flying(Canvas canvas, float age) {
        for (int i = 0; i < fragments.size(); i++) {
            Vec3 to = fragments.get(i);
            float lands = Cataclysms.landing(i);
            if (age < lands) {
                float k = Mth.clamp((age - IMPACT) / (lands - IMPACT), 0, 1);
                double high = 16 + (i % 3) * 4;
                Vec3 at = arc(target, to, k, high);
                canvas.beam(arc(target, to, Math.max(0, k - 0.18F), high), at, 1.7F, Canvas.colour(0xFF7A18, 0.9F));
                canvas.sprite(at, 4, Canvas.colour(0xFFB040, 0.8F));
                canvas.solid(StarMeshes.CHUNK, new Xform(at, new Quaternionf().rotationXYZ(age * 0.3F, i, age * 0.2F),
                        1.1F, 1), 0xFFFFFF, 0.75F);
            } else if (age < lands + 24) {
                float since = age - lands;
                float alpha = 1 - Xform.ramp(since, 3, 22);
                canvas.sphere(to.add(0, 1, 0), 1 + 5 * Xform.out(since / 8), Canvas.colour(0xFFF0C0, alpha * 0.7F),
                        Canvas.colour(0xFF5A10, alpha * 0.85F));
                canvas.groundRing(level, to, 1 + 8 * Xform.out(since / 12), 1.6F, 1.4F, 0xFFB040, alpha);
                for (int k = 0; k < 6; k++) {
                    double a = k * Math.PI / 3 + i;
                    canvas.puff(SMOKE, to.add(Math.cos(a) * since * 0.2, 1 + since * 0.14 + k % 2, Math.sin(a) * since * 0.2),
                            3 + since * 0.14F, (float) a, Canvas.colour(0x3A2420, alpha * 0.8F));
                }
            }
        }
    }

    private static Vec3 arc(Vec3 from, Vec3 to, float k, double high) {
        return from.lerp(to, k).add(0, 4 * high * k * (1 - k), 0);
    }

    private void embers(Canvas canvas, float since) {
        float hot = 1 - Xform.ramp(since, 120, Cataclysms.EMBERS - IMPACT - 10);
        for (int i = 0; i < 150; i++) {
            double a = i * 2.399963, r = Math.sqrt((i * 0.618034) % 1) * 18;
            float life = (since * (0.006F + (i % 7) * 0.0012F) + i * 0.377F) % 1;
            Vec3 at = target.add(Math.cos(a) * r + Math.sin(since * 0.04 + i) * 0.8, -6 + life * 20,
                    Math.sin(a) * r + Math.cos(since * 0.033 + i) * 0.8);
            canvas.sprite(at, 0.22F + (i % 3) * 0.08F, Canvas.colour(i % 4 == 0 ? 0xFFE080 : 0xFF6A10,
                    hot * (float) Math.sin(life * Math.PI)));
        }
        canvas.sprite(target.add(0, -3, 0), 30, Canvas.colour(0xFF5A08, 0.3F * hot));
    }
}
