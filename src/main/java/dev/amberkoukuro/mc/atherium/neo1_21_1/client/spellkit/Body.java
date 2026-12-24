package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** A player's own frame, for placing things round them: x to their right, y up, z ahead. */
public record Body(Vec3 origin, Vec3 right, Vec3 ahead) {
    public static Body of(Player player, float partial) {
        float yaw = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
        Vec3 ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        return new Body(player.getPosition(partial), new Vec3(-ahead.z, 0, ahead.x), ahead);
    }

    public Vec3 dir(double x, double y, double z) {
        return right.scale(x).add(0, y, 0).add(ahead.scale(z));
    }

    public Vec3 point(double x, double y, double z) {
        return origin.add(dir(x, y, z));
    }
}
