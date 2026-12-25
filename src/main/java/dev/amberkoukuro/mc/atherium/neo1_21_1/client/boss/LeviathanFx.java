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

import java.util.Random;

final class LeviathanFx {
    private static final int BRIGHT = BossKit.Style.LEVIATHAN.bright, DEEP = BossKit.Style.LEVIATHAN.deep;
    private static final int VIOLET = 0x9A6CFF, NIGHT = 0x06030F;

    private LeviathanFx() {
    }

    private static Vec3 mouth(int head, Vec3 otherwise, float partial) {
        ClientLevel level = Minecraft.getInstance().level;
        Entity entity = level == null ? null : level.getEntity(head);
        if (entity == null) {
            return otherwise;
        }
        return entity.getPosition(partial).add(0, entity.getBbHeight() / 2, 0)
                .add(Vec3.directionFromRotation(entity.getViewXRot(partial), entity.getViewYRot(partial)).scale(3.8));
    }

    static Effect meteor(Cue cue) {
        Vec3 at = cue.origin();
        float ticks = cue.duration();
        Vec3 high = at.add(9, 34, 6);
        return new Timed(ticks + 2) {
            @Override
            public void draw(Canvas canvas, float time, float partial) {
                float p = Xform.ramp(time - start, 0, ticks);
                if (p >= 1) {
                    return;
                }
                Vec3 now = high.lerp(at.add(0, 0.6, 0), p * p * 0.6 + p * 0.4);
                Vec3 back = high.subtract(at).normalize();
                var eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
                float clear = Mth.clamp((float) (eye.distanceTo(now) - 2.5) / 6, 0.12F, 1);
                canvas.beam(now, now.add(back.scale(7)), 1.3F, Canvas.colour(VIOLET, 0.5F * clear));
                canvas.beam(now, now.add(back.scale(3.5)), 0.6F, Canvas.colour(0xFFFFFF, 0.8F * clear));
                canvas.sphere(now, 0.45F, Canvas.colour(0xFFFFFF, 0.95F * clear), Canvas.colour(BRIGHT, 0.6F * clear));
                canvas.sprite(now, 2.6F, Canvas.colour(BRIGHT, 0.5F * clear));
            }
        };
    }

