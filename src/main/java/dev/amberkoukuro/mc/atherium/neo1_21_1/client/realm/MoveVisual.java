package dev.amberkoukuro.mc.atherium.neo1_21_1.client.realm;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ClientKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Effect;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Mesh;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ScreenFx;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Xform;
import dev.amberkoukuro.mc.atherium.neo1_21_1.realm.RealmMove;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** One attack of the form, from the moment it starts until its last light goes out. */
final class MoveVisual implements Effect {
    private final RealmMove move;
    private final Vec3 from, point, way, side;
    private final List<Vec3> spots;
    private final int target;
    private final boolean echo;
    private final float start;
    private final int seed;
    private Vec3 aim;
    private int ticked = -1;

    MoveVisual(Cue cue, float start) {
        this.move = RealmMove.values()[Math.floorMod(cue.value(), RealmMove.values().length)];
        this.from = cue.origin();
        this.point = cue.point(0);
        this.way = cue.point(1);
        this.side = new Vec3(-way.z, 0, way.x);
        this.spots = cue.points().subList(Math.min(2, cue.points().size()), cue.points().size());
        this.target = cue.entity(0);
        this.echo = cue.duration() > 0;
        this.start = start;
        this.seed = (int) (point.x * 31 + point.z * 17) & 1023;
        this.aim = point;
    }

    /** The echo of the other realm wears the other colours. */
    private boolean gold(boolean natural) {
        return natural != echo;
    }

    @Override
    public boolean finished(float time) {
        return time - start > move.length + 10;
    }

    @Override
    public void tick(ClientLevel level, float time) {
        int age = (int) (time - start);
        for (int t = ticked + 1; t <= age; t++) {
            impacts(level, t);
        }
        ticked = age;
    }

    /** Flashes, shakes and dust, at the tick a blow lands. */
    private void impacts(ClientLevel level, int t) {
        float strength = echo ? 0.45F : 1;
        if (move == RealmMove.RAIN || move == RealmMove.TIDE) {
            int i = t - move.hit;
            if (i >= 0 && i % RealmMove.GAP == 0 && i / RealmMove.GAP < spots.size()) {
                Vec3 at = spots.get(i / RealmMove.GAP);
                ScreenFx.shake(at, 0.5F * strength);
                dust(level, at, 8, 0.3);
            }
        } else if (t == move.hit) {
            float shake = switch (move) {
                case PINCER -> 2.6F;
                case CONVERGENCE, BURST -> 1.8F;
                default -> 0.8F;
            };
            ScreenFx.shake(aim, shake * strength);
            if (!echo && (move == RealmMove.PINCER || move == RealmMove.CONVERGENCE)) {
                ScreenFx.flash(aim, 0xFFF4DC, move == RealmMove.PINCER ? 0.45F : 0.25F);
            }
            if (move != RealmMove.SLASH) {
                dust(level, move == RealmMove.BURST ? from : aim, 24, 0.6);
            }
        }
    }

    private void dust(ClientLevel level, Vec3 at, int count, double spread) {
        var random = level.random;
        for (int i = 0; i < count; i++) {
            level.addParticle(i % 3 == 0 ? ParticleTypes.END_ROD : ParticleTypes.POOF,
                    at.x + random.nextGaussian() * spread, at.y + random.nextDouble() * 0.6,
                    at.z + random.nextGaussian() * spread, random.nextGaussian() * 0.12,
                    random.nextDouble() * 0.16, random.nextGaussian() * 0.12);
        }
    }

    @Override
    public void draw(Canvas canvas, float time, float partial) {
        float age = time - start;
        // Follow the one aimed at until the blow lands.
        if (age < move.hit) {
            aim = ClientKit.tracked(target, point, partial);
        }
        float strength = echo ? 0.6F : 1;
        switch (move) {
            case LANCE -> lance(canvas, age, strength);
            case CRESCENT -> crescent(canvas, age, strength);
            case CONVERGENCE -> convergence(canvas, age, strength);
            case PINCER -> pincer(canvas, age, strength);
            case RAIN -> rain(canvas, age, strength);
            case SLASH -> slash(canvas, age, strength);
            case TIDE -> tide(canvas, age, strength);
            case BURST -> burst(canvas, age, strength);
        }
    }

