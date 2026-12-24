package dev.amberkoukuro.mc.atherium.neo1_21_1.client.sword;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Effect;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Xform;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.Swords;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * The Heavenly Array: eight swords climb overhead and wheel round a great circle while others pour
 * from its rim, then hang there point down until they are called back.
 */
final class ArrayVisual implements Effect {
    private static final float RISE = 20, END = Swords.ARRAY_CAST + Swords.ARRAY_SPIN, RECALL_TICKS = 20;
    private static final Vec3 UP = new Vec3(0, 1, 0), DOWN = new Vec3(0, -1, 0);

    private record Parked(Vec3 at, float since) {}

    final int owner;
    final Vec3 centre;
    final float start;
    private final Xform[] from;
    private final List<Parked> parked = new ArrayList<>();
    private float recalled = -1;

    ArrayVisual(int owner, Vec3 centre, float start, Xform[] from) {
        this.owner = owner;
        this.centre = centre;
        this.start = start;
        this.from = from;
    }

    void recall(float time) {
        if (recalled < 0) {
            recalled = time;
        }
    }

    boolean recalling() {
        return recalled >= 0;
    }

    @Override
    public boolean finished(float time) {
        return recalled >= 0 && time - recalled >= RECALL_TICKS;
    }

    /** A shot with nothing to chase waits at the rim with the rest. */
    void park(Vec3 at, float time) {
        parked.add(new Parked(at, time));
    }

    /** How far round the wheel has turned: winding up, steady, then coasting to rest. */
    private static float angle(float age) {
        float speed = 0.11F;
        if (age < Swords.ARRAY_CAST) {
            return speed * age * age / (2 * Swords.ARRAY_CAST);
        }
        float steady = speed * (Swords.ARRAY_CAST / 2F + Math.min(age, END) - Swords.ARRAY_CAST);
        float coast = Mth.clamp(age - END, 0, 30);
        return steady + speed * (coast - coast * coast / 60);
    }

    private Xform ring(int i, float age, float time) {
        float grow = Xform.ramp(age, RISE - 4, Swords.ARRAY_CAST + 6);
        double radius = Mth.lerp(grow, 2.4F, (float) Swords.ARRAY_RADIUS * 0.86F);
        double a = Math.PI / 4 * i + angle(age);
        Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
        Xform spinning = Xform.of(centre.add(out.scale(radius)), out, UP, Mth.lerp(grow, 1.6F, 3.2F));
        float rest = Xform.ramp(age, END, END + 26);
        if (rest <= 0) {
            return spinning;
        }
        // At rest they turn point down and simply hang.
        double bob = 0.14 * Mth.sin(time * 0.07F + i * 1.9F);
        return spinning.mix(Xform.of(centre.add(out.scale(5.2)).add(0, -0.9 + bob, 0), DOWN, out, 2.6), rest);
    }

    @Override
    public void draw(Canvas canvas, float time, float partial) {
        // Their hovering swords, or null when they have none drawn to fly back to.
        StrikeVisual.Home home = SwordClient.KIT.drawn(this.owner) ? SwordClient.KIT.home(this.owner, time, partial)
                : null;
        Entity caster = Minecraft.getInstance().level.getEntity(this.owner);
        Vec3 owner = caster == null ? null : caster.getPosition(partial);
        float age = time - start;
        float back = recalled < 0 ? -1 : time - recalled;
        for (int i = 0; i < 8; i++) {
            Xform x = ring(i, age, time);
            if (age < Swords.ARRAY_CAST && from[i] != null) {
                float k = Xform.ramp(age - i * 0.8F, 0, RISE);
                x = from[i].mix(x, k).shifted(new Vec3(0, Math.sin(k * Math.PI) * 1.2, 0));
            }
            if (back >= 0) {
                float k = Xform.ramp(back - i * 0.9F, 0, 11);
                x = home == null ? x.fade(1 - k) : x.mix(home.slot(i + 1), k);
            }
            SwordMesh.draw(canvas, x, 1);
            if (back < 0 && age > RISE && age < END) {
                wake(canvas, i, age, time);
            }
        }
        for (int i = 0; i < parked.size(); i++) {
            Parked p = parked.get(i);
            Vec3 out = p.at.subtract(centre).multiply(1, 0, 1).normalize();
            double bob = 0.18 * Mth.sin(time * 0.06F + i * 2.3F);
            Xform x = Xform.of(p.at.add(0, bob - 0.6 - i % 3 * 0.45, 0), DOWN, out, 1.6)
                    .fade(Xform.ramp(time - p.since, 0, 5));
            if (back >= 0) {
                float k = Xform.ramp(back - i % 7, 0, 12);
                Vec3 to = owner == null ? x.pos() : owner.add(0, 1.2, 0);
                x = x.mix(Xform.of(to, DOWN, out, 0.6).fade(0), k);
            }
            SwordMesh.draw(canvas, x, 0.8F);
        }
        circles(canvas, age, back);
    }

