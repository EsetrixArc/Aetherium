package dev.amberkoukuro.mc.atherium.neo1_21_1.spell;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.Entropy;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.item.FocusItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.MagicData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.School;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Milestone;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Progress;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

public final class Casting {
    public static final String STEP_KEY = "atherium:stepReady";
    private static final String OVERCAST_KEY = "atherium:overcastHeld";
    private static final String READY_KEY = "atherium:castReady";

    private Casting() {
    }

    public static boolean waiting(ServerPlayer player) {
        return player.level().getGameTime() < player.getPersistentData().getLong(READY_KEY);
    }

    public static void startWait(ServerPlayer player, int ticks) {
        long now = player.level().getGameTime();
        player.getPersistentData().putLong(READY_KEY, now + ticks);
        int step = (int) (player.getPersistentData().getLong(STEP_KEY) - now);
        for (var entry : ModItems.ITEMS.getEntries()) {
            Item item = entry.get();
            if (item instanceof FocusItem || item == ModItems.stack("spell_gauntlet").getItem()
                    || item == ModItems.stack("grimoire").getItem()) {
                boolean folding = item == ModItems.stack("folding_staff").getItem();
                player.getCooldowns().addCooldown(item, folding ? Math.max(ticks, step) : ticks);
            }
        }
    }

    public static void setOvercasting(ServerPlayer player, boolean held) {
        player.getPersistentData().putBoolean(OVERCAST_KEY, held);
    }

    public static boolean isOvercasting(ServerPlayer player) {
        return player.getPersistentData().getBoolean(OVERCAST_KEY);
    }

    public static float cost(ServerPlayer player, Spell spell, FocusParts focus) {
        float cost = spell.cost();
        if (focus.color() == CrystalColor.ARCANE) {
            cost *= 0.9F;
        }
        if (focus.color() == CrystalColor.VOID && player.level().getMaxLocalRawBrightness(player.blockPosition()) < 8) {
            cost *= 0.8F;
        }
        if (focus.shape() == CrystalShape.CRESCENT && player.level().getMoonPhase() == 4) {
            cost *= 0.6F;
        }
        if (Magic.get(player).attuned.contains(spell.school.id())) {
            cost *= 0.9F;
        }
        School imprint = RegionData.of(player.serverLevel()).imprint(player.serverLevel(), player.blockPosition());
        if (imprint == spell.school) {
            cost *= 0.85F;
        } else if (imprint != null && opposite(imprint) == spell.school) {
            cost *= 1.15F;
        }
        return cost;
    }

    public static boolean foldStep(ServerPlayer player, int reach) {
        return GrantedEffects.foldStep(player, reach);
    }

    public static CastResult cast(ServerPlayer player, Spell spell, FocusParts focus) {
        MagicData data = Magic.get(player);
        if (!data.known.contains(spell.id()) || !spell.implemented()) {
            return CastResult.UNAVAILABLE;
        }
        if (spell == Spell.MANA_SHIELD && Mana.get(player).shield()) {
            Mana.setShield(player, false);
            return CastResult.SUCCESS;
        }
        float cost = cost(player, spell, focus);
        boolean overcast = !player.isCreative() && Mana.get(player).mana() < cost;
        if (overcast && !player.getPersistentData().getBoolean(OVERCAST_KEY)) {
            return CastResult.NO_MANA;
        }

        float power = focus.power();
        if (focus.shape() == CrystalShape.CRESCENT && player.level().getMoonPhase() == 0) {
            power *= 1.4F;
        }
        CastResult result = spell.effect.apply(new CastContext(player, focus, power));
        if (result != CastResult.SUCCESS) {
            return result;
        }

        if (overcast) {
            overcast(player, spell, cost - Mana.get(player).mana(), focus);
            Mana.get(player).set(0);
            Mana.sync(player);
        } else {
            Mana.tryConsume(player, cost);
        }
        aftermath(player, spell, focus, power);
        Progress.complete(player, Milestone.FIRST_CAST);
        return CastResult.SUCCESS;
    }

    private static void overcast(ServerPlayer player, Spell spell, float shortfall, FocusParts focus) {
        MagicData data = Magic.get(player);
        int now = (int) (player.level().getGameTime() / 20);
        int stack = now - data.count("overcastAt") < Config.OVERCAST_WINDOW_SECONDS.get()
                ? data.increment("overcastStack") : 1;
        data.counters.put("overcastStack", stack);
        data.counters.put("overcastAt", now);
        RegionData.of(player.serverLevel()).drain(player.serverLevel(), player.blockPosition(), shortfall * 2,
                player.getGameProfile().getName());
        float entropy = shortfall * 0.5F * stack * (focus.frame() == FocusFrame.BLACK_FORK ? 2 : 1);
        addEntropy(player, entropy, spell.school, focus);
    }

    private static void aftermath(ServerPlayer player, Spell spell, FocusParts focus, float power) {
        var level = player.serverLevel();
        MagicData data = Magic.get(player);
        data.increment("mastery." + spell.id());
        RegionData.of(level).addImprint(level, player.blockPosition(), spell.school, 1);
        if (spell.school == School.OCCULT) {
            data.forbidden++;
        }
        if (focus.color() == CrystalColor.VOID) {
            addEntropy(player, 1, spell.school, focus);
        }
        boolean echo = data.increment("casts") % 5 == 0
                && ModItems.has(player, "echo_ring");
        boolean star = focus.shape() == CrystalShape.STAR && data.count("casts") % 4 == 0;
        if (echo || star) {
            spell.effect.apply(new CastContext(player, focus, power));
        }
        if (Entropy.tier(data.entropy) != Entropy.Tier.STABLE
                && player.getRandom().nextFloat() < data.entropy / 400) {
            Entropy.surge(player);
        }
    }

    private static void addEntropy(ServerPlayer player, float amount, School school, FocusParts focus) {
        float scale = focus.attachment() == FocusAttachment.CLOTH_WRAPS ? 0.75F : 1;
        Entropy.add(player, amount * scale, school);
    }

    private static School opposite(School school) {
        return switch (school) {
            case VERDANCY -> School.NECROMANCY;
            case NECROMANCY -> School.VERDANCY;
            case ELEMENTALISM -> School.CHRONOMANCY;
            case CHRONOMANCY -> School.ELEMENTALISM;
            case ARCANA -> School.OCCULT;
            case OCCULT -> School.ARCANA;
            case ASTRAL -> School.ILLUSION;
            case ILLUSION -> School.ASTRAL;
            case THAUMATURGY -> School.VERDANCY;
        };
    }
}
