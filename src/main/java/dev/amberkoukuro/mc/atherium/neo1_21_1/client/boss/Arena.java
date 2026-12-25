package dev.amberkoukuro.mc.atherium.neo1_21_1.client.boss;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.BossKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.GreatFight;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.LeviathanFight;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Random;

final class Arena implements Effect {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final int[] HIDES = {0xFF8A30, 0xB080FF, 0x80E060, 0xD8E4F0};

    private final BossKit.Style style;
    private final Vec3 centre;
    private final int boss;
    private final float start = SpellClock.now();
    private final float radius;
    private List<Vec3> points = List.of();
    private int[] numbers = {};
    private float heard, ended = -1;

    Arena(Cue cue) {
        style = BossClient.style(cue.value());
        radius = style == BossKit.Style.LEVIATHAN ? (float) LeviathanFight.ARENA : (float) GreatFight.RADIUS;
        centre = cue.origin();
        boss = cue.entity(0);
    }

    void hear(Cue cue) {
        points = cue.points();
        numbers = cue.entities();
        heard = SpellClock.now();
        if (style == BossKit.Style.LEVIATHAN) {
            LeviathanLateFx.domes(points);
        }
    }

    void end() {
        if (ended < 0) {
            ended = SpellClock.now();
            if (style == BossKit.Style.LEVIATHAN) {
                LeviathanLateFx.domes(List.of());
            }
        }
    }

    private int number(int i) {
        return i < numbers.length ? numbers[i] : 0;
    }

    @Override
    public boolean finished(float time) {
        return ended >= 0 ? time - ended > 30 : time - heard > 40;
    }

    private float strength(float time) {
        return Xform.ramp(time - start, 0, 20) * (ended < 0 ? 1 : 1 - Xform.ramp(time - ended, 0, 30));
    }

    @Override
    public void tick(ClientLevel level, float time) {
        var random = level.random;
        for (int i = 0; i < 3 && ended < 0; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * radius;
            double x = centre.x + Math.cos(a) * r, z = centre.z + Math.sin(a) * r;
            switch (style) {
                case SLEEPER ->
                        level.addParticle(ParticleTypes.GLOW, x, centre.y + random.nextDouble() * 5, z, 0, 0.02, 0);
                case BEYOND -> level.addParticle(ParticleTypes.REVERSE_PORTAL, x, centre.y + random.nextDouble() * 6, z,
                        0, -0.05, 0);
                case ARCHITECT -> level.addParticle(ParticleTypes.END_ROD, x, centre.y + random.nextDouble() * 6, z, 0,
                        0, 0);
                case MOTHER ->
                        level.addParticle(ParticleTypes.CRIMSON_SPORE, x, centre.y + random.nextDouble() * 5, z, 0,
                                0, 0);
                case LEVIATHAN -> level.addParticle(ParticleTypes.END_ROD, x, centre.y + random.nextDouble() * 3, z, 0,
                        0.06, 0);
                default -> {
                }
            }
        }
        if (style == BossKit.Style.SLEEPER && number(3) == 1) {
            ScreenFx.fog(style.deep, 0.55F);
            ScreenFx.shake(centre, 0.12F);
        }
        if (style == BossKit.Style.BEYOND && number(5) == 1) {
            ScreenFx.fog(style.deep, 0.6F);
        }
    }

    @Override
    public void draw(Canvas canvas, float time, float partial) {
        ClientLevel level = Minecraft.getInstance().level;
        float alpha = strength(time);
        if (alpha <= 0.01F) {
            return;
        }
        ward(canvas, level, time, alpha);
        Vec3 heart = ClientKit.tracked(boss, centre.add(0, 1.5, 0), partial);
        switch (style) {
            case SLEEPER -> sleeper(canvas, level, time, alpha, heart);
            case BEYOND -> beyond(canvas, level, time, alpha, heart);
            case ARCHITECT -> architect(canvas, level, time, alpha, partial);
            case MOTHER -> mother(canvas, time, alpha, heart);
            case LEVIATHAN -> leviathan(canvas, level, time, alpha);
            default -> {
            }
        }
    }

    private void leviathan(Canvas canvas, ClientLevel level, float time, float alpha) {
        int phase = number(1);
        if (phase >= 2) {
            cracks(canvas, level, time, alpha);
            rocks(canvas, level, time, alpha, phase);
        }
        for (Vec3 anchor : points) {
            dome(canvas, level, anchor, time, alpha);
        }
    }

