package dev.amberkoukuro.mc.atherium.neo1_21_1.glass;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import java.util.Optional;
import java.util.UUID;

public class MirrorImage extends PathfinderMob {
    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(MirrorImage.class, EntityDataSerializers.OPTIONAL_UUID);
    private int life = 160;

    public MirrorImage(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoAi(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1).add(Attributes.MOVEMENT_SPEED, 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER, Optional.empty());
    }

    public UUID owner() {
        return entityData.get(OWNER).orElse(null);
    }

    public void dress(ServerPlayer player, int ticks) {
        entityData.set(OWNER, Optional.of(player.getUUID()));
        life = ticks;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            setItemSlot(slot, player.getItemBySlot(slot).copy());
            setDropChance(slot, 0);
        }
        setYRot(player.getYRot());
        setYHeadRot(player.getYHeadRot());
        setYBodyRot(player.yBodyRot);
        setPersistenceRequired();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide) {
            return false;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            discard();
            return true;
        }
        if (source.getEntity() == null || source.getEntity().getUUID().equals(owner())) {
            return false;
        }
        HallOfGlass.KIT.shattered(this);
        return true;
    }

    public void breakApart() {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()),
                    getX(), getY() + 1, getZ(), 60, 0.3, 0.7, 0.3, 0.15);
            playSound(SoundEvents.GLASS_BREAK, 1.5F, 1.2F);
        }
        discard();
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && --life <= 0) {
            breakApart();
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
    }
}
