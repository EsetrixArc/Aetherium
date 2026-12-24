package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Where a cutscene wants the camera this frame. CameraMixin applies it. */
public record CameraView(Vec3 position, float yaw, float pitch) {
    public static CameraView looking(Vec3 from, Vec3 at) {
        Vec3 way = at.subtract(from);
        return new CameraView(from, (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90,
                (float) -(Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG));
    }
}
