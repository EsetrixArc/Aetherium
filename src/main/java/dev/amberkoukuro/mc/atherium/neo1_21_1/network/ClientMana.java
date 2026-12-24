package dev.amberkoukuro.mc.atherium.neo1_21_1.network;

/** What the server last told this client. Plain data, so it is safe to load on a dedicated server. */
public final class ClientMana {
    private static ManaSyncPayload state;

    static void accept(ManaSyncPayload payload) {
        state = payload;
    }

    /** Null until the server has sent something. */
    public static ManaSyncPayload get() {
        return state;
    }

    public static void clear() {
        state = null;
        ClientMagic.clear();
    }

    private ClientMana() {}
}
