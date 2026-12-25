package dev.amberkoukuro.mc.atherium.neo1_21_1.chronos;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Ability;

public enum ChronosAbility implements Ability {
    FROZEN_WORLD;

    @Override
    public String id() {
        return "frozen_world";
    }

    @Override
    public float mana() {
        return 60;
    }

    @Override
    public int cooldown() {
        return 90 * 20;
    }

    @Override
    public float entropy() {
        return 10;
    }
}
