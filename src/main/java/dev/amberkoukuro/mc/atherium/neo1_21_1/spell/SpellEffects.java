package dev.amberkoukuro.mc.atherium.neo1_21_1.spell;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.ArcaneBolt;
import dev.amberkoukuro.mc.atherium.neo1_21_1.glass.HallOfGlass;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModSounds;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residues;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Consumer;

final class SpellEffects {
    private SpellEffects() {
    }

    static CastResult arcaneBolt(CastContext c) {
        var player = c.player();
        int shots = c.focus().shape().shots();
        for (int i = 0; i < shots; i++) {
            ArcaneBolt bolt = new ArcaneBolt(player.level(), player);
            bolt.configure(c.color().residue, c.power() / (shots > 1 ? 2 : 1), c.focus().shape().homing());
            bolt.shootFromRotation(player, player.getXRot(), player.getYRot() + (i - (shots - 1) / 2F) * 8,
                    0, c.focus().shape().boltSpeed(), 0);
            player.level().addFreshEntity(bolt);
        }
        sound(c, ModSounds.BOLT_CAST.get());
        return CastResult.SUCCESS;
    }

    static CastResult blink(CastContext c) {
        return Blink.blink(c.player(), Config.BLINK_RANGE.get()) ? CastResult.SUCCESS : CastResult.BLOCKED;
    }

    static CastResult manaShield(CastContext c) {
        Mana.setShield(c.player(), true);
        return CastResult.SUCCESS;
    }

    static CastResult telekinesis(CastContext c) {
        LivingEntity target = aim(c, 16);
        if (target == null) {
            return CastResult.BLOCKED;
        }
        Vec3 push = c.player().getLookAngle().scale(c.player().distanceTo(target) > 5 ? -1.2 : 1.2);
        target.push(push.x, push.y + 0.4, push.z);
        target.hurtMarked = true;
        return CastResult.SUCCESS;
    }

    static CastResult counterspell(CastContext c) {
        List<Projectile> incoming = c.player().level().getEntitiesOfClass(Projectile.class,
                c.player().getBoundingBox().inflate(8), p -> p.getOwner() != c.player()
                        && p.getDeltaMovement().lengthSqr() > 0.04
                        && !(p instanceof ThrownEnderpearl)
                        && !(p instanceof FishingHook));
        if (incoming.isEmpty()) {
            return CastResult.BLOCKED;
        }
        incoming.forEach(p -> {
            p.setDeltaMovement(p.getDeltaMovement().scale(-1));
            p.setOwner(c.player());
            p.hurtMarked = true;
        });
        HallOfGlass.countered(c.player());
        return CastResult.SUCCESS;
    }

    static CastResult fireLash(CastContext c) {
        return strike(c, Residue.BLAZE, 5, ParticleTypes.FLAME);
    }

    static CastResult frostBurst(CastContext c) {
        return area(c, 5, ParticleTypes.SNOWFLAKE, target -> {
            float damage = 3 * c.power();
            target.hurt(c.player().damageSources().indirectMagic(c.player(), c.player()), damage);
            Residues.apply(target, Residue.FREEZE, c.player(), damage);
        });
    }

