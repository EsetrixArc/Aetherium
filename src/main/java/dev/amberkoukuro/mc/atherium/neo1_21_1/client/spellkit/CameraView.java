package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public record CameraView(Vec3 position, float yaw, float pitch) {
    static Vec3 blocked(Minecraft mc, Vec3 look, Vec3 from) {
        Vec3 start = look.add(from.subtract(look).normalize().scale(Math.min(2.5, look.distanceTo(from) / 2)));
        var result = mc.level.clip(new ClipContext(start, from, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                mc.player));
        return result.getType() == HitResult.Type.MISS ? null : result.getLocation();
    }

    public static CameraView looking(Vec3 from, Vec3 at) {
        Vec3 way = at.subtract(from);
        return new CameraView(from, (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90,
                (float) -(Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG));
    }
}
