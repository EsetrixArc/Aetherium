package dev.amberkoukuro.mc.atherium.neo1_21_1.client.sword;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Body;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ClientKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Effect;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ScreenFx;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Xform;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.SwordStrike;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** One move being played: the flight of each sword in it, its trails and its burst. */
final class StrikeVisual implements Effect {
    /** The owner's own swords, for flights that leave from them and come back. */
    interface Home {
        Xform slot(int i);

        Xform wing(int i);

        Body body();
    }

    interface Path {
        /** The sword at this age, or null when there is nothing to draw. */
        Xform at(float age, Home home);
    }

    /**
     * @param slot  the hovering sword this one is, hidden there until {@code until}; -1 for a new one
     * @param trail ages between which the point leaves a streak of light
     */
    private record Flight(int slot, float until, Path path, float trailFrom, float trailTo) {}

    final int owner;
    final SwordStrike kind;
    final float start;
    private final Vec3 point, way;
    private final int[] targets;
    private final int travel;
    private final List<Flight> flights = new ArrayList<>();
    private int burst;

    /** From a strike cue: origin is where it starts, then what it is aimed at and the level way there. */
    StrikeVisual(Cue cue, float start) {
        this.owner = cue.caster();
        this.kind = SwordStrike.values()[cue.value()];
        this.start = start;
        this.point = cue.point(0);
        this.way = cue.point(1);
        this.targets = cue.entities();
        this.travel = cue.duration();
        build(cue.origin());
    }

    @Override
    public boolean finished(float time) {
        return time - start > Math.max(kind.length, travel) + 14;
    }

    /** Whether this strike has that hovering sword out. */
    boolean borrows(int slot, float time) {
        float age = time - start;
        return flights.stream().anyMatch(f -> f.slot == slot && age < f.until);
    }

    private static Vec3 live(int id, Vec3 otherwise, float partial) {
        return ClientKit.tracked(id, otherwise, partial);
    }

    private void add(int slot, float until, Path path, float trailFrom, float trailTo) {
        flights.add(new Flight(slot, until, path, trailFrom, trailTo));
    }

    private void build(Vec3 from) {
        Vec3 f = way, r = new Vec3(-f.z, 0, f.x), u = new Vec3(0, 1, 0);
        switch (kind) {
            case SLASH -> slash(f, r, u);
            case CROSS -> cross(f, r, u);
            case FALL -> fall(from, f, r, u);
            case SCISSOR -> scissor(f, r, u);
            case LANCE -> lance(from, f, r, u);
            case WHIRL -> whirl(u);
            case RELEASE -> release(u, r, f);
            case SHOT -> shot(from, u);
            case CUT -> cut(u);
            case EXECUTE -> execute(f, u);
        }
    }

    /** "/": one great sword sweeps from low left to high right across the target. */
    private void slash(Vec3 f, Vec3 r, Vec3 u) {
        Vec3 motion = r.add(u).normalize();
        Vec3 pivot = point.subtract(f.scale(3.2)).subtract(u.scale(0.2));
        java.util.function.Function<Float, Xform> arc = q -> {
            Vec3 tip = point.add(motion.scale(Mth.lerp(q, -3.1F, 3.1F))).add(f.scale(Mth.sin(q * Mth.PI) * 0.9 - 0.3));
            Vec3 along = tip.subtract(pivot);
            return Xform.tip(tip, along, motion.cross(along).scale(0.6).subtract(f.scale(0.6)), 3.6);
        };
        add(5, 16, (age, home) -> age < 3 ? home.slot(5).mix(arc.apply(0F), Xform.ease(age / 3))
                : age < 7 ? arc.apply(Xform.out((age - 3) / 4))
                : age < 10 ? arc.apply(1 + 0.02F * (age - 7))
                : age < 16 ? arc.apply(1.06F).mix(home.slot(5), Xform.ease((age - 10) / 6)) : null, 3, 9);
    }

