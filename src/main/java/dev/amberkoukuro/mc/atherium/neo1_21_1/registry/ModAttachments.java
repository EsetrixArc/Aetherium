package dev.amberkoukuro.mc.atherium.neo1_21_1.registry;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.MagicData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.ManaData;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Atherium.MODID);

    public static final Supplier<AttachmentType<ManaData>> MANA = ATTACHMENTS.register("mana",
            () -> AttachmentType.builder(() -> new ManaData()).serialize(ManaData.CODEC).build());

    public static final Supplier<AttachmentType<MagicData>> MAGIC = ATTACHMENTS.register("magic",
            () -> AttachmentType.builder(() -> new MagicData()).serialize(MagicData.CODEC)
                    .copyOnDeath()
                    .build());

    private ModAttachments() {
    }
}
