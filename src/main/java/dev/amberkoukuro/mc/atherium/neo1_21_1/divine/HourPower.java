package dev.amberkoukuro.mc.atherium.neo1_21_1.divine;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellDamage;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Targeting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import java.util.*;

final class HourPower extends Power {
    static final int UNDYING = 260, REMEMBERED = 1200;
    static final ResourceKey<DamageType> DEBT = SpellDamage.type("debt");

    private static final String OWED = "atherium:owed";
    private final Map<UUID, Long> undying = new HashMap<>();
    private final Map<UUID, Map<UUID, List<Harm>>> ledger = new HashMap<>();

    static float debt(ServerPlayer player) {
        return player.getPersistentData().getFloat(OWED);
    }

    private static void owe(ServerPlayer player, float amount) {
        if (amount < 0.05F) {
            player.getPersistentData().remove(OWED);
        } else {
            player.getPersistentData().putFloat(OWED, amount);
        }
    }

    private boolean undying(ServerPlayer player) {
        return SpellKit.now(player) < undying.getOrDefault(player.getUUID(), 0L);
    }

    @Override
    void wounded(ServerPlayer player, LivingDamageEvent.Pre event) {
        float amount = event.getNewDamage();
        if (amount <= 0) {
            return;
        }
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != player) {
            ledger.computeIfAbsent(player.getUUID(), id -> new HashMap<>())
                    .computeIfAbsent(attacker.getUUID(), id -> new ArrayList<>())
                    .add(new Harm(amount, SpellKit.now(player)));
        }
        if (undying(player)) {
            event.setNewDamage(Math.min(amount, Math.max(0, player.getHealth() - 1)));
        } else if (!event.getSource().is(DEBT)) {
            owe(player, debt(player) + amount);
            event.setNewDamage(0);
        }
    }

    @Override
    void linger(ServerPlayer player) {
        float debt = debt(player);
        if (debt <= 0 || player.tickCount % 10 != 0) {
            return;
        }
        float pay = Math.min(debt, Math.max(1, debt * 0.12F));
        owe(player, debt - pay);
        if (player.isCreative()) {
            return;
        }
        if (player.getHealth() > pay) {
            player.setHealth(player.getHealth() - pay);
        } else {
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().source(DEBT), pay);
        }
    }

    @Override
    void slew(ServerPlayer player, LivingEntity victim) {
        owe(player, debt(player) / 2);
    }

    @Override
    int[] numbers(ServerPlayer player) {
        return new int[]{Math.round(debt(player) * 10),
                (int) Math.max(0, undying.getOrDefault(player.getUUID(), 0L) - SpellKit.now(player))};
    }

    @Override
    boolean miracle(ServerPlayer player) {
        var accounts = ledger.getOrDefault(player.getUUID(), Map.of());
        long since = SpellKit.now(player) - REMEMBERED;
        Map<LivingEntity, Float> owing = new HashMap<>();
        accounts.forEach((id, harms) -> {
            float total = 0;
            for (Harm harm : harms) {
                total += harm.at >= since ? harm.amount : 0;
            }
            if (total > 0 && player.serverLevel().getEntity(id) instanceof LivingEntity e && e.isAlive()) {
                owing.put(e, total);
            }
        });
        if (owing.isEmpty()) {
            player.displayClientMessage(Component.translatable("divine.atherium.thirteenth_hour.miracle.none"), true);
            return false;
        }
        show(player, Cue.of(Divinity.SETTLE).at(middle(player))
                .entities(owing.keySet().stream().mapToInt(LivingEntity::getId).toArray()));
        owing.forEach((debtor, total) -> Divinity.KIT.hurt(player, debtor, total, false));
        accounts.clear();
        owe(player, 0);
        sound(player, player.position(), SoundEvents.BELL_BLOCK, 2, 1.4F);
        sound(player, player.position(), SoundEvents.ANVIL_LAND, 0.5F, 1.8F);
        return true;
    }

    @Override
    boolean defy(ServerPlayer player, DamageSource source) {
        owe(player, 0);
        undying.put(player.getUUID(), SpellKit.now(player) + UNDYING);
        for (LivingEntity e : Targeting.enemies(player, player.position(), 16)) {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, UNDYING, Divinity.great(e) ? 1 : 3));
        }
        show(player, Cue.of(Divinity.STROKES).at(player.position()).duration(UNDYING));
        sound(player, player.position(), SoundEvents.BELL_RESONATE, 2, 0.5F);
        for (int i = 0; i < 13; i++) {
            Divinity.KIT.later(player, 6 + i * 20, owner -> sound(owner, owner.position(), SoundEvents.BELL_BLOCK, 1,
                    0.8F));
        }
        return true;
    }

    @Override
    void forget(UUID player) {
        undying.remove(player);
        ledger.remove(player);
    }

    @Override
    void reset() {
        undying.clear();
        ledger.clear();
    }

    private record Harm(float amount, long at) {
    }
}
