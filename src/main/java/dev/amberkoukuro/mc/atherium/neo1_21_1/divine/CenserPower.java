package dev.amberkoukuro.mc.atherium.neo1_21_1.divine;

import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

import java.util.*;

final class CenserPower extends Power {
    static final double GRASP = 14;
    static final int HELD = 120;
    private static final int REMEMBERED = 30;
    private final Map<UUID, Deque<Footing>> footings = new HashMap<>();
    private final Map<UUID, Grip> grips = new HashMap<>();

    @Override
    void aura(ServerPlayer player) {
        if (player.tickCount % 20 == 0) {
            remember(player);
        }
        if (player.getY() < player.level().getMinBuildHeight() - 16) {
            surface(player, 0);
        }
    }

    private void remember(ServerPlayer player) {
        BlockPos under = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
        if (!player.onGround() || player.level().getBlockState(under).getCollisionShape(player.level(), under)
                .isEmpty() || player.isInLava()) {
            return;
        }
        Deque<Footing> list = footings.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
        list.addFirst(new Footing(player.level().dimension(), player.position()));
        while (list.size() > REMEMBERED) {
            list.removeLast();
        }
    }

    private void surface(ServerPlayer player, double away) {
        Vec3 to = null;
        for (Iterator<Footing> it = footings.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>()).iterator();
             it.hasNext(); ) {
            Footing f = it.next();
            if (f.dimension != player.level().dimension()) {
                continue;
            }
            to = f.at;
            if (f.at.distanceTo(player.position()) >= away) {
                break;
            }
        }
        if (to == null && player.getY() >= player.level().getMinBuildHeight()) {
            to = player.position();
        } else if (to == null) {
            BlockPos spawn = player.level().dimension() == Level.END ? ServerLevel.END_SPAWN_POINT
                    : player.serverLevel().getSharedSpawnPos();
            to = Vec3.atBottomCenterOf(spawn).add(0, 1, 0);
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0));
        }
        show(player, Cue.of(Divinity.SWALLOW).at(middle(player)).points(to.add(0, 1, 0)));
        player.teleportTo(to.x, to.y, to.z);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        sound(player, to, SoundEvents.PORTAL_TRAVEL, 0.3F, 1.8F);
    }

    @Override
    void slew(ServerPlayer player, LivingEntity victim) {
        player.heal(4);
        var mana = Mana.get(player);
        mana.set(mana.mana() + 10);
        Mana.sync(player);
    }

    @Override
    void drops(ServerPlayer player, LivingDropsEvent event) {
        if (event.getEntity() instanceof Player) {
            return;
        }
        List<ItemEntity> taken = new ArrayList<>();
        for (ItemEntity item : event.getDrops()) {
            ItemStack stack = item.getItem().copy();
            player.getInventory().add(stack);
            if (stack.isEmpty()) {
                taken.add(item);
            } else {
                item.setItem(stack);
            }
        }
        event.getDrops().removeAll(taken);
        if (!taken.isEmpty()) {
            sound(player, player.position(), SoundEvents.ITEM_PICKUP, 0.6F, 0.6F);
        }
    }

    @Override
    boolean miracle(ServerPlayer player) {
        List<LivingEntity> found = Targeting.enemies(player, player.position(), GRASP);
        if (found.isEmpty()) {
            player.displayClientMessage(Component.translatable("divine.atherium.abyssal_censer.miracle.none"), true);
            return false;
        }
        Map<UUID, Boolean> held = new HashMap<>();
        for (LivingEntity e : found) {
            boolean great = Divinity.great(e);
            held.put(e.getUUID(), great);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, HELD, great ? 1 : 6));
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, HELD, great ? 0 : 9));
        }
        grips.put(player.getUUID(), new Grip(held, SpellKit.now(player) + HELD));
        show(player, Cue.of(Divinity.HANDS).at(player.position())
                .entities(found.stream().mapToInt(LivingEntity::getId).toArray()).duration(HELD));
        sound(player, player.position(), SoundEvents.WARDEN_EMERGE, 1.5F, 1.4F);
        sound(player, player.position(), SoundEvents.SCULK_SHRIEKER_SHRIEK, 1, 0.7F);
        return true;
    }

    @Override
    void linger(ServerPlayer player) {
        Grip grip = grips.get(player.getUUID());
        if (grip == null) {
            return;
        }
        if (SpellKit.now(player) >= grip.until) {
            grips.remove(player.getUUID());
            return;
        }
        ServerLevel level = player.serverLevel();
        grip.held.forEach((id, great) -> {
            if (!great && level.getEntity(id) instanceof LivingEntity e && e.isAlive()) {
                e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
                e.hurtMarked = true;
                if (e instanceof Mob mob) {
                    mob.getNavigation().stop();
                }
            }
        });
    }

    @Override
    boolean defy(ServerPlayer player, DamageSource source) {
        for (LivingEntity e : Targeting.enemies(player, player.position(), 8)) {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 6));
        }
        player.setHealth(player.getMaxHealth());
        surface(player, 8);
        return true;
    }

    @Override
    void forget(UUID player) {
        footings.remove(player);
        grips.remove(player);
    }

    @Override
    void reset() {
        footings.clear();
        grips.clear();
    }

    private record Footing(ResourceKey<Level> dimension, Vec3 at) {
    }

    private record Grip(Map<UUID, Boolean> held, long until) {
    }
}
