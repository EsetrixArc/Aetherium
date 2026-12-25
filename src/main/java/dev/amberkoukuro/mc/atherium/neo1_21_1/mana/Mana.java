package dev.amberkoukuro.mc.atherium.neo1_21_1.mana;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.CrystalColor;
import dev.amberkoukuro.mc.atherium.neo1_21_1.item.FocusItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.network.ManaSyncPayload;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModAttachments;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModSounds;
import dev.amberkoukuro.mc.atherium.neo1_21_1.ritual.RiteEffects;
import dev.amberkoukuro.mc.atherium.neo1_21_1.stars.StarCartographer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.network.PacketDistributor;

public final class Mana {
    public static final String SPENT = "manaSpent";
    public static final String STARVED = "atherium:starvedUntil";

    private Mana() {
    }

    public static ManaData get(ServerPlayer player) {
        return player.getData(ModAttachments.MANA);
    }

    public static boolean tryConsume(ServerPlayer player, float cost) {
        if (player.isCreative()) {
            return true;
        }
        ManaData data = get(player);
        if (data.mana() < cost) {
            return false;
        }
        data.set(data.mana() - cost);
        sync(player);
        return true;
    }

    public static void setShield(ServerPlayer player, boolean active) {
        ManaData data = get(player);
        if (data.shield() == active) {
            return;
        }
        data.setShield(active);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                (active ? ModSounds.SHIELD_ON : ModSounds.SHIELD_OFF).get(), SoundSource.PLAYERS, 0.8F, 1);
        sync(player);
    }

    public static void tick(ServerPlayer player) {
        ManaData data = get(player);
        float tide = player.hasEffect(RiteEffects.MOONLIT) ? RiteEffects.MANA : 0;
        boolean turned = tide != data.tide();
        data.setTide(tide);
        float before = data.mana();
        if (data.shield()) {
            if (!player.isCreative()) {
                data.set(before - Config.SHIELD_UPKEEP.get().floatValue() / 20);
                if (data.mana() <= 0) {
                    setShield(player, false);
                }
            }
        } else {
            regenerate(player, data);
        }
        if (turned || data.mana() != before) {
            sync(player);
        }
    }

    private static void regenerate(ServerPlayer player, ManaData data) {
        float before = data.mana();
        if (before >= data.cap()) {
            return;
        }
        var level = player.serverLevel();
        if (player.getPersistentData().getLong(STARVED) > level.getGameTime()) {
            return;
        }
        var regions = RegionData.of(level);
        float rate = Config.MANA_REGEN.get().floatValue() * (0.25F + 0.75F * regions.fraction(level, player.blockPosition()));
        if (player.isShiftKeyDown() && player.getDeltaMovement().horizontalDistanceSqr() < 0.001) {
            rate *= 2;
        }
        if (ModItems.has(player, "moonstone_pendant") && (level.isNight()
                || StarCartographer.nightCharted(player))) {
            rate *= 1.25F;
        }
        if (player.hasEffect(RiteEffects.MOONLIT)) {
            rate *= RiteEffects.REGEN;
        }
        if (ModItems.has(player, "ley_heart_pendant")) {
            rate *= 1.5F;
        }
        if (player.getMainHandItem().getItem() instanceof FocusItem focus
                && focus.parts(player.getMainHandItem()).color() == CrystalColor.AZURE && player.isInWaterOrRain()) {
            rate *= 1.15F;
        }
        data.set(before + rate / 20);
        regions.drain(level, player.blockPosition(), (data.mana() - before) * 0.1F, player.getGameProfile().getName());
    }

    public static float absorb(ServerPlayer player, float damage) {
        ManaData data = get(player);
        if (!data.shield() || damage <= 0) {
            return damage;
        }
        float perDamage = Config.SHIELD_MANA_PER_DAMAGE.get().floatValue();
        float absorbed = player.isCreative() ? damage : Math.min(damage, data.mana() / perDamage);
        if (!player.isCreative()) {
            data.set(data.mana() - absorbed * perDamage);
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.SHIELD_HIT.get(), SoundSource.PLAYERS, 0.8F, 1);
        if (data.mana() <= 0.001F && !player.isCreative()) {
            setShield(player, false);
        }
        sync(player);
        return damage - absorbed;
    }

    public static void sync(ServerPlayer player) {
        ManaData held = get(player);
        if (held.mana() < held.cap() && Magic.get(player).count(SPENT) == 0) {
            Magic.get(player).counters.put(SPENT, 1);
            Magic.sync(player);
        }
        if (player.connection != null && player.connection.hasChannel(ManaSyncPayload.TYPE)) {
            ManaData data = get(player);
            var level = player.serverLevel();
            PacketDistributor.sendToPlayer(player, new ManaSyncPayload(data.mana(), data.cap(), data.shield(),
                    Magic.get(player).entropy, RegionData.of(level).fraction(level, player.blockPosition())));
        }
    }
}