    private void cracks(Canvas canvas, ClientLevel level, float time, float alpha) {
        Random random = new Random(97);
        for (int crack = 0; crack < 16; crack++) {
            double angle = random.nextDouble() * Math.PI * 2, far = 3 + random.nextDouble() * (radius - 9);
            double x = centre.x + Math.cos(angle) * far, z = centre.z + Math.sin(angle) * far;
            double heading = random.nextDouble() * Math.PI * 2;
            float pulse = 0.55F + 0.45F * Mth.sin(time * 0.06F + crack * 1.7F);
            Vec3 last = Ground.on(level, x, z, centre.y);
            for (int step = 0; step < 6; step++) {
                heading += (random.nextDouble() - 0.5) * 1.7;
                x += Math.cos(heading) * 1.3;
                z += Math.sin(heading) * 1.3;
                Vec3 next = Ground.on(level, x, z, centre.y);
                float width = 0.16F * (1 - step / 7F);
                canvas.beam(last, next, width * 3.2F, Canvas.colour(style.deep, 0.6F * alpha));
                canvas.beam(last, next, width, Canvas.colour(style.bright, pulse * alpha));
                last = next;
            }
        }
    }

    private void rocks(Canvas canvas, ClientLevel level, float time, float alpha, int phase) {
        Random random = new Random(53);
        int count = phase >= 3 ? 46 : 22;
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2 + time * 0.0012 * (i % 2 == 0 ? 1 : -1);
            double far = 9 + random.nextDouble() * (radius - 8);
            double high = 1.5 + random.nextDouble() * (phase >= 3 ? 16 : 6);
            float size = 0.25F + random.nextFloat() * (phase >= 3 ? 0.9F : 0.55F);
            double x = centre.x + Math.cos(angle) * far, z = centre.z + Math.sin(angle) * far;
            Vec3 at = new Vec3(x, centre.y + high + 0.45 * Math.sin(time * 0.03 + i), z);
            rock(canvas, at, size, time * 0.012F * (i % 3 + 1) + i, alpha);
        }
    }

    private void rock(Canvas canvas, Vec3 at, float size, float turn, float alpha) {
        Vec3 a = new Vec3(Math.cos(turn), 0.2, Math.sin(turn)).normalize().scale(size);
        Vec3 c = new Vec3(-Math.sin(turn), 0, Math.cos(turn)).scale(size * 0.8);
        Vec3[] round = {at.add(a), at.add(c), at.subtract(a), at.subtract(c)};
        Vec3 top = at.add(0, size * 1.15, 0), bottom = at.add(0, -size * 0.9, 0);
        for (int i = 0; i < 4; i++) {
            Vec3 p = round[i], q = round[(i + 1) % 4];
            int lit = Canvas.colour(i < 2 ? 0x4C3A80 : 0x32245A, alpha);
            int dark = Canvas.colour(i < 2 ? 0x1E1438 : 0x140C26, alpha);
            canvas.veil(top, p, q, top, lit, lit, lit, lit);
            canvas.veil(bottom, q, p, bottom, dark, dark, dark, dark);
            canvas.beam(p, q, 0.04F, Canvas.colour(style.bright, 0.35F * alpha));
        }
    }

    private void dome(Canvas canvas, ClientLevel level, Vec3 at, float time, float alpha) {
        float reach = (float) LeviathanFight.DOME;
        canvas.groundRing(level, at, reach, 0.35F, 0.6F, 0x8FE8FF, 0.85F * alpha);
        for (int i = 1; i <= 3; i++) {
            double lift = Math.PI / 2 * i / 4;
            canvas.hoop(at.add(0, reach * Math.sin(lift), 0), UP, (float) (reach * Math.cos(lift)), 0.08F,
                    time * 0.02F * i, style.deep, 0x8FE8FF, 0.45F * alpha);
        }
        for (int i = 0; i < 4; i++) {
            double turn = time * 0.008 + Math.PI * i / 2;
            Vec3 last = at.add(Math.cos(turn) * reach, 0.1, Math.sin(turn) * reach);
            for (int s = 1; s <= 8; s++) {
                double lift = Math.PI / 2 * s / 8;
                Vec3 next = at.add(Math.cos(turn) * reach * Math.cos(lift), reach * Math.sin(lift),
                        Math.sin(turn) * reach * Math.cos(lift));
                canvas.beam(last, next, 0.07F, Canvas.colour(0x8FE8FF, 0.4F * alpha));
                last = next;
            }
        }
        canvas.beam(at.add(0, 3, 0), at.add(0, 14, 0), 0.35F, Canvas.colour(0x8FE8FF, 0.45F * alpha));
    }

    private void ward(Canvas canvas, ClientLevel level, float time, float alpha) {
        canvas.groundRing(level, centre, radius, 0.6F, 0.4F, style.bright, 0.8F * alpha);
        canvas.curtain(centre, radius, 4, style.deep, 0.28F * alpha);
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * 2 * i / 24 + time * 0.003;
            Vec3 foot = Ground.on(level, centre.x + Math.cos(a) * radius, centre.z + Math.sin(a) * radius, centre.y);
            float tall = 2.5F + 1.2F * Mth.sin(time * 0.05F + i * 1.7F);
            canvas.beam(foot, foot.add(0, tall, 0), 0.16F, Canvas.colour(style.bright, 0.45F * alpha));
        }
        canvas.seal(Canvas.CIRCLE_OUTER, centre.add(0, 0.05, 0), radius * 0.96F, time * 0.004F, style.deep,
                style.bright, 0.38F * alpha);
    }

    private void sleeper(Canvas canvas, ClientLevel level, float time, float alpha, Vec3 heart) {
        boolean awake = number(3) == 1;
        float stirring = awake ? 1 : number(2) / 100F;
        Vec3 ground = new Vec3(heart.x, centre.y, heart.z);
        for (int i = 0; i < 3; i++) {
            float p = (time * (0.006F + 0.024F * stirring) + i / 3F) % 1;
            canvas.groundRing(level, ground, 1.5F + p * (4 + 8 * stirring), 0.5F, 0.2F, style.bright,
                    (1 - p) * (0.25F + 0.6F * stirring) * alpha);
        }
        canvas.seal(Canvas.CIRCLE_INNER, ground.add(0, 0.09, 0), 4, -time * 0.006F, style.deep, style.bright,
                (0.35F + 0.5F * stirring) * alpha);
        if (awake) {
            canvas.sprite(heart, 7, Canvas.colour(style.bright, 0.25F * alpha));
        }
    }

    private void beyond(Canvas canvas, ClientLevel level, float time, float alpha, Vec3 heart) {
        for (int i = 0; i < 3 && i < points.size(); i++) {
            Vec3 at = points.get(i).add(0, 0.12 * Mth.sin(time * 0.08F + i * 2), 0);
            boolean resting = number(2 + i) == 1;
            int rgb = resting ? 0x707088 : style.bright, deep = resting ? 0x28283A : style.deep;
            float lit = resting ? 0.45F : 1;
            Vec3 foot = new Vec3(at.x, Canvas.groundY(level, at.x, at.z, at.y), at.z);
            canvas.beam(foot, at, 0.14F, Canvas.colour(rgb, 0.6F * alpha * lit));
            canvas.sphere(at, 0.38F, Canvas.colour(0xFFFFFF, 0.8F * alpha * lit), Canvas.colour(rgb, 0.7F * alpha));
            canvas.sprite(at, 2.6F, Canvas.colour(rgb, 0.5F * alpha * lit));
            float turn = resting ? 0 : time * 0.06F;
            canvas.hoop(at, new Vec3(Math.sin(turn), 0.7, Math.cos(turn)), 0.8F, 0.16F, turn, deep, rgb, alpha);
            canvas.hoop(at, new Vec3(-Math.cos(turn), 0.4, Math.sin(turn)), 1.05F, 0.1F, -turn, deep, rgb,
                    0.8F * alpha);
            canvas.groundRing(level, foot, 1.4F, 0.2F, 0, rgb, 0.55F * alpha * lit);
        }
        if (points.size() > 3) {
            echo(canvas, level, points.get(3), time, alpha);
        }
        if (number(5) == 1) {
            for (int i = 0; i < 4; i++) {
                float p = 1 - (time * 0.035F + i / 4F) % 1;
                canvas.hoop(heart, new Vec3(Math.sin(i * 2.1), 1, Math.cos(i * 1.3)), 0.6F + p * 7, 0.22F, time * 0.1F,
                        style.deep, style.bright, (1 - p) * alpha);
            }
        }
    }

    private void echo(Canvas canvas, ClientLevel level, Vec3 at, float time, float alpha) {
        float shade = (0.55F + 0.2F * Mth.sin(time * 0.3F)) * alpha;
        int rgb = Canvas.colour(style.bright, shade), none = Canvas.colour(style.bright, 0);
        canvas.beam(at.add(0, 0.05, 0), at.add(0, 0.75, 0), 0.42F, rgb);
        canvas.beam(at.add(0, 0.7, 0), at.add(0, 1.45, 0), 0.75F, rgb);
        canvas.sphere(at.add(0, 1.65, 0), 0.24F, rgb, none);
        canvas.sprite(at.add(0, 1, 0), 2.4F, Canvas.colour(style.deep, shade));
        canvas.groundRing(level, at, 0.8F, 0.2F, 0.2F, style.bright, shade);
    }

    private void architect(Canvas canvas, ClientLevel level, float time, float alpha, float partial) {
        int voids = Math.min(number(2), points.size());
        for (int i = 0; i < voids; i++) {
            hole(canvas, level, points.get(i), time + i * 9, alpha);
        }
        if (number(3) == 1) {
            for (int i = voids; i < points.size(); i++) {
                halo(canvas, points.get(i).add(0, 3.6, 0), UP, time, alpha);
            }
            var entity = level.getEntity(boss);
            if (entity != null) {
                halo(canvas, entity.getPosition(partial).add(0, 3.6, 0), new Vec3(0.75, 1, 0), time, alpha);
            }
        }
    }

    private void halo(Canvas canvas, Vec3 at, Vec3 axis, float time, float alpha) {
        canvas.hoop(at, axis, 0.8F, 0.22F, time * 0.03F, style.deep, style.bright, alpha);
        canvas.sprite(at, 1.2F, Canvas.colour(style.bright, 0.3F * alpha));
    }

    private void hole(Canvas canvas, ClientLevel level, Vec3 at, float time, float alpha) {
        float y = (float) Canvas.groundY(level, at.x, at.z, at.y) + 0.08F;
        for (int ring = 0; ring < 4; ring++) {
            double half = 1.5 - ring * 0.36;
            int colour = Canvas.colour(ring == 0 ? 0x2A2838 : 0x000000, (0.75F + 0.08F * ring) * alpha);
            double lift = y + ring * 0.004;
            canvas.veil(new Vec3(at.x - half, lift, at.z - half), new Vec3(at.x - half, lift, at.z + half),
                    new Vec3(at.x + half, lift, at.z + half), new Vec3(at.x + half, lift, at.z - half), colour, colour,
                    colour, colour);
        }
        Vec3[] corners = {new Vec3(at.x - 1.5, y, at.z - 1.5), new Vec3(at.x + 1.5, y, at.z - 1.5),
                new Vec3(at.x + 1.5, y, at.z + 1.5), new Vec3(at.x - 1.5, y, at.z + 1.5)};
        for (int i = 0; i < 4; i++) {
            canvas.beam(corners[i], corners[(i + 1) % 4], 0.14F, Canvas.colour(style.bright, 0.9F * alpha));
            canvas.beam(corners[i], corners[i].add(0, 0.7 + 0.25 * Mth.sin(time * 0.1F + i), 0), 0.08F,
                    Canvas.colour(style.bright, 0.55F * alpha));
        }
    }

    private void mother(Canvas canvas, float time, float alpha, Vec3 heart) {
        for (int n = 0; n < points.size(); n++) {
            Vec3 nest = points.get(n).add(0, 0.6, 0);
            Vec3 last = nest;
            for (int i = 1; i <= 12; i++) {
                double p = i / 12.0, sag = Math.sin(p * Math.PI);
                Vec3 at = nest.lerp(heart, p).add(Math.sin(time * 0.09 + i * 0.8 + n) * 0.35 * sag, sag * 1.4,
                        Math.cos(time * 0.07 + i * 0.9 + n) * 0.35 * sag);
                float fed = (float) Math.pow(Math.max(0, Mth.sin((float) (p * 9 - time * 0.22))), 6);
                canvas.beam(last, at, 0.12F + 0.22F * fed, Canvas.colour(style.bright, (0.45F + 0.5F * fed) * alpha));
                if (fed > 0.4F) {
                    canvas.sprite(at, 0.7F * fed, Canvas.colour(style.bright, 0.7F * alpha));
                }
                last = at;
            }
            canvas.sprite(nest, 2, Canvas.colour(style.bright, 0.45F * alpha));
        }
        int hide = number(2);
        if (hide >= 0 && hide < HIDES.length) {
            for (int i = 0; i < 7; i++) {
                double a = time * 0.035 + Math.PI * 2 * i / 7;
                Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                Vec3 at = heart.add(out.scale(2.1)).add(0, 0.5 * Math.sin(a * 2 + time * 0.05), 0);
                canvas.hoop(at, out, 0.5F, 0.3F, (float) a, style.deep, HIDES[hide], 0.9F * alpha);
                canvas.sprite(at, 0.9F, Canvas.colour(HIDES[hide], 0.5F * alpha));
            }
        }
        if (number(3) == 1) {
            canvas.sprite(heart, 5.5F, Canvas.colour(0xFFE0E8, (0.4F + 0.2F * Mth.sin(time * 0.5F)) * alpha));
        }
    }
}
