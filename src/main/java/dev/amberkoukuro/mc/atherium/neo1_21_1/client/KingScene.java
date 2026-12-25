package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.CameraView;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Cinema;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Arena;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Creature;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.CreatureType;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.KingEncounter;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.*;

public final class KingScene {
    static final ResourceLocation LAYER = Atherium.id("king_scene");

    private static Creature king;
    private static KingEncounter.Stage scene = KingEncounter.Stage.NONE;
    private static boolean warning;
    private static int warned;
    private static boolean filming;
    private static CameraType cameraBefore;
    private static Vec3 position = Vec3.ZERO, look = Vec3.ZERO;
    private static Vec3 drift = Vec3.ZERO, lookDrift = Vec3.ZERO;
    private static long lastFrame;
    private static double release;
    private static float lens, open;
    private static double killSide;
    private static float pace;

    private KingScene() {
    }

    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        scene = KingEncounter.Stage.NONE;
        warning = false;
        king = null;
        if (mc.level == null || player == null) {
            stopFilming(mc);
            return;
        }
        for (var entity : mc.level.entitiesForRendering()) {
            if (entity instanceof Creature c && c.creature() == CreatureType.HOLLOW_KING && c.isAlive()
                    && c.stage() != KingEncounter.Stage.NONE
                    && (king == null || c.distanceToSqr(player) < king.distanceToSqr(player))) {
                king = c;
            }
        }
        if (king != null && player.isAlive() && !player.isSpectator()) {
            Arena arena = king.arena();
            if (king.stage() == KingEncounter.Stage.DORMANT) {
                warning = arena.warns(player.position());
            }
            if (king.stage() == KingEncounter.Stage.FIGHT) {
                arena.push(player);
            }
            if (king.focus() == player.getId() && king.stage() != KingEncounter.Stage.FIGHT) {
                scene = king.stage() == KingEncounter.Stage.DORMANT ? KingEncounter.Stage.NONE : king.stage();
            }
        }
        warned = warning ? warned + 1 : 0;
        film(mc, player);
    }

    private static void film(Minecraft mc, LocalPlayer player) {
        boolean shooting = scene != KingEncounter.Stage.NONE && king != null;
        if (shooting && !filming) {
            filming = true;
            cameraBefore = mc.options.getCameraType();
            position = player.getEyePosition();
            look = position.add(player.getViewVector(1).scale(4));
            drift = lookDrift = Vec3.ZERO;
            lens = mc.options.fov().get();
            open = 0;
            killSide = 0;
            lastFrame = System.nanoTime();
        }
        if (filming) {
            if (!player.isAlive()) {
                stopFilming(mc);
            } else {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
        }
    }

    private static void stopFilming(Minecraft mc) {
        if (filming) {
            filming = false;
            release = 0;
            mc.options.setCameraType(cameraBefore);
        }
    }

    public static CameraView view(float partial) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!filming || player == null) {
            return null;
        }
        long now = System.nanoTime();
        double dt = Math.min(0.1, (now - lastFrame) / 1e9);
        lastFrame = now;
        float base = mc.options.fov().get();
        if (scene == KingEncounter.Stage.NONE || king == null) {
            release += dt;
            open = Math.max(0, open - (float) dt / 0.5F);
            Vec3 eyes = player.getEyePosition(partial);
            follow(eyes, eyes.add(player.getViewVector(partial).scale(4)), 5 + release * 9, dt);
            lens += (base - lens) * (float) (1 - Math.exp(-dt * 6));
            if (position.distanceTo(eyes) < 0.2 && release > 0.4 || release > 2) {
                stopFilming(mc);
                return null;
            }
            return CameraView.looking(position, look);
        }
        open = Math.min(1, open + (float) dt / 0.8F);
        float wanted = base;
        release = 0;
        Arena arena = king.arena();
        Vec3 me = player.getPosition(partial);
        Vec3 him = king.getPosition(partial);
        Vec3 from;
        Vec3 at;
        if (scene == KingEncounter.Stage.RISING) {
            double t = ease((king.stageAge + partial) / KingEncounter.RISE_TICKS);
            double z = arena.local(me).z;
            from = arena.at(Mth.lerp(t, 3.4, 2.0), KingEncounter.pathHeight(z) + Mth.lerp(t, 3.3, 2.7),
                    Mth.clamp(z - Mth.lerp(t, 4.2, 2.8), 21.5, 29));
            at = arena.at(0, Mth.lerp(t, 6.3, 7.0), Arena.THRONE_Z);
            wanted = (float) Mth.lerp(t, 74, 46);
        } else if (scene == KingEncounter.Stage.EXECUTION) {
            Vec3 middle = me.add(him).scale(0.5);
            Vec3 between = him.subtract(me).multiply(1, 0, 1);
            between = between.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : between.normalize();
            Vec3 side = new Vec3(-between.z, 0, between.x);
            if (killSide == 0) {
                killSide = arena.radius(middle.add(side)) > arena.radius(middle.subtract(side)) ? -1 : 1;
            }
            double t = ease((king.stageAge + partial) / KingEncounter.KILL_TICK);
            from = middle.add(side.scale(killSide * (4.4 - 1.2 * t))).add(0, 2.4 - 1.4 * t, 0);
            at = middle.add(0, 1.3 + 0.5 * t, 0);
            wanted = (float) Mth.lerp(t, 62, 44);
        } else {
            double mine = arena.local(me).z, his = arena.local(him).z;
            double behind = Math.min(mine + 4.8, 35.5);
            from = arena.at(1.7, Math.max(KingEncounter.pathHeight(mine), KingEncounter.pathHeight(behind)) + 3.4,
                    behind);
            at = arena.at(0, KingEncounter.pathHeight(his) + 2.0, his);
        }
        var hit = mc.level.clip(new ClipContext(at, from, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.MISS) {
            from = hit.getLocation().add(at.subtract(from).normalize().scale(0.3));
        }
        follow(from, at, 4.2, dt);
        lens += (wanted - lens) * (float) (1 - Math.exp(-dt * 2.5));
        return CameraView.looking(position, look);
    }

    private static void follow(Vec3 from, Vec3 at, double stiffness, double dt) {
        int steps = Math.max(1, (int) Math.ceil(dt * 90));
        double h = dt / steps, k = stiffness * stiffness, damping = 2 * stiffness;
        for (int i = 0; i < steps; i++) {
            drift = drift.add(from.subtract(position).scale(k).subtract(drift.scale(damping)).scale(h));
            position = position.add(drift.scale(h));
            lookDrift = lookDrift.add(at.subtract(look).scale(k).subtract(lookDrift.scale(damping)).scale(h));
            look = look.add(lookDrift.scale(h));
        }
    }

    public static void lensOf(ViewportEvent.ComputeFov event) {
        if (filming && event.usedConfiguredFov()) {
            event.setFOV(lens);
        }
    }

    public static boolean filming() {
        return filming;
    }

    public static void lockMouse(CalculatePlayerTurnEvent event) {
        if (filming) {
            event.setMouseSensitivity(-1.0 / 3);
            event.setCinematicCameraEnabled(false);
        }
    }

    private static double ease(double t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    public static void input(MovementInputUpdateEvent event) {
        if (scene == KingEncounter.Stage.NONE || king == null
                || !(event.getEntity() instanceof LocalPlayer player)) {
            return;
        }
        boolean walk = false;
        float stride = 0;
        if (scene == KingEncounter.Stage.WALKING) {
            Arena arena = king.arena();
            Vec3 me = arena.local(player.position());
            double goal = Math.max(4.5, arena.local(king.position()).z + 4.5);
            float needed = (float) Mth.clamp((me.z - goal) * 0.45, 0, 1);
            pace += (needed - pace) * 0.2F;
            stride = pace < 0.03F ? 0 : pace;
            walk = stride > 0;
            player.getAbilities().flying = false;
            Vec3 towards = walk ? arena.at(0, me.y, Math.max(goal, me.z - 2)) : king.position();
            Vec3 heading = towards.subtract(player.position());
            float yaw = (float) (Mth.atan2(heading.z, heading.x) * Mth.RAD_TO_DEG) - 90;
            player.setYRot(Mth.approachDegrees(player.getYRot(), yaw, 9));
            Vec3 face = king.position().add(0, 2.2, 0).subtract(player.getEyePosition());
            float pitch = (float) -(Mth.atan2(face.y, face.horizontalDistance()) * Mth.RAD_TO_DEG);
            player.setXRot(Mth.approach(player.getXRot(), Mth.clamp(pitch, -30, 40), 4));
            player.setSprinting(false);
        }
        var input = event.getInput();
        input.forwardImpulse = stride;
        input.leftImpulse = 0;
        input.up = walk;
        input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
    }

    public static void hideHud(RenderGuiLayerEvent.Pre event) {
        if (scene != KingEncounter.Stage.NONE && !event.getName().equals(LAYER)) {
            event.setCanceled(true);
        }
    }

    public static void ignoreClicks(InputEvent.InteractionKeyMappingTriggered event) {
        if (scene != KingEncounter.Stage.NONE) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    static void render(GuiGraphics graphics, DeltaTracker delta) {
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        if (warning) {
            float pulse = 0.75F + 0.25F * Mth.sin(warned * 0.15F);
            float fade = Math.min(1, warned / 10F) * pulse;
            int steps = 24, band = Math.max(2, height / 90);
            for (int i = 0; i < steps; i++) {
                int alpha = (int) (110 * fade * (1 - i / (float) steps) * (1 - i / (float) steps));
                int colour = alpha << 24 | 0xA00000;
                int a = i * band, b = a + band;
                graphics.fill(a, a, width - a, b, colour);
                graphics.fill(a, height - b, width - a, height - a, colour);
                graphics.fill(a, b, b, height - b, colour);
                graphics.fill(width - b, b, width - a, height - b, colour);
            }
            var font = Minecraft.getInstance().font;
            graphics.pose().pushPose();
            graphics.pose().translate(width / 2F, height / 2F - 24, 0);
            graphics.pose().scale(2, 2, 1);
            graphics.drawCenteredString(font, Component.translatable("hud.atherium.turn_back"), 0, 0, 0xFFFF5050);
            graphics.pose().popPose();
        }
        if (!filming) {
            return;
        }
        Cinema.vignette(graphics, open);
        Cinema.bars(graphics, open);
        if (scene == KingEncounter.Stage.NONE || king == null) {
            return;
        }
        if (scene == KingEncounter.Stage.RISING) {
            Cinema.title(graphics, Component.translatable("entity.atherium.hollow_king"), 0xE8DCC0,
                    king.stageAge + delta.getGameTimeDeltaPartialTick(false) - 14);
        }
        if (scene == KingEncounter.Stage.EXECUTION && king.stageAge >= KingEncounter.STRIKE_TICK) {
            float since = king.stageAge - KingEncounter.STRIKE_TICK + delta.getGameTimeDeltaPartialTick(false);
            int red = (int) (200 * Math.max(0, 1 - since / 12));
            int black = (int) (255 * Mth.clamp((since - 6) / 16, 0, 1));
            graphics.fill(0, 0, width, height, red << 24 | 0x800000);
            graphics.fill(0, 0, width, height, black << 24);
        }
    }
}
