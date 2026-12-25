package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ClientConfig;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.KingScene;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

import java.util.ArrayList;
import java.util.List;

public final class Cutscene {
    public static final ResourceLocation LAYER = Atherium.id("spell_scene");
    private static final float RETURN = 10;
    private static Script playing;
    private static CameraPath path;
    private static Clearance clearance;
    private static List<Float> cuts = List.of();
    private static boolean filming;
    private static float start, length, ended = -1000;
    private static int caster;
    private static CameraType cameraBefore;
    private static float fov, roll;

    private Cutscene() {
    }

    public static void play(Cue cue, Script script, float ticks) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!cue.camera() || !ClientConfig.CUTSCENES.get() || player == null || !player.isAlive()
                || KingScene.filming()) {
            return;
        }
        if (filming && caster == player.getId() && cue.caster() != player.getId()) {
            return;
        }
        if (!filming) {
            cameraBefore = mc.options.getCameraType();
        }
        filming = true;
        caster = cue.caster();
        start = SpellClock.now();
        length = ticks;
        if (mc.screen != null) {
            mc.setScreen(null);
        }
        playing = script;
        Vec3 eye = player.getEyePosition();
        Vec3 view = player.getViewVector(1);
        List<CameraPath.Key> keys = new ArrayList<>();
        keys.add(new CameraPath.Key(0, eye.subtract(view.scale(0.8)), eye.add(view.scale(6)), 0, 0, false));
        keys.addAll(script.keys);
        fov = mc.options.fov().get();
        path = new CameraPath(keys, fov);
        cuts = path.cuts();
        clearance = Clearance.measure(mc, path, ticks);
    }

    public static boolean filming() {
        return filming;
    }

    static void tick(Minecraft mc) {
        if (!filming || mc.player == null) {
            return;
        }
        float age = SpellClock.now() - start;
        boolean skip = age > 12 && mc.options.keyShift.isDown() && mc.screen == null;
        if (!mc.player.isAlive() || skip || age > length) {
            stop();
        } else {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }

    private static void stop() {
        if (filming) {
            filming = false;
            ended = SpellClock.now();
            Minecraft.getInstance().options.setCameraType(cameraBefore);
        }
    }

    static void clear() {
        stop();
        ended = -1000;
    }

    public static CameraView view(float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (!filming || mc.player == null || mc.level == null) {
            return null;
        }
        float age = Mth.clamp(SpellClock.time(partial) - start, 0, length);
        CameraPath.Pose pose = path.at(age);
        fov = pose.fov();
        roll = pose.roll();
        return CameraView.looking(clearance.clear(pose, age), pose.look());
    }

    static void lockMouse(CalculatePlayerTurnEvent event) {
        if (filming) {
            event.setMouseSensitivity(-1.0 / 3);
            event.setCinematicCameraEnabled(false);
        }
    }

    static void hideHud(RenderGuiLayerEvent.Pre event) {
        if (filming && !event.getName().equals(LAYER)) {
            event.setCanceled(true);
        }
    }

    static void ignoreClicks(InputEvent.InteractionKeyMappingTriggered event) {
        if (filming) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    static void lens(ViewportEvent.ComputeFov event) {
        if (filming && event.usedConfiguredFov()) {
            event.setFOV(fov);
        }
    }

    static void tilt(ViewportEvent.ComputeCameraAngles event) {
        if (filming) {
            event.setRoll(event.getRoll() + roll);
        }
    }

    static void render(GuiGraphics graphics, DeltaTracker delta) {
        ScreenFx.draw(graphics);
        float now = SpellClock.time(delta.getGameTimeDeltaPartialTick(false));
        if (!filming) {
            Cinema.dip(graphics, 0.95F * (1 - Xform.ramp(now - ended, 0, RETURN)));
            return;
        }
        float age = now - start;
        float open = Xform.ramp(age, 0, 14) * (1 - Xform.ramp(age, length - 8, length));
        Cinema.vignette(graphics, open);
        float dark = 0.95F * Xform.ramp(age, length - 7, length);
        for (float cut : cuts) {
            dark = Math.max(dark, 0.7F * (1 - Math.min(1, Math.abs(age - cut) / 3.5F)));
        }
        Cinema.dip(graphics, dark);
        int bar = Cinema.bars(graphics, open);
        if (playing.title != null) {
            Cinema.title(graphics, playing.title, playing.titleColour, age - playing.titleAt);
        }
        if (bar >= graphics.guiHeight() / 10 && age > 20) {
            var mc = Minecraft.getInstance();
            Component hint = Component.translatable("hud.atherium.spell.skip",
                    mc.options.keyShift.getTranslatedKeyMessage());
            graphics.drawString(mc.font, hint, graphics.guiWidth() - mc.font.width(hint) - 8,
                    graphics.guiHeight() - bar / 2 - 4, 0x8090A0);
        }
    }

    public static final class Script {
        private final Vec3 ahead, right;
        private final List<CameraPath.Key> keys = new ArrayList<>();
        private Component title;
        private float titleAt;
        private int titleColour;

        public Script(Vec3 facing) {
            ahead = facing.multiply(1, 0, 1).normalize();
            right = new Vec3(-ahead.z, 0, ahead.x);
        }

        public static Script facing(float yaw) {
            return new Script(Vec3.directionFromRotation(0, yaw));
        }

        public Script title(float at, Component title, int rgb) {
            this.titleAt = at;
            this.title = title;
            this.titleColour = rgb;
            return this;
        }

        public Vec3 ahead() {
            return ahead;
        }

        public Script shot(float at, Vec3 base, double forward, double side, double up, Vec3 look) {
            return key(at, base, forward, side, up, look, false);
        }

        public Script cut(float at, Vec3 base, double forward, double side, double up, Vec3 look) {
            return key(at, base, forward, side, up, look, true);
        }

        public Script lens(float degrees) {
            keys.set(keys.size() - 1, keys.getLast().lens(degrees));
            return this;
        }

        public Script tilt(float degrees) {
            keys.set(keys.size() - 1, keys.getLast().tilt(degrees));
            return this;
        }

        private Script key(float at, Vec3 base, double forward, double side, double up, Vec3 look, boolean cut) {
            Vec3 from = base.add(ahead.scale(forward)).add(right.scale(side)).add(0, up, 0);
            keys.add(new CameraPath.Key(at, from, look, 0, 0, cut));
            return this;
        }
    }

    private record Clearance(float[] lift, float[] keep) {
        private static final int EVERY = 2, AHEAD = 8, SMOOTH = 4;

        static Clearance measure(Minecraft mc, CameraPath path, float ticks) {
            int n = (int) Math.ceil(ticks / EVERY) + 1;
            float[] lift = new float[n], keep = new float[n];
            int previous = 0;
            for (int i = 0; i < n; i++) {
                CameraPath.Pose pose = path.at(i * EVERY);
                keep[i] = 1;
                Integer rise = null;
                if (previous > 0 && open(mc, pose.from().add(0, previous, 0), pose.look())
                        && !open(mc, pose.from().add(0, previous - 1, 0), pose.look())) {
                    rise = previous;
                }
                for (int up = 0; rise == null && up <= 12; up++) {
                    if (open(mc, pose.from().add(0, up, 0), pose.look())) {
                        rise = up;
                    }
                }
                if (rise == null) {
                    rise = 0;
                    Vec3 blocked = CameraView.blocked(mc, pose.look(), pose.from());
                    if (blocked != null) {
                        double whole = Math.max(0.1, pose.look().distanceTo(pose.from()));
                        keep[i] = (float) Mth.clamp((pose.look().distanceTo(blocked) - 0.5) / whole, 0.1, 1);
                    }
                }
                previous = rise;
                lift[i] = rise;
            }
            return new Clearance(smooth(lift, true), smooth(keep, false));
        }

        private static boolean open(Minecraft mc, Vec3 from, Vec3 look) {
            var pos = BlockPos.containing(from);
            return mc.level.getBlockState(pos).getCollisionShape(mc.level, pos).isEmpty()
                    && CameraView.blocked(mc, look, from) == null;
        }

        private static float[] smooth(float[] in, boolean highest) {
            int n = in.length;
            float[] spread = new float[n];
            for (int i = 0; i < n; i++) {
                float best = in[i];
                for (int j = Math.max(0, i - AHEAD); j <= Math.min(n - 1, i + AHEAD); j++) {
                    best = highest ? Math.max(best, in[j]) : Math.min(best, in[j]);
                }
                spread[i] = best;
            }
            for (int pass = 0; pass < AHEAD / SMOOTH; pass++) {
                float[] next = new float[n];
                for (int i = 0; i < n; i++) {
                    float sum = 0;
                    for (int j = i - SMOOTH; j <= i + SMOOTH; j++) {
                        sum += spread[Mth.clamp(j, 0, n - 1)];
                    }
                    next[i] = sum / (2 * SMOOTH + 1);
                }
                spread = next;
            }
            return spread;
        }

        Vec3 clear(CameraPath.Pose pose, float age) {
            float at = age / EVERY;
            int i = Mth.clamp((int) at, 0, lift.length - 1), j = Math.min(i + 1, lift.length - 1);
            float t = Mth.clamp(at - i, 0, 1);
            float in = Xform.ramp(age, 0, 14);
            float near = Mth.lerp(in, 1, Mth.lerp(t, keep[i], keep[j]));
            return pose.look().add(pose.from().subtract(pose.look()).scale(near))
                    .add(0, Mth.lerp(t, lift[i], lift[j]) * in, 0);
        }
    }
}
