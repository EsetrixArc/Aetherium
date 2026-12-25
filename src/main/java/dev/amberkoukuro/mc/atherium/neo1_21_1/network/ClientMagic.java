package dev.amberkoukuro.mc.atherium.neo1_21_1.network;

import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.MagicData;
import net.minecraft.nbt.NbtOps;

public final class ClientMagic {
    private static MagicData data = new MagicData();

    private ClientMagic() {
    }

    static void accept(MagicSyncPayload payload) {
        data = MagicData.CODEC.parse(NbtOps.INSTANCE, payload.data()).result().orElse(data);
    }

    public static MagicData get() {
        return data;
    }

    static void clear() {
        data = new MagicData();
    }
}