    /** Four swords take the corners of an X and dash through its middle. */
    private void cross(Vec3 f, Vec3 r, Vec3 u) {
        int[][] corners = {{-1, 1, 4}, {-1, -1, 1}, {1, 1, 5}, {1, -1, 8}};
        for (int[] corner : corners) {
            Vec3 off = r.scale(corner[0] * 2.9).add(u.scale(corner[1] * 2.2));
            Vec3 begin = point.add(off).subtract(f.scale(1.2)), end = point.subtract(off).add(f.scale(0.8));
            Vec3 along = end.subtract(begin).normalize();
            java.util.function.Function<Vec3, Xform> at = tip -> Xform.tip(tip, along, f.scale(-1), 2.7);
            int slot = corner[2];
            add(slot, 18, (age, home) -> age < 4 ? home.slot(slot).mix(at.apply(begin), Xform.ease(age / 4))
                    : age < 5 ? at.apply(begin.subtract(along.scale(0.3 * (age - 4))))
                    : age < 8 ? at.apply(begin.subtract(along.scale(0.3)).lerp(end, Xform.ease((age - 5) / 3)))
                    : age < 11 ? at.apply(end.add(along.scale(0.5 * Xform.out((age - 8) / 3))))
                    : age < 18 ? at.apply(end).mix(home.slot(slot), Xform.ease((age - 11) / 7)) : null, 5, 9.5F);
        }
    }

    /** Two swords come down from overhead in parallel, straight as the strokes of an L. */
    private void fall(Vec3 from, Vec3 f, Vec3 r, Vec3 u) {
        for (int side : new int[] {-1, 1}) {
            int slot = side < 0 ? 4 : 5;
            Vec3 lane = r.scale(side * 1.1);
            Vec3 ground = new Vec3(point.x, point.y - 0.9, point.z).add(lane);
            Vec3 pivot = from.add(f.scale(0.8)).add(u.scale(2.4)).add(lane);
            double length = Mth.clamp(pivot.distanceTo(ground), 3.8, 15);
            Vec3 raised = u.subtract(f.scale(0.35)).normalize(), struck = ground.subtract(pivot).normalize();
            java.util.function.Function<Float, Xform> chop = q -> {
                var turn = new org.joml.Quaternionf().rotationTo(raised.toVector3f(), struck.toVector3f());
                var along = new Vec3(new org.joml.Quaternionf().slerp(turn, q).transform(raised.toVector3f()));
                return Xform.of(pivot.add(along.scale(length / 2 + 0.2)), along, f.scale(-0.7).add(u.scale(0.7)), length);
            };
            add(slot, 22, (age, home) -> age < 4 ? home.slot(slot).mix(chop.apply(0F), Xform.ease(age / 4))
                    : age < 8 ? chop.apply(Xform.in((age - 4) / 4))
                    : age < 14 ? chop.apply(1F)
                    : age < 22 ? chop.apply(1F).mix(home.slot(slot), Xform.ease((age - 14) / 8)) : null, 4, 8.5F);
        }
    }

    /** Two great swords close on the target from either side, flat, like shears. */
    private void scissor(Vec3 f, Vec3 r, Vec3 u) {
        for (int side : new int[] {-1, 1}) {
            int slot = side < 0 ? 2 : 7;
            Vec3 pivot = point.subtract(f.scale(4.2)).add(r.scale(side * 1.3));
            java.util.function.Function<Float, Xform> blade = q -> {
                double angle = Math.toRadians(Mth.lerp(q, side * 68F, -side * 22F));
                Vec3 along = f.scale(Math.cos(angle)).add(r.scale(Math.sin(angle)));
                return Xform.of(pivot.add(along.scale(3.4)), along, u, 6);
            };
            add(slot, 22, (age, home) -> age < 4 ? home.slot(slot).mix(blade.apply(0F), Xform.ease(age / 4))
                    : age < 6 ? blade.apply(-0.05F * (age - 4) / 2)
                    : age < 10 ? blade.apply(Mth.lerp(Xform.in((age - 6) / 4), -0.05F, 1))
                    : age < 14 ? blade.apply(1F)
                    : age < 22 ? blade.apply(1F).mix(home.slot(slot), Xform.ease((age - 14) / 8)) : null, 6, 10.5F);
        }
    }

