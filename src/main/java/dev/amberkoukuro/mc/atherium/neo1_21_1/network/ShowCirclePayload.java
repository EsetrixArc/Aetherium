package dev.amberkoukuro.mc.atherium.neo1_21_1.network;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ShowCirclePayload(ResourceLocation ritual) implements CustomPacketPayload {
    public static final Type<ShowCirclePayload> TYPE = new Type<>(Atherium.id("show_circle"));
    public static final StreamCodec<ByteBuf, ShowCirclePayload> STREAM_CODEC =
            ResourceLocation.STREAM_CODEC.map(ShowCirclePayload::new, ShowCirclePayload::ritual);

    @Override
    public Type<ShowCirclePayload> type() {
        return TYPE;
    }
}
