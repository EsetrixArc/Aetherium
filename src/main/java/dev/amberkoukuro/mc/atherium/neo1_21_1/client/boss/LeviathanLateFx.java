package dev.amberkoukuro.mc.atherium.neo1_21_1.client.boss;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.BossKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Leviathan;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.LeviathanFight;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

final class LeviathanLateFx {
    private static final int BRIGHT = BossKit.Style.LEVIATHAN.bright, DEEP = BossKit.Style.LEVIATHAN.deep;
    private static final int VIOLET = 0x9A6CFF, NIGHT = 0x06030F, PALE = 0xEAF8FF;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private static List<Vec3> domes = List.of();
    private static float hushed;

    private LeviathanLateFx() {
    }

    static void domes(List<Vec3> lit) {
        domes = List.copyOf(lit);
    }

    static void hush() {
        hushed = SpellClock.now();
    }

    private static void drag(Vec3 toward, double strength) {
        var player = Minecraft.getInstance().player;
        if (player == null || player.isCreative() || player.isSpectator()
                || domes.stream().anyMatch(d -> Math.hypot(player.getX() - d.x, player.getZ() - d.z)
                <= LeviathanFight.DOME)) {
            return;
        }
        Vec3 to = toward.subtract(player.position()).multiply(1, 0, 1);
        double far = to.length();
        if (far < 1.5 || far > LeviathanFight.ARENA * 2) {
            return;
        }
        double felt = strength * (1 - 0.2 * domes.size()) * (player.onGround() ? 1 : 0.22);
        player.setDeltaMovement(player.getDeltaMovement().add(to.scale(felt / far)));
    }

    private static void ribbon(Canvas canvas, Vec3 a, Vec3 b, float wa, float wb, int ca, int cb) {
        Vec3 side = b.subtract(a).cross(canvas.eye().subtract(a));
        if (side.lengthSqr() < 1e-6) {
            return;
        }
        side = side.normalize();
        Vec3 sa = side.scale(wa / 2), sb = side.scale(wb / 2);
        canvas.veil(a.add(sa), a.subtract(sa), b.subtract(sb), b.add(sb), ca, ca, cb, cb);
    }

    private static void arm(Canvas canvas, Vec3[] path, float width, float alpha, float time) {
        for (int i = 0; i < path.length - 1; i++) {
            float wa = width * (1 - 0.85F * i / (path.length - 1)), wb = width * (1 - 0.85F * (i + 1)
                    / (path.length - 1));
            ribbon(canvas, path[i], path[i + 1], wa, wb, Canvas.colour(DEEP, 0.96F * alpha),
                    Canvas.colour(DEEP, 0.96F * alpha));
            canvas.beam(path[i], path[i + 1], wa * 0.22F, Canvas.colour(VIOLET, 0.85F * alpha));
            float bead = 0.5F + 0.5F * Mth.sin(time * 0.5F - i * 0.9F);
            canvas.sprite(path[i], wa * 0.6F, Canvas.colour(BRIGHT, 0.6F * bead * alpha));
        }
        canvas.sprite(path[path.length - 1], 1.1F, Canvas.colour(BRIGHT, 0.8F * alpha));
    }

    private static Vec3 heartOf(int entity, Vec3 otherwise, float partial) {
        ClientLevel level = Minecraft.getInstance().level;
        Entity found = level == null ? null : level.getEntity(entity);
        return found == null ? otherwise : found.getPosition(partial).add(0, found.getBbHeight() / 2, 0);
    }

    private static Vec3 scatter(Random random) {
        return new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
    }

    static Effect singularity(Cue cue) {
        Vec3 at = cue.origin();
        return new Attack(cue.duration() + 8) {
            private float grown(float time) {
                return Xform.ramp(time - start, 0, duration - 8);
            }

            @Override
            public void tick(ClientLevel level, float time) {
                if (time - start < duration - 8) {
                    drag(at, 0.018 + 0.045 * grown(time));
                    ScreenFx.shake(at, 0.05F + 0.3F * grown(time));
                } else {
                    ScreenFx.flash(at, BRIGHT, 0.5F, 0.85F);
                }
            }

            @Override
            public void draw(Canvas canvas, float time, float partial) {
                float p = grown(time), alpha = fade(time, 8, 8);
                float size = (0.6F + 2.6F * p) * (1 - Xform.in(Xform.ramp(time - start, duration - 18, duration - 8)));
                canvas.sphere(at, size, Canvas.colour(0x000000, alpha), Canvas.colour(VIOLET, alpha));
                canvas.sprite(at, size * 4.5F, Canvas.colour(DEEP, 0.7F * alpha));
                for (int i = 0; i < 3; i++) {
                    canvas.hoop(at, new Vec3(Math.sin(i * 2.1 + time * 0.03), 0.8, Math.cos(i * 2.1 + time * 0.02)),
                            size * (1.6F + i * 0.45F), 0.25F, time * 0.15F * (i + 1), DEEP, BRIGHT, 0.8F * alpha);
                }
                Random random = new Random(41);
                for (int i = 0; i < 70; i++) {
                    Vec3 way = scatter(random);
                    float in = 1 - (time * 0.035F * (1 + p) + random.nextFloat()) % 1;
                    Vec3 mote = at.add(way.x * 12 * in, -Math.abs(way.y) * 8 * in, way.z * 12 * in);
                    Vec3 towards = at.subtract(mote).normalize();
                    canvas.beam(mote, mote.add(towards.scale(0.4 + 1.2 * p)), 0.13F,
                            Canvas.colour(BRIGHT, (1 - in) * alpha));
                }
            }
        };
    }

