package dev.amberkoukuro.mc.atherium.neo1_21_1.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.KingScene;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Cutscene;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A cutscene camera should not bob with the player's footsteps. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true)
    private void atherium$steady(PoseStack pose, float partialTick, CallbackInfo info) {
        if (KingScene.filming() || Cutscene.filming()) {
            info.cancel();
        }
    }
}
