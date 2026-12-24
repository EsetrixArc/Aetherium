package dev.amberkoukuro.mc.atherium.neo1_21_1.spell;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.Entropy;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.CrystalColor;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.CrystalShape;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusAttachment;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusFrame;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusParts;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.MagicData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.School;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;

/** The one path every cast takes: knowledge, cost, overcasting, effect, then the consequences. */
public final class Casting {
    private static final String OVERCAST_KEY = "atherium:overcastHeld";

    public static void setOvercasting(ServerPlayer player, boolean held) {
        player.getPersistentData().putBoolean(OVERCAST_KEY, held);
    }

    public static boolean isOvercasting(ServerPlayer player) {
        return player.getPersistentData().getBoolean(OVERCAST_KEY);
    }

    /** Cost after biome-independent modifiers: crystal, frame, attunement and Land Imprint. */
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

    public static CastResult cast(ServerPlayer player, Spell spell, FocusParts focus) {
        MagicData data = Magic.get(player);
        if (!data.known.contains(spell.id()) || !spell.implemented()) {
            return CastResult.UNAVAILABLE;
        }
        // Dropping the shield is always free.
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
        return CastResult.SUCCESS;
    }

    /** Pulls raw Aether through the body. Each overcast in a short window costs more Entropy. */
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
        data.increment("mastery." + spell.id()); // TODO spell mastery: pick upgrades at milestones.
        RegionData.of(level).addImprint(level, player.blockPosition(), spell.school, 1);
        if (spell.school == School.OCCULT) {
            data.forbidden++;
        }
        if (focus.color() == CrystalColor.VOID) {
            addEntropy(player, 1, spell.school, focus);
        }
        // Echo ring repeats every 5th spell, the star crystal every 4th.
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

    private Casting() {}
}