    static Effect rift(Cue cue) {
        Vec3 a = cue.points().get(0), b = cue.points().get(1);
        float fire = cue.value();
        return new Timed(cue.duration() + 6) {
            private boolean fired;

            @Override
            public void tick(ClientLevel level, float time) {
                if (!fired && time - start >= fire) {
                    fired = true;
                    ScreenFx.shake(a.lerp(b, 0.5), 0.8F);
                }
            }

            @Override
            public void draw(Canvas canvas, float time, float partial) {
                float age = time - start, alpha = fade(time, 8, 6);
                Vec3 along = b.subtract(a).normalize(), side = along.cross(UP).normalize();
                tear(canvas, a, side, alpha, time, 0);
                tear(canvas, b, side, alpha, time, 3);
                if (age < fire) {
                    canvas.beam(a, b, 0.05F + 0.1F * age / fire, Canvas.colour(BRIGHT, 0.5F * alpha));
                } else {
                    float hot = 1 - Xform.ramp(age, fire + 6, fire + 16);
                    canvas.beam(a, b, 2.8F, Canvas.colour(DEEP, 0.7F * hot));
                    canvas.beam(a, b, 1.5F, Canvas.colour(VIOLET, 0.85F * hot));
                    canvas.beam(a, b, 0.5F, Canvas.colour(0xFFFFFF, hot));
                }
            }

            private void tear(Canvas canvas, Vec3 at, Vec3 side, float alpha, float time, int seed) {
                float open = Xform.out(Xform.ramp(time - start, 0, 14));
                Random random = new Random(seed * 31L + 5);
                Vec3[] rim = new Vec3[14];
                for (int i = 0; i < rim.length; i++) {
                    double angle = Math.PI * 2 * i / rim.length;
                    double jag = 0.75 + 0.5 * random.nextDouble() + 0.12 * Math.sin(time * 0.6 + i * 2);
                    rim[i] = at.add(side.scale(Math.cos(angle) * 0.9 * open * jag))
                            .add(0, Math.sin(angle) * 1.9 * open * jag, 0);
                }
                int black = Canvas.colour(0x000000, 0.95F * alpha);
                for (int i = 0; i < rim.length; i++) {
                    Vec3 next = rim[(i + 1) % rim.length];
                    canvas.veil(at, rim[i], next, at, black, black, black, black);
                    canvas.beam(rim[i], next, 0.14F, Canvas.colour(BRIGHT, alpha));
                }
                canvas.sprite(at, 4.5F, Canvas.colour(VIOLET, 0.45F * alpha));
            }
        };
    }

    static Effect tendril(Cue cue) {
        Vec3 base = cue.origin();
        return new Timed(cue.duration()) {
            @Override
            public void draw(Canvas canvas, float time, float partial) {
                float age = time - start;
                float out = Xform.out(Xform.ramp(age, 0, 5)) * (1 - Xform.ramp(age, duration - 8, duration));
                if (out <= 0.02F) {
                    return;
                }
                Vec3[] path = new Vec3[11];
                double seed = base.x * 3.1 + base.z * 1.7;
                for (int i = 0; i < path.length; i++) {
                    double up = i / 10.0;
                    path[i] = base.add(Math.sin(seed + up * 4 + time * 0.2) * 0.9 * up, up * 5.5 * out,
                            Math.cos(seed + up * 3 + time * 0.17) * 0.9 * up);
                }
                arm(canvas, path, 1.5F, 1, time);
                ClientLevel level = Minecraft.getInstance().level;
                canvas.groundRing(level, base, 1 + age * 0.12F, 0.5F, 0.3F, VIOLET, 0.8F * (1 - age / duration));
            }
        };
    }

