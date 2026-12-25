package dev.amberkoukuro.mc.atherium.neo1_21_1.divine;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class StarPower extends Power {
    static final int SUN_TICKS = 200;
    static final double SUN_REACH = 14, NOVA_REACH = 10;
    static final float NOVA_DAMAGE = 30;
    private final Map<UUID, Sun> suns = new HashMap<>();

    private static boolean caught(ServerPlayer player, Entity e) {
        if (e instanceof LivingEntity living) {
            return Targeting.isEnemy(player, living) && SpellKit.give(living) > 0.5 && !Divinity.great(living);
        }
        return e instanceof ItemEntity || e instanceof Projectile shot && shot.getOwner() != player;
    }

    @Override
    void aura(ServerPlayer player) {
        player.clearFire();
        if (player.isShiftKeyDown() || player.getAbilities().flying) {
            return;
        }
        ServerLevel level = player.serverLevel();
        BlockPos under = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx * dx + dz * dz > 5) {
                    continue;
                }
                BlockPos pos = under.offset(dx, 0, dz);
                BlockState state = level.getBlockState(pos);
                boolean lava = state.getFluidState().is(FluidTags.LAVA) && state.getBlock() instanceof LiquidBlock;
                if ((lava || TempBlocks.holds(level, pos) && state.is(Blocks.MAGMA_BLOCK))
                        && level.getBlockState(pos.above()).isAir()) {
                    TempBlocks.set(level, pos, Blocks.MAGMA_BLOCK.defaultBlockState(), 80);
                }
            }
        }
    }

    @Override
    void struck(ServerPlayer player, LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_EXPLOSION)
                || source.is(DamageTypeTags.IS_FALL)) {
            event.setCanceled(true);
        }
    }

    @Override
    boolean miracle(ServerPlayer player) {
        if (suns.containsKey(player.getUUID())) {
            player.displayClientMessage(Component.translatable("divine.atherium.starfall_staff.miracle.none"), true);
            return false;
        }
        ServerLevel level = player.serverLevel();
        Vec3 at = Targeting.lookGround(player, 64).add(0, 6, 0);
        suns.put(player.getUUID(), new Sun(at, level.getGameTime() + SUN_TICKS, level.dimension()));
        BlockPos light = BlockPos.containing(at);
        if (level.getBlockState(light).isAir()) {
            TempBlocks.set(level, light, Blocks.LIGHT.defaultBlockState(), SUN_TICKS);
        }
        show(player, Cue.of(Divinity.SUN).at(at).duration(SUN_TICKS));
        sound(player, at, SoundEvents.BLAZE_SHOOT, 2, 0.5F);
        sound(player, at, SoundEvents.BEACON_ACTIVATE, 2, 0.5F);
        return true;
    }

    @Override
    void linger(ServerPlayer player) {
        Sun sun = suns.get(player.getUUID());
        if (sun == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        if (level.dimension() != sun.dimension || level.getGameTime() >= sun.until) {
            suns.remove(player.getUUID());
            if (level.dimension() == sun.dimension) {
                for (LivingEntity e : Targeting.enemies(player, sun.at, SUN_REACH)) {
                    e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0));
                }
            }
            return;
        }
        for (Entity e : level.getEntitiesOfClass(Entity.class, new AABB(sun.at, sun.at).inflate(SUN_REACH),
                e -> caught(player, e))) {
            Vec3 from = e.position().subtract(sun.at);
            double radius = Math.max(0.1, Math.hypot(from.x, from.z));
            double angle = Math.atan2(from.z, from.x) + 0.16;
            double orbit = Math.clamp(radius * 0.94, 3.5, 9);
            Vec3 goal = sun.at.add(Math.cos(angle) * orbit, -1 + Math.sin(angle * 2 + e.getId()) * 1.2,
                    Math.sin(angle) * orbit);
            Vec3 pull = goal.subtract(e.position()).scale(0.22);
            e.setDeltaMovement(pull.length() > 0.9 ? pull.normalize().scale(0.9) : pull);
            e.hurtMarked = true;
            e.hasImpulse = true;
            e.fallDistance = 0;
            if (e instanceof Mob mob) {
                mob.getNavigation().stop();
            }
        }
    }

    @Override
    boolean defy(ServerPlayer player, DamageSource source) {
        for (LivingEntity e : Targeting.enemies(player, player.position(), NOVA_REACH)) {
            if (Divinity.KIT.hurt(player, e, NOVA_DAMAGE, false)) {
                e.igniteForTicks(160);
                Vec3 out = Targeting.heading(player, e.position().subtract(player.position()));
                SpellKit.shove(e, out.x * 2.2, 0.8, out.z * 2.2);
            }
        }
        show(player, Cue.of(Divinity.NOVA).at(middle(player)));
        sound(player, player.position(), SoundEvents.GENERIC_EXPLODE.value(), 2, 0.7F);
        sound(player, player.position(), SoundEvents.TOTEM_USE, 1, 0.8F);
        return true;
    }

    @Override
    void forget(UUID player) {
        suns.remove(player);
    }

    @Override
    void reset() {
        suns.clear();
    }

    private record Sun(Vec3 at, long until, ResourceKey<Level> dimension) {
    }
}
