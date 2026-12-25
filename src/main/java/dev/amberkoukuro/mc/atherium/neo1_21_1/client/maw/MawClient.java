package dev.amberkoukuro.mc.atherium.neo1_21_1.client.maw;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ClientKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Cutscene;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Xform;
import dev.amberkoukuro.mc.atherium.neo1_21_1.maw.AbyssalCenserItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.maw.AbyssalMaw;
import dev.amberkoukuro.mc.atherium.neo1_21_1.maw.MawAbility;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Targeting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

public final class MawClient extends ClientKit {
    public static final MawClient KIT = new MawClient();
    static final int VIOLET = 0x9040F0, DEEP = 0x30085C;

    private MawClient() {
        super(AbyssalMaw.KIT);
    }

    private static Cutscene.Script scene(Cue cue) {
        Vec3 c = cue.origin(), p = cue.point(0);
        Vec3 flat = c.subtract(p).multiply(1, 0, 1);
        var script = flat.lengthSqr() < 4 ? Cutscene.Script.facing(cue.yaw()) : new Cutscene.Script(flat);
        return script.title(AbyssalMaw.OPENS - 6, Component.translatable("ability.atherium.void_below"), 0xB070FF)
                .shot(18, c, -9, 3, 1.2, c.add(0, 1.5, 0)).lens(62)
                .shot(AbyssalMaw.CRACKS, c, -11, 8, 2.5, c).lens(66)
                .shot(AbyssalMaw.OPENS - 4, c, -8, -9, 7, c).lens(74)
                .shot(AbyssalMaw.OPENS + 18, c, -5, -3, 13, c.add(0, -2, 0)).lens(92).tilt(7)
                .shot(AbyssalMaw.FILMED - 2, c, -14, 0, 9, c).lens(70);
    }

    private static boolean holds(LocalPlayer player) {
        return player.getMainHandItem().getItem() instanceof AbyssalCenserItem;
    }

    private static boolean aiming(LocalPlayer player) {
        return player.isUsingItem() && player.getUseItem().getItem() instanceof AbyssalCenserItem;
    }

    private static int held(LocalPlayer player) {
        return player.getUseItem().getUseDuration(player) - player.getUseItemRemainingTicks();
    }

    @Override
    public void cue(Cue cue) {
        if (Minecraft.getInstance().level == null) {
            return;
        }
        switch (cue.name()) {
            case AbyssalMaw.CAST_CUE -> {
                effects.put("maw", cue.caster(), new MawVisual(cue));
                Cutscene.play(cue, scene(cue), AbyssalMaw.FILMED);
            }
            case AbyssalMaw.GRAB_CUE -> {
                MawVisual maw = effects.get("maw", cue.caster());
                if (maw != null) {
                    maw.grab(cue.entities());
                }
            }
            case AbyssalMaw.END_CUE -> {
                MawVisual maw = effects.get("maw", cue.caster());
                if (maw != null) {
                    maw.end();
                }
            }
            default -> {
            }
        }
    }

    @Override
    public boolean showsBar(LocalPlayer player) {
        return holds(player);
    }

    @Override
    public Component keyLabel(int ability) {
        return Component.empty();
    }

    @Override
    public void draw(Canvas canvas, float time, float partial) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !aiming(player)) {
            return;
        }
        Vec3 at = Targeting.lookGround(player, AbyssalMaw.RANGE);
        boolean ready = cooldownLeft(MawAbility.VOID_BELOW.ordinal(), partial) <= 0;
        boolean charged = held(player) >= AbyssalCenserItem.AIM_TICKS;
        int rgb = !ready ? 0x808890 : charged ? VIOLET : 0xC8A0FF;
        float grow = Xform.out((held(player) + partial) / 10F);
        canvas.groundRing(mc.level, at, (float) AbyssalMaw.PULL * grow, 0.8F, 0.5F, rgb, 0.7F);
        canvas.groundRing(mc.level, at, (float) AbyssalMaw.RADIUS * grow, 1.4F, 1.4F, rgb, 0.95F);
        canvas.projectedSeal(mc.level, Canvas.CIRCLE_OUTER, at, (float) AbyssalMaw.RADIUS * grow, -time * 0.05F,
                DEEP, rgb, 0.85F);
    }

    @Override
    public void hud(GuiGraphics graphics, float partial) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!aiming(player)) {
            return;
        }
        float cooling = cooldownLeft(MawAbility.VOID_BELOW.ordinal(), partial);
        Component text = cooling > 0
                ? Component.translatable("message.atherium.spell.cooling", (int) Math.ceil(cooling / 20))
                : Component.translatable(held(player) >= AbyssalCenserItem.AIM_TICKS
                ? "hud.atherium.maw.aim" : "hud.atherium.maw.cancel");
        graphics.drawCenteredString(mc.font, text, graphics.guiWidth() / 2, graphics.guiHeight() / 2 + 18, 0xC8A0FF);
    }
}
