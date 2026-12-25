package dev.amberkoukuro.mc.atherium.neo1_21_1;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final DoubleValue MAX_MANA = value("mana.maxMana", 100, 1, 10_000);
    public static final DoubleValue MANA_REGEN = value("mana.regenPerSecond", 2, 0, 10_000);
    public static final DoubleValue BOLT_COST = value("arcaneBolt.cost", 10, 0, 10_000);
    public static final IntValue BOLT_COOLDOWN = ticks("arcaneBolt.cooldownTicks", 10);
    public static final DoubleValue BOLT_DAMAGE = value("arcaneBolt.damage", 6, 0, 1_000);
    public static final DoubleValue BLINK_COST = value("blink.cost", 20, 0, 10_000);
    public static final IntValue BLINK_COOLDOWN = ticks("blink.cooldownTicks", 30);
    public static final DoubleValue BLINK_RANGE = value("blink.range", 8, 1, 64);
    public static final DoubleValue SHIELD_COST = value("manaShield.activationCost", 5, 0, 10_000);
    public static final IntValue SHIELD_COOLDOWN = ticks("manaShield.cooldownTicks", 10);
    public static final DoubleValue SHIELD_UPKEEP = value("manaShield.upkeepPerSecond", 1, 0, 10_000);
    public static final DoubleValue SHIELD_MANA_PER_DAMAGE = value("manaShield.manaPerDamage", 3, 0.1, 1_000);
    public static final DoubleValue BLADE_DAMAGE = value("ninefoldBlade.damageMultiplier", 1, 0, 100);
    public static final DoubleValue BLADE_COST = value("ninefoldBlade.manaMultiplier", 1, 0, 100);
    public static final DoubleValue BLADE_COOLDOWN = value("ninefoldBlade.cooldownMultiplier", 1, 0, 100);
    public static final DoubleValue BLADE_UPKEEP = value("ninefoldBlade.upkeepPerSecondAloft", 2.5, 0, 1_000);
    public static final DoubleValue REALM_DAMAGE = value("realmCollapse.damageMultiplier", 1, 0, 100);
    public static final DoubleValue REALM_COST = value("realmCollapse.manaMultiplier", 1, 0, 100);
    public static final DoubleValue REALM_COOLDOWN = value("realmCollapse.cooldownMultiplier", 1, 0, 100);
    public static final DoubleValue REALM_UPKEEP = value("realmCollapse.upkeepPerSecond", 1, 0, 1_000);
    public static final DoubleValue CATACLYSM_DAMAGE = value("cataclysm.damageMultiplier", 1, 0, 100);
    public static final DoubleValue CATACLYSM_COST = value("cataclysm.manaMultiplier", 1, 0, 100);
    public static final DoubleValue CATACLYSM_COOLDOWN = value("cataclysm.cooldownMultiplier", 1, 0, 100);
    public static final BooleanValue CATACLYSM_TERRAIN = BUILDER
            .comment("Whether the falling star digs a crater. It spares containers and spawn protection.")
            .define("cataclysm.terrainDamage", true);
    public static final BooleanValue CATACLYSM_FIRE = BUILDER.define("cataclysm.lingeringFire", true);
    public static final IntValue CATACLYSM_RADIUS = BUILDER.defineInRange("cataclysm.craterRadius", 16, 3, 32);
    public static final Tuning OVERLAP = tuning("matrixOverlap"), CHRONOS = tuning("chronos"),
            MAW = tuning("abyssalMaw"), HOUR = tuning("thirteenthHour"), GLASS = tuning("hallOfGlass"),
            STARS = tuning("starCartographer"), DECK = tuning("foolsDeck");
    public static final BooleanValue DIVINE_POWERS = BUILDER
            .comment("The god-powers of the great workings: what they do while held, their sneak and use, and how "
                    + "each refuses its bearer's death.")
            .define("divine.godPowers", true);
    public static final BooleanValue DIVINE_SKY = BUILDER
            .comment("Whether the Twin Realm Astrolabe may turn day to night, for everyone in the world.")
            .define("divine.mayTurnTheSky", true);
    public static final BooleanValue GATING = BUILDER
            .comment("Whether rites, the desk and the great weapons wait for the stage that opens them. Creative ignores this.")
            .define("progression.gating", true);
    public static final DoubleValue MANA_PER_STAGE = value("progression.manaPerStage", 25, 0, 1_000);
    public static final BooleanValue JOURNAL_ON_JOIN = BUILDER
            .comment("Whether a new player is handed a research journal.")
            .define("progression.journalOnFirstJoin", true);
    public static final BooleanValue FIELD_BOSSES = BUILDER
            .comment("Whether the field bosses turn up on their own: with thunder, at night, on rich land. "
                    + "Their rites work either way.")
            .define("progression.fieldBossEvents", true);
    public static final DoubleValue RITE_LENGTH = value("rituals.lengthMultiplier", 1, 0.1, 10);
    public static final BooleanValue RITE_TRIALS = BUILDER
            .comment("Whether greater and grand rites draw creatures that must be kept out of the circle.")
            .define("rituals.trials", true);
    public static final DoubleValue AETHER_CAPACITY = value("world.aetherPerRegion", 1000, 1, 1_000_000);
    public static final DoubleValue AETHER_REGEN = value("world.aetherRegenPerSecond", 0.5, 0, 10_000);
    public static final BooleanValue AETHER_DEPLETION = BUILDER.define("world.aetherDepletion", true);
    public static final BooleanValue LAND_IMPRINT = BUILDER.define("world.landImprint", true);
    public static final DoubleValue IMPRINT_THRESHOLD = value("world.imprintThreshold", 50, 1, 100_000);
    public static final IntValue OVERCAST_WINDOW_SECONDS = ticks("world.overcastWindowSeconds", 30);
    public static final IntValue SCAR_COOLDOWN_DAYS = ticks("world.scarCooldownDays", 3);
    static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {}

    private static Tuning tuning(String section) {
        return new Tuning(value(section + ".damageMultiplier", 1, 0, 100),
                value(section + ".manaMultiplier", 1, 0, 100), value(section + ".cooldownMultiplier", 1, 0, 100));
    }

    private static DoubleValue value(String name, double def, double min, double max) {
        return BUILDER.defineInRange(name, def, min, max);
    }

    private static IntValue ticks(String name, int def) {
        return BUILDER.defineInRange(name, def, 0, 72_000);
    }

    public record Tuning(DoubleValue damage, DoubleValue cost, DoubleValue cooldown) {
    }
}
