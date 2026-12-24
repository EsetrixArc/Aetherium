package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ClientConfig;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;

/**
 * Takes the camera along a {@link Script} and gives it back: third person, black bars, no HUD, no
 * controls, sneak to skip. It starts and ends in the player's own eyes, keeps out of hills and trees, and
 * glides between shots.
 */
public final class Cutscene {
    public static final ResourceLocation LAYER = Atherium.id("spell_scene");

    /** A point on the camera's path: where it is, what it looks at, and whether it is jumped to. */
    private record Key(float at, Vec3 from, Vec3 look, boolean cut) {}

    /** The shots of one cutscene, placed relative to the way it faces. */
    public static final class Script {
        private final Vec3 ahead, right;
        private final List<Key> keys = new ArrayList<>();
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

        /** Names the move in large letters for two seconds from tick {@code at}. */
        public Script title(float at, Component title, int rgb) {
            this.titleAt = at;
            this.title = title;
            this.titleColour = rgb;
            return this;
        }

        /** The way it faces, level. */
        public Vec3 ahead() {
            return ahead;
        }

        /**
         * By tick {@code at} the camera is {@code forward}, {@code side} (rightwards) and {@code up} from
         * {@code base}, looking at {@code look}. Give shots in order of time.
         */
        public Script shot(float at, Vec3 base, double forward, double side, double up, Vec3 look) {
            return key(at, base, forward, side, up, look, false);
        }

        /**
         * The same, but the camera holds where it was until tick {@code at} and then jumps here: for going
         * through a wall, or from one side of the scene to the other. Follow it with a {@link #shot} to move.
         */
        public Script cut(float at, Vec3 base, double forward, double side, double up, Vec3 look) {
            return key(at, base, forward, side, up, look, true);
        }

        private Script key(float at, Vec3 base, double forward, double side, double up, Vec3 look, boolean cut) {
            keys.add(new Key(at, base.add(ahead.scale(forward)).add(right.scale(side)).add(0, up, 0), look, cut));
            return this;
        }
    }

    private static final List<Key> KEYS = new ArrayList<>();
    private static Script playing;
    private static boolean filming;
    private static float start, length;
    private static int caster;
    private static CameraType cameraBefore;
    private static Vec3 position, target;
    private static int shown;
    private static long lastFrame;

