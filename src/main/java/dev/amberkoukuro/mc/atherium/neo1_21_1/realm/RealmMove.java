package dev.amberkoukuro.mc.atherium.neo1_21_1.realm;

/** The eight things attack does in the form. Times are ticks from the start of the move. */
public enum RealmMove {
    // mana, hit, lockout, length, damage
    LANCE(3, 6, 7, 20, 12),
    CRESCENT(4, 6, 8, 24, 15),
    CONVERGENCE(8, 10, 14, 30, 30),
    PINCER(12, 14, 18, 40, 45),
    RAIN(7, 9, 14, 40, 7),
    SLASH(5, 6, 10, 22, 18),
    TIDE(7, 5, 14, 36, 16),
    BURST(8, 7, 16, 30, 22);

    public final float mana, damage;
    public final int hit;
    /** How soon another move may start. */
    public final int lockout;
    public final int length;

    RealmMove(float mana, int hit, int lockout, int length, float damage) {
        this.mana = mana;
        this.hit = hit;
        this.lockout = lockout;
        this.length = length;
        this.damage = damage;
    }

    /** Stars of the rain and crescents of the tide, and how far apart in time they land. */
    public static final int RAIN_SHARDS = 9, TIDE_COUNT = 9, GAP = 2;
}
