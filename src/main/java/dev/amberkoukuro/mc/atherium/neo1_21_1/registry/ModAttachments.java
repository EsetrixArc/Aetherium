package dev.amberkoukuro.mc.atherium.neo1_21_1.registry;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.ManaData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.MagicData;
import java.util.function.Supplier;
import net.minecraft.nbt.NbtOps;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Atherium.MODID);

    /** Saved with the player. Not copied on death, so you respawn with full mana and no shield. */
    public static final Supplier<AttachmentType<ManaData>> MANA = ATTACHMENTS.register("mana",
            () -> AttachmentType.builder(() -> new ManaData()).serialize(ManaData.CODEC).build());

    /** Knowledge survives death; only personal Entropy is lost. */
    public static final Supplier<AttachmentType<MagicData>> MAGIC = ATTACHMENTS.register("magic",
            () -> AttachmentType.builder(() -> new MagicData()).serialize(MagicData.CODEC)
                    .copyHandler((data, holder, provider) -> {
                        MagicData copy = MagicData.CODEC.parse(NbtOps.INSTANCE,
                                MagicData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow()).getOrThrow();
                        copy.entropy = 0;
                        return copy;
                    })
                    .copyOnDeath()
                    .build());

    private ModAttachments() {}
}
