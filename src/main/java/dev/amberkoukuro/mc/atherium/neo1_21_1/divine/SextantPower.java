package dev.amberkoukuro.mc.atherium.neo1_21_1.divine;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

final class SextantPower extends Power {
    static final double ROAD = 160;

    private static Vec3 room(ServerPlayer player, Vec3 at) {
        for (double up : new double[]{0, -0.5, 0.5, 1, -1.5, 1.5, 2.5}) {
            Vec3 spot = new Vec3(at.x, at.y + up, at.z);
            if (player.level().noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(spot))) {
                return spot;
            }
        }
        return null;
    }

    @Override
    void aura(ServerPlayer player) {
        if (player.tickCount % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false, true));
        }
        if (player.getDeltaMovement().y < -0.6 && !player.onGround() && !player.getAbilities().flying
                && !player.isFallFlying() && !player.isShiftKeyDown()) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20, 0, false, false, true));
        }
    }

    @Override
    void struck(ServerPlayer player, LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypeTags.IS_FALL)) {
            event.setCanceled(true);
        }
    }

    @Override
    boolean miracle(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        var hit = level.clip(new ClipContext(eye, eye.add(look.scale(ROAD)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        Vec3 goal = hit.getType() == HitResult.Type.MISS ? hit.getLocation()
                : hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(0.6));
        Vec3 to = room(player, goal);
        for (double back = 1; to == null && back < eye.distanceTo(goal); back++) {
            to = room(player, goal.subtract(look.scale(back)));
        }
        if (to == null || !level.getWorldBorder().isWithinBounds(BlockPos.containing(to))) {
            player.displayClientMessage(Component
                    .translatable("divine.atherium.star_cartographer.miracle.none"), true);
            return false;
        }
        Vec3 from = player.position();
        show(player, Cue.of(Divinity.ROAD).at(from.add(0, 1, 0)).points(to.add(0, 1, 0)));
        player.teleportTo(to.x, to.y, to.z);
        player.fallDistance = 0;
        if (level.noCollision(player.getBoundingBox().expandTowards(0, -4, 0))) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, false, false, true));
        }
        sound(player, from, SoundEvents.AMETHYST_BLOCK_RESONATE, 2, 1.4F);
        sound(player, to, SoundEvents.ENDERMAN_TELEPORT, 0.6F, 1.6F);
        return true;
    }

    @Override
    boolean defy(ServerPlayer player, DamageSource source) {
        player.setHealth(player.getMaxHealth());
        player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40, 4, false, false, true));
        Divinity.KIT.later(player, 40, owner -> owner.addEffect(
                new MobEffectInstance(MobEffects.SLOW_FALLING, 300, 0, false, false, true)));
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32),
                m -> m.getTarget() == player)) {
            mob.setTarget(null);
        }
        show(player, Cue.of(Divinity.PILLAR).at(player.position()));
        sound(player, player.position(), SoundEvents.BEACON_POWER_SELECT, 2, 1.5F);
        sound(player, player.position(), SoundEvents.TOTEM_USE, 0.6F, 1.6F);
        return true;
    }
}
