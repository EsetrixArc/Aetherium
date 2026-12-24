package dev.amberkoukuro.mc.atherium.neo1_21_1.cataclysm;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Ability;

public enum CataclysmAbility implements Ability {
    FALLING_STAR;

    @Override
    public String id() {
        return "falling_star";
    }

    @Override
    public float mana() {
        return 80;
    }

    @Override
    public int cooldown() {
        return 90 * 20;
    }

    @Override
    public float entropy() {
        return 15;
    }
}