    /**
     * Plays the script, if the cue says this player is to see it and their config lets them. Does nothing
     * otherwise, so call it for every scene cue.
     */
    public static void play(Cue cue, Script script, float ticks) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!cue.camera() || !ClientConfig.CUTSCENES.get() || player == null || !player.isAlive()) {
            return;
        }
        // Your own cutscene is never interrupted by someone else's.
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
        lastFrame = System.nanoTime();
        position = null;
        if (mc.screen != null) {
            mc.setScreen(null);
        }
        KEYS.clear();
        playing = script;
        Vec3 eye = player.getEyePosition();
        Vec3 view = player.getViewVector(1);
        KEYS.add(new Key(0, eye.subtract(view.scale(0.8)), eye.add(view.scale(6)), false));
        shown = 0;
        KEYS.addAll(script.keys);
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
            Minecraft.getInstance().options.setCameraType(cameraBefore);
        }
    }

    static void clear() {
        stop();
    }

    /** Where the camera is this frame, or null to leave the game's own. Called from the camera mixin. */
    public static CameraView view(float partial) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!filming || player == null || mc.level == null) {
            return null;
        }
        float age = Math.min(SpellClock.time(partial) - start, length);
        // The path ends back in the player's own eyes, wherever those are by then.
        Vec3 eye = player.getEyePosition(partial), view = player.getViewVector(partial);
        Key home = new Key(length, eye.subtract(view.scale(0.3)), eye.add(view.scale(6)), false);
        int i = 0;
        while (i < KEYS.size() - 1 && KEYS.get(i + 1).at <= age) {
            i++;
        }
        Key k1 = KEYS.get(i);
        Key next = i + 1 < KEYS.size() ? KEYS.get(i + 1) : home;
        // Nothing on the far side of a cut may pull on the path.
        Key k2 = next.cut ? k1 : next;
        Key k0 = i > 0 && !k1.cut ? KEYS.get(i - 1) : k1;
        Key after = i + 2 < KEYS.size() ? KEYS.get(i + 2) : home;
        Key k3 = next.cut || after.cut ? k2 : after;
        float t = Mth.clamp((age - k1.at) / Math.max(1, next.at - k1.at), 0, 1);
        if (i != shown) {
            shown = i;
            if (k1.cut) {
                position = null;
            }
        }
        Vec3 from = spline(k0.from, k1.from, k2.from, k3.from, t);
        Vec3 look = spline(k0.look, k1.look, k2.look, k3.look, t);

        from = outOfScenery(mc, from, look);
        long now = System.nanoTime();
        double dt = Math.min(0.1, (now - lastFrame) / 1e9);
        lastFrame = now;
        // A little weight, so that dodging scenery never jumps.
        double follow = position == null || age > length - 4 ? 1 : 1 - Math.exp(-dt * 11);
        position = position == null ? from : position.lerp(from, follow);
        target = position == from || target == null ? look : target.lerp(look, follow);
        return CameraView.looking(position, target);
    }

    /** Lifts the camera out of hills and canopies, or failing that draws it in. */
    private static Vec3 outOfScenery(Minecraft mc, Vec3 from, Vec3 look) {
        for (int lift = 0; lift <= 12; lift += 3) {
            Vec3 at = from.add(0, lift, 0);
            if (mc.level.getBlockState(BlockPos.containing(at)).getCollisionShape(mc.level, BlockPos.containing(at))
                    .isEmpty() && hit(mc, look, at) == null) {
                return at;
            }
        }
        Vec3 blocked = hit(mc, look, from);
        return blocked == null ? from : blocked.add(look.subtract(from).normalize().scale(0.4));
    }

    private static Vec3 hit(Minecraft mc, Vec3 look, Vec3 from) {
        // Start a little way out: what is being looked at is often on the ground itself.
        Vec3 start = look.add(from.subtract(look).normalize().scale(Math.min(2.5, look.distanceTo(from) / 2)));
        var result = mc.level.clip(new ClipContext(start, from, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                mc.player));
        return result.getType() == HitResult.Type.MISS ? null : result.getLocation();
    }

    private static Vec3 spline(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, float t) {
        return new Vec3(Mth.catmullrom(t, (float) (p0.x - p1.x), 0, (float) (p2.x - p1.x), (float) (p3.x - p1.x)) + p1.x,
                Mth.catmullrom(t, (float) (p0.y - p1.y), 0, (float) (p2.y - p1.y), (float) (p3.y - p1.y)) + p1.y,
                Mth.catmullrom(t, (float) (p0.z - p1.z), 0, (float) (p2.z - p1.z), (float) (p3.z - p1.z)) + p1.z);
    }

    // --- taking the controls ----------------------------------------------------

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

    static void render(GuiGraphics graphics, DeltaTracker delta) {
        ScreenFx.draw(graphics);
        if (!filming) {
            return;
        }
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        float age = SpellClock.time(delta.getGameTimeDeltaPartialTick(false)) - start;
        int bar = (int) (height / 9F * Xform.ramp(age, 0, 9) * (1 - Xform.ramp(age, length - 9, length)));
        graphics.fill(0, 0, width, bar, 0xFF000000);
        graphics.fill(0, height - bar, width, height, 0xFF000000);
        if (playing.title != null) {
            title(graphics, age - playing.titleAt);
        }
        if (bar >= height / 10) {
            var mc = Minecraft.getInstance();
            Component hint = Component.translatable("hud.atherium.spell.skip",
                    mc.options.keyShift.getTranslatedKeyMessage());
            graphics.drawString(mc.font, hint, width - mc.font.width(hint) - 8, height - bar / 2 - 4, 0x8090A0);
        }
    }

    private static void title(GuiGraphics graphics, float since) {
        float alpha = Xform.ramp(since, 0, 7) * (1 - Xform.ramp(since, 34, 46));
        if (alpha < 0.03F) {
            return;
        }
        var font = Minecraft.getInstance().font;
        float scale = 3 + 0.4F * (1 - Xform.out(since / 10));
        int colour = (int) (alpha * 255) << 24 | playing.titleColour;
        int width = font.width(playing.title);
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(graphics.guiWidth() / 2F, graphics.guiHeight() * 0.77F, 0);
        pose.scale(scale, scale, 1);
        graphics.drawString(font, playing.title, -width / 2, -4, colour);
        int rule = (int) ((width / 2F + 12) * Xform.out(since / 12));
        graphics.fill(-rule, 7, rule, 8, colour);
        pose.popPose();
    }

    private Cutscene() {}
}
