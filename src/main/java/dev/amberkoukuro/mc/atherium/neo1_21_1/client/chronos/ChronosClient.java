package dev.amberkoukuro.mc.atherium.neo1_21_1.client.chronos;

import dev.amberkoukuro.mc.atherium.neo1_21_1.chronos.Chronos;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Stasis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public final class ChronosClient extends ClientKit {
    public static final ChronosClient KIT = new ChronosClient();
    static final int GOLD = 0xFFD870, BLUE = 0x3A78FF, DEEP = 0x1030A0;

    private ChronosClient() {
        super(Chronos.KIT);
    }

    private Moment moment(int caster) {
        return effects.get("moment", caster);
    }

    @Override
    public void cue(Cue cue) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        switch (cue.name()) {
            case Chronos.CAST_CUE -> effects.put("moment", cue.caster(), new Moment(cue));
            case Chronos.CATCH_CUE -> {
                Moment m = moment(cue.caster());
                for (int id : cue.entities()) {
                    Stasis.hold(level, id);
                    if (m != null) {
                        m.held.add(id);
                    }
                }
            }
            case Chronos.RESUME_CUE -> {
                for (int id : cue.entities()) {
                    Stasis.release(level, id);
                }
                Moment m = moment(cue.caster());
                if (m != null) {
                    m.resume(cue.entities());
                }
            }
            default -> {
            }
        }
    }

    @Override
    public boolean showsBar(LocalPlayer player) {
        return player.getMainHandItem().is(ModItems.stack("chronos_scepter").getItem());
    }

    @Override
    public Component keyLabel(int ability) {
        return Component.empty();
    }

    @Override
    public void hud(GuiGraphics graphics, float partial) {
        Minecraft mc = Minecraft.getInstance();
        Moment m = moment(mc.player.getId());
        if (m == null || m.resumedAt > 0) {
            return;
        }
        float left = Chronos.WIND + Chronos.STOPPED - (SpellClock.time(partial) - m.start);
        if (left > 0 && left <= Chronos.STOPPED) {
            graphics.drawCenteredString(mc.font,
                    Component.translatable("hud.atherium.chronos.stopped", (int) Math.ceil(left / 20)),
                    graphics.guiWidth() / 2, graphics.guiHeight() / 2 + 22, 0x9CC0FF);
        }
    }

    private static final class Moment implements Effect {
        final float start;
        final Vec3 centre;
        final int caster;
        final Set<Integer> held = new HashSet<>();
        private final Map<Integer, Deque<Vec3>> trails = new HashMap<>();
        float resumedAt = -1;

        Moment(Cue cue) {
            start = SpellClock.now() - cue.age();
            centre = cue.origin();
            caster = cue.caster();
        }

        private static void hand(Canvas canvas, Vec3 at, double angle, double length, float width, float alpha) {
            Vec3 way = new Vec3(Math.cos(angle), 0, Math.sin(angle)), side = new Vec3(-way.z, 0, way.x);
            Vec3 from = at.add(way.scale(0.45)), tip = at.add(way.scale(length));
            Vec3 a = from.add(side.scale(width / 2)), b = from.subtract(side.scale(width / 2));
            int solid = Canvas.colour(0xC89018, alpha), bright = Canvas.colour(GOLD, alpha * 0.6F);
            canvas.veil(a, b, tip, tip, solid, solid, solid, solid);
            canvas.quad(a, b, tip, tip, bright, bright, bright, bright);
        }

        void resume(int[] ids) {
            resumedAt = SpellClock.now();
            ClientLevel level = Minecraft.getInstance().level;
            for (int id : ids) {
                held.remove(id);
                Entity e = level.getEntity(id);
                if (e instanceof Projectile || e != null && !(e instanceof LivingEntity)) {
                    trails.put(id, new ArrayDeque<>());
                }
            }
            ScreenFx.flash(centre, 0xA0C0FF, 0.35F);
        }

        @Override
        public boolean finished(float time) {
            return resumedAt > 0 ? time - resumedAt > 50 : time - start > Chronos.WIND + Chronos.STOPPED + 60;
        }

        @Override
        public void tick(ClientLevel level, float time) {
            float age = time - start;
            if (resumedAt < 0) {
                if (age < Chronos.WIND && (int) age % 3 == 0) {
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                            SoundEvents.NOTE_BLOCK_HAT.value(), 0.8F + age / Chronos.WIND, 0.6F));
                }
                if ((int) age == Chronos.WIND) {
                    ScreenFx.flash(centre, 0xC0D8FF, 0.5F);
                    ScreenFx.shake(centre, 0.6F);
                }
                for (int id : held) {
                    if (level.getEntity(id) instanceof LivingEntity living && living.hurtTime > 0) {
                        living.hurtTime--;
                    }
                }
            } else {
                trails.forEach((id, trail) -> {
                    Entity e = level.getEntity(id);
                    if (e != null) {
                        trail.addFirst(e.position().add(0, e.getBbHeight() / 2, 0));
                        while (trail.size() > 8) {
                            trail.removeLast();
                        }
                    }
                });
            }
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            Minecraft mc = Minecraft.getInstance();
            float age = time - start;
            float out = resumedAt < 0 ? 1 : Math.max(0, 1 - (time - resumedAt) / 14);
            float wound = Xform.ramp(age, 0, Chronos.WIND);
            if (out > 0) {
                canvas.projectedSeal(mc.level, Canvas.CIRCLE_OUTER, centre, 9 * Xform.out(wound), 0, 0xB07808, GOLD,
                        0.85F * out);
                canvas.projectedSeal(mc.level, Canvas.CIRCLE_INNER, centre, 4 * Xform.out(wound),
                        age < Chronos.WIND ? age * age * 0.004F : 0, 0xB07808, GOLD, 0.9F * out);
                float reach = (float) Chronos.RADIUS * Xform.out(Xform.ramp(age, Chronos.WIND - 10, Chronos.WIND + 6));
                if (reach > 0.1F) {
                    canvas.sphere(centre.add(0, 1, 0), reach, Canvas.colour(BLUE, 0),
                            Canvas.colour(BLUE, 0.16F * out));
                    canvas.groundRing(mc.level, centre, reach, 0.8F, 1.6F, BLUE, 0.7F * out);
                }
                canvas.wash(0x10246E, 0.36F * out * Xform.ramp(age, 8, Chronos.WIND));
                if (resumedAt < 0) {
                    ScreenFx.fog(0x2850B0, 0.75F * Xform.ramp(age, 8, Chronos.WIND));
                }
                hands(canvas, mc, partial, age, out);
            }
            trails.forEach((id, trail) -> {
                float fade = Mth.clamp(1 - (time - resumedAt) / 50, 0, 1);
                Vec3 last = null;
                int i = 0;
                for (Vec3 at : trail) {
                    float k = 1 - i++ / 8F;
                    if (last != null) {
                        canvas.beam(last, at, 0.22F * k, Canvas.colour(0x60A0FF, fade * k));
                    }
                    canvas.sprite(at, 0.5F * k, Canvas.colour(0x90C0FF, fade * k * 0.7F));
                    last = at;
                }
            });
        }

        private void hands(Canvas canvas, Minecraft mc, float partial, float age, float out) {
            if (!(mc.level.getEntity(caster) instanceof LivingEntity owner)) {
                return;
            }
            Vec3 at = owner.getPosition(partial).add(0, 0.9, 0);
            float wound = Math.min(age, Chronos.WIND);
            double slow = 0.5 + wound * wound * 0.012, fast = 2 + wound * wound * 0.05;
            float alpha = out * Math.min(1, age / 8) * (age > Chronos.WIND + 10 ? 0.35F : 1);
            canvas.hoop(at, new Vec3(0, 1, 0), 2.1F, 0.07F, 0, 0x8A6000, GOLD, alpha);
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6;
                Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a));
                canvas.beam(at.add(way.scale(1.85)), at.add(way.scale(2.1)), i % 3 == 0 ? 0.12F : 0.06F,
                        Canvas.colour(GOLD, alpha));
            }
            hand(canvas, at, slow, 1.2, 0.2F, alpha);
            hand(canvas, at.add(0, 0.05, 0), fast, 1.85, 0.12F, alpha);
        }
    }
}
