package dev.amberkoukuro.mc.atherium.neo1_21_1.hour;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Ability;

public enum HourAbility implements Ability {
    REWIND("hour_rewind", 15, 25 * 20, 6),
    OVERTIME("overtime", 20, 40 * 20, 0),
    THIRTEENTH_BELL("thirteenth_bell", 25, 0, 25),
    MIDNIGHT("midnight", 60, 150 * 20, 12);

    private final String id;
    private final float mana, entropy;
    private final int cooldown;

    HourAbility(String id, float mana, int cooldown, float entropy) {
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
