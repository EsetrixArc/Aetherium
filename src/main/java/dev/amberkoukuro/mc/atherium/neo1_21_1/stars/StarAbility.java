package dev.amberkoukuro.mc.atherium.neo1_21_1.stars;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Ability;

public enum StarAbility implements Ability {
    NIGHT_CHART("night_chart", 20, 40 * 20, 0),
    FIXED_POINT("fixed_point", 15, 30 * 20, 0),
    REDRAW("redraw_heavens", 45, 120 * 20, 8),
    CONSTELLATION("constellation", 60, 150 * 20, 12);

    private final String id;
    private final float mana, entropy;
    private final int cooldown;

    StarAbility(String id, float mana, int cooldown, float entropy) {
        this.id = id;
        this.mana = mana;
        this.cooldown = cooldown;
        this.entropy = entropy;
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public float mana() {
        return mana;
    }

    @Override
    public int cooldown() {
        return cooldown;
    }

    @Override
    public float entropy() {
        return entropy;
    }
}