    static Effect lash(Cue cue) {
        Vec3 centre = cue.origin();
        double from = cue.value() / 1000.0;
        return new Timed(cue.duration()) {
            @Override
            public void tick(ClientLevel level, float time) {
                if (time - start > LeviathanFight.LASH_WARN) {
                    double angle = LeviathanFight.lashAngle(from, time - start);
                    ScreenFx.shake(centre.add(Math.cos(angle) * 14, 0, Math.sin(angle) * 14), 0.25F);
                }
            }

            @Override
            public void draw(Canvas canvas, float time, float partial) {
                ClientLevel level = Minecraft.getInstance().level;
                float age = time - start, alpha = fade(time, 6, 8);
                double angle = LeviathanFight.lashAngle(from, age);
                double reach = LeviathanFight.LASH_LENGTH * Xform.out(Xform.ramp(age, 4, LeviathanFight.LASH_WARN));
                Vec3[] path = new Vec3[21];
                for (int i = 0; i < path.length; i++) {
                    double s = i / 20.0, bend = Math.sin(s * 9 - time * 0.3) * 0.5 * s;
                    double x = centre.x + Math.cos(angle) * reach * s - Math.sin(angle) * bend;
                    double z = centre.z + Math.sin(angle) * reach * s + Math.cos(angle) * bend;
                    path[i] = new Vec3(x, Canvas.groundY(level, x, z, centre.y) + 0.65, z);
                }
                arm(canvas, path, 1.6F, alpha, time);
            }
        };
    }

    static Effect link(Cue cue) {
        int light = cue.entity(0), head = cue.entity(1);
        Vec3 at = cue.origin();
        return new Timed(cue.duration()) {
            private boolean cut;

            @Override
            public boolean finished(float time) {
                return cut || super.finished(time);
            }

            @Override
            public void tick(ClientLevel level, float time) {
                Entity marker = level.getEntity(light);
                cut = time - start > 10 && (marker == null || !marker.isAlive());
            }

            @Override
            public void draw(Canvas canvas, float time, float partial) {
                float alpha = fade(time, 10, 10);
                Vec3 foot = heartOf(light, at.add(0, 1.1, 0), partial).add(0, 0.6, 0);
                Vec3 mouth = heartOf(head, foot.add(0, 9, 0), partial);
                canvas.beam(foot, foot.add(0, 26, 0), 0.7F, Canvas.colour(0xFFF0B0, 0.45F * alpha));
                canvas.sprite(foot, 3.5F, Canvas.colour(0xFFF0B0, 0.7F * alpha));
                Vec3 last = foot;
                for (int i = 1; i <= 24; i++) {
                    double p = i / 24.0, sag = Math.sin(p * Math.PI);
                    Vec3 next = foot.lerp(mouth, p).add(Math.sin(time * 0.3 + i) * 0.35 * sag, sag * 2,
                            Math.cos(time * 0.23 + i * 1.3) * 0.35 * sag);
                    canvas.beam(last, next, 0.28F, Canvas.colour(0xFFF0B0, 0.8F * alpha));
                    canvas.beam(last, next, 0.8F, Canvas.colour(VIOLET, 0.35F * alpha));
                    last = next;
                }
                for (int i = 0; i < 6; i++) {
                    double p = (time * 0.03 + i / 6.0) % 1;
                    Vec3 mote = foot.lerp(mouth, p).add(0, Math.sin(p * Math.PI) * 2, 0);
                    canvas.sprite(mote, 1.1F, Canvas.colour(0xFFFFFF, 0.9F * alpha));
                }
            }
        };
    }

    static Effect stars(Cue cue) {
        Vec3 centre = cue.origin();
        int count = cue.entity(0), freeze = cue.entity(2);
        double base = cue.entity(1) / 1000.0;
        return new Attack(cue.duration()) {
            @Override
            public void draw(Canvas canvas, float time, float partial) {
                float age = time - start;
                for (int i = 0; i < count; i++) {
                    Vec3 at = LeviathanFight.star(centre, i, count, base, age);
                    int tint = i % 3 == 0 ? 0xFFC864 : i % 3 == 1 ? 0x70C8FF : 0xB478FF;
                    if (age < freeze) {
                        for (int back = 1; back <= 6; back++) {
                            Vec3 then = LeviathanFight.star(centre, i, count, base, age - back * 2);
                            canvas.sprite(then, 1.3F - back * 0.16F, Canvas.colour(tint, 0.6F - back * 0.08F));
                        }
                        canvas.sphere(at, 0.45F, Canvas.colour(tint, 0.85F), Canvas.colour(tint, 0.35F));
                        canvas.sprite(at, 0.9F, Canvas.colour(0xFFFFFF, 0.9F));
                        canvas.sprite(at, 2.6F, Canvas.colour(tint, 0.6F));
                        rays(canvas, at, 1.8F + 0.35F * Mth.sin(time * 0.3F + i * 2), tint);
                    } else if (age < freeze + 30) {
                        float p = (age - freeze) / 30F;
                        int shown = (int) (age * (0.3F + p)) % 2 == 0 ? 0xFF5068 : tint;
                        canvas.sphere(at, 0.45F + p, Canvas.colour(shown, 0.85F), Canvas.colour(shown, 0.45F));
                        canvas.sprite(at, 0.9F + p, Canvas.colour(0xFFFFFF, 0.9F));
                        canvas.sprite(at, 2.4F + 3 * p, Canvas.colour(shown, 0.6F));
                        rays(canvas, at, 1.8F + 2.6F * p, shown);
                    }
                }
            }
        };
    }

