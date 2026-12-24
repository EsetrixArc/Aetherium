package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** A flash over the screen and a shaking camera, both fading by themselves and both optional in config. */
public final class ScreenFx {
    private static float flash, shake, fade = 0.8F, fog;
    private static int flashColour, fogColour;
    private static boolean skyHidden;

    /** For something that happens at {@code at}: nothing if the camera is far from it. */
    public static void flash(Vec3 at, int rgb, float strength) {
        flash(at, rgb, strength, 0.8F);
    }

    /** @param lingers how much of the flash is left after each tick: 0.8 is quick, 0.95 slow */
    public static void flash(Vec3 at, int rgb, float strength, float lingers) {
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        if (ClientConfig.SCREEN_EFFECTS.get() && camera.getPosition().distanceToSqr(at) < 80 * 80
                && strength >= flash) {
            flash = strength;
            flashColour = rgb;
            fade = lingers;
        }
    }

    /** Whether a kit's own sky is standing in for the real one, so that clouds should not show through. */
    public static boolean skyReplaced() {
        return skyHidden;
    }

    static void skyReplaced(boolean replaced) {
        skyHidden = replaced;
    }

    /** Turns the distance haze towards a colour. Call every tick for as long as it should last. */
    public static void fog(int rgb, float strength) {
        if (strength >= fog) {
            fog = strength;
            fogColour = rgb;
        }
    }

    /** Weaker the farther the camera is, gone at 70 blocks. */
    public static void shake(Vec3 at, float strength) {
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        if (ClientConfig.SCREEN_EFFECTS.get()) {
            double near = 1 - camera.getPosition().distanceTo(at) / 70;
            shake = Math.max(shake, strength * (float) Mth.clamp(near, 0, 1));
        }
    }

    static void tick() {
        flash *= fade;
        shake *= 0.86F;
        fog = Math.max(0, fog - 0.08F);
    }

    static void clear() {
        flash = shake = fog = 0;
        skyHidden = false;
    }

    static void fogColour(ViewportEvent.ComputeFogColor event) {
        if (fog > 0.01F) {
            float k = Math.min(1, fog);
            event.setRed(Mth.lerp(k, event.getRed(), (fogColour >> 16 & 255) / 255F));
            event.setGreen(Mth.lerp(k, event.getGreen(), (fogColour >> 8 & 255) / 255F));
            event.setBlue(Mth.lerp(k, event.getBlue(), (fogColour & 255) / 255F));
        }
    }

    static void draw(GuiGraphics graphics) {
        if (flash > 0.02F) {
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(),
                    (int) (Math.min(1, flash) * 200) << 24 | flashColour);
        }
    }

    static void angles(ViewportEvent.ComputeCameraAngles event) {
        if (shake > 0.02F) {
            float t = SpellClock.time((float) event.getPartialTick());
            event.setYaw(event.getYaw() + Mth.sin(t * 2.7F) * shake * 0.4F);
            event.setPitch(event.getPitch() + Mth.cos(t * 3.3F) * shake * 0.4F);
            event.setRoll(event.getRoll() + Mth.sin(t * 2.1F) * shake * 0.3F);
        }
    }

    private ScreenFx() {}
}
