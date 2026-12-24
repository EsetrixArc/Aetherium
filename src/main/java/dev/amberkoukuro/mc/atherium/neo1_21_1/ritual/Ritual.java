package dev.amberkoukuro.mc.atherium.neo1_21_1.ritual;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

/**
 * A ritual from data/&lt;namespace&gt;/atherium/ritual/*.json, so packs can add their own.
 * Result is one of: clear_weather, storm, meteor, forget, sanctify, or item:&lt;id&gt;.
 */
public record Ritual(List<ResourceLocation> offerings, int chalk, String result) {
    public static final Codec<Ritual> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.listOf().fieldOf("offerings").forGetter(Ritual::offerings),
            Codec.INT.optionalFieldOf("chalk", 8).forGetter(Ritual::chalk),
            Codec.STRING.fieldOf("result").forGetter(Ritual::result)
    ).apply(i, Ritual::new));
}
