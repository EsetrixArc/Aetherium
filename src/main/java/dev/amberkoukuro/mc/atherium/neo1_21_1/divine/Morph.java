package dev.amberkoukuro.mc.atherium.neo1_21_1.divine;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = Atherium.MODID)
final class Morph {
    static final int LASTS = 600;
    private static final String WAS = "atherium:was", UNTIL = "atherium:until";
    private static final EntityType<?>[] HARMLESS = {EntityType.CHICKEN, EntityType.RABBIT, EntityType.FROG,
            EntityType.PIG, EntityType.SHEEP};

    static boolean changed(Entity entity) {
        return entity.getPersistentData().contains(WAS);
    }

    static boolean change(ServerLevel level, Mob mob) {
        CompoundTag was = new CompoundTag();
        if (mob.isPassenger() || mob.isVehicle() || !mob.saveAsPassenger(was)) {
            return false;
        }
        Entity harmless = HARMLESS[level.random.nextInt(HARMLESS.length)].create(level);
        if (!(harmless instanceof Mob other)) {
            return false;
        }
        other.moveTo(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), 0);
        other.setPersistenceRequired();
        other.getPersistentData().put(WAS, was);
        other.getPersistentData().putLong(UNTIL, level.getGameTime() + LASTS);
        mob.discard();
        level.addFreshEntity(other);
        puff(level, other);
        return true;
    }

    private static Entity back(ServerLevel level, Entity harmless) {
        CompoundTag was = harmless.getPersistentData().getCompound(WAS);
        Entity original = EntityType.loadEntityRecursive(was, level, e -> {
            e.moveTo(harmless.getX(), harmless.getY(), harmless.getZ(), harmless.getYRot(), 0);
            return e;
        });
        harmless.getPersistentData().remove(WAS);
        if (original == null || !level.tryAddFreshEntityWithPassengers(original)) {
            return null;
        }
        puff(level, original);
        return original;
    }

    private static void puff(ServerLevel level, Entity at) {
        level.sendParticles(ParticleTypes.POOF, at.getX(), at.getY() + at.getBbHeight() / 2, at.getZ(), 20,
                at.getBbWidth() / 2, at.getBbHeight() / 3, at.getBbWidth() / 2, 0.05);
    }

    @SubscribeEvent
    static void tick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (entity.level() instanceof ServerLevel level && entity.isAlive() && changed(entity)
                && level.getGameTime() >= entity.getPersistentData().getLong(UNTIL)) {
            if (back(level, entity) != null) {
                entity.discard();
            }
        }
    }

    @SubscribeEvent
    static void died(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level() instanceof ServerLevel level && changed(entity)) {
            if (back(level, entity) instanceof LivingEntity original) {
                entity.getPersistentData().putBoolean(WAS + "Gone", true);
                original.hurt(event.getSource(), Float.MAX_VALUE);
            }
        }
    }

    @SubscribeEvent
    static void drops(LivingDropsEvent event) {
        if (event.getEntity().getPersistentData().getBoolean(WAS + "Gone")) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void experience(LivingExperienceDropEvent event) {
        if (event.getEntity().getPersistentData().getBoolean(WAS + "Gone")) {
            event.setCanceled(true);
        }
    }
}
