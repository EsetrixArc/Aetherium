package dev.amberkoukuro.mc.atherium.neo1_21_1.network;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Overcasting is deliberate: the client says when the key is held. */
public record OvercastPayload(boolean held) implements CustomPacketPayload {
    public static final Type<OvercastPayload> TYPE = new Type<>(Atherium.id("overcast"));
    public static final StreamCodec<ByteBuf, OvercastPayload> STREAM_CODEC =
            ByteBufCodecs.BOOL.map(OvercastPayload::new, OvercastPayload::held);

    @Override
    public Type<OvercastPayload> type() {
        return TYPE;
    }
}
