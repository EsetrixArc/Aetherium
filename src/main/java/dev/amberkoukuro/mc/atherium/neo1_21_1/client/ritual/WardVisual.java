package dev.amberkoukuro.mc.atherium.neo1_21_1.client.ritual;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Effect;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.SpellClock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

final class WardVisual implements Effect {
    private static final int RGB = 0x90F0DC, DEEP = 0x3A8A80;

    private final Vec3 middle;
    private final float radius;
    private final float since;
    private float heard = SpellClock.now();

    WardVisual(Cue cue) {
        middle = cue.origin();
        radius = cue.value();
        since = SpellClock.now();
    }

    void hear() {
        heard = SpellClock.now();
    }

    @Override
    public boolean finished(float time) {
        return time - heard > 45;
    }

    @Override
    public void draw(Canvas canvas, float time, float partial) {
        var level = Minecraft.getInstance().level;
        float alpha = Math.min(1, (time - since) / 30F) * (1 - Mth.clamp((time - heard - 30) / 15F, 0, 1));
        canvas.groundRing(level, middle, radius, 0.5F, 0.5F, RGB, 0.4F * alpha);
        Random random = new Random(23);
        for (int i = 0; i < 64; i++) {
            double a = Math.PI * 2 * i / 64 + time * 0.001;
            double x = middle.x + Math.cos(a) * radius, z = middle.z + Math.sin(a) * radius;
            double rise = (random.nextDouble() + time * 0.008) % 1;
            double y = Canvas.groundY(level, x, z, middle.y) + rise * 2.5;
            canvas.sprite(new Vec3(x, y, z), 0.2F,
                    Canvas.colour(i % 3 == 0 ? 0xFFFFFF : RGB, alpha * Mth.sin((float) (rise * Math.PI))));
        }
        canvas.hoop(middle.add(0, 1.3, 0), new Vec3(0, 1, 0), 0.6F, 0.08F, time * 0.03F, DEEP, RGB, 0.7F * alpha);
    }
}
