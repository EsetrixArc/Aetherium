package dev.amberkoukuro.mc.atherium.neo1_21_1.deck;

import java.util.Locale;

public enum Card {
    MAGICIAN, PRIESTESS, EMPRESS, EMPEROR, HIEROPHANT, LOVERS, CHARIOT, STRENGTH, HERMIT, WHEEL, JUSTICE,
    HANGED_MAN, DEATH, TEMPERANCE, DEVIL, TOWER, STAR, MOON, SUN, JUDGEMENT;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public enum Reading {
        ECLIPSE(SUN, MOON), RUIN(DEVIL, TOWER), TILL_DEATH(LOVERS, DEATH), ROYAL_COURT(EMPRESS, EMPEROR),
        QUIET_PATH(HERMIT, STAR), FINAL_WEIGHING(JUSTICE, JUDGEMENT);

        private final Card a, b;

        Reading(Card a, Card b) {
            this.a = a;
            this.b = b;
        }

        public static Reading of(Card first, Card second) {
            for (Reading r : values()) {
                if (r.a == first && r.b == second || r.b == first && r.a == second) {
                    return r;
                }
            }
            return null;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
