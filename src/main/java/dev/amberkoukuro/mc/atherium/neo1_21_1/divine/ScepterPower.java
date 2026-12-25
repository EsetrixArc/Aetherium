package dev.amberkoukuro.mc.atherium.neo1_21_1.divine;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Lasting;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class ScepterPower extends Power {
    static final double SLOW_REACH = 10, AGE_REACH = 12;
    private static final double CRAWL = 0.07;

    static void age(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof CropBlock crop) {
            if (!crop.isMaxAge(state)) {
                level.setBlock(pos, crop.getStateForAge(crop.getMaxAge()), 2);
            }
        } else if (state.getBlock() instanceof StemBlock) {
            level.setBlock(pos, state.setValue(StemBlock.AGE, StemBlock.MAX_AGE), 2);
        } else if (state.is(Blocks.SWEET_BERRY_BUSH)) {
            level.setBlock(pos, state.setValue(SweetBerryBushBlock.AGE, SweetBerryBushBlock.MAX_AGE), 2);
        } else if (state.is(Blocks.NETHER_WART)) {
            level.setBlock(pos, state.setValue(NetherWartBlock.AGE, NetherWartBlock.MAX_AGE), 2);
        } else if (state.is(Blocks.COCOA)) {
            level.setBlock(pos, state.setValue(CocoaBlock.AGE, CocoaBlock.MAX_AGE), 2);
        } else if (state.getBlock() instanceof SaplingBlock sapling) {
            sapling.advanceTree(level, pos, state, level.random);
            BlockState next = level.getBlockState(pos);
            if (next.getBlock() instanceof SaplingBlock again) {
                again.advanceTree(level, pos, next, level.random);
            }
        } else {
            BlockEntity held = level.getBlockEntity(pos);
            if (held instanceof AbstractFurnaceBlockEntity furnace) {
                for (int i = 0; i < 1600; i++) {
                    AbstractFurnaceBlockEntity.serverTick(level, pos, level.getBlockState(pos), furnace);
                }
            } else if (held instanceof BrewingStandBlockEntity stand) {
                for (int i = 0; i < 420; i++) {
                    BrewingStandBlockEntity.serverTick(level, pos, level.getBlockState(pos), stand);
                }
            }
        }
    }

    @Override
    void aura(ServerPlayer player) {
        for (Projectile shot : player.level().getEntitiesOfClass(Projectile.class,
                player.getBoundingBox().inflate(SLOW_REACH), s -> s.getOwner() != player)) {
            Vec3 way = shot.getDeltaMovement();
            if (way.lengthSqr() > CRAWL * CRAWL) {
                shot.setDeltaMovement(way.normalize().scale(CRAWL));
                shot.hasImpulse = true;
                shot.hurtMarked = true;
            }
        }
        if (player.tickCount % 10 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1, false, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 40, 2, false, false, true));
        }
    }

    @Override
    boolean miracle(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos middle = player.blockPosition();
        int reach = (int) AGE_REACH;
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, -4, -reach), middle.offset(reach, 4, reach))) {
            if (pos.distSqr(middle) <= AGE_REACH * AGE_REACH && level.mayInteract(player, pos)) {
                age(level, pos.immutable());
            }
        }
        for (AgeableMob young : level.getEntitiesOfClass(AgeableMob.class, player.getBoundingBox().inflate(AGE_REACH),
                AgeableMob::isBaby)) {
            young.setAge(0);
        }
        for (LivingEntity e : Targeting.enemies(player, player.position(), AGE_REACH)) {
            if (!Divinity.great(e)) {
                Divinity.KIT.hurt(player, e, e.getMaxHealth() * 0.25F, false);
            }
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 1));
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 1));
        }
        show(player, Cue.of(Divinity.AGE).at(player.position()));
        sound(player, player.position(), SoundEvents.BELL_BLOCK, 2, 0.6F);
        sound(player, player.position(), SoundEvents.BONE_MEAL_USE, 2, 0.6F);
        return true;
    }

    @Override
    boolean defy(ServerPlayer player, DamageSource source) {
        var past = Lasting.past(player);
        show(player, Cue.of(Divinity.REWIND).at(middle(player))
                .points(past == null ? middle(player) : past.at().add(0, 1, 0)));
        player.setHealth(player.getMaxHealth());
        player.getActiveEffects().stream()
                .map(MobEffectInstance::getEffect)
                .filter(e -> e.value().getCategory() == MobEffectCategory.HARMFUL)
                .toList()
                .forEach(player::removeEffect);
        if (past != null) {
            Lasting.rewind(player, past);
        }
        sound(player, player.position(), SoundEvents.BEACON_DEACTIVATE, 2, 1.6F);
        sound(player, player.position(), SoundEvents.BELL_RESONATE, 1.5F, 1.5F);
        return true;
    }
}
