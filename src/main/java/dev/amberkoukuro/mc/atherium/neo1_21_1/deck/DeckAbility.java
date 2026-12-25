package dev.amberkoukuro.mc.atherium.neo1_21_1.deck;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Ability;

public enum DeckAbility implements Ability {
    STACKED_DECK("stacked_deck", 15, 30 * 20, 0),
    DOUBLE_OR_NOTHING("double_or_nothing", 10, 15 * 20, 0),
    THE_FOOL("the_fool", 35, 120 * 20, 20),
    THE_WORLD("the_world", 60, 180 * 20, 12);

    private final String id;
    private final float mana, entropy;
    private final int cooldown;

    DeckAbility(String id, float mana, int cooldown, float entropy) {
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
