package dev.amberkoukuro.mc.atherium.neo1_21_1.divine;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Targeting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;

final class AstrolabePower extends Power {
    static final int TURNING = 40;

    static boolean day(ServerLevel level) {
        long time = level.getDayTime() % 24000;
        return time < 12500 || time > 23500;
    }

    private static void give(ServerPlayer player, Holder<MobEffect> effect, int ticks, int level) {
        player.addEffect(new MobEffectInstance(effect, ticks, level, false, false, true));
    }

    static void set(ServerLevel level, long time) {
        level.setDayTime(time);
        var packet = new ClientboundSetTimePacket(level.getGameTime(), level.getDayTime(),
                level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT));
        level.players().forEach(p -> {
            if (p.connection != null) {
                p.connection.send(packet);
            }
        });
    }

    @Override
    void aura(ServerPlayer player) {
        if (player.tickCount % 10 != 0) {
            return;
        }
        boolean both = player.level().dimensionType().hasFixedTime();
        if (both || day(player.serverLevel())) {
            give(player, MobEffects.FIRE_RESISTANCE, 40, 0);
            give(player, MobEffects.REGENERATION, 60, 1);
            player.clearFire();
        }
        if (both || !day(player.serverLevel())) {
            give(player, MobEffects.NIGHT_VISION, 260, 0);
            give(player, MobEffects.MOVEMENT_SPEED, 40, 1);
        }
    }

    @Override
    boolean mayTarget(ServerPlayer player, Mob mob) {
        return day(player.serverLevel()) || mob.getLastHurtByMob() == player || Divinity.great(mob);
    }

    @Override
    boolean miracle(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (!Config.DIVINE_SKY.get() || level.dimensionType().hasFixedTime()) {
            player.displayClientMessage(Component.translatable("divine.atherium.twin_astrolabe.miracle.none"), true);
            return false;
        }
        long from = level.getDayTime();
        long target = day(level) ? 18000 : 6000;
        long turn = Math.floorMod(target - from % 24000, 24000L);
        for (int i = 1; i <= TURNING; i++) {
            double k = (double) i / TURNING;
            double eased = k * k * (3 - 2 * k);
            Divinity.KIT.later(player, i, owner -> set(owner.serverLevel(), from + Math.round(turn * eased)));
        }
        level.setWeatherParameters(12000, 0, false, false);
        show(player, Cue.of(Divinity.TURN).at(player.position()).duration(TURNING));
        sound(player, player.position(), SoundEvents.BEACON_POWER_SELECT, 2, 0.6F);
        sound(player, player.position(), SoundEvents.BELL_RESONATE, 2, 0.7F);
        return true;
    }

    @Override
    boolean defy(ServerPlayer player, DamageSource source) {
        ServerLevel level = player.serverLevel();
        if (Config.DIVINE_SKY.get() && !level.dimensionType().hasFixedTime()) {
            set(level, level.getDayTime() + 12000);
        }
        for (LivingEntity e : Targeting.enemies(player, player.position(), 12)) {
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
            Vec3 out = Targeting.heading(player, e.position().subtract(player.position()));
            SpellKit.shove(e, out.x * 1.6, 0.5, out.z * 1.6);
            if (e instanceof Mob mob) {
                mob.setTarget(null);
            }
        }
        show(player, Cue.of(Divinity.ECLIPSE).at(middle(player)));
        sound(player, player.position(), SoundEvents.END_PORTAL_SPAWN, 0.5F, 1.6F);
        return true;
    }
}