    private static void rays(Canvas canvas, Vec3 at, float length, int tint) {
        Vec3 look = canvas.eye().subtract(at);
        Vec3 across = new Vec3(0, 1, 0).cross(look).normalize(), high = look.cross(across).normalize();
        for (Vec3 way : new Vec3[]{across, high}) {
            canvas.beam(at.subtract(way.scale(length)), at.add(way.scale(length)), 0.45F, Canvas.colour(tint, 0.9F));
        }
    }

    static Effect voids(Cue cue) {
        List<Vec3> squares = cue.points();
        double half = cue.value() / 100.0;
        return new Attack(cue.duration()) {
            @Override
            public void draw(Canvas canvas, float time, float partial) {
                float age = time - start;
                float cracked = Xform.ramp(age, 8, 40) * (1 - Xform.ramp(age, 140, duration));
                float missing = Xform.ramp(age, 38, 44) * (1 - Xform.ramp(age, 135, duration));
                ClientLevel level = Minecraft.getInstance().level;
                Random random = new Random(59);
                for (Vec3 at : squares) {
                    Vec3[] c = {Ground.on(level, at.x - half, at.z - half, at.y), Ground.on(level, at.x - half,
                            at.z + half, at.y), Ground.on(level, at.x + half, at.z + half, at.y),
                            Ground.on(level, at.x + half, at.z - half, at.y)};
                    if (missing > 0.01F) {
                        int dark = Canvas.colour(0x020108, 0.97F * missing);
                        canvas.veil(c[0], c[1], c[2], c[3], dark, dark, dark, dark);
                        for (int i = 0; i < 9; i++) {
                            Vec3 star = at.add((random.nextDouble() - 0.5) * half * 1.8, 0.12,
                                    (random.nextDouble() - 0.5) * half * 1.8);
                            float twinkle = 0.5F + 0.5F * Mth.sin(time * 0.2F + random.nextFloat() * 6);
                            canvas.sprite(star, 0.12F + 0.18F * random.nextFloat(),
                                    Canvas.colour(PALE, twinkle * missing));
                        }
                    }
                    for (int i = 0; i < 4; i++) {
                        canvas.beam(c[i], c[(i + 1) % 4], 0.09F + 0.05F * missing,
                                Canvas.colour(VIOLET, 0.9F * cracked));
                    }
                }
            }
        };
    }

    static Effect horizon(Cue cue) {
        Vec3 centre = cue.origin();
        int core = cue.entity(0);
        double outer = cue.entity(1) / 100.0;
        return new Attack(cue.duration() + 20) {
            private float grown(float time) {
                return Xform.ramp(time - start, 0, duration - 20);
            }

            @Override
            public void tick(ClientLevel level, float time) {
                if (time - start < duration - 20) {
                    drag(centre, 0.018 + 0.038 * grown(time));
                    ScreenFx.shake(centre, 0.1F + 0.35F * grown(time));
                    ScreenFx.fog(NIGHT, 0.35F * grown(time));
                }
            }

            @Override
            public void draw(Canvas canvas, float time, float partial) {
                ClientLevel level = Minecraft.getInstance().level;
                float alpha = fade(time, 20, 20), p = grown(time);
                Vec3 at = heartOf(core, centre.add(0, 5, 0), partial);
                brokenRim(canvas, level, centre, outer, Xform.ramp(time - start, 10, 45) * alpha, time);
                for (int i = 0; i < 4; i++) {
                    float in = 1 - (time * 0.02F + i / 4F) % 1;
                    canvas.hoop(at, UP, 3 + 24 * in, 0.6F, time * 0.05F, DEEP, BRIGHT, (1 - in) * alpha);
                }
                Random random = new Random(3);
                for (int i = 0; i < 90; i++) {
                    double angle = random.nextDouble() * Math.PI * 2;
                    float in = (time * 0.018F * (1 + p) + random.nextFloat()) % 1;
                    double r = LeviathanFight.ARENA * (1 - in);
                    Vec3 foot = new Vec3(centre.x + Math.cos(angle) * r, 0, centre.z + Math.sin(angle) * r);
                    foot = new Vec3(foot.x, Canvas.groundY(level, foot.x, foot.z, centre.y) + 0.3 + in * in * 4,
                            foot.z);
                    canvas.beam(foot, foot.add(at.subtract(foot).normalize().scale(1 + 1.6 * p)), 0.12F,
                            Canvas.colour(BRIGHT, in * alpha));
                }
            }
        };
    }

