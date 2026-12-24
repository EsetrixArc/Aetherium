package dev.amberkoukuro.mc.atherium.neo1_21_1.client.sword;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Effect;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ScreenFx;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Xform;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.Swords;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Heavenfall: the eight rise, the sky darkens, and six great swords come down through the cloud. */
final class HeavenfallVisual implements Effect {
    private static final float LENGTH = 18, CLOUD = 29;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    final int caster;
    final Vec3 anchor;
    final float start;
    private final List<Vec3> points;
    private final Xform[] from;
    private int hits;

    /** From the scene cue: origin is the caster's feet, the points are where the great swords land. */
    HeavenfallVisual(Cue cue, float start, Xform[] from) {
        this.caster = cue.caster();
        this.anchor = cue.origin();
        this.points = cue.points();
        this.start = start;
        this.from = from;
    }

    @Override
    public boolean finished(float time) {
        return time - start > Swords.FALL_LENGTH + 2;
    }

    private float darkness(float time) {
        float age = time - start;
        return 0.55F * Xform.ramp(age, 0, 30) * (1 - Xform.ramp(age, 160, Swords.FALL_LENGTH));
    }

    @Override
    public void draw(Canvas canvas, float time, float partial) {
        StrikeVisual.Home home = SwordClient.KIT.home(caster, time, partial);
        if (anchor.distanceToSqr(canvas.eye()) < 100 * 100) {
            canvas.wash(0x05040F, darkness(time));
        }
        float age = time - start;
        eight(canvas, home, age);
        sigil(canvas, age);
        for (int i = 0; i < points.size(); i++) {
            strike(canvas, i, points.get(i), age);
        }
    }

    /** The caster's own swords spiral up and hold a ring above them until it is over. */
    private void eight(Canvas canvas, StrikeVisual.Home home, float age) {
        for (int i = 0; i < 8; i++) {
            float k = Xform.ramp(age - i * 1.3F, 3, 36);
            double a = Math.PI / 4 * i + age * 0.035 + k * Math.PI * 1.5;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            double radius = Mth.lerp(k, 1.3F, 4.4F);
            Vec3 at = anchor.add(out.scale(radius)).add(0, Mth.lerp(k, 1.1F, 8.5F) + 0.2 * Mth.sin(age * 0.1F + i), 0);
            Xform x = Xform.of(at, UP.add(out.scale(0.45)), out, 2.6);
            if (from[i] != null) {
                x = from[i].mix(x, k);
            }
            if (home != null) {
                x = x.mix(home.slot(i + 1), Xform.ramp(age - i * 0.8F, 158, 172));
            }
            SwordMesh.draw(canvas, x, 1.1F);
            float thread = k * (1 - Xform.ramp(age, 100, 130));
            if (thread > 0.05F) {
                canvas.beam(x.at(0.5F), x.at(0.5F).add(0, 5 * thread, 0), 0.25F, Canvas.colour(Canvas.PALE, 0.55F * thread));
            }
        }
    }

    /** The golden seal under the caster. */
    private void sigil(Canvas canvas, float age) {
        float alpha = Xform.ramp(age, 12, 24) * (1 - Xform.ramp(age, 158, 174));
        if (alpha <= 0.01F) {
            return;
        }
        float radius = 5 * Xform.out((age - 12) / 24);
        Vec3 floor = anchor.add(0, 0.06, 0);
        canvas.seal(Canvas.CIRCLE_OUTER, floor, radius, age * 0.022F, Canvas.DEEP_GOLD, Canvas.GOLD, alpha);
        canvas.seal(Canvas.CIRCLE_INNER, floor.add(0, 0.02, 0), radius * 0.66F, -age * 0.035F, Canvas.DEEP_GOLD,
                Canvas.GOLD, 0.9F * alpha);
        canvas.curtain(floor, radius, 1.3F, Canvas.GOLD, 0.3F * alpha);
        float pillar = Xform.ramp(age, 20, 34) * (1 - Xform.ramp(age, 52, 72));
        if (pillar > 0.01F) {
            canvas.beam(anchor, anchor.add(0, 30, 0), 1.8F, Canvas.colour(Canvas.GOLD, 0.45F * pillar));
        }
    }

