package dev.amberkoukuro.mc.atherium.neo1_21_1.client.boss;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.BossKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

final class Blows {
    private Blows() {
    }

    static final class Wave implements Effect {
        private final BossKit.Style style;
        private final Vec3 at;
        private final float speed, reach, start = SpellClock.now();

        Wave(Cue cue) {
            style = BossClient.style(cue.value());
            at = cue.origin();
            speed = cue.entity(0) / 1000F;
            reach = cue.entity(1) / 100F;
        }

        @Override
        public boolean finished(float time) {
            return (time - start) * speed > reach + 1;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            var level = Minecraft.getInstance().level;
            float radius = (time - start) * speed;
            if (radius > reach) {
                return;
            }
            float alpha = 1 - 0.5F * radius / reach;
            canvas.groundRing(level, at, radius, 0.9F, 0.8F, style.bright, alpha);
            int slices = Math.max(32, Math.min(96, (int) (radius * 6)));
            Vec3 last = null;
            for (int i = 0; i <= slices; i++) {
                double a = Math.PI * 2 * i / slices;
                Vec3 p = Ground.on(level, at.x + Math.cos(a) * radius, at.z + Math.sin(a) * radius, at.y);
                if (last != null) {
                    int deep = Canvas.colour(style.deep, 0.75F * alpha), clear = Canvas.colour(style.deep, 0);
                    canvas.veil(last, p, p.add(0, 0.85, 0), last.add(0, 0.85, 0), deep, deep, clear, clear);
                }
                last = p;
            }
        }
    }

    static final class Beam implements Effect {
        private final BossKit.Style style;
        private final Vec3 from, to;
        private final float start = SpellClock.now();
        private final int duration;

        Beam(Cue cue) {
            style = BossClient.style(cue.value());
            from = cue.point(0);
            to = cue.point(1);
            duration = Math.max(1, cue.duration());
        }

        @Override
        public boolean finished(float time) {
            return time - start > duration;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start;
            float alpha = 1 - Xform.ramp(age, duration * 0.5F, duration);
            Vec3 tip = from.lerp(to, Xform.out(age / 4));
            Vec3 side = tip.subtract(from).cross(canvas.eye().subtract(from));
            if (side.lengthSqr() > 1e-6) {
                side = side.normalize().scale(0.3 * alpha);
                int deep = Canvas.colour(style.deep, 0.7F * alpha);
                canvas.veil(from.add(side), from.subtract(side), tip.subtract(side), tip.add(side), deep, deep, deep,
                        deep);
            }
            canvas.beam(from, tip, 0.9F * alpha, Canvas.colour(style.bright, 0.8F * alpha));
            canvas.beam(from, tip, 0.25F * alpha, Canvas.colour(0xFFFFFF, alpha));
            canvas.sprite(tip, 2.2F * alpha, Canvas.colour(style.bright, 0.8F * alpha));
        }
    }

    static final class Burst implements Effect {
        private static final int LASTS = 22;

        private final BossKit.Style style;
        private final Vec3 at;
        private final float radius, start = SpellClock.now();
        private boolean felt;

        Burst(Cue cue) {
            style = BossClient.style(cue.value());
            at = cue.origin();
            radius = cue.entity(0) / 100F;
        }

        @Override
        public boolean finished(float time) {
            return time - start > LASTS;
        }

        @Override
        public void tick(ClientLevel level, float time) {
            if (!felt) {
                felt = true;
                ScreenFx.shake(at, Math.min(1.2F, radius * 0.12F));
                if (radius >= 5) {
                    ScreenFx.flash(at, style.bright, 0.35F, 0.82F);
                }
            }
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float p = (time - start) / LASTS;
            float grown = radius * Xform.out(p), alpha = (1 - p) * (1 - p);
            canvas.sphere(at, grown * 0.6F, Canvas.colour(style.bright, 0), Canvas.colour(style.bright, 0.7F * alpha));
            canvas.hoop(at, new Vec3(0, 1, 0), grown, 0.5F * (1 - p) + 0.1F, 0, style.deep, style.bright, alpha);
            canvas.sprite(at, radius * 1.6F * (1 - p), Canvas.colour(style.bright, 0.8F * alpha));
        }
    }
}
