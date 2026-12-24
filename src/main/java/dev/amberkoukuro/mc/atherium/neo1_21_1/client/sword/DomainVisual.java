package dev.amberkoukuro.mc.atherium.neo1_21_1.client.sword;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Effect;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.SpellClock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Xform;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.Swords;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Myriad Return: a field of planted swords inside a ring of light. */
final class DomainVisual implements Effect {
    /** @param lean the way the hilt tips, from tip to pommel */
    private record Planted(Vec3 tip, Vec3 lean, float length, float lands) {}

    private static final float RADIUS = (float) Swords.DOMAIN_RADIUS;

    final int owner;
    final Vec3 centre;
    final float start;
    private final List<Planted> swords = new ArrayList<>();
    private final float[] busy;
    private float gathered = -1, recalled = -1;
    private Vec3 mark = Vec3.ZERO;
    private int landed;

    DomainVisual(int owner, Vec3 centre, float start) {
        this.owner = owner;
        this.centre = centre;
        this.start = start;
        Random random = new Random(Double.hashCode(centre.x * 31 + centre.z));
        scatter(random, 34, 13.1, 13.1, 3.0F, 3.9F);
        scatter(random, 20, 8, 10.5, 2.1F, 3.0F);
        scatter(random, 10, 3.5, 6, 1.6F, 2.3F);
        busy = new float[swords.size()];
    }

    private void scatter(Random random, int count, double from, double to, float shortest, float longest) {
        double turn = random.nextDouble() * Math.PI;
        for (int i = 0; i < count; i++) {
            double a = turn + Math.PI * 2 * i / count + (from == to ? 0 : (random.nextDouble() - 0.5) * 0.4);
            double r = from + random.nextDouble() * (to - from);
            Vec3 at = ground(centre.add(Math.cos(a) * r, 0, Math.sin(a) * r));
            Vec3 lean = new Vec3((random.nextDouble() - 0.5) * 0.36, 1, (random.nextDouble() - 0.5) * 0.36)
                    .normalize();
            float length = shortest + random.nextFloat() * (longest - shortest);
            float lands = from == to ? 8 + i * 20F / count : 12 + random.nextFloat() * 18;
            swords.add(new Planted(at.add(0, -0.3, 0), lean, length, lands));
        }
    }

