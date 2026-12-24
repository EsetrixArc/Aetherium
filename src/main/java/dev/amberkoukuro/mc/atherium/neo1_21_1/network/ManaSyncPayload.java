package dev.amberkoukuro.mc.atherium.neo1_21_1.network;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ManaSyncPayload(float mana, float max, boolean shield, float entropy, float aether)
        implements CustomPacketPayload {
    public static final Type<ManaSyncPayload> TYPE = new Type<>(Atherium.id("mana_sync"));
    public static final StreamCodec<ByteBuf, ManaSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, ManaSyncPayload::mana,
            ByteBufCodecs.FLOAT, ManaSyncPayload::max,
            ByteBufCodecs.BOOL, ManaSyncPayload::shield,
            ByteBufCodecs.FLOAT, ManaSyncPayload::entropy,
            ByteBufCodecs.FLOAT, ManaSyncPayload::aether,
            ManaSyncPayload::new);

    @Override
    public Type<ManaSyncPayload> type() {
        return TYPE;
    }
}