    private void strike(Canvas canvas, int i, Vec3 point, float age) {
        float hit = Swords.FALL_IMPACT + i * Swords.FALL_STAGGER;
        float sky = Xform.ramp(age, 34 + i * 3, 62 + i * 3) * (1 - Xform.ramp(age, 152, 178));
        Vec3 cloud = point.add(0, CLOUD, 0);
        if (sky > 0.01F) {
            float turn = age * (i % 2 == 0 ? 0.028F : -0.024F) + i;
            canvas.flat(Canvas.CLOUD, cloud.add(0, 1.4 + i * 0.03, 0), 14, turn * 0.6F,
                    Canvas.colour(0x26284C, 0.85F * sky), false);
            canvas.flat(Canvas.CLOUD, cloud.add(0, i * 0.03, 0), 9.5F, turn, Canvas.colour(0xC6D4FF, 0.9F * sky), false);
            canvas.sprite(cloud.add(0, -0.6, 0), 7, Canvas.colour(Canvas.ICE, 0.45F * sky));
        }
        // A shaft of light picks out the ground before the blade comes.
        float omen = Xform.ramp(age, 50 + i * 3, 70 + i * 3) * (1 - Xform.ramp(age, hit - 6, hit));
        if (omen > 0.01F) {
            canvas.beam(point, cloud, 2.6F, Canvas.colour(Canvas.ICE, 0.22F * omen));
            canvas.ring(point.add(0, 0.12, 0), (float) Swords.FALL_RADIUS, 0.8F, Canvas.ICE, 0.6F * omen);
        }

        float appear = 50 + i * 3;
        if (age >= appear) {
            float drop = Xform.in((age - (hit - 11)) / 11);
            double height = age < hit - 11 ? Mth.lerp(Xform.ramp(age, appear, hit - 11), 32F, 23F)
                    : Mth.lerp(drop, 23F, -2.2F);
            Vec3 lean = new Vec3(Mth.sin(i * 2.1F) * 0.09, 1, Mth.cos(i * 2.7F) * 0.09).normalize();
            Vec3 face = anchor.subtract(point).multiply(1, 0, 1);
            Xform x = Xform.tip(point.add(0, height, 0), lean.scale(-1), face, LENGTH)
                    .fade(Xform.ramp(age, appear, appear + 14) * (1 - Xform.ramp(age, 164, Swords.FALL_LENGTH - 2)));
            SwordMesh.draw(canvas, x, 0.7F);
            if (x.alpha() > 0.05F) {
                canvas.beam(x.at(-0.35F), x.at(0.55F), 4.2F, Canvas.colour(Canvas.ICE, 0.2F * x.alpha()));
            }
            if (drop > 0 && age < hit) {
                canvas.beam(x.at(0), x.at(0).add(0, 16, 0), 2.2F, Canvas.colour(Canvas.PALE, 0.55F * drop));
            }
        }
        impact(canvas, point, age - hit, age);
    }

    private void impact(Canvas canvas, Vec3 point, float since, float age) {
        if (since < 0) {
            return;
        }
        float lasting = 1 - Xform.ramp(age, 158, 176);
        if (since < 14) {
            float fade = 1 - since / 14;
            canvas.ring(point.add(0, 0.3, 0), 1.5F + since * 0.85F, 2.6F, Canvas.PALE, fade);
            canvas.ring(point.add(0, 1.4, 0), 0.5F + since * 0.55F, 1.2F, Canvas.ICE, 0.7F * fade);
            canvas.curtain(point, (float) Swords.FALL_RADIUS * Xform.out(since / 9), 3.4F * fade, Canvas.ICE, 0.75F * fade);
            canvas.sprite(point.add(0, 1.2, 0), 9 + since, Canvas.colour(Canvas.PALE, 0.8F * fade * fade));
        }
        float blaze = Math.max(0, 1 - since / 24);
        canvas.beam(point, point.add(0, 40, 0), 0.6F + 3.2F * blaze,
                Canvas.colour(Canvas.ICE, (0.18F + 0.6F * blaze) * lasting));
        canvas.seal(Canvas.CIRCLE_INNER, point.add(0, 0.09, 0), (float) Swords.FALL_RADIUS * Xform.out(since / 8),
                since * 0.01F, Canvas.DEEP_ICE, Canvas.ICE, 0.85F * lasting);
    }

    @Override
    public void tick(ClientLevel level, float time) {
        float age = time - start;
        while (hits < points.size() && age >= Swords.FALL_IMPACT + hits * Swords.FALL_STAGGER) {
            Vec3 at = points.get(hits);
            level.addParticle(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 0.5, at.z, 0, 0, 0);
            BlockState floor = level.getBlockState(BlockPos.containing(at.x, at.y - 0.5, at.z));
            for (int i = 0; i < 70; i++) {
                double a = level.random.nextDouble() * Math.PI * 2, r = level.random.nextDouble() * 4;
                if (!floor.isAir()) {
                    level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, floor), at.x + Math.cos(a) * r,
                            at.y + 0.2, at.z + Math.sin(a) * r, Math.cos(a) * 0.4, 0.5, Math.sin(a) * 0.4);
                }
                if (i % 2 == 0) {
                    level.addParticle(ParticleTypes.END_ROD, at.x, at.y + 0.6, at.z,
                            Math.cos(a) * r * 0.12, level.random.nextDouble() * 0.35, Math.sin(a) * r * 0.12);
                }
            }
            ScreenFx.flash(at, 0xEAF4FF, hits == 0 ? 0.75F : 0.3F);
            ScreenFx.shake(at, 4);
            hits++;
        }
        // The great swords break up into light.
        if (age > 164 && age < Swords.FALL_LENGTH) {
            for (Vec3 at : points) {
                for (int i = 0; i < 4; i++) {
                    level.addParticle(ParticleTypes.END_ROD, at.x + level.random.nextGaussian() * 0.5,
                            at.y + level.random.nextDouble() * 12, at.z + level.random.nextGaussian() * 0.5, 0,
                            0.09, 0);
                }
            }
        }
    }
}
