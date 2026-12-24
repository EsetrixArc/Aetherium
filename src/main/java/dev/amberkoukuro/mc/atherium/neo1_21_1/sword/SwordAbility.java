package dev.amberkoukuro.mc.atherium.neo1_21_1.sword;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Ability;
import java.util.Locale;

/** The two skills and two ultimates, in the order the HUD shows them. */
public enum SwordAbility implements Ability {
    SWORD_DANCE(20, 20 * 20, 0),
    HEAVENLY_ARRAY(35, 30 * 20, 3),
    HEAVENFALL(60, 60 * 20, 8),
    MYRIAD_RETURN(70, 90 * 20, 10);

    private final float mana, entropy;
    private final int cooldown;

    SwordAbility(float mana, int cooldown, float entropy) {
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