    static CastResult rootSnare(CastContext c) {
        return area(c, 6, ParticleTypes.HAPPY_VILLAGER, target ->
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 6)));
    }

    static CastResult overgrowth(CastContext c) {
        var level = c.player().serverLevel();
        int grown = 0;
        for (BlockPos pos : BlockPos.betweenClosed(c.player().blockPosition().offset(-4, -1, -4),
                c.player().blockPosition().offset(4, 1, 4))) {
            var state = level.getBlockState(pos);
            if (state.getBlock() instanceof BonemealableBlock plant && !state.is(Blocks.GRASS_BLOCK)
                    && plant.isValidBonemealTarget(level, pos, state)) {
                plant.performBonemeal(level, level.random, pos.immutable(), state);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5,
                        pos.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0);
                grown++;
            }
        }
        return grown > 0 ? CastResult.SUCCESS : CastResult.BLOCKED;
    }

    static CastResult bloomHeal(CastContext c) {
        c.player().heal(8 * c.power());
        return self(c, new MobEffectInstance(MobEffects.REGENERATION, 100));
    }

    static CastResult lifedrain(CastContext c) {
        LivingEntity target = aim(c, 12);
        if (target == null) {
            return CastResult.BLOCKED;
        }
        float damage = 5 * c.power();
        if (target.hurt(c.player().damageSources().indirectMagic(c.player(), c.player()), damage)) {
            c.player().heal(damage / 2);
        }
        beam(c, target, ParticleTypes.DAMAGE_INDICATOR);
        return CastResult.SUCCESS;
    }

    static CastResult spectralStep(CastContext c) {
        c.player().addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60));
        return self(c, new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 2));
    }

    static CastResult haste(CastContext c) {
        c.player().addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 200, 1));
        return self(c, new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1));
    }

    static CastResult gravityWell(CastContext c) {
        Vec3 centre = c.player().getEyePosition().add(c.player().getLookAngle().scale(8));
        return pull(c, centre, 6);
    }

    static CastResult weightlessness(CastContext c) {
        c.player().addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200));
        return self(c, new MobEffectInstance(MobEffects.JUMP, 200, 3));
    }

    static CastResult invisibility(CastContext c) {
        return self(c, new MobEffectInstance(MobEffects.INVISIBILITY, 300));
    }

    static CastResult falseSound(CastContext c) {
        Vec3 at = c.player().getEyePosition().add(c.player().getLookAngle().scale(12));
        c.player().level().playSound(null, at.x, at.y, at.z, SoundEvents.ZOMBIE_AMBIENT, SoundSource.HOSTILE, 1, 1);
        return CastResult.SUCCESS;
    }

    static CastResult repair(CastContext c) {
        ItemStack held = c.player().getOffhandItem();
        if (!held.isDamaged()) {
            return CastResult.BLOCKED;
        }
        held.setDamageValue(Math.max(0, held.getDamageValue() - Math.round(50 * c.power())));
        return CastResult.SUCCESS;
    }

    static CastResult tentacleGrasp(CastContext c) {
        LivingEntity target = aim(c, 16);
        if (target == null) {
            return CastResult.BLOCKED;
        }
        Vec3 pull = c.player().position().subtract(target.position()).normalize().scale(1.5);
        target.push(pull.x, pull.y + 0.3, pull.z);
        target.hurtMarked = true;
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3));
        beam(c, target, ParticleTypes.SQUID_INK);
        return CastResult.SUCCESS;
    }

    static CastResult sightBeyond(CastContext c) {
        c.player().level().getEntitiesOfClass(LivingEntity.class, c.player().getBoundingBox().inflate(24),
                e -> e != c.player()).forEach(e -> e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100)));
        return self(c, new MobEffectInstance(MobEffects.NIGHT_VISION, 400));
    }

    static CastResult lightOrb(CastContext c) {
        var hit = c.player().pick(12, 1, false);
        BlockPos pos = BlockPos.containing(hit.getLocation().subtract(c.player().getLookAngle().scale(0.1)));
        if (!c.player().level().getBlockState(pos).isAir()) {
            return CastResult.BLOCKED;
        }
        c.player().level().setBlockAndUpdate(pos, Blocks.LIGHT.defaultBlockState());
        c.player().serverLevel().sendParticles(ParticleTypes.END_ROD,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.1, 0.1, 0.1, 0.01);
        return CastResult.SUCCESS;
    }

    static CastResult featherFall(CastContext c) {
        return self(c, new MobEffectInstance(MobEffects.SLOW_FALLING, 600));
    }

    static CastResult waterBreathing(CastContext c) {
        return self(c, new MobEffectInstance(MobEffects.WATER_BREATHING, 1200));
    }

    static CastResult fetchItem(CastContext c) {
        List<ItemEntity> items = c.player().level().getEntitiesOfClass(ItemEntity.class,
                c.player().getBoundingBox().inflate(12));
        items.forEach(item -> item.teleportTo(c.player().getX(), c.player().getY(), c.player().getZ()));
        return items.isEmpty() ? CastResult.BLOCKED : CastResult.SUCCESS;
    }

    static CastResult markAndRecall(CastContext c) {
        var player = c.player();
        var data = player.getPersistentData();
        String dimension = player.level().dimension().location().toString();
        if (player.getXRot() > 75 || !data.contains("atherium:mark")) {
            data.putLong("atherium:mark", player.blockPosition().asLong());
            data.putString("atherium:markDim", dimension);
            return CastResult.SUCCESS;
        }
        if (!data.getString("atherium:markDim").equals(dimension)) {
            return CastResult.BLOCKED;
        }
        BlockPos mark = BlockPos.of(data.getLong("atherium:mark"));
        player.teleportTo(mark.getX() + 0.5, mark.getY(), mark.getZ() + 0.5);
        sound(c, ModSounds.BLINK.get());
        return CastResult.SUCCESS;
    }

    static CastResult summonRain(CastContext c) {
        c.player().serverLevel().setWeatherParameters(0, 6000, true, false);
        return CastResult.SUCCESS;
    }

    static CastResult smeltInHand(CastContext c) {
        var level = c.player().serverLevel();
        ItemStack held = c.player().getOffhandItem();
        var recipe = level.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(held), level);
        if (held.isEmpty() || recipe.isEmpty()) {
            return CastResult.BLOCKED;
        }
        ItemStack result = recipe.get().value().getResultItem(level.registryAccess()).copy();
        held.shrink(1);
        if (!c.player().addItem(result)) {
            c.player().drop(result, false);
        }
        return CastResult.SUCCESS;
    }

    private static CastResult self(CastContext c, MobEffectInstance effect) {
        c.player().addEffect(effect);
        c.player().serverLevel().sendParticles(ParticleTypes.ENCHANT,
                c.player().getX(), c.player().getY() + 1, c.player().getZ(), 30, 0.4, 0.6, 0.4, 0.1);
        return CastResult.SUCCESS;
    }

    private static LivingEntity aim(CastContext c, double range) {
        Vec3 from = c.player().getEyePosition();
        Vec3 to = from.add(c.player().getLookAngle().scale(range));
        var block = c.player().level().clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, c.player()));
        AABB box = c.player().getBoundingBox().expandTowards(to.subtract(from)).inflate(1);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(c.player().level(), c.player(), from,
                block.getLocation(), box, e -> e instanceof LivingEntity && e.isAlive() && e != c.player()
                        && !Servants.serves(e, c.player().getUUID()));
        return hit == null ? null : (LivingEntity) hit.getEntity();
    }

    private static CastResult strike(CastContext c, Residue residue, float base, ParticleOptions particle) {
        LivingEntity target = aim(c, 14);
        if (target == null) {
            return CastResult.BLOCKED;
        }
        float damage = base * c.power();
        target.hurt(c.player().damageSources().indirectMagic(c.player(), c.player()), damage);
        Residues.apply(target, residue, c.player(), damage);
        beam(c, target, particle);
        return CastResult.SUCCESS;
    }

    private static CastResult area(CastContext c, double radius, ParticleOptions particle,
                                   Consumer<LivingEntity> action) {
        c.player().serverLevel().sendParticles(particle, c.player().getX(), c.player().getY() + 0.5,
                c.player().getZ(), 80, radius / 2, 0.3, radius / 2, 0.02);
        c.player().level().getEntitiesOfClass(LivingEntity.class, c.player().getBoundingBox().inflate(radius),
                e -> e != c.player() && c.player().canAttack(e)
                        && !Servants.serves(e, c.player().getUUID())).forEach(action);
        return CastResult.SUCCESS;
    }

    private static CastResult pull(CastContext c, Vec3 centre, double radius) {
        var targets = c.player().level().getEntitiesOfClass(LivingEntity.class,
                AABB.ofSize(centre, radius * 2, radius * 2, radius * 2), e -> e != c.player());
        targets.forEach(e -> {
            Vec3 pull = centre.subtract(e.position()).scale(0.25);
            e.push(pull.x, pull.y, pull.z);
            e.hurtMarked = true;
        });
        c.player().serverLevel().sendParticles(ParticleTypes.PORTAL, centre.x, centre.y, centre.z,
                100, 0.5, 0.5, 0.5, 1);
        return CastResult.SUCCESS;
    }

    private static void beam(CastContext c, LivingEntity target, ParticleOptions particle) {
        Vec3 from = c.player().getEyePosition().subtract(0, 0.3, 0);
        Vec3 step = target.getBoundingBox().getCenter().subtract(from).scale(1 / 16.0);
        for (int i = 1; i <= 16; i++) {
            Vec3 at = from.add(step.scale(i));
            c.player().serverLevel().sendParticles(particle, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
    }

    private static void sound(CastContext c, SoundEvent sound) {
        c.player().level().playSound(null, c.player().getX(), c.player().getY(), c.player().getZ(),
                sound, SoundSource.PLAYERS, 0.8F, 1);
    }

    @FunctionalInterface
    interface Effect {
        CastResult apply(CastContext context);
    }
}
