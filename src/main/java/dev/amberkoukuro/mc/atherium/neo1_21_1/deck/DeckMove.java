package dev.amberkoukuro.mc.atherium.neo1_21_1.deck;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.FormKit;

public enum DeckMove implements FormKit.Move {
    PLAY("play", 5, 2),
    FLICK("flick", 2, 8),
    REVERSED("reversed", 8, 10),
    SHUFFLE("shuffle", 6, 2),
    CUT("cut", 0, 6);

    private final String id;
    private final float mana;
    private final int lockout;

    DeckMove(String id, float mana, int lockout) {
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
