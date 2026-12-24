package dev.amberkoukuro.mc.atherium.neo1_21_1;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

/** Server config: balance values, synced to clients by NeoForge. */
public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    static {
        BUILDER.push("mana");
    }
    public static final DoubleValue MAX_MANA = value("maxMana", 100, 1, 10_000);
    public static final DoubleValue MANA_REGEN = value("regenPerSecond", 2, 0, 10_000);

    static {
        BUILDER.pop().push("arcaneBolt");
    }
    public static final DoubleValue BOLT_COST = value("cost", 10, 0, 10_000);
    public static final IntValue BOLT_COOLDOWN = ticks("cooldownTicks", 10);
    public static final DoubleValue BOLT_DAMAGE = value("damage", 6, 0, 1_000);

    static {
        BUILDER.pop().push("blink");
    }
    public static final DoubleValue BLINK_COST = value("cost", 20, 0, 10_000);
    public static final IntValue BLINK_COOLDOWN = ticks("cooldownTicks", 30);
    public static final DoubleValue BLINK_RANGE = value("range", 8, 1, 64);

    static {
        BUILDER.pop().push("manaShield");
    }
    public static final DoubleValue SHIELD_COST = value("activationCost", 5, 0, 10_000);
    public static final IntValue SHIELD_COOLDOWN = ticks("cooldownTicks", 10);
    public static final DoubleValue SHIELD_UPKEEP = value("upkeepPerSecond", 1, 0, 10_000);
    public static final DoubleValue SHIELD_MANA_PER_DAMAGE = value("manaPerDamage", 3, 0.1, 1_000);

    static {
        BUILDER.pop().push("ninefoldBlade");
    }
    public static final DoubleValue BLADE_DAMAGE = value("damageMultiplier", 1, 0, 100);
    public static final DoubleValue BLADE_COST = value("manaMultiplier", 1, 0, 100);
    public static final DoubleValue BLADE_COOLDOWN = value("cooldownMultiplier", 1, 0, 100);
    public static final DoubleValue BLADE_UPKEEP = value("upkeepPerSecondAloft", 2.5, 0, 1_000);

    static {
        BUILDER.pop().push("realmCollapse");
    }
    public static final DoubleValue REALM_DAMAGE = value("damageMultiplier", 1, 0, 100);
    public static final DoubleValue REALM_COST = value("manaMultiplier", 1, 0, 100);
    public static final DoubleValue REALM_COOLDOWN = value("cooldownMultiplier", 1, 0, 100);
    public static final DoubleValue REALM_UPKEEP = value("upkeepPerSecond", 1, 0, 1_000);

    static {
        BUILDER.pop().push("cataclysm");
    }
    public static final DoubleValue CATACLYSM_DAMAGE = value("damageMultiplier", 1, 0, 100);
    public static final DoubleValue CATACLYSM_COST = value("manaMultiplier", 1, 0, 100);
    public static final DoubleValue CATACLYSM_COOLDOWN = value("cooldownMultiplier", 1, 0, 100);
    public static final BooleanValue CATACLYSM_TERRAIN = BUILDER
            .comment("Whether the falling star digs a crater. It spares containers and spawn protection.")
            .define("terrainDamage", true);
    public static final BooleanValue CATACLYSM_FIRE = BUILDER.define("lingeringFire", true);
    public static final IntValue CATACLYSM_RADIUS = BUILDER.defineInRange("craterRadius", 16, 3, 32);

    static {
        BUILDER.pop().push("world");
    }
    public static final DoubleValue AETHER_CAPACITY = value("aetherPerRegion", 1000, 1, 1_000_000);
    public static final DoubleValue AETHER_REGEN = value("aetherRegenPerSecond", 0.5, 0, 10_000);
    public static final BooleanValue AETHER_DEPLETION = BUILDER.define("aetherDepletion", true);
    public static final BooleanValue LAND_IMPRINT = BUILDER.define("landImprint", true);
    public static final DoubleValue IMPRINT_THRESHOLD = value("imprintThreshold", 50, 1, 100_000);
    public static final IntValue OVERCAST_WINDOW_SECONDS = ticks("overcastWindowSeconds", 30);
    public static final IntValue SCAR_COOLDOWN_DAYS = ticks("scarCooldownDays", 3);

    static {
        BUILDER.pop();
    }

    static final ModConfigSpec SPEC = BUILDER.build();

    private static DoubleValue value(String name, double def, double min, double max) {
        return BUILDER.defineInRange(name, def, min, max);
    }

    private static IntValue ticks(String name, int def) {
        return BUILDER.defineInRange(name, def, 0, 72_000);
    }

    private Config() {}
}
