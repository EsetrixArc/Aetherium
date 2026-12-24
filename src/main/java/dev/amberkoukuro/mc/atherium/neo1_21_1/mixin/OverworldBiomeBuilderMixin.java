package dev.amberkoukuro.mc.atherium.neo1_21_1.mixin;

import com.mojang.datafixers.util.Pair;
import dev.amberkoukuro.mc.atherium.neo1_21_1.world.HollowWood;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.OverworldBiomeBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * NeoForge has no way to add a biome to the Overworld, so take over half of the dark forest (the
 * negative weirdness side) for the Hollow Wood.
 */
@Mixin(OverworldBiomeBuilder.class)
public abstract class OverworldBiomeBuilderMixin {
    @ModifyVariable(method = "addBiomes", at = @At("HEAD"), argsOnly = true)
    private Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> atherium$hollowWood(
            Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> out) {
        if (HollowWood.BOOTSTRAPPING.get()) {
            return out;
        }
        return pair -> out.accept(pair.getSecond() == Biomes.DARK_FOREST && pair.getFirst().weirdness().max() <= 0
                ? Pair.of(pair.getFirst(), HollowWood.BIOME)
                : pair);
    }
}
