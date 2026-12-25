package dev.amberkoukuro.mc.atherium.neo1_21_1.spell;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Comparator;
import java.util.UUID;

@EventBusSubscriber(modid = Atherium.MODID)
public final class Servants {
    private static final String OWNER = "atherium:servant", UNTIL = "atherium:until";

    private Servants() {
    }

    public static Mob raise(ServerPlayer owner, EntityType<? extends Mob> type, int ticks) {
        ServerLevel level = owner.serverLevel();
        var at = owner.blockPosition().offset(owner.getRandom().nextInt(5) - 2, 0, owner.getRandom().nextInt(5) - 2);
        if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
            at = owner.blockPosition();
        }
        Mob mob = type.spawn(level, at, MobSpawnType.MOB_SUMMONED);
        if (mob == null) {
            return null;
        }
        if (mob instanceof Zombie zombie) {
            var mount = zombie.getVehicle();
            zombie.setBaby(false);
            zombie.stopRiding();
            if (mount != null) {
                mount.discard();
            }
            var reinforce = zombie.getAttribute(Attributes.SPAWN_REINFORCEMENTS_CHANCE);
            if (reinforce != null) {
                reinforce.removeModifiers();
                reinforce.setBaseValue(0);
            }
        }
        mob.setCanPickUpLoot(false);
        mob.getPersistentData().putUUID(OWNER, owner.getUUID());
        mob.getPersistentData().putLong(UNTIL, level.getGameTime() + ticks);
        mob.setPersistenceRequired();
        mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.CHAINMAIL_HELMET));
        mob.setDropChance(EquipmentSlot.HEAD, 0);
        mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 0));
        level.sendParticles(ParticleTypes.SOUL, mob.getX(), mob.getY() + 1, mob.getZ(), 25, 0.3, 0.6, 0.3, 0.02);
        return mob;
    }

    public static boolean servant(Entity entity) {
        return entity.getPersistentData().hasUUID(OWNER);
    }

    public static boolean serves(Entity entity, UUID owner) {
        return servant(entity) && entity.getPersistentData().getUUID(OWNER).equals(owner);
    }

    @SubscribeEvent
    static void tick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel level) || !servant(mob)) {
            return;
        }
        UUID id = mob.getPersistentData().getUUID(OWNER);
        ServerPlayer owner = level.getPlayerByUUID(id) instanceof ServerPlayer player && player.isAlive()
                ? player : null;
        if (owner == null || level.getGameTime() > mob.getPersistentData().getLong(UNTIL)) {
            level.sendParticles(ParticleTypes.SOUL, mob.getX(), mob.getY() + 1, mob.getZ(), 15, 0.3, 0.5, 0.3, 0.02);
            mob.discard();
            return;
        }
        if (mob.tickCount % 10 != 0) {
            return;
        }
        LivingEntity quarry = owner.getLastHurtMob();
        if (!fair(quarry, id) || quarry.distanceToSqr(owner) > 400) {
            quarry = owner.getLastHurtByMob();
        }
        if (!fair(quarry, id)) {
            quarry = level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(12),
                            m -> m instanceof Enemy && fair(m, id)).stream()
                    .min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
        }
        mob.setTarget(quarry);
        if (quarry == null && mob.distanceToSqr(owner) > 36) {
            mob.getNavigation().moveTo(owner, 1.1);
        }
    }

    private static boolean fair(LivingEntity target, UUID owner) {
        if (target instanceof Player other && other.getServer() != null
                && other.level().getPlayerByUUID(owner) instanceof Player master
                && !master.canHarmPlayer(other)) {
            return false;
        }
        return target != null && target.isAlive() && !target.getUUID().equals(owner) && !serves(target, owner);
    }

    @SubscribeEvent
    static void retarget(LivingChangeTargetEvent event) {
        var mob = event.getEntity();
        var target = event.getNewAboutToBeSetTarget();
        if (target != null && servant(mob)) {
            UUID owner = mob.getPersistentData().getUUID(OWNER);
            if (!fair(target, owner)) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    static void spare(LivingIncomingDamageEvent event) {
        var source = event.getSource().getEntity();
        if (source == null) {
            return;
        }
        var victim = event.getEntity();
        if (servant(victim) && serves(victim, source.getUUID())
                || servant(source) && serves(source, victim.getUUID())
                || servant(source) && servant(victim)
                && serves(victim, source.getPersistentData().getUUID(OWNER))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void converting(LivingConversionEvent.Pre event) {
        var entity = event.getEntity();
        if (servant(entity) || entity.getPersistentData().hasUUID("atherium:summoner")) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void drops(LivingDropsEvent event) {
        if (servant(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void experience(LivingExperienceDropEvent event) {
        if (servant(event.getEntity())) {
            event.setCanceled(true);
        }
    }
}