    static void brokenRim(Canvas canvas, ClientLevel level, Vec3 centre, double from, float alpha, float time) {
        if (alpha <= 0.01F) {
            return;
        }
        int slices = 72;
        Random random = new Random(19);
        double[] edge = new double[slices];
        for (int i = 0; i < slices; i++) {
            edge[i] = from + random.nextDouble() * 1.6;
        }
        double[] bands = {0, (LeviathanFight.ARENA - from) * 0.5, LeviathanFight.ARENA - from};
        int dark = Canvas.colour(0x020108, 0.9F * alpha);
        for (int i = 0; i < slices; i++) {
            double a = Math.PI * 2 * i / slices, b = Math.PI * 2 * (i + 1) / slices;
            double ra = edge[i], rb = edge[(i + 1) % slices];
            for (int k = 0; k < 2; k++) {
                double a0 = k == 0 ? ra : from + bands[1], a1 = k == 0 ? from + bands[1] : from + bands[2];
                double b0 = k == 0 ? rb : from + bands[1], b1 = a1;
                canvas.veil(Ground.on(level, centre.x + Math.cos(a) * a0, centre.z + Math.sin(a) * a0, centre.y),
                        Ground.on(level, centre.x + Math.cos(a) * a1, centre.z + Math.sin(a) * a1, centre.y),
                        Ground.on(level, centre.x + Math.cos(b) * b1, centre.z + Math.sin(b) * b1, centre.y),
                        Ground.on(level, centre.x + Math.cos(b) * b0, centre.z + Math.sin(b) * b0, centre.y),
                        dark, dark, dark, dark);
            }
            Vec3 p = Ground.on(level, centre.x + Math.cos(a) * ra, centre.z + Math.sin(a) * ra, centre.y);
            Vec3 q = Ground.on(level, centre.x + Math.cos(b) * rb, centre.z + Math.sin(b) * rb, centre.y);
            canvas.beam(p, q, 0.2F, Canvas.colour(VIOLET, alpha));
            if (i % 9 == 0) {
                float up = (time * 0.012F + i * 0.13F) % 1;
                Vec3 slab = p.add(Math.cos(a) * 3, up * 7, Math.sin(a) * 3);
                canvas.sprite(slab, 1.6F, Canvas.colour(VIOLET, (1 - up) * alpha));
            }
        }
    }

    static Effect mark(Cue cue) {
        int marked = cue.entity(0);
        Vec3 origin = cue.origin();
        return new Attack(cue.duration()) {
            private Vec3 fixed;

            @Override
            public void draw(Canvas canvas, float time, float partial) {
                ClientLevel level = Minecraft.getInstance().level;
                Entity player = level.getEntity(marked);
                float age = time - start;
                Vec3 feet = fixed != null ? fixed : player == null ? origin : player.getPosition(partial);
                if (age >= 44 && fixed == null) {
                    fixed = feet;
                }
                float alpha = Xform.ramp(age, 0, 6), beat = 0.5F + 0.5F * Mth.sin(time * 0.6F);
                Vec3 sign = feet.add(0, 3.4, 0);
                canvas.seal(Canvas.CIRCLE_INNER, sign, 1.3F + 0.15F * beat, time * 0.09F, DEEP, 0xFFF0B0, alpha);
                canvas.hoop(sign, UP, 1.1F, 0.14F, -time * 0.1F, DEEP, 0xFFF0B0, alpha);
                canvas.sprite(sign, 2.2F, Canvas.colour(0xFFF0B0, 0.55F * alpha));
                for (int i = 0; i < 4; i++) {
                    double a = time * 0.09 + i * Math.PI / 2;
                    canvas.beam(sign.add(Math.cos(a) * 1.3, 0, Math.sin(a) * 1.3), sign.add(0, -1.1, 0), 0.08F,
                            Canvas.colour(0xFFF0B0, 0.8F * alpha));
                }
                canvas.beam(sign.add(0, 1, 0), sign.add(0, 45, 0), 0.1F + 0.6F * age / duration,
                        Canvas.colour(PALE, 0.35F * alpha));
            }
        };
    }

