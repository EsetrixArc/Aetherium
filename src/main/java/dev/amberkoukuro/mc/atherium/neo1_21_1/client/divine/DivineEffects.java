package dev.amberkoukuro.mc.atherium.neo1_21_1.client.divine;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ClientKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ScreenFx;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class DivineEffects {
    static final Vec3 UP = new Vec3(0, 1, 0);

    private DivineEffects() {
    }

    static Drawn cut(Cue cue) {
        Vec3 at = cue.origin();
        int seed = (int) (at.x * 31 + at.z * 17 + at.y * 7);
        Vec3 a = spread(Math.floorMod(seed, 29), 29), b = a.cross(UP).normalize();
        return (c, age, k, partial) -> {
            float fade = 1 - k;
            double reach = 0.5 + 0.9 * ease(k);
            c.beam(at.subtract(a.scale(reach)), at.add(a.scale(reach)), 0.14F * fade, Canvas.colour(0xF4F8FF, fade));
            c.beam(at.subtract(b.scale(reach * 0.6)), at.add(b.scale(reach * 0.6)), 0.08F * fade,
                    Canvas.colour(0x9FB8FF, fade));
            c.sprite(at, 0.9F * fade, Canvas.colour(0xD8E4FF, fade));
        };
    }

    static Drawn broken(Cue cue) {
        Vec3 at = ahead(cue, 2.2, 0.3);
        ScreenFx.flash(at, 0xD8E4FF, 0.45F);
        ScreenFx.shake(at, 0.8F);
        return (c, age, k, partial) -> {
            float fade = 1 - k;
            shards(c, at, age, fade, 18, 0.2, 0.014, 0xF4F8FF, 0x7F9FE0);
            c.sprite(at, 4 * fade * fade, Canvas.colour(0xD8E4FF, fade));
            c.hoop(at, UP, 0.5F + 3.5F * ease(k), 0.4F, 0, 0x4060C0, 0xD8E4FF, fade);
        };
    }

    static Drawn reforged(Cue cue) {
        int owner = cue.caster();
        Vec3 origin = cue.origin();
        return (c, age, k, partial) -> {
            Vec3 at = ClientKit.tracked(owner, origin, partial);
            float in = 1 - ease(k), shown = Math.min(1, k * 4) * (1 - k * k * k);
            for (int i = 0; i < 9; i++) {
                Vec3 d = spread(i, 9);
                c.beam(at.add(d.scale(0.3 + 2.4 * in)), at.add(d.scale(0.8 + 3 * in)), 0.07F,
                        Canvas.colour(0xD8E4FF, shown));
            }
            c.hoop(at, UP, 0.4F + 2 * in, 0.18F, age * 0.3F, 0x4060C0, 0xD8E4FF, shown);
        };
    }

    static Drawn part(Cue cue) {
        Vec3 from = cue.origin(), way = cue.point(0);
        Vec3 side = new Vec3(-way.z, 0, way.x);
        ScreenFx.shake(from, 1.1F);
        ScreenFx.flash(from, 0xD8E4FF, 0.3F);
        return (c, age, k, partial) -> {
            float fade = 1 - k * k;
            double reach = 40 * Math.min(1, age / 5.0), wide = 0.3 + 2.4 * ease(Math.min(1, age / 8));
            c.beam(from.add(0, 0.15, 0), from.add(way.scale(reach)).add(0, 0.15, 0), 1.4F * (1 - k),
                    Canvas.colour(0xFFFFFF, 1 - k));
            for (int s : new int[]{-1, 1}) {
                Vec3 a = from.add(side.scale(s * wide)), b = a.add(way.scale(reach));
                double high = 3.4 * (1 - 0.5 * k);
                c.quad(a, a.add(0, high, 0), b.add(0, high, 0), b, Canvas.colour(0x5080FF, fade * 0.9F),
                        Canvas.colour(0x5080FF, 0), Canvas.colour(0x5080FF, 0), Canvas.colour(0x5080FF, fade * 0.9F));
                c.veil(a, a.add(0, high * 0.9, 0), b.add(0, high * 0.9, 0), b, Canvas.colour(0x102C90, fade * 0.7F),
                        Canvas.colour(0x102C90, 0), Canvas.colour(0x102C90, 0), Canvas.colour(0x102C90, fade * 0.7F));
                c.beam(a.add(0, 0.05, 0), b.add(0, 0.05, 0), 0.25F, Canvas.colour(0xD8E4FF, fade));
                for (double d = 1.5; d < reach; d += 2.2) {
                    Vec3 foot = a.add(way.scale(d));
                    double tall = high * (0.55 + 0.45 * Math.abs(Math.sin(d * 3.7 + s))) * ease(Math.min(1, age / 9));
                    c.beam(foot, foot.add(0, tall, 0), 0.14F, Canvas.colour(0xF4F8FF, fade));
                }
            }
            if (age < 9) {
                float swept = ease(age / 5), gone = Math.clamp((9 - age) / 4, 0, 1);
                Vec3 last = null;
                for (int i = 0; i <= 18; i++) {
                    double turn = Math.toRadians(-75 + 150 * swept * i / 18);
                    Vec3 p = from.add(way.scale(Math.cos(turn) * 4)).add(side.scale(Math.sin(turn) * 4))
                            .add(0, 1.15 + Math.sin(turn) * 0.45, 0);
                    if (last != null) {
                        c.beam(last, p, 0.45F * i / 18F, Canvas.colour(0xF4F8FF, gone));
                    }
                    last = p;
                }
            }
        };
    }

    static Drawn eclipse(Cue cue) {
        Vec3 at = cue.origin(), high = ahead(cue, 16, 8);
        ScreenFx.flash(at, 0x281860, 0.7F, 0.93F);
        ScreenFx.shake(at, 0.6F);
        return (c, age, k, partial) -> {
            float shown = fade(age, 40, 5, 14);
            Vec3 face = c.eye().subtract(high).normalize();
            disc(c, high, face, 2.6F * ease(Math.min(1, age / 8)), 0x080414, shown * 0.95F);
            c.hoop(high, face, 2.7F * ease(Math.min(1, age / 8)), 0.8F, age * 0.05F, 0xC07010, 0xFFD27A, shown);
            c.groundRing(Minecraft.getInstance().level, at.add(0, -1, 0), 13 * ease(k), 1.5F, 1.2F, 0x8070FF, 1 - k);
        };
    }

    static Drawn turn(Cue cue) {
        int owner = cue.caster(), lasts = cue.duration();
        Vec3 origin = cue.origin();
        Vec3 off = ahead(cue, 11, 3).subtract(origin);
        Vec3 axis = off.horizontalDistanceSqr() < 1 ? new Vec3(0.35, 0.15, 1).normalize() : off.multiply(1, 0, 1)
                .normalize();
        return (c, age, k, partial) -> {
            Vec3 at = ClientKit.tracked(owner, origin, partial).add(off);
            float shown = fade(age, lasts + 20, 6, 14);
            float turned = (float) Math.PI * ease(Math.min(1, age / lasts));
            Vec3 u = axis.cross(UP).normalize(), v = axis.cross(u);
            c.hoop(at, axis, 5.5F, 0.25F, turned, 0x806020, 0xFFE0A0, shown * 0.7F);
            c.hoop(at, axis, 4.6F, 0.1F, -turned, 0, 0xB0C8FF, shown * 0.5F);
            Vec3 sun = u.scale(Math.cos(turned + 1.2)).add(v.scale(Math.sin(turned + 1.2))).scale(5.5);
            c.sphere(at.add(sun), 0.55F, Canvas.colour(0xFFF4C0, shown), Canvas.colour(0xFF9020, shown * 0.7F));
            c.sprite(at.add(sun), 3, Canvas.colour(0xFFB040, shown * 0.8F));
            c.sphere(at.subtract(sun), 0.42F, Canvas.colour(0xE8F0FF, shown), Canvas.colour(0x5070C0, shown * 0.7F));
            c.sprite(at.subtract(sun), 1.8F, Canvas.colour(0x90B0FF, shown * 0.6F));
        };
    }

    static Drawn nova(Cue cue) {
        Vec3 at = cue.origin();
        ScreenFx.flash(at, 0xFFC060, 0.85F, 0.88F);
        ScreenFx.shake(at, 2);
        return (c, age, k, partial) -> {
            float fade = 1 - k, out = ease(k);
            c.sphere(at, 9 * out, Canvas.colour(0xFFF0C0, fade * fade * 0.5F), Canvas.colour(0xFF6010, fade * 0.8F));
            c.hoop(at, UP, 11 * out, 1.6F, 0, 0xC04000, 0xFFB040, fade);
            c.hoop(at, new Vec3(1, 0.4, 0), 8 * out, 0.6F, 0, 0, 0xFFD080, fade);
            c.hoop(at, new Vec3(0, 0.4, 1), 8 * out, 0.6F, 0, 0, 0xFFD080, fade);
            c.groundRing(Minecraft.getInstance().level, at.add(0, -1, 0), 10 * out, 2, 1.8F, 0xFF7020, fade);
            c.sprite(at, 10 * fade * fade, Canvas.colour(0xFFE0A0, fade));
        };
    }

    static Drawn sun(Cue cue) {
        Vec3 at = cue.origin();
        int lasts = cue.duration();
        ScreenFx.flash(at, 0xFFB040, 0.35F);
        return (c, age, k, partial) -> {
            float shown = fade(age, lasts, 10, 15);
            float grown = ease(Math.min(1, age / 14)) * (1 + 0.05F * Mth.sin(age * 0.5F));
            c.sphere(at, 1.3F * grown, Canvas.colour(0xFFF8D8, shown), Canvas.colour(0xFF7010, shown * 0.9F));
            c.sphere(at, 1.8F * grown, Canvas.colour(0xFF9020, shown * 0.15F), Canvas.colour(0xC03000, shown * 0.4F));
            c.sprite(at, 8 * grown, Canvas.colour(0xFF8820, shown * 0.6F));
            c.hoop(at, new Vec3(Mth.sin(age * 0.04F), 1, Mth.cos(age * 0.04F)), 3.5F * grown, 0.3F, age * 0.1F,
                    0xC04000, 0xFFC050, shown);
            c.hoop(at, new Vec3(1, Mth.sin(age * 0.05F), 0.3), 4.6F * grown, 0.16F, -age * 0.07F, 0, 0xFFA040,
                    shown * 0.8F);
            for (int i = 0; i < 7; i++) {
                float t = (age * 0.045F + i * 0.31F) % 1;
                Vec3 d = spread((i * 5 + (int) (age * 0.045F + i * 0.31F)) % 17, 17);
                c.beam(at.add(d.scale(1.1 * grown)), at.add(d.scale((1.2 + 1.8 * Mth.sin(t * Mth.PI)) * grown)), 0.2F,
                        Canvas.colour(0xFFB030, shown * Mth.sin(t * Mth.PI)));
            }
        };
    }

    static Drawn thread(Cue cue) {
        Vec3 from = cue.origin(), to = cue.point(0);
        ScreenFx.flash(from, 0x8040C0, 0.35F);
        return (c, age, k, partial) -> {
            float fade = 1 - k;
            c.beam(from, to, 0.35F * fade, Canvas.colour(0xC080FF, fade));
            c.beam(from, to, 0.08F, Canvas.colour(0xFFFFFF, fade));
            Vec3 bead = from.lerp(to, Math.min(1, age / 5.0));
            c.sprite(bead, 1.4F * fade, Canvas.colour(0xE0B0FF, fade));
            c.hoop(to, to.subtract(from), 1.4F * ease(k), 0.3F, 0, 0x5020A0, 0xC080FF, fade);
        };
    }

    static Drawn link(Cue cue) {
        int[] ids = cue.entities();
        int lasts = cue.duration();
        ScreenFx.flash(cue.origin(), 0x8040C0, 0.3F);
        return (c, age, k, partial) -> {
            float shown = fade(age, lasts, 8, 20);
            Vec3 middle = Vec3.ZERO;
            int alive = 0;
            Vec3[] at = new Vec3[ids.length];
            for (int i = 0; i < ids.length; i++) {
                at[i] = ClientKit.tracked(ids[i], null, partial);
                if (at[i] != null) {
                    middle = middle.add(at[i]);
                    alive++;
                }
            }
            if (alive == 0) {
                return;
            }
            Vec3 knot = middle.scale(1.0 / alive).add(0, 3.5, 0);
            for (Vec3 p : at) {
                if (p == null) {
                    continue;
                }
                c.beam(p, knot, 0.07F, Canvas.colour(0xC080FF, shown * (0.6F + 0.3F * Mth.sin(age * 0.3F))));
                c.sprite(p.lerp(knot, (age * 0.04) % 1), 0.5F, Canvas.colour(0xF0D0FF, shown));
                c.hoop(p, UP, 0.75F, 0.14F, age * 0.15F, 0x5020A0, 0xC080FF, shown * 0.8F);
            }
            c.hoop(knot, new Vec3(Mth.sin(age * 0.07F), 0.6, Mth.cos(age * 0.07F)), 0.7F, 0.16F, age * 0.2F,
                    0x5020A0, 0xE0B0FF, shown);
            c.sprite(knot, 1.6F, Canvas.colour(0xA060FF, shown * 0.8F));
        };
    }

    static Drawn rewind(Cue cue) {
        Vec3 from = cue.origin(), to = cue.point(0);
        ScreenFx.flash(from, 0x8FE8DC, 0.5F, 0.9F);
        return (c, age, k, partial) -> {
            float fade = 1 - k;
            Vec3 way = from.distanceToSqr(to) < 0.01 ? UP : from.subtract(to);
            for (int i = 0; i < 7; i++) {
                float t = i / 6F;
                c.hoop(from.lerp(to, t), way, (1.3F - 0.6F * t) * (1 - 0.5F * k), 0.14F, -age * 0.4F + i, 0x207068,
                        0x8FE8DC, fade * (age > i * 1.2F ? 1 : 0));
            }
            c.beam(from, to, 0.12F, Canvas.colour(0xD0FFF8, fade));
            c.sprite(to, 2.4F * fade, Canvas.colour(0x8FE8DC, fade));
        };
    }

    static Drawn age(Cue cue) {
        Vec3 at = cue.origin();
        ScreenFx.flash(at, 0x8FE8DC, 0.3F);
        return (c, age, k, partial) -> {
            var level = Minecraft.getInstance().level;
            float out = ease(Math.min(1, age / 18)), shown = 1 - k * k;
            c.projectedSeal(level, Canvas.CIRCLE_OUTER, at, 12 * out, age * 0.25F, 0x207068, 0x8FE8DC, shown);
            c.projectedSeal(level, Canvas.CIRCLE_INNER, at, 6 * out, -age * 0.5F, 0x806018, 0xFFD27A, shown);
            c.groundRing(level, at, 12 * out, 1, 1.6F, 0x8FE8DC, shown);
        };
    }

    static Drawn swallow(Cue cue) {
        Vec3 from = cue.origin(), to = cue.point(0);
        return (c, age, k, partial) -> {
            float gone = Math.min(1, k * 2), back = Math.max(0, k * 2 - 1);
            maw(c, from, 1 - ease(gone), age);
            maw(c, to, k < 0.5F ? ease(gone) : 1 - back, age);
        };
    }

    private static void maw(Canvas c, Vec3 at, float open, float age) {
        if (open <= 0.02F) {
            return;
        }
        Vec3 face = c.eye().subtract(at).normalize();
        disc(c, at, face, 1.3F * open, 0x05020C, open);
        c.hoop(at, face, 1.35F * open, 0.45F, age * 0.3F, 0x401880, 0x9060E0, open);
        c.hoop(at, face, 2 * open, 0.12F, -age * 0.2F, 0, 0x6030B0, open);
    }

    static Drawn hands(Cue cue) {
        int[] ids = cue.entities();
        int lasts = cue.duration();
        ScreenFx.shake(cue.origin(), 0.7F);
        return (c, age, k, partial) -> {
            var level = Minecraft.getInstance().level;
            float risen = ease(Math.min(1, age / 10)) * Math.clamp((lasts - age) / 10, 0, 1);
            c.projectedSeal(level, Canvas.CIRCLE_OUTER, cue.origin(), 14 * ease(Math.min(1, age / 12)), age * 0.02F,
                    0x401880, 0x9060E0, fade(age, lasts, 4, 20) * 0.6F);
            for (int id : ids) {
                Vec3 body = ClientKit.tracked(id, null, partial);
                if (body == null) {
                    continue;
                }
                for (int i = 0; i < 4; i++) {
                    double a = Math.PI / 2 * i + id;
                    Vec3 root = body.add(Math.cos(a) * 1.1, 0, Math.sin(a) * 1.1);
                    root = new Vec3(root.x, Canvas.groundY(level, root.x, root.z, body.y - 1), root.z);
                    tendril(c, root, body, risen, age + i * 9, a);
                }
            }
        };
    }

    private static void tendril(Canvas c, Vec3 root, Vec3 hold, float risen, float age, double a) {
        if (risen <= 0.02F) {
            return;
        }
        Vec3 bend = root.add(0, (hold.y - root.y) * 1.8 + 0.3, 0);
        Vec3 side = new Vec3(-Math.sin(a), 0, Math.cos(a));
        Vec3 last = root;
        int steps = 8;
        for (int i = 1; i <= steps; i++) {
            float t = i / (float) steps * risen;
            Vec3 p = root.lerp(bend, t).lerp(bend.lerp(hold, t), t)
                    .add(side.scale(Math.sin(age * 0.2 + t * 6) * 0.18 * t));
            double thick = 0.16 * (1 - (i - 1) / (double) steps * 0.75);
            Vec3 across = p.subtract(last).cross(c.eye().subtract(p)).normalize().scale(thick);
            int dark = Canvas.colour(0x12041F, 0.92F);
            c.veil(last.add(across), last.subtract(across), p.subtract(across), p.add(across), dark, dark, dark, dark);
            c.beam(last.add(across), p.add(across), 0.05F, Canvas.colour(0x9060E0, risen));
            last = p;
        }
        c.sprite(last, 0.35F, Canvas.colour(0xB080FF, risen));
    }

    static Drawn strokes(Cue cue) {
        int owner = cue.caster(), lasts = cue.duration();
        Vec3 origin = cue.origin();
        ScreenFx.flash(origin, 0xE8B860, 0.55F, 0.9F);
        return (c, age, k, partial) -> {
            var level = Minecraft.getInstance().level;
            Vec3 feet = ClientKit.tracked(owner, origin, partial);
            var entity = level.getEntity(owner);
            if (entity != null) {
                feet = entity.getPosition(partial);
            }
            float shown = fade(age, lasts, 6, 20);
            float radius = 3.2F * ease(Math.min(1, age / 12));
            c.projectedSeal(level, Canvas.CIRCLE_OUTER, feet, radius, age * 0.01F, 0x805010, 0xE8B860, shown);
            for (int i = 0; i < 13; i++) {
                double a = Math.PI * 2 * i / 13 - Math.PI / 2;
                Vec3 mark = feet.add(Math.cos(a) * radius, 0.05, Math.sin(a) * radius);
                boolean struck = age >= 6 + i * 20;
                c.beam(mark, mark.add(0, struck ? 1.1 : 0.4, 0), struck ? 0.16F : 0.07F,
                        Canvas.colour(struck ? 0xFFE0A0 : 0x907040, shown));
            }
            double hand = Math.PI * 2 * (age % 20) / 20 - Math.PI / 2;
            c.beam(feet.add(0, 0.08, 0), feet.add(Math.cos(hand) * radius * 0.85, 0.08, Math.sin(hand) * radius * 0.85),
                    0.09F, Canvas.colour(0xFFD890, shown));
        };
    }

    static Drawn settle(Cue cue) {
        Vec3 from = cue.origin();
        int[] ids = cue.entities();
        ScreenFx.flash(from, 0xE8B860, 0.4F);
        ScreenFx.shake(from, 0.6F);
        return (c, age, k, partial) -> {
            float fade = 1 - k;
            for (int id : ids) {
                Vec3 to = ClientKit.tracked(id, null, partial);
                if (to == null) {
                    continue;
                }
                c.beam(from, from.lerp(to, Math.min(1, age / 3.0)), 0.2F * fade, Canvas.colour(0xFFD27A, fade));
                c.sprite(to, 2 * fade, Canvas.colour(0xFFD890, fade));
                c.hoop(to, to.subtract(from), 1.2F * ease(k), 0.22F, 0, 0x805010, 0xE8B860, fade);
            }
        };
    }

    static Drawn glint(Cue cue) {
        Vec3 at = cue.origin();
        return (c, age, k, partial) -> {
            float fade = 1 - k;
            for (Vec3 d : new Vec3[]{UP, new Vec3(1, 0, 0), new Vec3(0, 0, 1)}) {
                c.beam(at.subtract(d.scale(0.9 * fade)), at.add(d.scale(0.9 * fade)), 0.07F,
                        Canvas.colour(0xE8F8FF, fade));
            }
            c.sprite(at, 1.2F * fade, Canvas.colour(0xD0ECFF, fade));
        };
    }

    static Drawn shatter(Cue cue) {
        Vec3 at = ahead(cue, 2.2, 0.3);
        ScreenFx.flash(at, 0xD0ECFF, 0.5F);
        return (c, age, k, partial) -> {
            float fade = 1 - k;
            for (int i = 0; i < 26; i++) {
                Vec3 d = spread(i, 26);
                Vec3 p = at.add(d.scale(0.2 + age * 0.13)).add(0, -0.01 * age * age, 0);
                Vec3 a = spread((i * 7 + 3) % 26, 26).scale(0.22), b = a.cross(d).normalize().scale(0.14);
                int lit = Canvas.colour(0xE8F8FF, fade * 0.8F), dim = Canvas.colour(0x80B0E0, fade * 0.25F);
                c.quad(p.add(a), p.add(b), p.subtract(a), p.add(a), lit, dim, dim, lit);
            }
        };
    }

    static Drawn exchange(Cue cue) {
        Vec3 from = cue.origin(), to = cue.point(0);
        Vec3 flat = new Vec3(to.x - from.x, 0, to.z - from.z).normalize();
        ScreenFx.flash(from, 0xD0ECFF, 0.45F);
        return (c, age, k, partial) -> {
            float fade = 1 - k;
            for (Vec3 at : new Vec3[]{from, to}) {
                Vec3 across = flat.cross(UP).scale(0.75 * (1 - k * 0.5F)), high = new Vec3(0, 1.4, 0);
                int pane = Canvas.colour(0x90C8F0, fade * 0.3F);
                c.quad(at.add(across).add(high), at.add(across).subtract(high), at.subtract(across).subtract(high),
                        at.subtract(across).add(high), pane, pane, pane, pane);
                c.hoop(at, flat, 1 + 0.8F * ease(k), 0.14F, age * 0.2F, 0x4878A0, 0xD0ECFF, fade);
            }
            c.beam(from, to, 0.1F * fade, Canvas.colour(0xFFFFFF, fade));
        };
    }

    static Drawn pillar(Cue cue) {
        Vec3 at = cue.origin();
        ScreenFx.flash(at, 0xFFE9A0, 0.6F, 0.9F);
        return (c, age, k, partial) -> {
            float shown = fade(age, 50, 3, 20);
            c.beam(at, at.add(0, 60, 0), 2.6F * shown, Canvas.colour(0xFFE9A0, shown * 0.6F));
            c.beam(at, at.add(0, 60, 0), 0.6F, Canvas.colour(0xFFFFFF, shown));
            for (int i = 0; i < 28; i++) {
                double up = (i * 0.45 + age * 0.22) % 12, a = i * 2.4 + age * 0.12;
                c.sprite(at.add(Math.cos(a) * 1.4, up, Math.sin(a) * 1.4), 0.32F,
                        Canvas.colour(0xFFF4C8, shown));
            }
            c.hoop(at.add(0, 0.1, 0), UP, 0.5F + 4 * ease(k), 0.4F, 0, 0x806820, 0xFFE9A0, 1 - k);
        };
    }

    static Drawn road(Cue cue) {
        Vec3 from = cue.origin(), to = cue.point(0);
        double length = from.distanceTo(to);
        int stars = Mth.clamp((int) (length * 0.9), 6, 140);
        ScreenFx.flash(to, 0xFFE9A0, 0.35F);
        Minecraft mc = Minecraft.getInstance();
        boolean own = mc.player != null && cue.caster() == mc.player.getId()
                && mc.options.getCameraType().isFirstPerson();
        return (c, age, k, partial) -> {
            if (own && age < 12) {
                Vec3 look = Vec3.directionFromRotation(mc.player.getXRot(), mc.player.getYRot());
                Vec3 heart = c.eye().add(look.scale(6));
                Vec3 right = look.cross(UP).normalize(), high = right.cross(look);
                for (int i = 0; i < 40; i++) {
                    double a = i * 2.4, out = (2 + i % 7 * 0.6) * (1 - ease(age / 12)) + 0.4;
                    Vec3 side = right.scale(Math.cos(a)).add(high.scale(Math.sin(a)));
                    c.beam(heart.add(side.scale(out)), heart.add(side.scale(out * 1.35)).subtract(look), 0.05F,
                            Canvas.colour(0xFFF4C8, 1 - age / 12));
                }
            }
            for (int i = 0; i < stars; i++) {
                float t = i / (float) (stars - 1);
                float lit = Math.clamp(age - t * 5, 0, 1) * Math.clamp((t * 14 + 16 - age) / 6, 0, 1);
                Vec3 p = from.lerp(to, t).add(0, Math.sin(t * Math.PI) * Math.min(6, length * 0.08) - 0.6, 0);
                c.sprite(p.add(spread(i % 13, 13).scale(0.25)), 0.42F, Canvas.colour(0xFFF4C8, lit));
            }
            c.hoop(to.add(0, -0.95, 0), UP, 1.5F * ease(k), 0.2F, 0, 0x806820, 0xFFE9A0, 1 - k);
        };
    }

    static Drawn aside(Cue cue) {
        Vec3 at = cue.origin();
        float start = (float) (at.x * 3 + at.z * 5);
        return (c, age, k, partial) -> {
            double a = start + age * 0.6;
            card(c, at.add(Math.cos(a) * 0.9, 0.2 + k * 0.4, Math.sin(a) * 0.9), 0.22F, (float) a * 2,
                    0xF0607C, 1 - k);
        };
    }

    static Drawn deathCard(Cue cue) {
        int owner = cue.caster();
        Vec3 origin = cue.origin();
        Vec3 off = ahead(cue, 3.2, 0.1).subtract(origin);
        ScreenFx.flash(origin, 0xF0607C, 0.5F, 0.9F);
        return (c, age, k, partial) -> {
            Vec3 at = ClientKit.tracked(owner, origin, partial).add(off).add(0, 0.7 * ease(Math.min(1, age / 16)), 0);
            float shown = fade(age, 45, 4, 14);
            float turn = age < 16 ? (1 - ease(age / 16)) * 12 : 0;
            card(c, at, 0.9F, turn, 0xF4E8CC, shown);
            if (turn < 0.4F) {
                Vec3 right = c.eye().subtract(at).cross(UP).normalize().scale(-1);
                Vec3 near = c.eye().subtract(at).normalize().scale(0.03);
                Vec3 foot = at.add(near).add(right.scale(-0.3)).add(0, -0.6, 0);
                Vec3 head = at.add(near).add(right.scale(0.2)).add(0, 0.55, 0);
                c.beam(foot, head, 0.1F, Canvas.colour(0xF0607C, shown));
                Vec3 last = head;
                for (int i = 1; i <= 6; i++) {
                    float t = i / 6F;
                    Vec3 p = head.add(right.scale(-0.7 * t)).add(0, -0.32 * t * t + 0.1 * Math.sin(t * Math.PI), 0);
                    c.beam(last, p, 0.12F * (1 - t * 0.7F), Canvas.colour(0xFFFFFF, shown));
                    last = p;
                }
            }
            c.sprite(at, 3.5F, Canvas.colour(0xF0607C, shown * 0.35F));
        };
    }

    static Drawn morph(Cue cue) {
        Vec3 at = cue.origin();
        return (c, age, k, partial) -> {
            float fade = 1 - k;
            for (int i = 0; i < 18; i++) {
                c.sprite(at.add(spread(i, 18).scale(0.3 + 1.5 * ease(k))), 0.45F * fade,
                        Canvas.colour(i % 2 == 0 ? 0xF0607C : 0xC080FF, fade));
            }
            for (int i = 0; i < 4; i++) {
                c.puff(Canvas.CLOUD, at.add(spread(i, 4).scale(0.5 * k)), 1.6F, i + age * 0.1F,
                        Canvas.colour(0x503060, fade * 0.8F));
            }
            card(c, at.add(0, 1.3 + k, 0), 0.4F, age * 0.5F, 0xF4E8CC, fade);
        };
    }

    private static Vec3 ahead(Cue cue, double far, double up) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && cue.caster() == mc.player.getId() && mc.options.getCameraType().isFirstPerson()) {
            return cue.origin().add(Vec3.directionFromRotation(0, mc.player.getYRot()).scale(far)).add(0, up, 0);
        }
        return cue.origin().add(0, up, 0);
    }

    private static void card(Canvas c, Vec3 at, float size, float turn, int rgb, float alpha) {
        Vec3 right = c.eye().subtract(at).cross(UP).normalize().scale(-1);
        Vec3 across = right.scale(size * 0.62 * Math.abs(Math.cos(turn))), high = new Vec3(0, size, 0);
        Vec3 a = at.subtract(across).add(high), b = at.subtract(across).subtract(high),
                d = at.add(across).subtract(high), e = at.add(across).add(high);
        int face = Canvas.colour(rgb == 0xF4E8CC ? 0x241018 : rgb, alpha * 0.9F);
        c.veil(a, b, d, e, face, face, face, face);
        for (Vec3[] edge : new Vec3[][]{{a, b}, {b, d}, {d, e}, {e, a}}) {
            c.beam(edge[0], edge[1], size * 0.09F, Canvas.colour(rgb, alpha));
        }
    }

    private static void disc(Canvas c, Vec3 at, Vec3 face, float radius, int rgb, float alpha) {
        Vec3 u = face.cross(Math.abs(face.y) < 0.9 ? UP : new Vec3(1, 0, 0)).normalize(), v = face.cross(u);
        int steps = 36, mid = Canvas.colour(rgb, alpha), rim = Canvas.colour(rgb, alpha * 0.7F);
        for (int i = 0; i < steps; i++) {
            double a = Math.PI * 2 * i / steps, b = Math.PI * 2 * (i + 1) / steps;
            Vec3 p = at.add(u.scale(Math.cos(a) * radius)).add(v.scale(Math.sin(a) * radius));
            Vec3 q = at.add(u.scale(Math.cos(b) * radius)).add(v.scale(Math.sin(b) * radius));
            c.veil(at, p, q, at, mid, rim, rim, mid);
        }
    }

    private static void shards(Canvas c, Vec3 at, float age, float fade, int count, double speed, double fall,
                               int core, int edge) {
        for (int i = 0; i < count; i++) {
            Vec3 d = spread(i, count);
            Vec3 p = at.add(d.scale(0.3 + age * speed)).add(0, -fall * age * age, 0);
            c.beam(p, p.add(d.scale(0.55)), 0.12F, Canvas.colour(core, fade));
            c.beam(p.subtract(d.scale(0.5)), p, 0.06F, Canvas.colour(edge, fade * 0.7F));
        }
    }

    static Vec3 spread(int i, int n) {
        double y = 1 - 2 * (i + 0.5) / n, r = Math.sqrt(Math.max(0, 1 - y * y)), a = i * 2.399963;
        return new Vec3(Math.cos(a) * r, y, Math.sin(a) * r);
    }

    static float ease(float k) {
        float left = 1 - Math.clamp(k, 0, 1);
        return 1 - left * left * left;
    }

    static float fade(float age, float lasts, float in, float out) {
        return Math.clamp(Math.min(age / in, (lasts - age) / out), 0, 1);
    }

    interface Drawn {
        void draw(Canvas canvas, float age, float k, float partial);
    }
}
