package dev.amberkoukuro.mc.atherium.neo1_21_1.mixin;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ScreenFx;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
    private void atherium$noClouds(CallbackInfo info) {
        if (ScreenFx.skyReplaced()) {
            info.cancel();
        }
    }
}