    private static Vec3 ground(Vec3 at) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return at;
        }
        var hit = mc.level.clip(new ClipContext(at.add(0, 5, 0), at.add(0, -9, 0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.ANY, mc.player));
        return hit.getType() == HitResult.Type.MISS ? at : hit.getLocation();
    }

    void recall(float time) {
        if (recalled < 0) {
            recalled = time;
        }
    }

    @Override
    public boolean finished(float time) {
        return recalled >= 0 && time - recalled > 16 || time - start > Swords.DOMAIN_END + 100;
    }

    /** Lends out the nearest idle sword to {@code point} until a time; -1 if there is none. */
    int take(Vec3 point, float until) {
        if (gathered >= 0) {
            return -1;
        }
        int best = -1;
        double nearest = Double.MAX_VALUE;
        float now = SpellClock.now();
        for (int i = 0; i < swords.size(); i++) {
            double d = swords.get(i).tip.distanceToSqr(point);
            if (busy[i] <= now && d < nearest) {
                best = i;
                nearest = d;
            }
        }
        if (best >= 0) {
            busy[best] = until;
        }
        return best;
    }

    /** Every sword leaves the ground for one point. */
    void gather(Vec3 above, float time) {
        gathered = time;
        mark = above;
    }

    Xform planted(int i, float time) {
        Planted p = swords.get(i);
        float age = time - start;
        float fall = Xform.in((age - p.lands + 9) / 9);
        Xform x = Xform.tip(p.tip.add(0, (1 - fall) * 22, 0), p.lean.scale(-1),
                p.tip.subtract(centre).multiply(1, 0, 1), p.length).fade(Xform.ramp(age, p.lands - 9, p.lands - 5));
        if (gathered >= 0) {
            float k = Xform.ramp(time - gathered - i % 8 * 0.5F, 0, 10);
            Xform meet = Xform.of(mark.add(0, 9, 0), new Vec3(0, -1, 0), x.pos().subtract(mark).multiply(1, 0, 1), 4);
            x = x.mix(meet, k).fade(1 - Xform.ramp(k, 0.75F, 1));
        }
        if (recalled >= 0) {
            float k = Xform.ramp(time - recalled - i % 5, 0, 10);
            x = x.shifted(new Vec3(0, k * 3.5, 0)).fade(1 - k);
        }
        return x;
    }

    @Override
    public void draw(Canvas canvas, float time, float partial) {
        float age = time - start;
        for (int i = 0; i < swords.size(); i++) {
            if (busy[i] > time) {
                continue;
            }
            Xform x = planted(i, time);
            SwordMesh.draw(canvas, x, 0.6F);
            float since = age - swords.get(i).lands;
            if (since >= 0 && since < 8 && gathered < 0) {
                canvas.ring(swords.get(i).tip.add(0, 0.4, 0), 0.3F + since * 0.3F, 0.7F, Canvas.ICE, 0.7F * (1 - since / 8));
            }
        }
        float alpha = Xform.ramp(age, 2, 26) * (recalled < 0 ? 1 : 1 - Xform.ramp(time - recalled, 0, 14));
        if (alpha <= 0.01F) {
            return;
        }
        float spread = RADIUS * Xform.out(age / 30);
        Vec3 floor = centre.add(0, 0.07, 0);
        canvas.seal(Canvas.CIRCLE_OUTER, floor, spread, age * 0.008F, Canvas.DEEP_GOLD, Canvas.GOLD, 0.85F * alpha);
        canvas.seal(Canvas.CIRCLE_INNER, floor.add(0, 0.03, 0), spread * 0.6F, -age * 0.015F, Canvas.DEEP_VIOLET,
                Canvas.VIOLET, 0.8F * alpha);
        canvas.curtain(centre, spread, 2.2F, Canvas.GOLD, 0.22F * alpha);
        ribbons(canvas, age, alpha);
    }

    /** Three streamers of light circling through the field. */
    private void ribbons(Canvas canvas, float age, float alpha) {
        for (int r = 0; r < 3; r++) {
            Vec3 last = null;
            for (int k = 0; k <= 30; k++) {
                float a = age * 0.075F * (r == 1 ? -1 : 1) + r * 2.1F - k * 0.085F * (r == 1 ? -1 : 1);
                double radius = 4 + r * 3.6 + Mth.sin(a * 2 + r) * 0.8;
                double height = 1.2 + r * 1.2 + Mth.sin(a * 1.5F + r * 2) * 0.9;
                Vec3 at = centre.add(Math.cos(a) * radius, height, Math.sin(a) * radius);
                if (last != null) {
                    float near = 0.5F * alpha * (1 - (k - 1) / 30F), far = 0.5F * alpha * (1 - k / 30F);
                    int deep = r == 1 ? Canvas.DEEP_GOLD : Canvas.DEEP_ICE, bright = r == 1 ? Canvas.GOLD : Canvas.ICE;
                    canvas.veil(last, last.add(0, 0.28, 0), at.add(0, 0.28, 0), at, Canvas.colour(deep, near),
                            Canvas.colour(deep, 0), Canvas.colour(deep, 0), Canvas.colour(deep, far));
                    canvas.quad(last, last.add(0, 0.07, 0), at.add(0, 0.07, 0), at, Canvas.colour(bright, 0.6F * near),
                            Canvas.colour(bright, 0), Canvas.colour(bright, 0), Canvas.colour(bright, 0.6F * far));
                }
                last = at;
            }
        }
    }

    @Override
    public void tick(ClientLevel level, float time) {
        float age = time - start;
        while (landed < swords.size()) {
            // Sparks where each lands; they are listed roughly, not exactly, in order.
            Planted p = swords.get(landed);
            if (age < p.lands) {
                break;
            }
            for (int i = 0; i < 5; i++) {
                level.addParticle(ParticleTypes.END_ROD, p.tip.x, p.tip.y + 0.4, p.tip.z,
                        level.random.nextGaussian() * 0.06, level.random.nextDouble() * 0.15,
                        level.random.nextGaussian() * 0.06);
            }
            landed++;
        }
        if (age > 20 && recalled < 0) {
            double a = level.random.nextDouble() * Math.PI * 2, r = Math.sqrt(level.random.nextDouble()) * RADIUS;
            level.addParticle(ParticleTypes.END_ROD, centre.x + Math.cos(a) * r, centre.y + 0.1,
                    centre.z + Math.sin(a) * r, 0, 0.06, 0);
        }
    }
}
