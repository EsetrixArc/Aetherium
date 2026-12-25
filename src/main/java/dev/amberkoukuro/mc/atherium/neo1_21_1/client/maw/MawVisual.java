package dev.amberkoukuro.mc.atherium.neo1_21_1.client.maw;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.maw.AbyssalMaw;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static dev.amberkoukuro.mc.atherium.neo1_21_1.maw.AbyssalMaw.*;

final class MawVisual implements Effect {
    private static final ResourceLocation SMOKE = Atherium.id("textures/effect/smoke.png");
    private static final int VIOLET_FLASH = 0x7030C0;
    private static final int DEEP = MawClient.DEEP;
    private final Vec3 centre;
    private final float start;
    private final List<List<Vec3>> cracks = new ArrayList<>();
    private final List<Spark> stars = new ArrayList<>();
    private final List<Spire> spires = new ArrayList<>();
    private int[] held = {};
    private float heldAt, endedAt = -1;

    MawVisual(Cue cue) {
        centre = cue.origin();
        start = SpellClock.now() - cue.age();
        Random random = new Random(Double.doubleToLongBits(centre.x * 31 + centre.z));
        ClientLevel level = Minecraft.getInstance().level;
        for (int i = 0; i < 11; i++) {
            List<Vec3> crack = new ArrayList<>();
            double angle = (i + random.nextDouble() * 0.6) * Math.PI * 2 / 11, reach = 1;
            while (reach < RADIUS * (1.3 + random.nextDouble() * 0.5)) {
                double x = centre.x + Math.cos(angle) * reach, z = centre.z + Math.sin(angle) * reach;
                crack.add(new Vec3(x, Canvas.groundY(level, x, z, centre.y) + 0.07, z));
                angle += (random.nextDouble() - 0.5) * 0.5;
                reach += 0.8 + random.nextDouble();
            }
            cracks.add(crack);
        }
        for (int i = 0; i < 150; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * RADIUS * 2.2;
            double depth = 3 + random.nextDouble() * 34;
            int rgb = random.nextFloat() < 0.15F ? 0x70E8FF : random.nextFloat() < 0.5F ? 0xD0B0FF : 0x9060E0;
            stars.add(new Spark(new Vec3(Math.cos(a) * r, -depth, Math.sin(a) * r),
                    0.08F + random.nextFloat() * 0.16F, rgb));
        }
        for (int i = 0; i < 16; i++) {
            double a = i * 2.399963, r = 2 + random.nextDouble() * RADIUS * 1.4;
            double top = 4 + random.nextDouble() * 12;
            spires.add(new Spire(Math.cos(a) * r, Math.sin(a) * r, top, top + 8 + random.nextDouble() * 18,
                    0.25 + random.nextDouble() * 0.6));
        }
    }

    private static void flat(Canvas canvas, Vec3 a, Vec3 b, float width, int colour, boolean light) {
        Vec3 along = b.subtract(a), side = new Vec3(-along.z, 0, along.x).normalize().scale(width / 2);
        if (light) {
            canvas.quad(a.add(side), a.subtract(side), b.subtract(side), b.add(side), colour, colour, colour, colour);
        } else {
            canvas.veil(a.add(side), a.subtract(side), b.subtract(side), b.add(side), colour, colour, colour, colour);
        }
    }

    private static Vec3 seen(Vec3 top, Vec3 eye, Vec3 under) {
        Vec3 deep = top.add(under);
        double t = (eye.y - top.y) / (eye.y - deep.y);
        return t <= 0 ? null : eye.lerp(deep, t).add(0, 0.02, 0);
    }

    private static void sunk(Canvas canvas, Vec3 top, Vec3 eye, float width, Vec3 from, Vec3 to, double thick,
                             float alpha) {
        Vec3 a = seen(top, eye, from), b = seen(top, eye, to);
        if (a == null || b == null || Math.hypot(a.x - top.x, a.z - top.z) > width * 0.97
                || Math.hypot(b.x - top.x, b.z - top.z) > width * 0.97) {
            return;
        }
        double near = eye.y - top.y;
        float wa = (float) (thick * near / (near - from.y)), wb = (float) (thick * near / (near - to.y));
        Vec3 along = b.subtract(a), side = new Vec3(-along.z, 0, along.x).normalize();
        int ca = Canvas.colour(0x6A2AB8, alpha * 0.85F), cb = Canvas.colour(0x28105C, alpha * 0.5F);
        canvas.quad(a.add(side.scale(wa / 2)), a.subtract(side.scale(wa / 2)), b.subtract(side.scale(wb / 2)),
                b.add(side.scale(wb / 2)), ca, ca, cb, cb);
    }