    /** A circle of the realm's script on the ground, which says where a blow is coming. */
    private void mark(Canvas canvas, Vec3 at, float radius, float age, boolean gold, float alpha) {
        float grow = Xform.out(age / 5);
        float fade = alpha * (1 - Xform.ramp(age, move.hit + 4, move.hit + 14));
        canvas.seal(Canvas.CIRCLE_INNER, at.add(0, 0.06, 0), radius * grow, age * (gold ? 0.09F : -0.09F),
                Fx.deep(gold), Fx.colour(gold), fade);
    }

    private Vec3 floor(Vec3 at) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        return new Vec3(at.x, Canvas.groundY(level, at.x, at.z, at.y), at.z);
    }

    private void lance(Canvas canvas, float age, float strength) {
        boolean gold = gold(true);
        Vec3 ground = floor(aim), sky = aim.add(0, 24, 0);
        mark(canvas, ground, 3, age, gold, strength);
        canvas.seal(Canvas.CIRCLE_OUTER, aim.add(0, 9, 0), 2.6F * Xform.out(age / 4), age * 0.2F, Fx.deep(gold),
                Fx.colour(gold), strength * (1 - Xform.ramp(age, 8, 16)));
        if (age < move.hit) {
            // A spear of the instrument's own metal, thrown point first.
            float k = Xform.in(age / move.hit);
            Vec3 at = aim.add(0, 14 * (1 - k) + 1, 0);
            canvas.solid(gold ? RealmMeshes.LANCE_GOLD : RealmMeshes.LANCE_VIOLET,
                    Fx.stand(at, age * 0.5F, 4.5F, strength), 0xFFFFFF, 0.85F);
            canvas.beam(at.add(0, 6, 0), at, 0.5F, Canvas.colour(Fx.colour(gold), 0.8F * strength));
        } else {
            float since = age - move.hit;
            float alpha = strength * (1 - Xform.ramp(since, 2, 12));
            Fx.pillar(canvas, sky, ground, 1.3F * (1 - since / 22), gold, alpha);
            canvas.sprite(aim, 6 * (1 - since / 16), Canvas.colour(Fx.pale(gold), alpha));
            canvas.ring(ground.add(0, 0.1, 0), 0.5F + 4.5F * Xform.out(since / 8), 1.2F, Fx.colour(gold), alpha);
            Fx.sparks(canvas, aim, seed, 18, since, 14, 0.5F, Fx.pale(gold));
        }
    }

    /** A sickle of moonlight that comes up out of the ground under them and over. */
    private void crescent(Canvas canvas, float age, float strength) {
        boolean gold = gold(false);
        Vec3 ground = floor(aim);
        mark(canvas, ground, 3.4F, age, gold, strength);
        if (age < move.hit - 2) {
            return;
        }
        float since = age - (move.hit - 2);
        float left = strength * (1 - Xform.ramp(age, move.length - 8, move.length + 4));
        Mesh mesh = gold ? RealmMeshes.CRESCENT_GOLD : RealmMeshes.CRESCENT_VIOLET;
        sickle(canvas, mesh, ground.add(0, 1.6, 0), slant(1), -2.3 + 2.7 * Xform.out(since / 7), 11, left, gold);
        sickle(canvas, mesh, ground.add(way.scale(0.7)).add(0, 1.2, 0), slant(-1),
                -2.5 + 2.7 * Xform.out((since - 2) / 7), 8, left, gold);
        float alpha = strength * (1 - Xform.ramp(since, 3, 14));
        canvas.ring(ground.add(0, 0.1, 0), 4.2F * Xform.out(since / 7), 1.4F, Fx.colour(gold), alpha);
        canvas.sprite(ground.add(0, 0.8, 0), 6 * (1 - since / 20), Canvas.colour(Fx.pale(gold), alpha));
        Fx.sparks(canvas, ground.add(0, 1, 0), seed, 16, since, 14, 0.45F, Fx.pale(gold));
    }

    /** Mostly across the line of fire, so that whoever cast it sees the shape of the blade and not its edge. */
    private Vec3 slant(int k) {
        return side.scale(k * 0.85).add(way.scale(0.52)).normalize();
    }

    /**
     * A crescent standing along {@code forward} and turned {@code lean} radians from upright towards it, about
     * its own centre: with the centre near the ground, it rises out of the earth as the lean grows.
     */
    private void sickle(Canvas canvas, Mesh mesh, Vec3 centre, Vec3 forward, double lean, float size, float alpha,
            boolean gold) {
        if (alpha <= 0.01F) {
            return;
        }
        Vec3 up = new Vec3(0, Math.cos(lean), 0).add(forward.scale(Math.sin(lean)));
        Vec3 face = forward.cross(new Vec3(0, 1, 0));
        canvas.solid(mesh, Xform.of(centre, up, face, size).fade(alpha), 0xFFFFFF, 0.85F);
        // The light along its edge, where it has just been.
        for (int i = 0; i < 3; i++) {
            double a = lean - 0.18 * (i + 1);
            Vec3 tip = new Vec3(0, Math.cos(a), 0).add(forward.scale(Math.sin(a))).scale(size * 0.46);
            canvas.sprite(centre.add(tip), size * 0.22F * (1 - i * 0.25F),
                    Canvas.colour(Fx.colour(gold), alpha * 0.45F * (1 - i * 0.3F)));
        }
    }

    /** The sun comes down, the moon comes up, and where they meet there is an eclipse. */
    private void convergence(Canvas canvas, float age, float strength) {
        Vec3 ground = floor(aim);
        mark(canvas, ground, 6, age, gold(true), strength);
        canvas.seal(Canvas.CIRCLE_OUTER, aim.add(0, 11, 0), 6 * Xform.out(age / 6), -age * 0.1F, Fx.deep(gold(true)),
                Fx.colour(gold(true)), strength * (1 - Xform.ramp(age, move.hit, move.hit + 8)));
        float k = Xform.in(age / move.hit), gone = Xform.ramp(age, move.hit + 3, move.hit + 10);
        double gap = 13 * (1 - k);
        if (gone < 1) {
            float a = strength * (1 - gone);
            Vec3 high = aim.add(0, gap + 0.4, 0), low = aim.add(0, -gap, 0);
            canvas.solid(gold(true) ? RealmMeshes.SUN : RealmMeshes.MOON, Fx.stand(high, age * 0.2F, 4.2F, a),
                    0xFFFFFF, 0.92F);
            canvas.solid(gold(false) ? RealmMeshes.SUN : RealmMeshes.MOON, Fx.stand(low, -age * 0.2F, 3.8F, a),
                    age > move.hit ? 0x302050 : 0xFFFFFF, 0.8F);
            canvas.sprite(high, 7, Canvas.colour(Fx.colour(gold(true)), 0.5F * a));
            canvas.sprite(low, 6, Canvas.colour(Fx.colour(gold(false)), 0.4F * a));
        }
        if (age >= move.hit) {
            float since = age - move.hit;
            float alpha = strength * (1 - Xform.ramp(since, 3, 18));
            float size = Xform.out(since / 8);
            canvas.sphere(aim, 1 + 4.2F * size, Canvas.colour(Fx.WHITE, alpha * 0.1F),
                    Canvas.colour(Fx.PALE_GOLD, alpha * 0.7F));
            canvas.hoop(aim, new Vec3(0, 1, 0), 1 + 7.5F * size, 1.3F, 0, Fx.DEEP_GOLD, Fx.GOLD, alpha);
            canvas.hoop(aim, way, 1 + 5.5F * size, 1.0F, 0, Fx.DEEP_VIOLET, Fx.VIOLET, alpha);
            canvas.sprite(aim, 11 * (1 - since / 20), Canvas.colour(Fx.WHITE, alpha * 0.9F));
            Fx.sparks(canvas, aim, seed, 36, since, 18, 0.8F, Fx.PALE_GOLD);
            Fx.rubble(canvas, RealmMeshes.SHARD_GOLD, aim, seed, 7, since, 22, 0.35F, 0.9F);
            Fx.rubble(canvas, RealmMeshes.SHARD_VIOLET, aim, seed + 2, 7, since, 22, 0.35F, 0.9F);
        }
    }

    /** Half a sun and half a moon clap together into one world, which breaks. */
    private void pincer(Canvas canvas, float age, float strength) {
        Vec3 ground = floor(aim);
        Vec3 middle = ground.add(0, 3.2, 0);
        mark(canvas, ground, 8.5F, age, gold(false), strength);
        float k = Xform.in(age / move.hit), gone = Xform.ramp(age, move.hit + 3, move.hit + 16);
        if (gone < 1) {
            float a = strength * (1 - gone) * Xform.ramp(age, 0, 4);
            double apart = 18 * (1 - k) + gone * 5;
            for (int s : new int[] {1, -1}) {
                boolean gold = gold(s > 0);
                // Each half shows its cut face to the other.
                Vec3 out = side.scale(s);
                Vec3 at = middle.add(out.scale(apart + 0.05));
                canvas.solid(gold ? RealmMeshes.SUN_HALF : RealmMeshes.MOON_HALF,
                        Xform.of(at, new Vec3(0, 1, 0), out.cross(new Vec3(0, 1, 0)), 7.5).fade(a), 0xFFFFFF, 0.85F);
                canvas.hoop(at, out, 4.2F, 0.6F, age * 0.2F * s, Fx.deep(gold), Fx.colour(gold), a);
                canvas.beam(at.add(out.scale(9 * k)), at, 1.6F * k, Canvas.colour(Fx.colour(gold), 0.45F * a));
            }
        }
        if (age >= move.hit) {
            float since = age - move.hit;
            float alpha = strength * (1 - Xform.ramp(since, 4, 24));
            float size = Xform.out(since / 10);
            canvas.sphere(middle, 1.5F + 7 * size, Canvas.colour(Fx.WHITE, alpha * 0.06F),
                    Canvas.colour(Fx.GOLD, alpha * 0.55F));
            canvas.groundRing(net.minecraft.client.Minecraft.getInstance().level, ground, 2 + 12 * size, 2.5F, 1.2F,
                    Fx.GOLD, alpha);
            canvas.groundRing(net.minecraft.client.Minecraft.getInstance().level, ground, 1 + 9 * size, 2, 0.6F,
                    Fx.VIOLET, alpha);
            canvas.sprite(middle, 18 * (1 - since / 26), Canvas.colour(Fx.WHITE, alpha));
            Fx.sparks(canvas, middle, seed, 60, since, 22, 1.0F, Fx.PALE_GOLD);
            Fx.rubble(canvas, RealmMeshes.SHARD_GOLD, middle, seed, 14, since, 30, 0.45F, 1.5F);
            Fx.rubble(canvas, RealmMeshes.SHARD_VIOLET, middle, seed + 3, 14, since, 30, 0.45F, 1.5F);
            for (int i = 0; i < 10; i++) {
                double a = i * 2.399963 + seed;
                Vec3 at = ground.add(Math.cos(a) * (2 + 6 * size), 0.8 + since * 0.06, Math.sin(a) * (2 + 6 * size));
                canvas.puff(RealmClient.SMOKE, at, 2.5F + since * 0.18F, (float) a,
                        Canvas.colour(0x6A5A78, 0.6F * alpha));
            }
        }
    }

    private void rain(Canvas canvas, float age, float strength) {
        for (int i = 0; i < spots.size(); i++) {
            Vec3 at = spots.get(i);
            boolean gold = gold(i % 2 == 0);
            float hit = move.hit + i * RealmMove.GAP, t = age - (hit - move.hit);
            if (t < 0) {
                continue;
            }
            float since = age - hit;
            canvas.seal(Canvas.CIRCLE_INNER, at.add(0, 0.06, 0), 1.8F * Xform.out(t / 4), t * 0.12F, Fx.deep(gold),
                    Fx.colour(gold), strength * (1 - Xform.ramp(since, 2, 10)));
            if (since < 8) {
                // A star falls slantwise, turning, with its tail behind it.
                float k = Xform.in(t / move.hit);
                Vec3 slant = way.scale(-6).add(side.scale(((i * 7) % 5 - 2) * 1.2)).add(0, 18, 0);
                Vec3 p = at.add(slant.scale(1 - k)).add(0, 0.8, 0);
                canvas.solid(gold ? RealmMeshes.STAR_GOLD : RealmMeshes.STAR_VIOLET,
                        Fx.tumble(p, age * 0.35F + i, age * 0.22F, i, 2.8F,
                                strength * (1 - Xform.ramp(since, 3, 8))), 0xFFFFFF, 0.88F);
                canvas.sprite(p, 3.2F, Canvas.colour(Fx.colour(gold), 0.55F * strength));
                if (since < 0) {
                    Vec3 tail = p.add(slant.normalize().scale(7));
                    canvas.beam(tail, p, 0.7F, Canvas.colour(Fx.colour(gold), 0.75F * strength));
                    canvas.beam(tail, p, 0.22F, Canvas.colour(Fx.WHITE, 0.8F * strength));
                }
            }
            if (since >= 0) {
                float alpha = strength * (1 - Xform.ramp(since, 1, 9));
                canvas.ring(at.add(0, 0.1, 0), 3 * Xform.out(since / 6), 1, Fx.colour(gold), alpha);
                canvas.sprite(at.add(0, 0.6, 0), 3.6F * (1 - since / 10), Canvas.colour(Fx.pale(gold), alpha));
                Fx.sparks(canvas, at.add(0, 0.3, 0), seed + i, 9, since, 9, 0.4F, Fx.pale(gold));
            }
        }
    }

    /** A crescent of light that widens as it flies: gold along its top, violet along its foot. */
    private void slash(Canvas canvas, float age, float strength) {
        float since = age - move.hit + 2;
        if (since < 0) {
            return;
        }
        for (int layer = 0; layer < 3; layer++) {
            float t = since - layer * 1.6F;
            if (t < 0) {
                continue;
            }
            float radius = 2 + 13.5F * Xform.out(t / 11), alpha = strength * (1 - Xform.ramp(t, 5, 14))
                    * (1 - layer * 0.3F);
            if (alpha <= 0.01F) {
                continue;
            }
            int steps = 28;
            Vec3 lastTop = null, lastMid = null, lastFoot = null;
            float lastEdge = 0;
            for (int i = 0; i <= steps; i++) {
                double a = -1.15 + 2.3 * i / steps;
                float edge = (float) Math.cos(a / 1.15 * Math.PI / 2);
                Vec3 out = way.scale(Math.cos(a)).add(side.scale(Math.sin(a)));
                Vec3 mid = from.add(out.scale(radius)).add(0, Math.sin(a) * -0.35, 0);
                double half = 1.35 * edge * (1 - layer * 0.2);
                Vec3 top = mid.add(out.scale(-1.4 * edge)).add(0, half, 0);
                Vec3 foot = mid.add(out.scale(-1.4 * edge)).add(0, -half, 0);
                if (lastMid != null) {
                    int white = Canvas.colour(gold(true) ? Fx.PALE_GOLD : Fx.PALE_VIOLET, alpha * edge);
                    int white2 = Canvas.colour(gold(true) ? Fx.PALE_GOLD : Fx.PALE_VIOLET, alpha * lastEdge);
                    canvas.quad(lastTop, top, mid, lastMid, Canvas.colour(Fx.colour(gold(true)), 0),
                            Canvas.colour(Fx.colour(gold(true)), 0), white, white2);
                    canvas.quad(lastMid, mid, foot, lastFoot, white2, white, Canvas.colour(Fx.colour(gold(false)), 0),
                            Canvas.colour(Fx.colour(gold(false)), 0));
                    canvas.veil(lastTop, top, mid, lastMid, Canvas.colour(Fx.deep(gold(true)), 0),
                            Canvas.colour(Fx.deep(gold(true)), 0), Canvas.colour(Fx.deep(gold(true)), alpha * 0.7F),
                            Canvas.colour(Fx.deep(gold(true)), alpha * 0.7F));
                    canvas.veil(lastMid, mid, foot, lastFoot, Canvas.colour(Fx.deep(gold(false)), alpha * 0.7F),
                            Canvas.colour(Fx.deep(gold(false)), alpha * 0.7F), Canvas.colour(Fx.deep(gold(false)), 0),
                            Canvas.colour(Fx.deep(gold(false)), 0));
                }
                lastTop = top;
                lastMid = mid;
                lastFoot = foot;
                lastEdge = edge;
            }
        }
        Fx.sparks(canvas, from.add(way.scale(3)), seed, 14, since - 2, 12, 0.6F, Fx.colour(gold(true)));
    }

    /** Sickles breaking the ground one after another, like the fins of something under it. */
    private void tide(Canvas canvas, float age, float strength) {
        for (int i = 0; i < spots.size(); i++) {
            Vec3 at = spots.get(i);
            float since = age - (move.hit + i * RealmMove.GAP) + 1;
            if (since < -5) {
                continue;
            }
            boolean gold = gold(false);
            // A crack of light runs ahead of them.
            canvas.sprite(at.add(0, 0.2, 0), 2.4F, Canvas.colour(Fx.colour(gold),
                    strength * (1 - Xform.ramp(since, 0, 8)) * Xform.ramp(since, -5, -2)));
            if (since < 0) {
                continue;
            }
            float left = strength * (1 - Xform.ramp(since, 14, 22));
            float size = 4.6F + i * 0.42F;
            Mesh mesh = gold ? RealmMeshes.CRESCENT_GOLD : RealmMeshes.CRESCENT_VIOLET;
            // Each one surfaces, rolls over and goes back under, leaning the other way from the last.
            double lean = -1.9 + 3.6 * Xform.out(since / 16);
            int k = i % 2 == 0 ? 1 : -1;
            sickle(canvas, mesh, at.add(0, size * 0.06, 0), slant(k), lean, size, left, gold);
            sickle(canvas, mesh, at.add(side.scale(k * -1.6)).add(way.scale(-0.8)), slant(-k), lean - 0.45,
                    size * 0.55F, left, gold);
            float alpha = strength * (1 - Xform.ramp(since, 1, 9));
            canvas.ring(at.add(0, 0.1, 0), 2.4F * Xform.out(since / 6), 0.9F, Fx.colour(gold), alpha);
        }
    }

    /** Two rings burst from the seam the caster holds. */
    private void burst(Canvas canvas, float age, float strength) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        Vec3 ground = floor(from);
        float charge = age / move.hit;
        if (age < move.hit) {
            canvas.hoop(from, new Vec3(0, 1, 0), 4 * (1 - charge) + 0.4F, 0.7F, age * 0.3F, Fx.DEEP_GOLD, Fx.GOLD,
                    charge * strength);
            canvas.hoop(from, side, 4 * (1 - charge) + 0.4F, 0.7F, -age * 0.3F, Fx.DEEP_VIOLET, Fx.VIOLET,
                    charge * strength);
            return;
        }
        float since = age - move.hit;
        float alpha = strength * (1 - Xform.ramp(since, 4, 20)), size = Xform.out(since / 12);
        canvas.sphere(from, 1 + 9 * size, Canvas.colour(Fx.WHITE, alpha * 0.02F),
                Canvas.colour(echo ? Fx.VIOLET : Fx.GOLD, alpha * 0.35F));
        canvas.hoop(from, new Vec3(0.3, 1, 0.12), 1 + 11 * size, 1.6F, 0, Fx.deep(gold(true)), Fx.colour(gold(true)),
                alpha);
        canvas.hoop(from, new Vec3(-0.3, 1, -0.12), 1 + 9 * size, 1.4F, 0, Fx.deep(gold(false)),
                Fx.colour(gold(false)), alpha);
        canvas.groundRing(level, ground, 1 + 10 * size, 2.2F, 1.4F, Fx.colour(gold(true)), alpha);
        float clear = Xform.ramp((float) canvas.eye().distanceTo(from), 2, 8);
        canvas.sprite(from, 10 * (1 - since / 24), Canvas.colour(Fx.WHITE, alpha * (0.12F + 0.68F * clear)));
        Fx.sparks(canvas, from, seed, 40, since, 18, 0.85F, Fx.PALE_GOLD);
        // Little worlds flung out along the rings.
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + since * 0.14;
            double reach = 1 + 10 * size;
            boolean gold = gold(i % 2 == 0);
            Vec3 at = from.add(Math.cos(a) * reach, Math.sin(a + i % 2 * Math.PI) * reach * 0.28, Math.sin(a) * reach);
            float near = Xform.ramp((float) canvas.eye().distanceTo(at), 2, 5);
            canvas.solid(gold ? RealmMeshes.SUN : RealmMeshes.MOON, Fx.stand(at, since * 0.3F, 1.3F, alpha * near),
                    0xFFFFFF, 0.85F);
            canvas.sprite(at, 2, Canvas.colour(Fx.colour(gold), alpha * 0.6F * near));
        }
    }
}