    static Effect skybeam(Cue cue) {
        Vec3 at = cue.origin();
        float radius = cue.value() / 100F;
        return new Timed(cue.duration()) {
            private boolean hit;

            @Override
            public void tick(ClientLevel level, float time) {
                if (!hit) {
                    hit = true;
                    ScreenFx.flash(at, PALE, 0.55F, 0.86F);
                    ScreenFx.shake(at, 1.4F);
                }
            }

            @Override
            public void draw(Canvas canvas, float time, float partial) {
                float near = Mth.clamp((float) (canvas.eye().distanceTo(at) / (radius * 4)), 0.2F, 1);
                float alpha = near * (1 - Xform.ramp(time - start, duration * 0.4F, duration));
                float wide = radius * 2 * (0.4F + 0.6F * Xform.out(Xform.ramp(time - start, 0, 4)));
                Vec3 high = at.add(0, 70, 0);
                canvas.beam(high, at, wide * 1.5F, Canvas.colour(DEEP, 0.6F * alpha));
                canvas.beam(high, at, wide, Canvas.colour(VIOLET, 0.75F * alpha));
                canvas.beam(high, at, wide * 0.45F, Canvas.colour(0xFFFFFF, alpha));
                canvas.sphere(at, radius * 0.9F, Canvas.colour(0xFFFFFF, 0.8F * alpha), Canvas.colour(BRIGHT, alpha));
                canvas.sprite(at.add(0, 1, 0), radius * 3.5F, Canvas.colour(BRIGHT, 0.6F * alpha));
            }
        };
    }

    static Effect implode(Cue cue) {
        Vec3 under = cue.origin();
        int core = cue.entity(0);
        return new Attack(cue.duration() + 6) {
            private float grown(float time) {
                return Xform.ramp(time - start, 0, duration - 6);
            }

            @Override
            public void tick(ClientLevel level, float time) {
                if (time - start < duration - 6) {
                    drag(under, 0.012 + 0.04 * grown(time));
                    ScreenFx.shake(under, 0.05F + 0.4F * grown(time));
                    ScreenFx.fog(NIGHT, 0.4F * grown(time));
                } else {
                    ScreenFx.flash(under, PALE, 0.7F, 0.88F);
                    ScreenFx.shake(under, 1.6F);
                }
            }

            @Override
            public void draw(Canvas canvas, float time, float partial) {
                float p = grown(time), alpha = fade(time, 8, 6);
                Vec3 at = heartOf(core, under.add(0, 5, 0), partial);
                canvas.sprite(at, 4 + 12 * p, Canvas.colour(BRIGHT, 0.6F * p * alpha));
                Random random = new Random(23);
                for (int i = 0; i < 120; i++) {
                    Vec3 way = scatter(random);
                    float in = 1 - (time * 0.04F * (1 + p) + random.nextFloat()) % 1;
                    Vec3 mote = at.add(way.x * 20 * in, Math.abs(way.y) * 12 * in - 4 * in, way.z * 20 * in);
                    canvas.beam(mote, mote.add(at.subtract(mote).normalize().scale(0.8 + 2.4 * p)), 0.14F,
                            Canvas.colour(i % 3 == 0 ? VIOLET : BRIGHT, (1 - in) * alpha));
                }
                for (int i = 0; i < 3; i++) {
                    float in = 1 - (time * (0.02F + 0.04F * p) + i / 3F) % 1;
                    canvas.hoop(at, new Vec3(Math.sin(i * 2), 1, Math.cos(i * 2)), 1 + 12 * in, 0.4F, time * 0.1F,
                            DEEP, BRIGHT, (1 - in) * alpha);
                }
            }
        };
    }

    static Effect shatter(Cue cue) {
        int head = cue.entity(0);
        return new Timed(cue.duration()) {
            private final List<Vec3> body = new ArrayList<>();
            private boolean formed;

            @Override
            public void tick(ClientLevel level, float time) {
                if (body.isEmpty() && level.getEntity(head) instanceof Leviathan leviathan) {
                    for (int i = 0; i < Leviathan.SEGMENTS; i++) {
                        body.add(leviathan.segment(i, 1));
                    }
                }
                float age = time - start;
                Vec3 at = heartOf(head, cue.origin(), 1);
                ScreenFx.shake(at, age < 95 ? 0.2F + 0.8F * age / 95 : 0.3F * (1 - (age - 95) / 45));
                if (!formed && age >= 95) {
                    formed = true;
                    ScreenFx.flash(at, PALE, 0.9F, 0.92F);
                    ScreenFx.shake(at, 2);
                }
            }

            @Override
            public void draw(Canvas canvas, float time, float partial) {
                float age = time - start;
                Vec3 at = heartOf(head, cue.origin(), partial);
                Random random = new Random(71);
                for (int i = 0; i < body.size(); i++) {
                    float gone = 95F * (Leviathan.SEGMENTS - i) / Leviathan.SEGMENTS;
                    float since = age - gone;
                    for (int n = 0; n < 10; n++) {
                        Vec3 way = scatter(random);
                        if (since <= 0) {
                            continue;
                        }
                        double out = Xform.out(Math.min(1, since / 25)) * 7;
                        float home = Xform.in(Xform.ramp(since, 22, 50));
                        Vec3 piece = body.get(i).add(way.scale(out)).lerp(at, home);
                        float alpha = 1 - Xform.ramp(since, 40, 50);
                        canvas.beam(piece, piece.subtract(way.scale(0.7 * (1 - home))), 0.16F,
                                Canvas.colour(n % 3 == 0 ? VIOLET : BRIGHT, alpha));
                        canvas.sprite(piece, 0.55F, Canvas.colour(PALE, 0.8F * alpha));
                    }
                }
                for (int i = 0; i < 90; i++) {
                    Vec3 way = scatter(random);
                    float p = Xform.ramp(age, 20 + random.nextInt(60), 100 + random.nextInt(35));
                    if (p <= 0 || p >= 1) {
                        continue;
                    }
                    Vec3 sky = at.add(way.x * 55, Math.abs(way.y) * 40 + 12, way.z * 55);
                    Vec3 now = sky.lerp(at, Xform.in(p));
                    canvas.beam(now, sky.lerp(at, Xform.in(Math.max(0, p - 0.12F))), 0.22F,
                            Canvas.colour(PALE, 0.9F));
                    canvas.sprite(now, 1, Canvas.colour(BRIGHT, 0.9F));
                }
            }
        };
    }