    private static void arm(Canvas canvas, Vec3 from, Vec3 to, float time, int seed, float thick, float fade) {
        int steps = 14;
        Vec3 last = from, lastSide = null;
        float lastWidth = thick;
        Vec3 along = to.subtract(from);
        Vec3 across = new Vec3(-along.z, 0, along.x).normalize();
        for (int i = 1; i <= steps; i++) {
            double k = i / (double) steps;
            double arch = Math.sin(k * Math.PI) * 2.2;
            double wave = Math.sin(k * 9 - time * 0.22 + seed * 2.1) * 0.55 * Math.sin(k * Math.PI);
            Vec3 at = from.lerp(to, k).add(0, arch, 0).add(across.scale(wave));
            float width = thick * (1 - 0.8F * (float) k);
            Vec3 side = at.subtract(last).cross(canvas.eye().subtract(last));
            side = side.lengthSqr() < 1e-8 ? across : side.normalize();
            if (lastSide == null) {
                lastSide = side;
            }
            Vec3 a = last.add(lastSide.scale(lastWidth)), b = last.subtract(lastSide.scale(lastWidth));
            Vec3 c = at.subtract(side.scale(width)), d = at.add(side.scale(width));
            int dark = Canvas.colour(0x0C0218, fade);
            canvas.veil(a, b, c, d, dark, dark, dark, dark);
            canvas.beam(last, at, width * 0.6F, Canvas.colour(0x7828D0, fade * 0.65F));
            last = at;
            lastSide = side;
            lastWidth = width;
        }
    }

    void grab(int[] ids) {
        held = ids;
        heldAt = SpellClock.now();
    }

    void end() {
        if (endedAt < 0) {
            endedAt = SpellClock.now();
        }
    }

    @Override
    public boolean finished(float time) {
        return time - start > LENGTH || endedAt > 0 && time - endedAt > 8;
    }

    @Override
    public void tick(ClientLevel level, float time) {
        int age = (int) (time - start);
        var random = level.getRandom();
        if (age < IMPLODE) {
            for (int i = 0; i < (age < OPENS ? 4 : 9); i++) {
                double a = random.nextDouble() * Math.PI * 2, r = RADIUS * (0.4 + random.nextDouble() * 1.4);
                level.addParticle(random.nextBoolean() ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.SQUID_INK,
                        centre.x + Math.cos(a) * r, centre.y + 0.2 + random.nextDouble(),
                        centre.z + Math.sin(a) * r, -Math.cos(a) * r * 0.04, 0.02, -Math.sin(a) * r * 0.04);
            }
        }
        if (age == OPENS) {
            ScreenFx.shake(centre, 1.2F);
            ScreenFx.flash(centre, VIOLET_FLASH, 0.3F);
        }
        if (age > OPENS && age < IMPLODE && age % 8 == 0) {
            ScreenFx.shake(centre, age > COLLAPSE ? 0.8F : 0.25F);
        }
        if (age == IMPLODE) {
            ScreenFx.flash(centre, 0xD8B0FF, 0.85F, 0.88F);
            ScreenFx.shake(centre, 2.2F);
            for (int i = 0; i < 90; i++) {
                double a = random.nextDouble() * Math.PI * 2, s = 0.3 + random.nextDouble() * 0.6;
                level.addParticle(ParticleTypes.REVERSE_PORTAL, centre.x, centre.y + 0.5, centre.z,
                        Math.cos(a) * s, random.nextDouble() * 0.5, Math.sin(a) * s);
            }
        }
    }

    private float width(float age) {
        float open = Xform.out(Xform.ramp(age, OPENS - 4, OPENS + 14));
        float shut = Xform.ramp(age, COLLAPSE, IMPLODE);
        return (float) RADIUS * open * (1 - shut * shut * shut) * (1 + 0.12F * (float) Math.sin(shut * Math.PI));
    }

    @Override
    public void draw(Canvas canvas, float time, float partial) {
        float age = time - start;
        float fade = endedAt > 0 ? Math.max(0, 1 - (time - endedAt) / 8) : 1;
        gathering(canvas, age, fade);
        cracks(canvas, age, fade);
        float width = width(age);
        if (width > 0.05F && age < IMPLODE) {
            hole(canvas, age, width, fade);
            tendrils(canvas, time, age, partial, width, fade);
        }
        if (age >= IMPLODE) {
            blast(canvas, age - IMPLODE, fade);
        }
        float dusk = Xform.ramp(age, 10, OPENS) * (1 - Xform.ramp(age, IMPLODE, IMPLODE + 20)) * fade;
        canvas.wash(0x14042C, 0.22F * dusk);
    }

