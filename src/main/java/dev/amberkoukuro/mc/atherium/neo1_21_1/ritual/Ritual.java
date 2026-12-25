package dev.amberkoukuro.mc.atherium.neo1_21_1.ritual;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Stage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Locale;

public record Ritual(List<ResourceLocation> offerings, Tier tier, String result, List<String> needs, Stage stage) {
    public static final Codec<Ritual> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.listOf().fieldOf("offerings").forGetter(Ritual::offerings),
            Tier.CODEC.optionalFieldOf("tier", Tier.LESSER).forGetter(Ritual::tier),
            Codec.STRING.fieldOf("result").forGetter(Ritual::result),
            Codec.STRING.listOf().optionalFieldOf("needs", List.of()).forGetter(Ritual::needs),
            Codec.STRING.xmap(s -> Stage.valueOf(s.toUpperCase(Locale.ROOT)), Stage::id)
                    .optionalFieldOf("stage", Stage.STUDY).forGetter(Ritual::stage)
    ).apply(instance, Ritual::new));

    public static Component name(ResourceLocation id) {
        return Component.translatable("ritual." + id.getNamespace() + "." + id.getPath());
    }

    public String kind() {
        int colon = result.indexOf(':');
        return colon < 0 ? result : result.substring(0, colon);
    }

    public String argument() {
        int colon = result.indexOf(':');
        return colon < 0 ? "" : result.substring(colon + 1);
    }
}
