package dev.amberkoukuro.mc.atherium.neo1_21_1.aether;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.deck.FoolsDeck;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.MagicData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.School;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public final class Entropy {
    private Entropy() {
    }

    public static Tier tier(float value) {
        return value >= 100 ? Tier.COLLAPSE : Tier.values()[(int) Math.max(0, value) / 25];
    }

    public static void add(ServerPlayer player, float amount, School cause) {
        MagicData data = Magic.get(player);
        data.entropy = Math.clamp(data.entropy + amount, 0, 100);
        RegionData.of(player.serverLevel()).addEntropy(player.serverLevel(), player.blockPosition(), amount * 0.25F);
        if (data.entropy >= 100) {
            collapse(player, cause);
        }
        Magic.sync(player);
    }

    public static void surge(ServerPlayer player) {
        if (ModItems.has(player, "quiet_bell")
                && player.getRandom().nextBoolean()) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.8F,
                    1.6F);
            player.displayClientMessage(Component.translatable("message.atherium.quiet_bell"), true);
            return;
        }
        FoolsDeck.surged(player);
        switch (player.getRandom().nextInt(5)) {
            case 0 -> player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 60));
            case 1 -> player.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200));
            case 2 -> player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 2));
            case 3 -> player.serverLevel().sendParticles(ParticleTypes.FALLING_WATER,
                    player.getX(), player.getY(), player.getZ(), 200, 3, 0.1, 3, 0);
            default -> player.level().playSound(null, player.blockPosition(),
                    SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, 1, 1);
        }
        player.displayClientMessage(Component.translatable("message.atherium.surge"), true);
    }

    private static void collapse(ServerPlayer player, School cause) {
        MagicData data = Magic.get(player);
        data.entropy = 25;
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 2));
        player.serverLevel().sendParticles(ParticleTypes.SONIC_BOOM, player.getX(), player.getY() + 1,
                player.getZ(), 1, 0, 0, 0, 0);
        long day = player.level().getDayTime() / 24000;
        if (data.lastScar < 0 || day - data.lastScar >= Config.SCAR_COOLDOWN_DAYS.get()) {
            data.lastScar = day;
            Scar scar = Scar.of(cause);
            data.scars.remove(scar.id());
            data.scars.add(scar.id());
            if (data.scars.size() > 3) {
                data.scars.removeFirst();
            }
            player.sendSystemMessage(Component.translatable("message.atherium.scarred", scar.displayName()));
        }
    }

    public enum Tier {STABLE, FRAYED, UNRAVELLING, BREAKING, COLLAPSE}
}
