package dev.amberkoukuro.mc.atherium.neo1_21_1.mixin;

import dev.amberkoukuro.mc.atherium.neo1_21_1.world.HollowWood;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Marks vanilla's own registry bootstrap, which must not mention modded biomes. */
@Mixin(MultiNoiseBiomeSourceParameterLists.class)
public abstract class BiomeListBootstrapMixin {
    @Inject(method = "bootstrap", at = @At("HEAD"))
    private static void atherium$begin(CallbackInfo info) {
        HollowWood.BOOTSTRAPPING.set(true);
    }

    @Inject(method = "bootstrap", at = @At("RETURN"))
    private static void atherium$end(CallbackInfo info) {
        HollowWood.BOOTSTRAPPING.set(false);
    }
}
