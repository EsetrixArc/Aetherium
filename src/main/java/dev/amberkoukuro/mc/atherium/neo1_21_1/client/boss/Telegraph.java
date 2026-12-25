package dev.amberkoukuro.mc.atherium.neo1_21_1.client.boss;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Effect;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.SpellClock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Xform;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.BossKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class Telegraph implements Effect {
    private static final int FLASH = 7;

    private final BossKit.Style style;
    private final int shape, duration;
    private final float size, start;
    private final Vec3 a, b;

    Telegraph(Cue cue) {
        style = BossClient.style(cue.value());
        shape = cue.entity(0);
        size = cue.entity(1) / 100F;
        a = cue.point(0);
        b = cue.point(1);
        duration = Math.max(1, cue.duration());
        start = SpellClock.now();
    }

    @Override
    public boolean finished(float time) {
        return time - start > duration + FLASH;
    }

    @Override
    public void draw(Canvas canvas, float time, float partial) {
        var level = Minecraft.getInstance().level;
        float age = time - start;
        boolean struck = age >= duration;
        float p = Mth.clamp(age / duration, 0, 1);
        float fade = struck ? 1 - Xform.ramp(age, duration, duration + FLASH) : Xform.ramp(age, 0, 4);
        float pulse = 0.75F + 0.25F * Mth.sin(age * (0.25F + 0.55F * p * p));
        float base = 0.2F * fade, filled = 0.38F * fade, glow = struck ? 0.75F * fade : 0.12F * fade * pulse;
        float rim = Math.min(1, 0.95F * fade * pulse);
        switch (shape) {
            case BossKit.LINE -> {
                Vec3 along = b.subtract(a).multiply(1, 0, 1);
                if (along.lengthSqr() < 1e-4) {
                    return;
                }
                Vec3 aside = new Vec3(-along.z, 0, along.x).normalize().scale(size);
                Ground.strip(canvas, level, a, b, size, style.deep, style.bright, base, 0);
                Ground.strip(canvas, level, a, struck ? b : a.add(along.scale(p)), size, style.deep, style.bright,
                        filled, glow);
                Ground.edge(canvas, level, a.add(aside), b.add(aside), style.bright, rim);
                Ground.edge(canvas, level, a.subtract(aside), b.subtract(aside), style.bright, rim);
                Ground.edge(canvas, level, b.add(aside), b.subtract(aside), style.bright, rim);
            }
            case BossKit.SQUARE -> {
                Vec3 north = a.add(0, 0, -size), south = a.add(0, 0, size);
                Ground.strip(canvas, level, north, south, size, style.deep, style.bright, base, 0);
                float in = struck ? size : size * p;
                Ground.strip(canvas, level, a.add(0, 0, -in), a.add(0, 0, in), in, style.deep, style.bright, filled,
                        glow);
                Vec3[] corners = {a.add(-size, 0, -size), a.add(size, 0, -size), a.add(size, 0, size),
                        a.add(-size, 0, size)};
                for (int i = 0; i < 4; i++) {
                    Ground.edge(canvas, level, corners[i], corners[(i + 1) % 4], style.bright, rim);
                }
            }
            default -> {
                Ground.disc(canvas, level, a, size, style.deep, style.bright, base, 0);
                Ground.disc(canvas, level, a, struck ? size : size * p, style.deep, style.bright, filled, glow);
                canvas.groundRing(level, a, size, 0.3F, struck ? 2.2F * fade : 0.15F, style.bright, rim);
            }
        }
    }
}
