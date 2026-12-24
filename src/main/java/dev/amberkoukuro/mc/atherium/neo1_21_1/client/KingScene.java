package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.CameraView;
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
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;

/**
 * The Hollow King's encounter as the challenger sees it: the warning, the cutscene camera, the walk
 * behind him, the ward's shove and the execution. All of it follows the King's synced stage.
 */
public final class KingScene {
    static final ResourceLocation LAYER = Atherium.id("king_scene");

    private static Creature king;
    /** The stage of a cutscene about this player, or NONE. */
    private static KingEncounter.Stage scene = KingEncounter.Stage.NONE;
    private static boolean warning;
    private static int warned;
    private static boolean filming;
    private static CameraType cameraBefore;
    private static Vec3 position = Vec3.ZERO, look = Vec3.ZERO;
    private static long lastFrame;
    private static double release;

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

    /** Holds the game in third person while the cutscene camera has the view. */
    private static void film(Minecraft mc, LocalPlayer player) {
        boolean shooting = scene != KingEncounter.Stage.NONE && king != null;
        if (shooting && !filming) {
            filming = true;
            cameraBefore = mc.options.getCameraType();
            // Start from the player's own eyes, so the first move is a glide and not a cut.
            position = player.getEyePosition();
            look = position.add(player.getViewVector(1).scale(4));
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

    /** Where the camera is this frame, or null to leave the game's own. Called from the camera mixin. */
    public static CameraView view(float partial) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!filming || player == null) {
            return null;
        }
        long now = System.nanoTime();
        double dt = Math.min(0.1, (now - lastFrame) / 1e9);
        lastFrame = now;
        if (scene == KingEncounter.Stage.NONE || king == null) {
            // Glide back into the player's eyes, then hand the camera back.
            release += dt / 0.8;
            Vec3 eyes = player.getEyePosition(partial);
            double k = ease(release);
            if (release >= 0.92) {
                stopFilming(mc);
                return null;
            }
            return CameraView.looking(position.lerp(eyes, k), look.lerp(eyes.add(player.getViewVector(partial).scale(4)), k));
        }
        release = 0;
        Arena arena = king.arena();
        Vec3 me = player.getPosition(partial);
        Vec3 him = king.getPosition(partial);
        Vec3 from;
        Vec3 at;
        if (scene == KingEncounter.Stage.RISING) {
            // Over the challenger's shoulder, creeping in as he stands.
            double t = ease((king.stageAge + partial) / KingEncounter.RISE_TICKS);
            double z = arena.local(me).z;
            from = arena.at(Mth.lerp(t, 3.4, 2.0), KingEncounter.pathHeight(z) + Mth.lerp(t, 3.3, 2.7),
                    Mth.clamp(z - Mth.lerp(t, 4.2, 2.8), 21.5, 29));
            at = arena.at(0, Mth.lerp(t, 6.3, 7.0), Arena.THRONE_Z);
        } else if (scene == KingEncounter.Stage.EXECUTION) {
            Vec3 middle = me.add(him).scale(0.5);
            Vec3 between = him.subtract(me).multiply(1, 0, 1);
            between = between.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : between.normalize();
            Vec3 side = new Vec3(-between.z, 0, between.x);
            // Shoot from the side that keeps the camera nearer the middle of the graves.
            if (arena.radius(middle.add(side)) > arena.radius(middle.subtract(side))) {
                side = side.scale(-1);
            }
            double t = ease((king.stageAge + partial) / KingEncounter.KILL_TICK);
            from = middle.add(side.scale(4.4 - 1.2 * t)).add(0, 2.4, 0);
            at = middle.add(0, 1.3, 0);
        } else {
            // Following the challenger, who is following him. Heights come from the route itself, so
            // that each stair does not jolt the picture.
            double mine = arena.local(me).z, his = arena.local(him).z;
            // High enough to clear whatever is under the camera as well as under the challenger.
            double behind = Math.min(mine + 4.8, 35.5);
            from = arena.at(1.7, Math.max(KingEncounter.pathHeight(mine), KingEncounter.pathHeight(behind)) + 3.4,
                    behind);
            at = arena.at(0, KingEncounter.pathHeight(his) + 2.0, his);
        }
        var hit = mc.level.clip(new ClipContext(at, from, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.MISS) {
            from = hit.getLocation().add(at.subtract(from).normalize().scale(0.3));
        }
        double follow = 1 - Math.exp(-dt * 4);
        position = position.lerp(from, follow);
        look = look.lerp(at, follow);
        return CameraView.looking(position, look);
    }

    public static boolean filming() {
        return filming;
    }

    /** The mouse does nothing while the camera is not yours. */
    public static void lockMouse(CalculatePlayerTurnEvent event) {
        if (filming) {
            // The game scales turning by (0.6 s + 0.2) cubed, which this makes exactly zero.
            event.setMouseSensitivity(-1.0 / 3);
            event.setCinematicCameraEnabled(false);
        }
    }

    private static double ease(double t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Takes the controls: still during the close shots, walking after the King in between. */
    public static void input(MovementInputUpdateEvent event) {
        if (scene == KingEncounter.Stage.NONE || king == null
                || !(event.getEntity() instanceof LocalPlayer player)) {
            return;
        }
        boolean walk = false;
        if (scene == KingEncounter.Stage.WALKING) {
            Arena arena = king.arena();
            Vec3 me = arena.local(player.position());
            double goal = Math.max(4.5, arena.local(king.position()).z + 4.5);
            walk = me.z > goal + 0.5;
            player.getAbilities().flying = false;
            // Head for the middle of the aisle, a few steps along.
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
        input.forwardImpulse = walk ? 1 : 0;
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
            // A red frame that thickens towards the edges.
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
        if (scene == KingEncounter.Stage.NONE || king == null) {
            return;
        }
        int bar = height / 9;
        graphics.fill(0, 0, width, bar, 0xFF000000);
        graphics.fill(0, height - bar, width, height, 0xFF000000);
        if (scene == KingEncounter.Stage.EXECUTION && king.stageAge >= KingEncounter.STRIKE_TICK) {
            float since = king.stageAge - KingEncounter.STRIKE_TICK + delta.getGameTimeDeltaPartialTick(false);
            int red = (int) (200 * Math.max(0, 1 - since / 12));
            int black = (int) (255 * Mth.clamp((since - 6) / 16, 0, 1));
            graphics.fill(0, 0, width, height, red << 24 | 0x800000);
            graphics.fill(0, 0, width, height, black << 24);
        }
    }

    private KingScene() {}
}
