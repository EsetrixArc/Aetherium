package dev.amberkoukuro.mc.atherium.neo1_21_1.client.cataclysm;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.cataclysm.CataclysmAbility;
import dev.amberkoukuro.mc.atherium.neo1_21_1.cataclysm.Cataclysms;
import dev.amberkoukuro.mc.atherium.neo1_21_1.cataclysm.StarfallStaffItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ClientKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Cutscene;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Effect;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.MeshItemRenderer;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.SpellClock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Xform;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Targeting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** The client half of Cataclysm: the aim on the ground, the raised staff and the falling star. */
public final class CataclysmClient extends ClientKit {
    public static final CataclysmClient KIT = new CataclysmClient();
    /** How long after letting go the staff stays up and the feet stay planted. */
    private static final int RAISED = 66;

    private CataclysmClient() {
        super(Cataclysms.KIT);
    }

    /** The staff's model in the hand, and the arm that holds it up. */
    public static IClientItemExtensions staffExtensions() {
        return new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new MeshItemRenderer(StarMeshes.STAFF, 2.1F, 0.12F);
                }
                return renderer;
            }

            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                boolean aiming = entity.isUsingItem() && entity.getUsedItemHand() == hand;
                return aiming || hand == InteractionHand.MAIN_HAND && KIT.casting(entity.getId())
                        ? HumanoidModel.ArmPose.THROW_SPEAR : null;
            }

            @Override
            public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                    float partial, float equip, float swing) {
                float up = 0;
                if (player.isUsingItem() && player.getUseItem() == stack) {
                    up = Xform.ease((stack.getUseDuration(player) - player.getUseItemRemainingTicks() + partial) / 12);
                } else if (KIT.casting(player.getId())) {
                    up = 1;
                }
                if (up <= 0) {
                    return false;
                }
                // In first person: draw it up and in, the ember above the middle of the view.
                int side = arm == HumanoidArm.RIGHT ? 1 : -1;
                pose.translate(side * (0.56 - 0.16 * up), -0.52 + 0.34 * up - equip * 0.6, -0.72 - 0.1 * up);
                pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(side * 8 * up));
                return true;
            }
        };
    }

    private StarVisual star(int caster) {
        return effects.get("star", caster);
    }

    boolean casting(int entity) {
        StarVisual star = star(entity);
        return star != null && SpellClock.now() - star.start() < RAISED;
    }

    @Override
    public void cue(Cue cue) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        switch (cue.name()) {
            case Cataclysms.CAST_CUE -> {
                effects.put("star", cue.caster(), new StarVisual(cue, SpellClock.now() - cue.age(), mc.level));
                Cutscene.play(cue, scene(cue), Cataclysms.LENGTH);
            }
            case Cataclysms.END_CUE -> effects.put("star", cue.caster(), new Effect() {
                @Override
                public boolean finished(float time) {
                    return true;
                }

                @Override
                public void draw(Canvas canvas, float time, float partial) {}
            });
            default -> {}
        }
    }

    /** Up the staff to the sky, out to watch it fall, back to see what is left. */
    private static Cutscene.Script scene(Cue cue) {
        Vec3 c = cue.origin(), p = cue.point(0);
        Vec3 flat = c.subtract(p).multiply(1, 0, 1);
        var script = flat.lengthSqr() < 4 ? Cutscene.Script.facing(cue.yaw()) : new Cutscene.Script(flat);
        Vec3 sky = StarVisual.origin(c, p, cue.yaw());
        int appears = Cataclysms.METEOR_APPEARS, impact = Cataclysms.IMPACT;
        return script.title(appears + 8, Component.translatable("ability.atherium.falling_star"), 0xFFA040)
                .shot(12, p, 3.0, 1.8, 0.4, p.add(0, 2.3, 0))
                .shot(26, p, 2.2, -1.6, 0.2, p.add(0, 2.8, 0))
                // Behind the caster, tipping up the line of the call.
                .shot(appears, p, -4.5, 1.4, 0.5, p.lerp(sky, 0.5))
                .shot(appears + 30, p, -6, 2, 0.8, sky)
                // Out to the side: how big it is, and how far down it has to come.
                .shot(appears + 56, c, -34, 50, 12, StarVisual.star(sky, c, appears + 56))
                .shot(appears + 92, c, -40, 44, 10, StarVisual.star(sky, c, appears + 100))
                // Low on the ground, looking up at it.
                .shot(impact - 26, c, -25, -8, 2.5, StarVisual.star(sky, c, impact - 24))
                // Far back for the blow.
                .shot(impact - 2, c, -52, 30, 20, c.add(0, 10, 0))
                .shot(impact + 20, c, -58, 34, 26, c.add(0, 12, 0))
                .shot(impact + 46, c, -48, 14, 34, c.add(0, 6, 0))
                .shot(Cataclysms.LENGTH - 8, p, -7, 1.5, 4, c.add(0, 3, 0));
    }

    // --- aiming and the screen --------------------------------------------------------

    private static boolean holds(Player player) {
        return player.getMainHandItem().getItem() instanceof StarfallStaffItem;
    }

    private static boolean aiming(LocalPlayer player) {
        return player.isUsingItem() && player.getUseItem().getItem() instanceof StarfallStaffItem;
    }

    private static int held(LocalPlayer player) {
        return player.getUseItem().getUseDuration(player) - player.getUseItemRemainingTicks();
    }

    @Override
    public boolean rooted(LocalPlayer player) {
        StarVisual star = star(player.getId());
        return star != null && SpellClock.now() - star.start() < Cataclysms.METEOR_APPEARS;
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
        Vec3 at = Targeting.lookGround(player, Cataclysms.RANGE);
        boolean ready = cooldownLeft(CataclysmAbility.FALLING_STAR.ordinal(), partial) <= 0;
        boolean charged = held(player) >= StarfallStaffItem.AIM_TICKS;
        int rgb = !ready ? 0x808890 : charged ? 0xFF8A20 : 0xFFD890;
        float grow = Xform.out((held(player) + partial) / 10F);
        canvas.groundRing(mc.level, at, (float) Cataclysms.BLAST * grow, 1.2F, 0.6F, rgb, 0.8F);
        canvas.groundRing(mc.level, at, Config.CATACLYSM_RADIUS.get() * grow, 1.6F, 1.6F, rgb, 0.95F);
        canvas.seal(Canvas.CIRCLE_OUTER, at.add(0, 0.12, 0), 6 * grow, time * 0.04F, 0xC04808, rgb, 0.9F);
        canvas.seal(Canvas.CIRCLE_INNER, at.add(0, 0.14, 0), 3.4F * grow, -time * 0.08F, 0xC04808, rgb, 0.9F);
        canvas.beam(at, at.add(0, 40, 0), 0.35F, Canvas.colour(rgb, 0.8F));
        if (charged && ready) {
            canvas.sprite(player.getEyePosition(partial).add(player.getViewVector(partial).scale(1.2)).add(0, 0.55, 0),
                    0.5F, Canvas.colour(0xFFB040, 0.6F));
        }
    }

    @Override
    public void hud(GuiGraphics graphics, float partial) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!aiming(player)) {
            return;
        }
        float cooling = cooldownLeft(CataclysmAbility.FALLING_STAR.ordinal(), partial);
        Component text = cooling > 0
                ? Component.translatable("hud.atherium.cataclysm.cooling", (int) Math.ceil(cooling / 20))
                : Component.translatable(held(player) >= StarfallStaffItem.AIM_TICKS
                        ? "hud.atherium.cataclysm.aim" : "hud.atherium.cataclysm.cancel");
        graphics.drawCenteredString(mc.font, text, graphics.guiWidth() / 2, graphics.guiHeight() / 2 + 18, 0xFFD890);
    }
}
