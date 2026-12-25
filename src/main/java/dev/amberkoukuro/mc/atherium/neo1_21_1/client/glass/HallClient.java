package dev.amberkoukuro.mc.atherium.neo1_21_1.client.glass;

import com.mojang.math.Axis;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.glass.HallOfGlass;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.*;

import static dev.amberkoukuro.mc.atherium.neo1_21_1.client.glass.GlassArt.BLUE;
import static dev.amberkoukuro.mc.atherium.neo1_21_1.client.glass.GlassArt.SILVER;

public final class HallClient extends FormClient {
    public static final HallClient KIT = new HallClient();

    private final Map<Integer, Integer> counts = new HashMap<>();
    private final Map<Integer, Boolean> guards = new HashMap<>();
    private final Set<Integer> hidden = new HashSet<>();
    private float crackAt = -1000, brokenAt = -1000;
    private boolean jumped, jumpWas;
    private int airborne;

    private HallClient() {
        super(HallOfGlass.KIT, SILVER);
        NeoForge.EVENT_BUS.addListener(this::unseen);
    }

    private static boolean near(Vec3 at) {
        return Minecraft.getInstance().player.position().distanceTo(at) < HallOfGlass.SHATTER_RADIUS + 12;
    }

    private static Cutscene.Script scene(Vec3 at, float yaw) {
        Vec3 head = at.add(0, 1.6, 0);
        return Cutscene.Script.facing(yaw)
                .title(26, Component.translatable("ability.atherium.shatterpoint"), SILVER)
                .shot(14, at, 3, 1.5, 1.2, head).lens(46)
                .shot(34, at, -14, 8, 6, head.add(0, 2, 0)).lens(84).tilt(-4)
                .shot(HallOfGlass.CUTSCENE - 2, at, -10, -3, 4, head).lens(68);
    }

    private static void diamond(GuiGraphics graphics, int x, int y, int colour) {
        for (int i = -4; i <= 4; i++) {
            int half = (4 - Math.abs(i)) * 3 / 4;
            graphics.fill(x - half, y + i, x + half + 1, y + i + 1, colour);
        }
    }

    private void unseen(RenderPlayerEvent.Pre event) {
        if (hidden.contains(event.getEntity().getId())) {
            event.setCanceled(true);
        }
    }

