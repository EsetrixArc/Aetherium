package dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit;

/** Something with a cooldown that a spell can be asked to do. Usually an enum implements this. */
public interface Ability {
    /** Also names its icon. */
    String id();

    float mana();

    /** Ticks. */
    int cooldown();

    /** Personal Entropy it builds. */
    default float entropy() {
        return 0;
    }
}
