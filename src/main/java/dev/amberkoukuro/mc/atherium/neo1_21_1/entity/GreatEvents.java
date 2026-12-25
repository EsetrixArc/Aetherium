package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.function.Predicate;

@EventBusSubscriber(modid = Atherium.MODID)
final class GreatEvents {
    @SubscribeEvent
    static void limit(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof Creature creature && creature.brain() instanceof GreatFight fight
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setNewDamage(fight.limit(creature, event.getNewDamage()));
        }
    }

    @SubscribeEvent
    static void might(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer) || !(event.getSource().getEntity() instanceof Creature from)
                || !(from.level() instanceof ServerLevel level)) {
            return;
        }
        if (from.getPersistentData().hasUUID("atherium:summoner")
                && level.getEntity(from.getPersistentData().getUUID("atherium:summoner")) instanceof Creature boss) {
            from = boss;
        }
        if (from.brain() instanceof GreatFight fight && fight.might() != 1) {
            event.setAmount(event.getAmount() * fight.might());
        }
    }

    @SubscribeEvent
    static void felt(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof Creature creature && creature.brain() instanceof GreatFight fight) {
            fight.felt(creature, event.getNewDamage());
        }
    }

    private static void leave(ServerPlayer player, Predicate<GreatFight> gone) {
        for (Creature boss : player.serverLevel().getEntitiesOfClass(Creature.class,
                player.getBoundingBox().inflate(64), c -> c.brain() instanceof GreatFight fight
                        && fight.involves(player))) {
            GreatFight fight = (GreatFight) boss.brain();
            if (gone.test(fight)) {
                fight.lost(player);
            }
        }
    }

    @SubscribeEvent
    static void pearl(EntityTeleportEvent.EnderPearl event) {
        leave(event.getPlayer(), fight -> fight.flat(event.getTarget()) > fight.radius());
    }

    @SubscribeEvent
    static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            leave(player, fight -> true);
        }
    }
}
