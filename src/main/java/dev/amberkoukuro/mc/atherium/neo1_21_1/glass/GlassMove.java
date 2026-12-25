package dev.amberkoukuro.mc.atherium.neo1_21_1.glass;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.FormKit;

public enum GlassMove implements FormKit.Move {
    SHARD("shard", 3, 8),
    SWAP("swap", 6, 10),
    SPLINTER_FAN("splinter_fan", 7, 16),
    FALSE_PANE("false_pane", 6, 10),
    REFLECT("reflect", 0, 2),
    BROKEN_IMAGE("broken_image", 9, 14);

    private final String id;
    private final float mana;
    private final int lockout;

    GlassMove(String id, float mana, int lockout) {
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
