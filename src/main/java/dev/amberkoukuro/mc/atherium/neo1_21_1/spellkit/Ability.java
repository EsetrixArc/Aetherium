package dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit;

public interface Ability {
    String id();

    float mana();

    int cooldown();

    default float entropy() {
        return 0;
    }
}
