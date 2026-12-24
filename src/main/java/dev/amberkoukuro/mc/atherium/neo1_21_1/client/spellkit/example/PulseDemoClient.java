package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.example;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ClientKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Cutscene;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Effect;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ScreenFx;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.SpellClock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Xform;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.example.PulseDemo;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

/** How {@link PulseDemo} looks: one effect and one camera move. */
public final class PulseDemoClient extends ClientKit {
    public PulseDemoClient() {
        super(PulseDemo.KIT);
    }

    @Override
    public void cue(Cue cue) {
        Vec3 at = cue.origin();
        effects.add(new Pulse(at, SpellClock.now()));
        var script = Cutscene.Script.facing(cue.yaw());
        script.shot(14, at, -7, 5, 4, at.add(0, 1, 0))
                .shot(34, at, 4, 9, 8, at.add(0, 0.5, 0));
        Cutscene.play(cue, script, PulseDemo.LENGTH);
    }

    private static final class Pulse implements Effect {
        private final Vec3 at;
        private final float start;
        private boolean burst;

        Pulse(Vec3 at, float start) {
            this.at = at;
            this.start = start;
        }

        @Override
        public boolean finished(float time) {
            return time - start > PulseDemo.LENGTH;
        }

        @Override
        public void tick(ClientLevel level, float time) {
            if (!burst && time - start >= PulseDemo.HIT) {
                burst = true;
                ScreenFx.shake(at, 2);
                ScreenFx.flash(at, 0xEAF4FF, 0.4F);
            }
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start;
            float alpha = Xform.ramp(age, 0, 10) * (1 - Xform.ramp(age, PulseDemo.HIT + 8, PulseDemo.LENGTH));
            float radius = PulseDemo.RADIUS * Xform.out(age / 20);
            canvas.seal(Canvas.CIRCLE_OUTER, at.add(0, 0.07, 0), radius, age * 0.03F, Canvas.DEEP_VIOLET,
                    Canvas.VIOLET, alpha);
            float since = age - PulseDemo.HIT;
            if (since >= 0 && since < 14) {
                canvas.ring(at.add(0, 0.4, 0), 1 + since * 0.7F, 2, Canvas.PALE, 1 - since / 14);
                canvas.beam(at, at.add(0, 18, 0), 3 * (1 - since / 14), Canvas.colour(Canvas.VIOLET, 0.8F));
            }
        }
    }
}
