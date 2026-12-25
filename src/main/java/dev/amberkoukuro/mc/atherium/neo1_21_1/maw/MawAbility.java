package dev.amberkoukuro.mc.atherium.neo1_21_1.maw;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Ability;

public enum MawAbility implements Ability {
    VOID_BELOW;

    @Override
    public String id() {
        return "void_below";
    }

    @Override
    public float mana() {
        return 55;
    }

    @Override
    public int cooldown() {
        return 75 * 20;
    }

    @Override
    public float entropy() {
        return 8;
    }
}