    private void gathering(Canvas canvas, float age, float fade) {
        float out = 1 - Xform.ramp(age, OPENS - 6, OPENS + 10);
        if (out <= 0) {
            return;
        }
        for (int i = 0; i < 26; i++) {
            float life = (age * 0.022F + i * 0.381F) % 1;
            double a = i * 2.399963 + age * 0.05 + life * 3, r = RADIUS * 1.6 * (1 - life);
            Vec3 at = centre.add(Math.cos(a) * r, 0.4 + 3.5 * (1 - life) * (i % 3) / 2.0, Math.sin(a) * r);
            float in = Xform.ramp(age, 0, 14) * (float) Math.sin(life * Math.PI) * out * fade;
            canvas.puff(SMOKE, at, 1.6F * (0.5F + life), i + age * 0.06F, Canvas.colour(0x14041F, 0.85F * in));
            canvas.sprite(at, 0.35F, Canvas.colour(VIOLET_FLASH, in * 0.7F));
        }
    }

    private void cracks(Canvas canvas, float age, float fade) {
        float grown = Xform.ramp(age, CRACKS, OPENS);
        float left = (1 - Xform.ramp(age, IMPLODE + 8, LENGTH)) * fade;
        if (grown <= 0 || left <= 0) {
            return;
        }
        float glow = 0.75F + 0.25F * (float) Math.sin(age * 0.4F);
        for (List<Vec3> crack : cracks) {
            int shown = (int) Math.ceil((crack.size() - 1) * grown);
            for (int i = 0; i < shown && i < crack.size() - 1; i++) {
                float thick = 0.34F * (1 - i / (float) crack.size());
                flat(canvas, crack.get(i), crack.get(i + 1), thick + 0.12F, Canvas.colour(0x08000F, left), false);
                flat(canvas, crack.get(i).add(0, 0.01, 0), crack.get(i + 1).add(0, 0.01, 0), thick * 0.55F,
                        Canvas.colour(0xA050FF, left * glow), true);
            }
        }
    }

    private void hole(Canvas canvas, float age, float width, float fade) {
        Vec3 top = centre.add(0, 0.09, 0);
        Vec3 eye = canvas.eye();
        int steps = 48;
        for (int i = 0; i < steps; i++) {
            double a = Math.PI * 2 * i / steps, b = Math.PI * 2 * (i + 1) / steps;
            Vec3 p = new Vec3(Math.cos(a), 0, Math.sin(a)), q = new Vec3(Math.cos(b), 0, Math.sin(b));
            Vec3 in1 = top.add(p.scale(width * 0.55)), in2 = top.add(q.scale(width * 0.55));
            Vec3 out1 = top.add(p.scale(width)), out2 = top.add(q.scale(width));
            int core = Canvas.colour(0x03000A, fade), rim = Canvas.colour(0x1A0536, 0.97F * fade);
            canvas.veil(top, in1, in2, top, core, core, core, core);
            canvas.veil(in1, out1, out2, in2, core, rim, rim, core);
        }
        if (eye.y > top.y + 0.3) {
            float show = fade * Xform.ramp(age, OPENS, OPENS + 24);
            for (Spark star : stars) {
                Vec3 at = seen(top, eye, star.at);
                if (at != null && Math.hypot(at.x - top.x, at.z - top.z) < width * 0.97) {
                    float twinkle = 0.6F + 0.4F * (float) Math.sin(age * 0.2F + star.at.x * 9);
                    double near = eye.y - top.y;
                    float size = star.size * (float) (near / (near - star.at.y)) * 2.2F;
                    canvas.sprite(at, size + 0.05F, Canvas.colour(star.rgb, show * twinkle));
                }
            }
            for (Spire spire : spires) {
                sunk(canvas, top, eye, width, new Vec3(spire.x, -spire.top, spire.z),
                        new Vec3(spire.x, -spire.bottom, spire.z), spire.width, show);
            }
            for (int ring = 0; ring < 4; ring++) {
                double depth = 5 + ring * 8, r = RADIUS * (0.95 - ring * 0.06);
                double turn = age * (0.02 - ring * 0.004) * (ring % 2 == 0 ? 1 : -1);
                for (int i = 0; i < 40; i++) {
                    if (i % 10 == 9) {
                        continue;
                    }
                    double a = turn + Math.PI * 2 * i / 40, b = turn + Math.PI * 2 * (i + 1) / 40;
                    sunk(canvas, top, eye, width, new Vec3(Math.cos(a) * r, -depth, Math.sin(a) * r),
                            new Vec3(Math.cos(b) * r, -depth, Math.sin(b) * r), 0.3, show * (0.9F - ring * 0.18F));
                }
            }
        }
        canvas.hoop(top.add(0, 0.05, 0), new Vec3(0, 1, 0), width, 0.9F, age * 0.02F, DEEP, MawClient.VIOLET,
                0.9F * fade);
        canvas.hoop(top.add(0, 0.25, 0), new Vec3(0, 1, 0), width * 1.08F, 0.3F, -age * 0.05F, 0, 0x60D0FF,
                0.45F * fade);
        for (int i = 0; i < 28; i++) {
            double a = i * Math.PI * 2 / 28 + age * 0.012;
            double jut = 0.5 + 0.5 * Math.sin(i * 7.3 + age * 0.17);
            Vec3 p = new Vec3(Math.cos(a), 0, Math.sin(a));
            Vec3 foot = top.add(p.scale(width));
            canvas.beam(foot, top.add(p.scale(width - 0.5 - jut)).add(0, 0.3 + jut * 1.2, 0), 0.14F,
                    Canvas.colour(0x8030E0, 0.8F * fade));
        }
    }

