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
            if (view.position().distanceToSqr(entity.getEyePosition(partialTick)) < 1.2 * 1.2) {
                detached = false;
            }
        }
    }
}
