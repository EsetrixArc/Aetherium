package dev.amberkoukuro.mc.atherium.neo1_21_1.residue;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

public final class ResidueEvents {
    @SubscribeEvent
    static void damage(LivingIncomingDamageEvent event) {
        // The first hit ends a Suspend.
        if (event.getEntity() instanceof Mob mob && mob.getPersistentData().contains("atherium:suspendedUntil")) {
            wake(mob);
        }
        Crits.roll(event);
    }

    @SubscribeEvent
    static void heal(LivingHealEvent event) {
        if (event.getEntity().level().getGameTime()
                < event.getEntity().getPersistentData().getLong("atherium:noHealUntil")) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void tick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity) || entity.level().isClientSide) {
            return;
        }
        var data = entity.getPersistentData();
        if (entity.tickCount % 20 == 0 && entity.hasEffect(Residue.CURRENT.effect())) {
            entity.invulnerableTime = 0;
            entity.hurt(entity.damageSources().magic(), data.getFloat(Residues.CURRENT_DAMAGE));
        }
        if (entity instanceof Mob mob && data.contains("atherium:suspendedUntil")
                && entity.level().getGameTime() >= data.getLong("atherium:suspendedUntil")) {
            wake(mob);
        }
    }

    private static void wake(Mob mob) {
        mob.setNoAi(false);
        mob.getPersistentData().remove("atherium:suspendedUntil");
    }

    private ResidueEvents() {}
}
