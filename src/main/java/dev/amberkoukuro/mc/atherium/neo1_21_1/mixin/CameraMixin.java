package dev.amberkoukuro.mc.atherium.neo1_21_1.mixin;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.KingScene;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.CameraView;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Cutscene;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Places the cutscene camera every frame. The player stays the camera entity, so their movement is
 * still sent to the server while they are walked along.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    private boolean detached;

    @Shadow
    protected abstract void setPosition(Vec3 position);

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "setup", at = @At("TAIL"))
    private void atherium$cutscene(BlockGetter level, Entity entity, boolean thirdPerson, boolean mirrored,
            float partialTick, CallbackInfo info) {
        CameraView view = KingScene.view(partialTick);
        if (view == null) {
            view = Cutscene.view(partialTick);
        }
        if (view != null) {
            setRotation(view.yaw(), view.pitch());
            setPosition(view.position());
            // A path that ends back in the player's eyes would otherwise show the inside of their head.
            if (view.position().distanceToSqr(entity.getEyePosition(partialTick)) < 1.2 * 1.2) {
                detached = false;
            }
        }
    }
}
