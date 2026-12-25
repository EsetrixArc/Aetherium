package dev.amberkoukuro.mc.atherium.neo1_21_1.overlap;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Ability;

public enum OverlapAbility implements Ability {
    MATRIX_OVERLAP;

    @Override
    public String id() {
        return "matrix_overlap";
    }

    @Override
    public float mana() {
        return 40;
    }

    @Override
    public int cooldown() {
        return 30 * 20;
    }

    @Override
    public float entropy() {
        return 6;
    }
}
