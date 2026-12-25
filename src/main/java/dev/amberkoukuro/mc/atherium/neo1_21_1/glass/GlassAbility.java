package dev.amberkoukuro.mc.atherium.neo1_21_1.glass;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Ability;

public enum GlassAbility implements Ability {
    SEVEN_OF_ME("seven_of_me", 20, 35 * 20, 4),
    WRONG_SIDE("wrong_side", 18, 30 * 20, 3),
    LOOKS_BACK("looks_back", 45, 120 * 20, 8),
    SHATTERPOINT("shatterpoint", 60, 150 * 20, 12);

    private final String id;
    private final float mana, entropy;
    private final int cooldown;

    GlassAbility(String id, float mana, int cooldown, float entropy) {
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
