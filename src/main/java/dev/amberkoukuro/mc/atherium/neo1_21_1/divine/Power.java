package dev.amberkoukuro.mc.atherium.neo1_21_1.divine;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.UUID;

abstract class Power {
    static void show(ServerPlayer player, Cue.Builder cue) {
        Divinity.KIT.broadcast(player, cue);
    }

    static void sound(ServerPlayer player, Vec3 at, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume,
                pitch);
    }

    static Vec3 middle(LivingEntity e) {
        return e.position().add(0, e.getBbHeight() / 2, 0);
    }

    void aura(ServerPlayer player) {
    }

    void linger(ServerPlayer player) {
    }

    void lose(ServerPlayer player) {
    }

    abstract boolean miracle(ServerPlayer player);

    abstract boolean defy(ServerPlayer player, DamageSource source);

    void struck(ServerPlayer player, LivingIncomingDamageEvent event) {
    }

    void wounded(ServerPlayer player, LivingDamageEvent.Pre event) {
    }

    void slew(ServerPlayer player, LivingEntity victim) {
    }

    void drops(ServerPlayer player, LivingDropsEvent event) {
    }

    boolean mayTarget(ServerPlayer player, Mob mob) {
        return true;
    }

    int[] numbers(ServerPlayer player) {
        return new int[0];
    }

    void forget(UUID player) {
    }

    void reset() {
    }
}