    /** The arc of light each wheeling sword leaves behind it. */
    private void wake(Canvas canvas, int i, float age, float time) {
        Xform last = ring(i, age, time);
        for (int step = 1; step <= 7; step++) {
            Xform x = ring(i, age - step * 1.1F, time);
            float near = 0.45F * (1 - (step - 1) / 7F), far = 0.45F * (1 - step / 7F);
            canvas.quad(last.at(0.45F), last.at(-0.1F), x.at(-0.1F), x.at(0.45F), Canvas.colour(Canvas.ICE, near),
                    Canvas.colour(Canvas.ICE, 0), Canvas.colour(Canvas.ICE, 0), Canvas.colour(Canvas.ICE, far));
            last = x;
        }
    }

    private void circles(Canvas canvas, float age, float back) {
        float alpha = Xform.ramp(age, 14, 28) * (1 - Xform.ramp(age, END, END + 22));
        if (back >= 0) {
            alpha *= 1 - Xform.ramp(back, 0, 8);
        }
        if (alpha <= 0.01F) {
            return;
        }
        float radius = (float) Swords.ARRAY_RADIUS * Xform.out((age - 14) / 22);
        float turn = angle(age);
        canvas.seal(Canvas.CIRCLE_OUTER, centre, radius, turn * 0.6F, Canvas.DEEP_ICE, Canvas.ICE, alpha);
        canvas.seal(Canvas.CIRCLE_INNER, centre.add(0, 0.35, 0), radius * 0.66F, -turn * 0.9F, Canvas.DEEP_ICE,
                Canvas.ICE, 0.9F * alpha);
        canvas.seal(Canvas.CIRCLE_INNER, centre.add(0, 1.1, 0), radius * 0.3F, turn * 1.6F, Canvas.DEEP_GOLD, Canvas.GOLD,
                0.9F * alpha);
        canvas.ring(centre, radius * 1.03F, 0.5F, Canvas.ICE, 0.4F * alpha);
        canvas.curtain(centre.add(0, -0.25, 0), radius, 0.5F, Canvas.ICE, 0.25F * alpha);
        canvas.sprite(centre, 2.4F, Canvas.colour(Canvas.PALE, 0.35F * alpha));
        // The thread the swords climbed.
        float thread = Xform.ramp(age, 6, 16) * (1 - Xform.ramp(age, 28, 46));
        if (thread > 0.01F) {
            canvas.beam(centre.add(0, -6, 0), centre, 1.1F, Canvas.colour(Canvas.PALE, 0.5F * thread));
        }
    }

    @Override
    public void tick(ClientLevel level, float time) {
        float age = time - start;
        if (recalled >= 0 || age < 20 || age > END) {
            return;
        }
        for (int i = 0; i < 3; i++) {
            double a = level.random.nextDouble() * Math.PI * 2;
            double r = Math.sqrt(level.random.nextDouble()) * Swords.ARRAY_RADIUS;
            level.addParticle(ParticleTypes.END_ROD, centre.x + Math.cos(a) * r, centre.y - 0.2,
                    centre.z + Math.sin(a) * r, 0, -0.04, 0);
        }
    }
}