    static Effect eclipse(Cue cue) {
        Vec3 centre = cue.origin();
        int core = cue.entity(0);
        return new Timed(cue.duration() + 10) {
            private float broken = -1;

            @Override
            public boolean finished(float time) {
                return broken >= 0 ? time - broken > 30 : super.finished(time);
            }

            private float strength(float time) {
                return fade(time, 30, 10) * (broken < 0 ? 1 : 1 - Xform.ramp(time - broken, 0, 30));
            }

            @Override
            public void tick(ClientLevel level, float time) {
                Entity boss = level.getEntity(core);
                if (broken < 0 && time - start > 20
                        && (boss == null || !boss.isAlive() || boss instanceof Leviathan l && l.deathTime > 0)) {
                    broken = time;
                }
                float p = Xform.ramp(time - start, 0, duration - 10);
                ScreenFx.fog(NIGHT, (0.2F + 0.55F * p) * strength(time));
                if (p > 0.7F && broken < 0) {
                    ScreenFx.shake(centre, (p - 0.7F) * 1.5F);
                }
            }

            @Override
            public void draw(Canvas canvas, float time, float partial) {
                float p = Xform.ramp(time - start, 0, duration - 10), alpha = strength(time);
                canvas.wash(NIGHT, (0.12F + 0.5F * p) * alpha);
                Vec3 high = centre.add(0, 26, 0);
                float shrink = broken < 0 ? 1 : 1 - Xform.in(Xform.ramp(time - broken, 0, 30));
                float size = (6 + 7 * p) * shrink;
                canvas.sphere(high, size, Canvas.colour(0x000000, Math.min(1, 0.35F + p) * alpha),
                        Canvas.colour(p > 0.75F ? 0xFF6070 : VIOLET, alpha));
                canvas.sprite(high, size * 4, Canvas.colour(DEEP, 0.7F * alpha));
                for (int i = 0; i < 3; i++) {
                    canvas.hoop(high, new Vec3(Math.sin(i * 2.1) * 0.5, 1, Math.cos(i * 2.1) * 0.5),
                            size * (1.3F + 0.3F * i), 0.5F, time * 0.02F * (i + 1), DEEP,
                            i == 1 ? PALE : VIOLET, 0.8F * alpha);
                }
                Vec3 from = heartOf(core, centre.add(0, 5, 0), partial);
                if (broken < 0) {
                    canvas.beam(from, high.add(0, -size, 0), 0.4F + 0.8F * p, Canvas.colour(VIOLET, 0.6F * alpha));
                }
            }
        };
    }

    static Effect fragment(Cue cue) {
        int piece = cue.entity(0);
        Vec3 origin = cue.origin();
        return new Timed(cue.duration()) {
            private Vec3 last = origin;

            @Override
            public void draw(Canvas canvas, float time, float partial) {
                float alpha = fade(time, 4, 25);
                Vec3 at = last = heartOf(piece, last, partial);
                canvas.beam(at, at.add(0, 7, 0), 0.6F, Canvas.colour(PALE, 0.7F * alpha));
                canvas.beam(at.add(0, 4, 0), at.add(0, 34, 0), 0.25F, Canvas.colour(BRIGHT, 0.45F * alpha));
                canvas.sprite(at.add(0, 0.3, 0), 2.6F, Canvas.colour(BRIGHT, 0.7F * alpha));
                canvas.hoop(at.add(0, 0.3, 0), UP, 0.9F, 0.12F, time * 0.12F, DEEP, PALE, alpha);
            }
        };
    }

