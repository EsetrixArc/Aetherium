package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** The parts of the Hollow King's encounter that happen to players. */
@EventBusSubscriber(modid = Atherium.MODID)
final class EncounterEvents {
    private static Creature kingOf(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(Creature.class, player.getBoundingBox().inflate(64),
                        k -> k.encounter() != null && k.isAlive() && k.encounter().involves(player))
                .stream().findFirst().orElse(null);
    }

    /** Nothing hurts you while a cutscene has your controls. */
    @SubscribeEvent
    static void protect(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            Creature king = kingOf(player);
            if (king != null && king.stage() != KingEncounter.Stage.FIGHT
                    && (king.stage() != KingEncounter.Stage.EXECUTION || event.getSource().getEntity() != king
                            || player.getPersistentData().getBoolean(KingEncounter.DOOMED))) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            Creature king = kingOf(player);
            if (king != null && king.encounter().execute(king, player)) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    static void pearl(EntityTeleportEvent.EnderPearl event) {
        ServerPlayer player = event.getPlayer();
        Creature king = kingOf(player);
        if (king != null && king.arena().radius(event.getTarget()) > 5.2) {
            king.encounter().fled(player);
        }
    }

    @SubscribeEvent
    static void quitDoomed(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && player.getPersistentData().getBoolean(KingEncounter.DOOMED)) {
            player.getPersistentData().remove(KingEncounter.DOOMED);
            player.kill();
        }
    }
}
