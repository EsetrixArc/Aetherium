package dev.amberkoukuro.mc.atherium.neo1_21_1.network;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record MagicSyncPayload(CompoundTag data) implements CustomPacketPayload {
    public static final Type<MagicSyncPayload> TYPE = new Type<>(Atherium.id("magic_sync"));
    public static final StreamCodec<ByteBuf, MagicSyncPayload> STREAM_CODEC =
            ByteBufCodecs.TRUSTED_COMPOUND_TAG.map(MagicSyncPayload::new, MagicSyncPayload::data);

    @Override
    public Type<MagicSyncPayload> type() {
        return TYPE;
    }
}
