package dev.amberkoukuro.mc.atherium.neo1_21_1.network;

public final class ClientMana {
    private static ManaSyncPayload state;

    private ClientMana() {
    }

    static void accept(ManaSyncPayload payload) {
        state = payload;
    }

    public static ManaSyncPayload get() {
        return state;
    }

    public static void clear() {
        state = null;
        ClientMagic.clear();
    }
}
