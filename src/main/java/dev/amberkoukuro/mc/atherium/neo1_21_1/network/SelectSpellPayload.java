package dev.amberkoukuro.mc.atherium.neo1_21_1.network;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The radial wheel picked a spell. The server checks it is actually known. */
public record SelectSpellPayload(String spell) implements CustomPacketPayload {
    public static final Type<SelectSpellPayload> TYPE = new Type<>(Atherium.id("select_spell"));
    public static final StreamCodec<ByteBuf, SelectSpellPayload> STREAM_CODEC =
            ByteBufCodecs.STRING_UTF8.map(SelectSpellPayload::new, SelectSpellPayload::spell);

    @Override
    public Type<SelectSpellPayload> type() {
        return TYPE;
    }
}
