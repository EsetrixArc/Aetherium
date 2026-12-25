package dev.amberkoukuro.mc.atherium.neo1_21_1.divine;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Targeting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import java.util.*;

final class LensPower extends Power {
    static final double SIGHT = 48, REACH = 24;
    static final int LINKED = 300;
    private final Map<UUID, Overlay> overlays = new HashMap<>();
    private boolean echoing;

    @Override
    void aura(ServerPlayer player) {
        if (player.tickCount % 10 != 0) {
            return;
        }
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(SIGHT),
                m -> m.isAlive() && m.distanceToSqr(player) < SIGHT * SIGHT)) {
            mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 16, 0, false, false, false));
        }
    }

    @Override
    boolean miracle(ServerPlayer player) {
        List<LivingEntity> found = Targeting.enemies(player, player.position(), REACH);
        if (found.size() < 2) {
            player.displayClientMessage(Component.translatable("divine.atherium.overlap_lens.miracle.none"), true);
            return false;
        }
        overlays.put(player.getUUID(), new Overlay(player, found.stream().map(LivingEntity::getUUID).toList(),
                SpellKit.now(player) + LINKED));
        show(player, Cue.of(Divinity.LINK).at(middle(player))
                .entities(found.stream().mapToInt(LivingEntity::getId).toArray()).duration(LINKED));
        sound(player, player.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 2, 0.7F);
        sound(player, player.position(), SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, 1.5F, 1.5F);
        return true;
    }

    void echo(LivingDamageEvent.Post event) {
        if (echoing || overlays.isEmpty() || event.getNewDamage() <= 0) {
            return;
        }
        LivingEntity struck = event.getEntity();
        for (Overlay overlay : List.copyOf(overlays.values())) {
            if (!overlay.ids.contains(struck.getUUID())) {
                continue;
            }
            echoing = true;
            try {
                List<LivingEntity> others = new ArrayList<>();
                for (UUID id : overlay.ids) {
                    if (!id.equals(struck.getUUID()) && overlay.owner.serverLevel().getEntity(id)
                            instanceof LivingEntity other && other.isAlive()) {
                        others.add(other);
                    }
                }
                others.forEach(e -> Divinity.KIT.hurt(overlay.owner, e, event.getNewDamage(), false));
            } finally {
                echoing = false;
            }
        }
    }

    @Override
    void linger(ServerPlayer player) {
        Overlay overlay = overlays.get(player.getUUID());
        if (overlay != null && SpellKit.now(player) >= overlay.until) {
            overlays.remove(player.getUUID());
        }
    }

    @Override
    boolean defy(ServerPlayer player, DamageSource source) {
        List<LivingEntity> near = Targeting.enemies(player, player.position(), 32);
        if (near.isEmpty()) {
            return false;
        }
        LivingEntity instead = near.getFirst();
        show(player, Cue.of(Divinity.THREAD).at(middle(player)).points(middle(instead)));
        Divinity.KIT.hurt(player, instead,
                Divinity.great(instead) ? instead.getMaxHealth() * 0.2F : instead.getMaxHealth() * 20, false);
        sound(player, player.position(), SoundEvents.ILLUSIONER_CAST_SPELL, 2, 0.6F);
        return true;
    }

    @Override
    void forget(UUID player) {
        overlays.remove(player);
    }

    @Override
    void reset() {
        overlays.clear();
    }

    private record Overlay(ServerPlayer owner, List<UUID> ids, long until) {
    }
}