    static Effect gather(Cue cue) {
        int head = cue.entity(0);
        Vec3 origin = cue.origin();
        return new Timed(cue.duration()) {
            @Override
            public void draw(Canvas canvas, float time, float partial) {
                float p = Xform.ramp(time - start, 0, duration);
                Vec3 at = mouth(head, origin, partial);
                canvas.sphere(at, 0.25F + 1.1F * p, Canvas.colour(NIGHT, 0.9F), Canvas.colour(VIOLET, 0.8F));
                canvas.sprite(at, 1.5F + 4 * p, Canvas.colour(BRIGHT, 0.45F * p));
                Random random = new Random(31);
                for (int i = 0; i < 26; i++) {
                    Vec3 way = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian())
                            .normalize();
                    float in = 1 - (time * 0.09F + random.nextFloat()) % 1;
                    Vec3 mote = at.add(way.scale(0.5 + 6 * in));
                    canvas.beam(mote, mote.add(way.scale(0.9 * in)), 0.09F, Canvas.colour(BRIGHT, (1 - in) * 0.9F));
                }
            }
        };
    }

    static Effect breath(Cue cue) {
        Vec3 from = cue.points().get(0), near = cue.points().get(1), far = cue.points().get(2);
        return new Timed(cue.duration()) {
            @Override
            public void tick(ClientLevel level, float time) {
                ScreenFx.shake(near.lerp(far, 0.5), 0.45F);
            }

            @Override
            public void draw(Canvas canvas, float time, float partial) {
                float age = time - start;
                float alpha = Xform.ramp(age, 0, 3) * (1 - Xform.ramp(age, duration - 6, duration));
                Vec3 end = near.lerp(far, Xform.out(Xform.ramp(age, 0, 9)));
                stream(canvas, from, near, time, alpha);
                stream(canvas, near, end, time, alpha);
                canvas.sphere(from, 1.1F, Canvas.colour(0xFFFFFF, 0.8F * alpha), Canvas.colour(VIOLET, 0.7F * alpha));
                canvas.sprite(end, 5, Canvas.colour(VIOLET, 0.7F * alpha));
            }

            private void stream(Canvas canvas, Vec3 a, Vec3 b, float time, float alpha) {
                canvas.beam(a, b, 4.6F, Canvas.colour(DEEP, 0.55F * alpha));
                canvas.beam(a, b, 2.4F, Canvas.colour(VIOLET, 0.7F * alpha));
                canvas.beam(a, b, 0.8F, Canvas.colour(0xFFFFFF, 0.9F * alpha));
                double length = a.distanceTo(b);
                for (double d = (time * 1.9) % 2.5; d < length; d += 2.5) {
                    Vec3 at = a.lerp(b, d / length);
                    canvas.sprite(at.add(0, 0.5 * Math.sin(d * 3 + time), 0), 2.2F, Canvas.colour(BRIGHT, 0.45F * alpha));
                }
            }
        };
    }

    static Effect field(Cue cue) {
        Vec3 a = cue.points().get(0), b = cue.points().get(1);
        float half = cue.value() / 100F;
        return new Timed(cue.duration()) {
            @Override
            public void draw(Canvas canvas, float time, float partial) {
                ClientLevel level = Minecraft.getInstance().level;
                float age = time - start;
                float alpha = Xform.ramp(age, 0, 6) * (1 - Xform.ramp(age, duration - 20, duration));
                double length = a.distanceTo(b);
                if (length < 0.1) {
                    pool(canvas, level, alpha, time);
                    return;
                }
                Random random = new Random(7);
                int spots = (int) (length / 1.7);
                for (int i = 0; i <= spots; i++) {
                    Vec3 at = a.lerp(b, i / (double) Math.max(1, spots))
                            .add(random.nextDouble() * 2 - 1, 0, random.nextDouble() * 2 - 1);
                    float pulse = 0.5F + 0.5F * Mth.sin(time * 0.17F + i * 1.9F);
                    canvas.groundRing(level, at, 1.1F + 0.4F * pulse, 0.9F, 0.35F, VIOLET, 0.55F * alpha);
                    canvas.sprite(at.add(0, 0.3 + 0.9 * pulse, 0), 1.1F, Canvas.colour(VIOLET, 0.35F * alpha));
                }
            }

            private void pool(Canvas canvas, ClientLevel level, float alpha, float time) {
                canvas.groundRing(level, a, half, half * 0.6F, 0.3F, VIOLET, 0.6F * alpha);
                Random random = new Random((long) (a.x * 31 + a.z));
                for (int i = 0; i < 7; i++) {
                    double angle = random.nextDouble() * Math.PI * 2, far = Math.sqrt(random.nextDouble()) * half;
                    float pulse = 0.5F + 0.5F * Mth.sin(time * 0.2F + i * 2.3F);
                    Vec3 at = a.add(Math.cos(angle) * far, 0.25 + 0.8 * pulse, Math.sin(angle) * far);
                    canvas.sprite(at, 0.6F + 0.7F * pulse, Canvas.colour(VIOLET, 0.5F * alpha));
                }
            }
        };
    }

    static Effect pull(Cue cue) {
        int head = cue.entity(0);
        Vec3 centre = cue.origin();
        return new Timed(cue.duration()) {
            @Override
            public void tick(ClientLevel level, float time) {
                var player = Minecraft.getInstance().player;
                Entity boss = level.getEntity(head);
                if (player == null || boss == null || !boss.isAlive() || player.isCreative() || player.isSpectator()) {
                    return;
                }
                Vec3 to = boss.position().subtract(player.position()).multiply(1, 0, 1);
                double far = to.length();
                if (far < 1.5 || far > LeviathanFight.ARENA * 2) {
                    return;
                }
                float grown = Xform.ramp(time - start, 0, duration);
                double strength = (0.028 + 0.07 * grown) * (player.onGround() ? 1 : 0.22);
                player.setDeltaMovement(player.getDeltaMovement().add(to.scale(strength / far)));
                ScreenFx.shake(centre, 0.05F + 0.25F * grown);
            }

            @Override
            public void draw(Canvas canvas, float time, float partial) {
                ClientLevel level = Minecraft.getInstance().level;
                float grown = Xform.ramp(time - start, 0, duration);
                Vec3 at = mouth(head, centre.add(0, 4, 0), partial);
                Vec3 way = at.subtract(centre.add(0, 1, 0)).normalize();
                for (int i = 0; i < 4; i++) {
                    float p = (time * (0.02F + 0.03F * grown) + i / 4F) % 1;
                    canvas.hoop(at, way, 1 + (1 - p) * 9, 0.5F, time * 0.1F, DEEP, BRIGHT, p * 0.8F);
                }
                canvas.sphere(at, 0.7F + 1.3F * grown, Canvas.colour(NIGHT, 0.95F), Canvas.colour(VIOLET, 0.9F));
                Random random = new Random(13);
                for (int i = 0; i < 40; i++) {
                    double angle = random.nextDouble() * Math.PI * 2;
                    float p = (time * 0.025F * (1 + grown) + random.nextFloat()) % 1;
                    double r = 16 * (1 - p);
                    Vec3 foot = new Vec3(centre.x + Math.cos(angle) * r, 0, centre.z + Math.sin(angle) * r);
                    foot = new Vec3(foot.x, Canvas.groundY(level, foot.x, foot.z, centre.y) + 0.2 + p * p * 3, foot.z);
                    Vec3 towards = at.subtract(foot).normalize();
                    canvas.beam(foot, foot.add(towards.scale(1.6)), 0.11F, Canvas.colour(BRIGHT, p * 0.8F));
                }
            }
        };
    }

    static Effect heart(Cue cue) {
        int head = cue.entity(0);
        return new Timed(cue.duration() + 20) {
            @Override
            public void draw(Canvas canvas, float time, float partial) {
                ClientLevel level = Minecraft.getInstance().level;
                if (level == null || !(level.getEntity(head) instanceof Leviathan body) || !body.isAlive()) {
                    return;
                }
                float open = Mth.lerp(partial, body.chestO, body.chest);
                if (open <= 0.01F) {
                    return;
                }
                Vec3 at = body.segment(Leviathan.CORE, partial);
                float beat = 0.5F + 0.5F * Mth.sin(time * 0.3F);
                canvas.sphere(at, (0.55F + 0.12F * beat) * open, Canvas.colour(0xFFFFFF, 0.9F * open),
                        Canvas.colour(BRIGHT, 0.5F * open));
                canvas.sprite(at, 4.5F + 1.5F * beat, Canvas.colour(BRIGHT, 0.6F * open));
                for (int i = 0; i < 2; i++) {
                    float p = (time * 0.03F + i * 0.5F) % 1;
                    canvas.hoop(at, new Vec3(i == 0 ? 1 : -0.4, 0.3, i == 0 ? 0.2 : 1), 1.4F + p * 2.2F, 0.35F,
                            time * 0.05F, DEEP, BRIGHT, (1 - p) * open);
                }
            }
        };
    }

    static Effect sky(Cue cue) {
        Vec3 centre = cue.origin();
        return new Timed(cue.duration()) {
            private float strength(float time) {
                return Xform.ramp(time - start, 0, 25) * (1 - Xform.ramp(time - start, duration - 30, duration));
            }

            @Override
            public void tick(ClientLevel level, float time) {
                ScreenFx.fog(NIGHT, 0.75F * strength(time));
                ScreenFx.shake(centre, 0.12F * strength(time));
            }

            @Override
            public void draw(Canvas canvas, float time, float partial) {
                float alpha = strength(time);
                canvas.wash(NIGHT, 0.6F * alpha);
                Vec3 high = centre.add(0, 75, 0);
                canvas.sphere(high, 16, Canvas.colour(0x000000, alpha), Canvas.colour(VIOLET, 0.75F * alpha));
                canvas.sprite(high, 70, Canvas.colour(DEEP, 0.6F * alpha));
                for (int i = 0; i < 3; i++) {
                    canvas.hoop(high, new Vec3(Math.sin(i * 2.1) * 0.4, 1, Math.cos(i * 2.1) * 0.4), 22 + i * 7, 2.2F,
                            time * 0.01F * (i + 1), DEEP, i == 1 ? BRIGHT : VIOLET, 0.7F * alpha);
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
    }
}