    static Effect lastLight(Cue cue) {
        Vec3 at = cue.origin().add(0, 2.1, 0);
        return new Timed(cue.duration() + 40) {
            private int bursts;
            private boolean pulsed;

            @Override
            public void tick(ClientLevel level, float time) {
                float age = time - start;
                if (bursts < 3 && age >= 12 + bursts * 11) {
                    bursts++;
                    ScreenFx.flash(at, BRIGHT, 0.35F, 0.8F);
                    ScreenFx.shake(at, 1);
                }
                if (age < 100) {
                    ScreenFx.shake(at, 0.15F + 0.4F * age / 100);
                } else if (!pulsed) {
                    pulsed = true;
                    ScreenFx.flash(at, 0xFFFFFF, 0.97F, 0.93F);
                    ScreenFx.shake(at, 2.2F);
                }
            }

            @Override
            public void draw(Canvas canvas, float time, float partial) {
                float age = time - start;
                for (int ring = 0; ring < 3; ring++) {
                    float since = age - 12 - ring * 11;
                    if (since < 0 || since > 30) {
                        continue;
                    }
                    Random random = new Random(100 + ring);
                    float p = Xform.out(since / 30), alpha = 1 - since / 30;
                    for (int i = 0; i < 24; i++) {
                        double a = Math.PI * 2 * i / 24;
                        double r = Leviathan.RING_RADIUS[ring] + p * (3 + 5 * random.nextDouble());
                        Vec3 piece = at.add(Math.cos(a) * r, (random.nextDouble() - 0.5) * 6 * p
                                + Math.sin(a) * Leviathan.RING_TILT[ring] * r, Math.sin(a) * r);
                        canvas.beam(piece, piece.lerp(at, 0.16), 0.2F, Canvas.colour(BRIGHT, alpha));
                        canvas.sprite(piece, 0.8F, Canvas.colour(PALE, alpha));
                    }
                }
                Random random = new Random(9);
                if (age > 40 && age < 100) {
                    float p = Xform.ramp(age, 40, 100);
                    for (int i = 0; i < 80; i++) {
                        Vec3 way = scatter(random);
                        float in = 1 - (time * 0.03F * (1 + 2 * p) + random.nextFloat()) % 1;
                        Vec3 mote = at.add(way.scale(14 * in));
                        canvas.beam(mote, mote.subtract(way.scale(1 + 2 * p)), 0.13F,
                                Canvas.colour(BRIGHT, (1 - in) * p));
                    }
                    canvas.sprite(at, 3 + 9 * p, Canvas.colour(PALE, 0.7F * p));
                }
                if (age >= 100) {
                    float p = Xform.out(Xform.ramp(age, 100, 135));
                    float fading = 1 - Xform.ramp(age, 100, 140);
                    canvas.sphere(at, 1 + 45 * p, Canvas.colour(BRIGHT, 0), Canvas.colour(PALE, 0.9F * fading));
                    canvas.hoop(at, UP, 2 + 50 * p, 2.4F, 0, DEEP, BRIGHT, fading);
                    canvas.sprite(at, 8 + 30 * (1 - fading), Canvas.colour(PALE, fading));
                    float gone = Xform.ramp(age, 105, 200);
                    for (int i = 0; i < 110; i++) {
                        Vec3 way = scatter(random);
                        Vec3 to = new Vec3(way.x * 60, Math.abs(way.y) * 50 + 10, way.z * 60);
                        Vec3 now = at.add(to.scale(Xform.out(gone)));
                        float alpha = 1 - Xform.ramp(age, 180, 220);
                        canvas.beam(now, at.add(to.scale(Xform.out(Math.max(0, gone - 0.06F)))), 0.2F,
                                Canvas.colour(i % 4 == 0 ? VIOLET : BRIGHT, alpha));
                        canvas.sprite(now, 0.9F, Canvas.colour(PALE, alpha));
                    }
                    float back = Xform.ramp(age, 140, 190) * (1 - Xform.ramp(age, duration - 30, duration));
                    for (int i = 0; i < 160; i++) {
                        Vec3 way = scatter(random);
                        Vec3 star = at.add(way.x * 70, Math.abs(way.y) * 60 + 14, way.z * 70);
                        float twinkle = 0.6F + 0.4F * Mth.sin(time * 0.15F + i);
                        canvas.sprite(star, 0.7F + 1.3F * random.nextFloat(), Canvas.colour(PALE, back * twinkle));
                    }
                }
            }
        };
    }

    private abstract static class Timed implements Effect {
        protected final float start = SpellClock.now(), duration;

        Timed(float duration) {
            this.duration = duration;
        }

        @Override
        public boolean finished(float time) {
            return time - start > duration;
        }

        protected float fade(float time, float in, float out) {
            return Xform.ramp(time - start, 0, in) * (1 - Xform.ramp(time - start, duration - out, duration));
        }
    }

    private abstract static class Attack extends Timed {
        Attack(float duration) {
            super(duration);
        }

        @Override
        public boolean finished(float time) {
            return start < hushed || super.finished(time);
        }
    }
}