    private void tendrils(Canvas canvas, float time, float age, float partial, float width, float fade) {
        if (time - heldAt > 14) {
            held = new int[0];
        }
        for (int i = 0; i < held.length; i++) {
            Vec3 end = ClientKit.tracked(held[i], null, partial);
            if (end == null) {
                continue;
            }
            Vec3 out = end.subtract(centre).multiply(1, 0, 1);
            double angle = Math.atan2(out.z, out.x) + (i % 2 == 0 ? 0.5 : -0.5);
            Vec3 root = centre.add(Math.cos(angle) * width * 0.7, 0.1, Math.sin(angle) * width * 0.7);
            arm(canvas, root, end, time, i, 0.42F, fade);
            arm(canvas, centre.add(-Math.cos(angle) * width * 0.5, 0.1, -Math.sin(angle) * width * 0.5),
                    end.add(0, -0.4, 0), time, i + 7, 0.26F, fade * 0.8F);
            canvas.hoop(end, new Vec3(0.2, 1, 0.1), 0.7F, 0.16F, time * 0.2F + i, DEEP, MawClient.VIOLET, fade);
        }
        float reach = Xform.ramp(age, OPENS + 6, OPENS + 26);
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3 + Math.sin(time * 0.03 + i) * 0.4;
            Vec3 root = centre.add(Math.cos(angle) * width * 0.6, 0.1, Math.sin(angle) * width * 0.6);
            Vec3 tip = root.add(Math.cos(angle) * 1.5 * Math.sin(time * 0.06 + i * 2),
                    (2.2 + Math.sin(time * 0.09 + i)) * reach, Math.sin(angle) * 1.5 * Math.cos(time * 0.05 + i));
            arm(canvas, root, tip, time, i + 20, 0.34F, fade * reach);
        }
    }

    private void blast(Canvas canvas, float since, float fade) {
        float out = Math.max(0, 1 - since / 30) * fade;
        if (out <= 0) {
            return;
        }
        float reach = (float) AbyssalMaw.BLAST * Xform.out(Math.min(1, since / 14));
        canvas.sphere(centre.add(0, 1, 0), Math.max(0.1F, 3 * (1 - since / 10)), Canvas.colour(0xFFFFFF, out),
                Canvas.colour(MawClient.VIOLET, out));
        canvas.sphere(centre.add(0, 1, 0), reach, Canvas.colour(MawClient.VIOLET, 0),
                Canvas.colour(MawClient.VIOLET, 0.45F * out));
        canvas.groundRing(Minecraft.getInstance().level, centre, reach, 2, 2.5F, MawClient.VIOLET, out);
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5;
            Vec3 way = new Vec3(Math.cos(a), 0.5 + (i % 3) * 0.5, Math.sin(a)).normalize();
            canvas.beam(centre.add(way.scale(reach * 0.2)), centre.add(way.scale(reach)), 0.5F * out,
                    Canvas.colour(0xC080FF, out));
        }
    }

    private record Spark(Vec3 at, float size, int rgb) {
    }

    private record Spire(double x, double z, double top, double bottom, double width) {
    }
}
