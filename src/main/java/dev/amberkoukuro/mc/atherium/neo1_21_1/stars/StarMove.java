package dev.amberkoukuro.mc.atherium.neo1_21_1.stars;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.FormKit;

public enum StarMove implements FormKit.Move {
    PIN_STAR("pin_star", 2, 6),
    TWIN_STARS("twin_stars", 4, 8),
    SHOOTING_STAR("shooting_star", 6, 12),
    ERASE("erase", 0, 8),
    DRAW_LINE("draw_line", 0, 12),
    ORBIT("orbit", 8, 10);

    private final String id;
    private final float mana;
    private final int lockout;

    StarMove(String id, float mana, int lockout) {
        this.id = id;
        this.mana = mana;
        this.lockout = lockout;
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
    public int lockout() {
        return lockout;
    }
}
