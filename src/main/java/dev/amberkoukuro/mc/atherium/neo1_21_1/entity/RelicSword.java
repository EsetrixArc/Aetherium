package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModEntities;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** The Hollow King's sword, left standing where he fell until someone draws it. */
public class RelicSword extends Entity {
    public RelicSword(EntityType<? extends RelicSword> type, Level level) {
        super(type, level);
    }

    static void plant(ServerLevel level, double x, double y, double z, float yaw) {
        RelicSword sword = new RelicSword(ModEntities.RELIC_SWORD.get(), level);
        sword.moveTo(x, y, z, yaw, 0);
        level.addFreshEntity(sword);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!level().isClientSide && !isRemoved()) {
            var sword = ModItems.stack("hollow_kings_blade");
            if (!player.getInventory().add(sword)) {
                player.drop(sword, false);
            }
            level().playSound(null, blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, 1, 0.6F);
            discard();
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && tickCount % 6 == 0) {
            level().addParticle(net.minecraft.core.particles.ParticleTypes.SOUL, getX() + random.nextGaussian() * 0.2,
                    getY() + random.nextDouble(), getZ() + random.nextGaussian() * 0.2, 0, 0.02, 0);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