    @Override
    protected void scene(Cue cue) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        int caster = cue.caster();
        switch (cue.name()) {
            case HallOfGlass.COUNT_CUE -> counts.put(caster, cue.value());
            case HallOfGlass.GUARD_CUE -> guards.put(caster, cue.value() != 0);
            case HallOfGlass.SHARD_CUE -> effects.add(new Path(cue.points(), cue.value()));
            case HallOfGlass.FAN_CUE -> effects.add(new Fan(cue.origin(), cue.points()));
            case HallOfGlass.PANE_CUE -> effects.put("pane" + cue.value(), caster,
                    new Standing(cue.origin(), cue.yaw(), cue.duration()));
            case HallOfGlass.UNPANE_CUE -> {
                Standing pane = effects.get("pane" + cue.value(), caster);
                if (pane != null) {
                    pane.drop();
                }
            }
            case HallOfGlass.BURST_CUE -> effects.add(new Burst(cue.origin(), 4, 40, 3));
            case HallOfGlass.PARRY_CUE -> {
                boolean perfect = cue.value() != 0;
                effects.add(new Burst(cue.origin(), perfect ? 2.4F : 1.2F, perfect ? 26 : 10, 0));
                if (caster == Minecraft.getInstance().player.getId()) {
                    ScreenFx.flash(cue.origin(), perfect ? 0xFFFFFF : BLUE, perfect ? 0.45F : 0.2F);
                }
                ScreenFx.shake(cue.origin(), perfect ? 0.8F : 0.3F);
            }
            case HallOfGlass.SWAP_CUE -> {
                effects.add(new Burst(cue.origin().add(0, 1, 0), 1.8F, 20, 0));
                effects.add(new Burst(cue.point(0).add(0, 1, 0), 1.8F, 20, 0));
                effects.add(new Path(List.of(cue.origin().add(0, 1, 0), cue.point(0).add(0, 1, 0)), 0));
            }
            case HallOfGlass.JUMP_CUE -> effects.add(new Step(cue.origin()));
            case HallOfGlass.HIDE_CUE -> {
                hidden.add(caster);
                effects.add(new Burst(cue.origin().add(0, 1, 0), 1.4F, 18, 0));
            }
            case HallOfGlass.SHOW_CUE -> {
                hidden.remove(caster);
                effects.add(new Burst(cue.origin().add(0, 1, 0), 2, 30, 1));
            }
            case HallOfGlass.LOOKS_CUE -> effects.add(new Reflected(cue.entity(0), cue.entity(1), cue.duration()));
            case HallOfGlass.SHATTER_CUE -> effects.add(new Burst(cue.origin().add(0, 1, 0), 6, 12 * cue.value(), 6));
            case HallOfGlass.SHATTERPOINT_CUE -> {
                effects.put("ring", caster, new Ring(cue.origin()));
                root(caster, HallOfGlass.CUTSCENE);
                Cutscene.play(cue, scene(cue.origin(), cue.yaw()), HallOfGlass.CUTSCENE);
            }
            case HallOfGlass.CRACK_CUE -> {
                if (near(cue.origin())) {
                    crackAt = SpellClock.now();
                }
            }
            case HallOfGlass.BREAK_CUE -> {
                Ring ring = effects.get("ring", caster);
                if (ring != null) {
                    ring.shatter();
                }
                if (near(cue.origin())) {
                    brokenAt = SpellClock.now();
                    ScreenFx.flash(cue.origin(), 0xFFFFFF, 0.9F, 0.9F);
                }
                ScreenFx.shake(cue.origin(), 2);
            }
            default -> {
            }
        }
    }

    @Override
    protected void ended(int caster) {
        counts.remove(caster);
        guards.remove(caster);
        hidden.remove(caster);
        Ring ring = effects.get("ring", caster);
        if (ring != null) {
            ring.shatter();
        }
    }

    @Override
    protected void forget() {
        counts.clear();
        guards.clear();
        hidden.clear();
        crackAt = brokenAt = -1000;
    }

    @Override
    protected void formTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        boolean jump = mc.options.keyJump.isDown();
        if (player.onGround()) {
            jumped = false;
            airborne = 0;
        } else {
            airborne++;
        }
        if (jump && !jumpWas && airborne > 2 && !jumped && formed(player.getId()) && !player.getAbilities().flying
                && !player.isInWater() && !player.isFallFlying() && mc.screen == null) {
            jumped = true;
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x, 0.55, v.z);
            send(HallOfGlass.JUMP);
        }
        jumpWas = jump;
    }

    @Override
    protected void drawForm(Canvas canvas, Player player, Holder holder, float time, float partial, float grown,
                            boolean own, boolean inTheWay) {
        if (hidden.contains(player.getId())) {
            return;
        }
        Vec3 feet = player.getPosition(partial);
        int held = counts.getOrDefault(player.getId(), 0);
        float out = Xform.out(grown);
        for (int i = 0; i < Math.max(1, held); i++) {
            double a = time * 0.045 + i * Math.PI * 2 / Math.max(1, held);
            Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a));
            Vec3 at = feet.add(way.scale((own ? 1.7 : 1.15) * out))
                    .add(0, (own ? 0.55 : 1.05) + Math.sin(time * 0.08 + i * 1.7) * 0.14, 0);
            Vec3 right = new Vec3(-way.z, 0, way.x).scale(0.17);
            GlassArt.pane(canvas, at, right, new Vec3(0, 0.3, 0), (held == 0 ? 0.35F : own ? 0.7F : 0.95F) * grown,
                    time + i * 30, true);
        }
        if (guards.getOrDefault(player.getId(), false)) {
            Vec3 look = player.getViewVector(partial);
            Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(look).normalize();
            Vec3 at = player.getEyePosition(partial).add(look.scale(own ? 1.4 : 0.9)).add(0, -0.2, 0);
            GlassArt.pane(canvas, at, right.scale(own ? 0.55 : 0.6), up.scale(own ? 0.65 : 0.8), own ? 0.55F : 0.85F,
                    time, true);
        }
    }

    @Override
    protected void formHud(GuiGraphics graphics, LocalPlayer player, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (Cutscene.filming()) {
            return;
        }
        cracks(graphics, partial);
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        int held = status(2);
        float since = sinceStatus(partial);
        int left = w / 2 - HallOfGlass.REFLECTIONS * 6;
        for (int i = 0; i < HallOfGlass.REFLECTIONS; i++) {
            diamond(graphics, left + i * 12 + 6, h - 86, i < held ? 0xFFEAF6FF : 0x50809AB8);
        }
        float hiding = status(3) - since, shatter = status(4) - since, locked = status(5) - since;
        Component note = hiding > 0 ? Component.translatable("hud.atherium.glass.hidden",
                (int) Math.ceil(hiding / 20))
                : shatter > 0 ? Component.translatable("hud.atherium.glass.shatter", (int) Math.ceil(shatter / 20))
                : locked > 0 ? Component.translatable("hud.atherium.glass.fumbled") : null;
        if (note != null) {
            graphics.drawCenteredString(mc.font, note, w / 2, h - 100, locked > 0 && hiding <= 0 ? 0xFF9090 : BLUE);
        }
        if (hiding > 0) {
            graphics.fill(0, 0, w, h, 0x60000408);
        }
    }

    private void cracks(GuiGraphics graphics, float partial) {
        float now = SpellClock.time(partial);
        float since = now - crackAt, after = now - brokenAt;
        boolean breaking = after >= 0 && after < 12;
        if (!(since >= 0 && since < 20) && !breaking) {
            return;
        }
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        float grown = breaking ? 1 : Xform.out(Math.min(1, since / 6));
        float alpha = breaking ? 1 - after / 12 : 1;
        Random random = new Random(9);
        var pose = graphics.pose();
        for (int ray = 0; ray < 16; ray++) {
            float x = w * 0.47F, y = h * 0.42F;
            double angle = ray * Math.PI * 2 / 16 + random.nextDouble() * 0.3;
            float reach = w * 0.75F * grown, gone = 0;
            while (gone < reach) {
                float length = 14 + random.nextFloat() * 30;
                double bent = angle + (random.nextDouble() - 0.5) * 0.7;
                pose.pushPose();
                pose.translate(x, y + (breaking ? after * after * (ray % 4) * 0.4F : 0), 0);
                pose.mulPose(Axis.ZP.rotation((float) bent));
                graphics.fill(0, -1, (int) length + 1, 1, (int) (alpha * 200) << 24 | 0xF0FAFF);
                graphics.fill(0, 1, (int) length, 2, (int) (alpha * 110) << 24 | 0x102030);
                pose.popPose();
                x += (float) Math.cos(bent) * length;
                y += (float) Math.sin(bent) * length;
                gone += length;
            }
        }
    }

    private abstract static class Once implements Effect {
        final float start = SpellClock.now();
        float length;

        Once(float length) {
            this.length = length;
        }

        @Override
        public boolean finished(float time) {
            return time - start > length;
        }
    }

    private static final class Path extends Once {
        private final List<Vec3> points;
        private final int kind;

        Path(List<Vec3> points, int kind) {
            super(points.size() * 2 + 8);
            this.points = points;
            this.kind = kind;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start;
            for (int i = 0; i + 1 < points.size(); i++) {
                float t = age / 2 - i;
                if (t <= 0) {
                    break;
                }
                Vec3 a = points.get(i), b = points.get(i + 1);
                Vec3 head = a.lerp(b, Math.min(1, t));
                float fade = Math.max(0, 1 - Math.max(0, t - 1) / 3);
                canvas.beam(a, head, 0.05F, Canvas.colour(kind == 2 ? 0xFFE8FF : BLUE, fade * 0.7F));
                if (t < 1) {
                    Vec3 way = b.subtract(a).normalize();
                    GlassArt.splinter(canvas, head, way, kind == 2 ? 1.3F : 0.7F, 1);
                    canvas.sprite(head, kind == 2 ? 1 : 0.5F, Canvas.colour(SILVER, 0.6F));
                } else if (fade > 0.5F && i + 1 < points.size() - 1) {
                    canvas.sprite(b, 0.9F * fade, Canvas.colour(0xFFFFFF, fade - 0.5F));
                }
            }
        }
    }

    private static final class Fan extends Once {
        private final Vec3 from;
        private final List<Vec3> ends;

        Fan(Vec3 from, List<Vec3> ends) {
            super(16);
            this.from = from;
            this.ends = ends;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start;
            boolean back = age > 8;
            float k = back ? 1 - Xform.in((age - 8) / 8) : Xform.out(age / 8);
            Vec3 start = from.add(0, -0.4, 0);
            for (int i = 0; i < ends.size(); i++) {
                Vec3 end = ends.get(i);
                Vec3 side = end.subtract(start).cross(new Vec3(0, 1, 0)).normalize();
                Vec3 at = start.lerp(end, k).add(side.scale(back ? Math.sin(k * Math.PI) * (i - 2) * 0.8 : 0));
                Vec3 way = end.subtract(start).normalize().scale(back ? -1 : 1);
                GlassArt.splinter(canvas, at, way, 0.8F, 1);
            }
        }
    }

    private static final class Standing extends Once {
        private final Vec3 at;
        private final float yaw;
        private float dropped = -1;

        Standing(Vec3 at, float yaw, int ticks) {
            super(ticks + 10);
            this.at = at;
            this.yaw = yaw;
        }

        void drop() {
            if (dropped < 0) {
                dropped = SpellClock.now();
                length = dropped - start + 6;
            }
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float grown = Xform.out(Math.min(1, (time - start) / 5));
            float fade = dropped < 0 ? 1 : Math.max(0, 1 - (time - dropped) / 6);
            GlassArt.standing(canvas, at.add(0, 0.05, 0), yaw, 1.5F, 2.4F * grown, 0.95F * fade, time);
        }
    }

    private static final class Burst extends Once {
        private final Vec3 at;
        private final float reach;
        private final Vec3[] ways;

        Burst(Vec3 at, float reach, int pieces, int heavy) {
            super(14);
            this.at = at;
            this.reach = reach;
            Random random = new Random(Double.doubleToLongBits(at.x + at.y + at.z));
            ways = new Vec3[pieces];
            for (int i = 0; i < pieces; i++) {
                ways[i] = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.6, random.nextGaussian())
                        .normalize().scale(0.5 + random.nextDouble() * 0.6);
            }
            var level = Minecraft.getInstance().level;
            for (int i = 0; i < heavy * 10; i++) {
                level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()),
                        at.x, at.y, at.z, random.nextGaussian(), random.nextDouble(), random.nextGaussian());
            }
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start;
            float out = Xform.out(age / 14), fade = 1 - age / 14;
            for (int i = 0; i < ways.length; i++) {
                Vec3 p = at.add(ways[i].scale(reach * out)).add(0, -0.004 * age * age, 0);
                GlassArt.splinter(canvas, p, ways[i].normalize(), 0.45F, fade);
            }
            canvas.sprite(at, reach * 0.8F * (1 - out), Canvas.colour(0xFFFFFF, fade * 0.8F));
        }
    }

    private static final class Step extends Once {
        private final Vec3 at;

        Step(Vec3 at) {
            super(12);
            this.at = at;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start;
            float fade = 1 - age / 12;
            float half = 0.7F + age * 0.03F;
            GlassArt.pane(canvas, at.add(0, -0.05 - age * 0.02, 0), new Vec3(half, 0, 0), new Vec3(0, 0, -half), fade,
                    time, true);
        }
    }

    private static final class Reflected extends Once {
        private final int image, original;

        Reflected(int image, int original, int ticks) {
            super(ticks);
            this.image = image;
            this.original = original;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            var level = Minecraft.getInstance().level;
            Entity copy = level.getEntity(image), real = level.getEntity(original);
            if (copy == null) {
                return;
            }
            Vec3 at = copy.getPosition(partial).add(0, copy.getBbHeight() / 2, 0);
            float born = Math.min(1, (time - start) / 12);
            if (born < 1) {
                GlassArt.standing(canvas, copy.getPosition(partial), copy.getYRot(), 1.6F, 2.6F, 1 - born, time);
            }
            for (int i = 0; i < 4; i++) {
                double a = time * 0.1 + i * Math.PI / 2;
                Vec3 p = at.add(Math.cos(a) * copy.getBbWidth(), Math.sin(time * 0.07 + i) * copy.getBbHeight() / 2,
                        Math.sin(a) * copy.getBbWidth());
                canvas.sprite(p, 0.25F, Canvas.colour(SILVER, 0.8F));
            }
            if (real != null) {
                canvas.beam(at, real.getPosition(partial).add(0, real.getBbHeight() / 2, 0),
                        0.025F + 0.012F * (float) Math.sin(time * 0.3), Canvas.colour(BLUE, 0.45F));
            }
        }
    }

    private static final class Ring extends Once {
        private static final int MIRRORS = 24;
        private final Vec3 centre;
        private float brokeAt = -1;

        Ring(Vec3 centre) {
            super(HallOfGlass.CUTSCENE + HallOfGlass.SHATTER_TIME + 40);
            this.centre = centre;
        }

        void shatter() {
            if (brokeAt < 0) {
                brokeAt = SpellClock.now();
                length = brokeAt - start + 30;
            }
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            var level = Minecraft.getInstance().level;
            float age = time - start;
            float broke = brokeAt < 0 ? -1 : time - brokeAt;
            float fade = broke < 0 ? 1 : Math.max(0, 1 - broke / 30);
            float radius = (float) HallOfGlass.SHATTER_RADIUS;
            for (int i = 0; i < MIRRORS; i++) {
                double a = i * Math.PI * 2 / MIRRORS;
                float rise = Xform.out(Xform.ramp(age, 8 + i % 6 * 3, 30 + i % 6 * 3));
                if (rise <= 0) {
                    continue;
                }
                Vec3 foot = centre.add(Math.cos(a) * radius, 0, Math.sin(a) * radius);
                float height = (6 + (i % 3) * 1.5F) * rise;
                float yaw = (float) Math.toDegrees(a) + 90;
                if (broke < 0) {
                    GlassArt.standing(canvas, foot, yaw, 3.4F, height, 0.9F, time + i * 11);
                } else {
                    Random random = new Random(i * 31L);
                    for (int k = 0; k < 10; k++) {
                        Vec3 p = foot.add(random.nextGaussian(), random.nextDouble() * height - broke * broke * 0.02,
                                random.nextGaussian());
                        Vec3 way = centre.subtract(foot).normalize().scale(broke * 0.15);
                        GlassArt.splinter(canvas, p.add(way), new Vec3(random.nextGaussian(), -1,
                                random.nextGaussian()).normalize(), 0.9F, fade);
                    }
                }
            }
            float floor = Xform.ramp(age, 6, 30) * fade;
            canvas.projectedSeal(level, Canvas.CIRCLE_OUTER, centre, radius * Xform.out(Xform.ramp(age, 6, 36)),
                    time * 0.004F, 0x305080, SILVER, 0.55F * floor);
            canvas.groundRing(level, centre, radius, 0.5F, 1.2F, BLUE, 0.8F * floor);
            canvas.wash(0x8CB8F0, 0.14F * floor);
        }
    }
}
