package dev.amberkoukuro.mc.atherium.neo1_21_1.sword;

/**
 * Everything a flying sword can do. The server deals the damage and the client animates it, both from
 * these numbers. Times are in ticks from the moment the strike starts.
 */
public enum SwordStrike {
    // mana, hit, lockout, length, damage
    SLASH(2, 5, 6, 16, 7),
    CROSS(3, 7, 8, 18, 11),
    FALL(4, 8, 10, 22, 12),
    SCISSOR(6, 8, 12, 22, 16),
    LANCE(6, 6, 18, 30, 4.5F),
    WHIRL(5, 6, 11, 18, 10),
    /** The dancing swords leaving their wings. */
    RELEASE(0, 12, 0, 30, 8),
    /** One sword out of the Heavenly Array. */
    SHOT(0, 12, 0, 20, 5),
    /** A planted sword of the domain rising to cut. */
    CUT(0, 5, 0, 12, 5),
    /** The single sword the whole domain becomes. */
    EXECUTE(0, 20, 0, 44, 30);

    public final float mana;
    public final int hit;
    /** How soon another move may start. */
    public final int lockout;
    public final int length;
    public final float damage;

    SwordStrike(float mana, int hit, int lockout, int length, float damage) {
        this.mana = mana;
        this.hit = hit;
        this.lockout = lockout;
        this.length = length;
        this.damage = damage;
    }

    /** Thrusts of the Lance land this far apart. */
    public static final int LANCE_GAP = 2;
}
