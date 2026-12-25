package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModEntities;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModSounds;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residues;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Servants;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

public class ArcaneBolt extends ThrowableItemProjectile {
    private static final int LIFETIME_TICKS = 40;
    private Residue residue;
    private float power = 1;
    private boolean homing;

    public ArcaneBolt(EntityType<? extends ArcaneBolt> type, Level level) {
        super(type, level);
    }

    public ArcaneBolt(Level level, LivingEntity owner) {
        super(ModEntities.ARCANE_BOLT.get(), owner, level);
    }

    public void configure(Residue residue, float power, boolean homing) {
        this.residue = residue;
        this.power = power;
        this.homing = homing;
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.ARCANE_BOLT.get();
    }

    @Override
    protected double getDefaultGravity() {
        return 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            level().addParticle(ParticleTypes.ENCHANTED_HIT, getX(), getY(), getZ(), 0, 0, 0);
            return;
        }
        if (tickCount >= LIFETIME_TICKS) {
            discard();
        } else if (homing) {
            steer();
        }
    }

    private boolean quarry(LivingEntity entity) {
        var owner = getOwner();
        if (entity == owner || !entity.isAlive()) {
            return false;
        }
        if (owner instanceof Enemy) {
            return entity instanceof Player player && !player.isCreative() && !player.isSpectator();
        }
        return entity instanceof Enemy && !(owner != null && Servants.serves(entity, owner.getUUID()));
    }

    private void steer() {
        level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5), this::quarry)
                .stream()
                .min(Comparator.comparingDouble(this::distanceToSqr))
                .ifPresent(target -> {
                    Vec3 motion = getDeltaMovement();
                    Vec3 wanted = target.getBoundingBox().getCenter().subtract(position()).normalize();
                    setDeltaMovement(motion.normalize().add(wanted.scale(0.25)).normalize().scale(motion.length()));
                    hurtMarked = true;
                });
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        float damage = Config.BOLT_DAMAGE.get().floatValue() * power;
        boolean hurt = result.getEntity().hurt(damageSources().indirectMagic(this, getOwner()), damage);
        if (hurt && residue != null && result.getEntity() instanceof LivingEntity target
                && getOwner() instanceof ServerPlayer owner) {
            Residues.apply(target, residue, owner, damage);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.ENCHANT, getX(), getY(), getZ(), 20, 0.1, 0.1, 0.1, 0.5);
            level.playSound(null, getX(), getY(), getZ(), ModSounds.BOLT_HIT.get(), SoundSource.PLAYERS, 0.7F, 1);
            discard();
        }
    }
}
