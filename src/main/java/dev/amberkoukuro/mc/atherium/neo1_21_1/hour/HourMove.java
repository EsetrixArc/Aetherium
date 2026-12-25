package dev.amberkoukuro.mc.atherium.neo1_21_1.hour;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.FormKit;

public enum HourMove implements FormKit.Move {
    SECOND_HAND("second_hand", 3, 8),
    BORROWED_MOMENT("borrowed_moment", 5, 8),
    TOLL("toll", 8, 16),
    PENDULUM("pendulum", 8, 22),
    STOPPED_WATCH("stopped_watch", 10, 14),
    MAINSPRING("mainspring", 10, 16);

    private final String id;
    private final float mana;
    private final int lockout;

    HourMove(String id, float mana, int lockout) {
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