    /** All eight ring up before the caster and drive in one after another. */
    private void lance(Vec3 from, Vec3 f, Vec3 r, Vec3 u) {
        Random random = new Random(Double.hashCode(point.x + point.z * 31));
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI / 4 * i + Math.PI / 8;
            Vec3 begin = from.add(u.scale(0.6 + Math.sin(angle) * 2.1)).add(r.scale(Math.cos(angle) * 2.3))
                    .add(f.scale(0.2));
            Vec3 jitter = new Vec3(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5)
                    .scale(0.7);
            int slot = i + 1, index = i;
            float launch = 3 + i * SwordStrike.LANCE_GAP;
            add(slot, 30, (age, home) -> {
                Vec3 aim = live(targets[0], point, 1).add(jitter);
                Vec3 along = aim.subtract(begin).normalize();
                Xform ready = Xform.tip(begin, along, f.scale(-1), 2.1);
                Xform sunk = Xform.tip(aim.add(along.scale(0.5)), along, f.scale(-1), 2.1);
                if (age < 3) {
                    return home.slot(slot).mix(ready, Xform.ease(age / 3));
                }
                if (age < launch) {
                    return ready.shifted(along.scale(-0.35 * Xform.ramp(age, 3, launch)));
                }
                if (age < launch + 3) {
                    return ready.shifted(along.scale(-0.35)).mix(sunk, Xform.in((age - launch) / 3));
                }
                return age < 30 ? sunk.fade(1 - Xform.ramp(age, 23 + index * 0.4F, 30)) : null;
            }, launch, launch + 3.2F);
        }
    }

    /** The eight spread into a ring and sweep once right round. */
    private void whirl(Vec3 u) {
        for (int i = 0; i < 8; i++) {
            double base = Math.PI / 4 * i;
            int slot = i + 1;
            java.util.function.BiFunction<Float, Home, Xform> ring = (q, home) -> {
                Body body = home.body();
                double angle = base + q * Math.PI * 2;
                Vec3 out = body.right().scale(Math.cos(angle)).add(body.ahead().scale(Math.sin(angle)));
                double reach = 1.6 + 2.8 * Math.sin(Math.min(1, q * 1.6) * Math.PI / 2);
                return Xform.of(body.origin().add(0, 1.0, 0).add(out.scale(reach)), out, u, 2.3);
            };
            add(slot, 18, (age, home) -> age < 3 ? home.slot(slot).mix(ring.apply(0F, home), Xform.ease(age / 3))
                    : age < 11 ? ring.apply(Xform.ease((age - 3) / 8), home)
                    : age < 18 ? ring.apply(1F, home).mix(home.slot(slot), Xform.ease((age - 11) / 7)) : null, 3, 11);
        }
    }

    /** The wing swords peel away, each in a wide curve to its own mark, and come home. */
    private void release(Vec3 u, Vec3 r, Vec3 f) {
        int[] slots = {1, 2, 3, 5, 6, 7};
        for (int i = 0; i < slots.length; i++) {
            int slot = slots[i], index = i, target = i < targets.length ? targets[i] : -1;
            Vec3 astray = point.add(r.scale((i - 2.5) * 1.8)).add(u.scale(i % 2)).add(f.scale(2));
            float arrive = SwordStrike.RELEASE.hit + i;
            add(slot, arrive + 14, (age, home) -> {
                Xform wing = home.wing(slot);
                Vec3 end = live(target, astray, 1), begin = wing.at(0.5F);
                Vec3 bend = begin.add(begin.subtract(home.body().point(0, 1.2, 0)).scale(1.3)).add(u.scale(1.6));
                float q = Xform.in(Mth.clamp((age - index) / (arrive - index), 0, 1));
                Vec3 along = q < 0.02F ? wing.at(0.5F).subtract(wing.at(-0.5F))
                        : bend.subtract(begin).scale(1 - q).add(end.subtract(bend).scale(q));
                Vec3 tip = begin.scale((1 - q) * (1 - q)).add(bend.scale(2 * q * (1 - q))).add(end.scale(q * q))
                        .add(along.normalize().scale(0.3 * q));
                Xform flying = Xform.tip(tip, along, u, wing.length()).mix(wing, 1 - Xform.ramp(age, index, index + 3));
                if (age < arrive + 4) {
                    return flying;
                }
                return age < arrive + 14 ? flying.mix(home.slot(slot), Xform.ease((age - arrive - 4) / 10)) : null;
            }, i + 1, arrive + 0.5F);
        }
    }

    /** One of the array's swords: out and round from the rim, then down on its mark. */
    private void shot(Vec3 rim, Vec3 u) {
        add(-1, 0, (age, home) -> {
            ArrayVisual array = SwordClient.KIT.effects.get("array", owner);
            Vec3 centre = array == null ? rim : array.centre;
            Vec3 end = live(targets[0], point, 1);
            Vec3 bend = rim.add(rim.subtract(centre).scale(0.45)).add(u.scale(1.4));
            float q = Xform.in(Mth.clamp(age / travel, 0, 1));
            Vec3 along = bend.subtract(rim).scale(1 - q).add(end.subtract(bend).scale(q));
            Vec3 tip = rim.scale((1 - q) * (1 - q)).add(bend.scale(2 * q * (1 - q))).add(end.scale(q * q))
                    .add(along.normalize().scale(0.35 * q));
            Xform x = Xform.tip(tip, along, u, 1.7).fade(Xform.ramp(age, 0, 2));
            return age < travel + 8 ? x.fade(1 - Xform.ramp(age, travel + 3, travel + 8)) : null;
        }, 0, travel + 0.5F);
    }

    /** A planted sword of the domain rises, cuts through the target and goes back. */
    private void cut(Vec3 u) {
        DomainVisual domain = SwordClient.KIT.effects.get("domain", owner);
        if (domain == null) {
            return;
        }
        int sword = domain.take(point, start + kind.length);
        if (sword < 0) {
            return;
        }
        add(-1, 0, (age, home) -> {
            Xform planted = domain.planted(sword, start + age);
            Vec3 mark = live(targets[0], point, 1);
            Vec3 back = planted.pos().subtract(mark).multiply(1, 0, 1).normalize();
            Vec3 above = mark.add(back.scale(2)).add(u.scale(1.8));
            Vec3 along = mark.subtract(above).normalize();
            Vec3 beyond = mark.add(along.scale(1.6));
            if (age < 3) {
                return planted.mix(Xform.tip(above, along, back, 2.8), Xform.ease(age / 3));
            }
            if (age < 6) {
                return Xform.tip(above.lerp(beyond, Xform.in((age - 3) / 3)), along, back, 2.8);
            }
            return age < 12 ? Xform.tip(beyond, along, back, 2.8).mix(planted, Xform.ease((age - 6) / 6)) : null;
        }, 3, 6.5F);
    }

    /** The domain's swords have gathered: one colossal blade, straight down. */
    private void execute(Vec3 f, Vec3 u) {
        DomainVisual domain = SwordClient.KIT.effects.get("domain", owner);
        if (domain != null) {
            domain.gather(point, start);
        }
        add(-1, 0, (age, home) -> {
            if (age < 7 || age > SwordStrike.EXECUTE.length) {
                return null;
            }
            Vec3 mark = live(targets[0], point, 1);
            float drop = Xform.in(Mth.clamp((age - 14) / (SwordStrike.EXECUTE.hit - 14F), 0, 1));
            double height = Mth.lerp(drop, 13, -2.2) + 0.5 * Mth.sin(Math.min(age, 14) * 0.3F) * (1 - drop);
            return Xform.tip(mark.add(0, height, 0), u.scale(-1), f.scale(-1), 17)
                    .fade(Xform.ramp(age, 7, 13) * (1 - Xform.ramp(age, 30, SwordStrike.EXECUTE.length)));
        }, 14, SwordStrike.EXECUTE.hit + 0.5F);
    }

    @Override
    public void draw(Canvas canvas, float time, float partial) {
        Home home = SwordClient.KIT.home(owner, time, partial);
        boolean ownSwords = kind != SwordStrike.SHOT && kind != SwordStrike.CUT && kind != SwordStrike.EXECUTE;
        if (home == null && ownSwords) {
            return;
        }
        float age = time - start;
        for (Flight flight : flights) {
            Xform x = flight.path.at(age, home);
            if (x != null) {
                SwordMesh.draw(canvas, x, x.length() > 8 ? 0.55F : 1);
            }
            trail(canvas, home, flight, age);
        }
        flashes(canvas, age);
        if (kind == SwordStrike.FALL) {
            furrows(canvas, age);
        }
    }

    /** A ribbon from the point of the blade to near its middle, along where it has just been. */
    private void trail(Canvas canvas, Home home, Flight flight, float age) {
        if (age < flight.trailFrom || age > flight.trailTo + 5) {
            return;
        }
        float fade = 1 - Xform.ramp(age, flight.trailTo, flight.trailTo + 5);
        float newest = Math.min(age, flight.trailTo), step = 0.25F;
        Xform last = flight.path.at(newest, home);
        for (int i = 1; i <= 16 && last != null; i++) {
            float then = newest - i * step;
            if (then < flight.trailFrom) {
                break;
            }
            Xform x = flight.path.at(then, home);
            if (x == null) {
                break;
            }
            float near = fade * (1 - (i - 1) / 16F), far = fade * (1 - i / 16F);
            // A blue body out to the middle of the blade, and a thin bright line where the point went.
            canvas.veil(last.at(0.5F), last.at(0.02F), x.at(0.02F), x.at(0.5F), Canvas.colour(0x74C2FF, 0.55F * near),
                    Canvas.colour(0x3A7CF0, 0), Canvas.colour(0x3A7CF0, 0), Canvas.colour(0x74C2FF, 0.55F * far));
            canvas.quad(last.at(0.5F), last.at(0.4F), x.at(0.4F), x.at(0.5F), Canvas.colour(Canvas.PALE, 0.5F * near),
                    Canvas.colour(Canvas.ICE, 0), Canvas.colour(Canvas.ICE, 0), Canvas.colour(Canvas.PALE, 0.5F * far));
            last = x;
        }
    }

    private void flashes(Canvas canvas, float age) {
        float size = switch (kind) {
            case SLASH -> 4.5F;
            case CROSS -> 5.5F;
            case SCISSOR -> 6.5F;
            case LANCE -> 2.2F;
            case EXECUTE -> 14;
            default -> 0;
        };
        if (size == 0) {
            return;
        }
        int bursts = kind == SwordStrike.LANCE ? 8 : 1;
        for (int i = 0; i < bursts; i++) {
            float since = age - kind.hit - i * SwordStrike.LANCE_GAP;
            if (since >= 0 && since < 6) {
                Vec3 at = live(targets[0], point, 1);
                canvas.sprite(at, size * (0.6F + since / 10), Canvas.colour(Canvas.ICE, 0.75F * (1 - since / 6)));
                if (kind == SwordStrike.EXECUTE) {
                    canvas.ring(at.add(0, -0.8, 0), 1 + since * 1.1F, 2, Canvas.PALE, 1 - since / 6);
                    canvas.beam(at.add(0, -1, 0), at.add(0, 24, 0), 4 * (1 - since / 6),
                            Canvas.colour(Canvas.ICE, 0.8F * (1 - since / 6)));
                }
            }
        }
    }

    /** The two lines the falling swords cut along the ground. */
    private void furrows(Canvas canvas, float age) {
        if (age < 8 || age > 22) {
            return;
        }
        float grow = Xform.out((age - 8) / 4), fade = 1 - Xform.ramp(age, 12, 22);
        Vec3 side = new Vec3(-way.z, 0, way.x);
        Vec3 near = new Vec3(point.x, point.y - 0.82, point.z).subtract(way.scale(2.5));
        for (int s : new int[] {-1, 1}) {
            Vec3 a = near.add(side.scale(s * 1.1)), b = a.add(way.scale(5.5 * grow + 0.5));
            Vec3 w = side.scale(0.45);
            canvas.quad(a, a.add(w), b.add(w), b, Canvas.colour(Canvas.ICE, 0.1F * fade), Canvas.colour(Canvas.ICE, 0),
                    Canvas.colour(Canvas.ICE, 0), Canvas.colour(Canvas.PALE, 0.9F * fade));
            canvas.quad(a, a.subtract(w), b.subtract(w), b, Canvas.colour(Canvas.ICE, 0.1F * fade),
                    Canvas.colour(Canvas.ICE, 0), Canvas.colour(Canvas.ICE, 0), Canvas.colour(Canvas.PALE, 0.9F * fade));
            canvas.quad(a, a.add(0, 0.2, 0), b.add(0, 1.1 * fade, 0), b, Canvas.colour(Canvas.ICE, 0.2F * fade),
                    Canvas.colour(Canvas.ICE, 0), Canvas.colour(Canvas.ICE, 0), Canvas.colour(Canvas.ICE, 0.7F * fade));
        }
    }

    /** Sparks, once per blow. Called each client tick. */
    @Override
    public void tick(ClientLevel level, float time) {
        float age = time - start;
        int bursts = kind == SwordStrike.LANCE ? 8 : kind == SwordStrike.RELEASE ? 6 : 1;
        float first = kind == SwordStrike.SHOT ? travel : kind.hit;
        float gap = kind == SwordStrike.LANCE ? SwordStrike.LANCE_GAP : 1;
        while (burst < bursts && age >= first + burst * gap) {
            int index = burst++;
            int target = kind == SwordStrike.RELEASE ? targets[index] : targets[0];
            if ((kind == SwordStrike.RELEASE || kind == SwordStrike.SHOT) && target < 0) {
                continue;
            }
            Vec3 at = kind == SwordStrike.WHIRL ? point : live(target, point, 1);
            int sparks = switch (kind) {
                case SCISSOR, EXECUTE -> 45;
                case SLASH, CROSS, FALL -> 26;
                default -> 8;
            };
            for (int i = 0; i < sparks; i++) {
                double vx = level.random.nextGaussian() * 0.22, vy = level.random.nextGaussian() * 0.22,
                        vz = level.random.nextGaussian() * 0.22;
                level.addParticle(i % 3 == 0 ? ParticleTypes.END_ROD : ParticleTypes.ENCHANTED_HIT,
                        at.x, at.y, at.z, vx * (i % 3 == 0 ? 1 : 3), vy, vz * (i % 3 == 0 ? 1 : 3));
            }
            if (kind == SwordStrike.SLASH || kind == SwordStrike.CROSS || kind == SwordStrike.SCISSOR) {
                level.addParticle(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 0, 0, 0);
            }
            if (kind == SwordStrike.WHIRL) {
                for (int i = 0; i < 40; i++) {
                    double a = Math.PI * i / 20;
                    level.addParticle(ParticleTypes.END_ROD, at.x + Math.cos(a) * 2, at.y - 0.2,
                            at.z + Math.sin(a) * 2, Math.cos(a) * 0.3, 0.02, Math.sin(a) * 0.3);
                }
            }
            if (kind == SwordStrike.EXECUTE) {
                level.addParticle(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 0, 0, 0);
                ScreenFx.shake(at, 3.5F);
            }
        }
    }
}
