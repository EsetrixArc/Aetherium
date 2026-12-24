package dev.amberkoukuro.mc.atherium.neo1_21_1.focus;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** The swappable parts of a wand, staff or sceptre. Stored on the item; new parts slot in here. */
public record FocusParts(CrystalColor color, CrystalShape shape, FocusAttachment attachment, FocusFrame frame) {
    public static final Codec<FocusParts> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("color").forGetter(p -> p.color.id()),
            Codec.STRING.fieldOf("shape").forGetter(p -> p.shape.id()),
            Codec.STRING.optionalFieldOf("attachment", "none").forGetter(p -> p.attachment.id()),
            Codec.STRING.optionalFieldOf("frame", "prongs").forGetter(p -> p.frame.id())
    ).apply(i, (color, shape, attachment, frame) -> new FocusParts(
            CrystalColor.valueOf(color.toUpperCase(Locale.ROOT)),
            CrystalShape.valueOf(shape.toUpperCase(Locale.ROOT)),
            FocusAttachment.valueOf(attachment.toUpperCase(Locale.ROOT)),
            FocusFrame.valueOf(frame.toUpperCase(Locale.ROOT)))));
    public static final StreamCodec<ByteBuf, FocusParts> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    public static final FocusParts WAND = new FocusParts(
            CrystalColor.ARCANE, CrystalShape.SHARD, FocusAttachment.NONE, FocusFrame.PRONGS);
    public static final FocusParts STAFF = new FocusParts(
            CrystalColor.AZURE, CrystalShape.CLUSTER, FocusAttachment.NONE, FocusFrame.WINGED);
    public static final FocusParts SCEPTRE = new FocusParts(
            CrystalColor.EMBER, CrystalShape.SHARD, FocusAttachment.NONE, FocusFrame.SKULL);

    public FocusParts withCrystal(CrystalColor color, CrystalShape shape) {
        return new FocusParts(color, shape, attachment, frame);
    }

    public FocusParts withAttachment(FocusAttachment attachment) {
        return new FocusParts(color, shape, attachment, frame);
    }

    public FocusParts withFrame(FocusFrame frame) {
        return new FocusParts(color, shape, attachment, frame);
    }

    /** Staffs are stronger than wands; some frames shift it further. */
    public float power() {
        float power = frame.kind == FocusFrame.Kind.WAND ? 1 : 1.25F;
        if (frame == FocusFrame.BLACK_FORK) {
            power *= 1.25F;
        } else if (frame == FocusFrame.TWIN) {
            power *= 0.85F;
        }
        return power;
    }
}
