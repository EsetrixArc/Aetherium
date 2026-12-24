package dev.amberkoukuro.mc.atherium.neo1_21_1.realm;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Ability;
import java.util.Locale;

/** Three skills and two ultimates, in the order of the ability keys. */
public enum RealmAbility implements Ability {
    INVERSION(20, 20 * 20, 3),
    HEAVENS_GATE(25, 30 * 20, 4),
    DUAL_ASCENSION(30, 60 * 20, 6),
    REALM_COLLAPSE(60, 120 * 20, 12),
    ZERO_HOUR(70, 150 * 20, 14);

    private final float mana, entropy;
    private final int cooldown;

    RealmAbility(float mana, int cooldown, float entropy) {
        this.mana = mana;
        this.cooldown = cooldown;
        this.entropy = entropy;
    }

    @Override
    public String id() {
        return name().toLowerCase(Locale.ROOT);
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
