package dev.amberkoukuro.mc.atherium.neo1_21_1.ritual;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

public final class Rituals {
    public static final ResourceKey<Registry<Ritual>> REGISTRY = ResourceKey.createRegistryKey(Atherium.id("ritual"));

    private Rituals() {
    }

    public static void register(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(REGISTRY, Ritual.CODEC, Ritual.CODEC);
    }
}
