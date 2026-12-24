package dev.amberkoukuro.mc.atherium.neo1_21_1.spell;

import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Short-range teleport along the line of sight that never goes through walls. */
final class Blink {
    private static final double STEP = 0.5;
    private static final double[] LIFTS = {0, 0.5, 1};

    static boolean blink(ServerPlayer player, double range) {
        Vec3 from = player.position();
        Vec3 look = player.getLookAngle();
        // Try the furthest spot first and come closer until the player fits.
        for (double distance = range; distance >= 1; distance -= STEP) {
            for (double lift : LIFTS) {
                Vec3 target = from.add(look.scale(distance)).add(0, lift, 0);
                if (fits(player, target)) {
                    teleport(player, target);
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean fits(ServerPlayer player, Vec3 target) {
        var level = player.serverLevel();
        BlockPos pos = BlockPos.containing(target);
        if (!level.isLoaded(pos) || !level.getWorldBorder().isWithinBounds(pos) || level.isOutsideBuildHeight(pos)) {
            return false;
        }
        Vec3 eyes = target.add(0, player.getEyeHeight(), 0);
        ClipContext sight = new ClipContext(player.getEyePosition(), eyes,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player);
        return level.clip(sight).getType() == HitResult.Type.MISS
                && level.noCollision(player, player.getBoundingBox().move(target.subtract(player.position())));
    }

    private static void teleport(ServerPlayer player, Vec3 target) {
        effects(player);
        player.stopRiding();
        player.teleportTo(target.x, target.y, target.z);
        player.resetFallDistance();
        effects(player);
    }

    private static void effects(ServerPlayer player) {
        player.serverLevel().sendParticles(ParticleTypes.REVERSE_PORTAL,
                player.getX(), player.getY() + 1, player.getZ(), 30, 0.3, 0.6, 0.3, 0.02);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.BLINK.get(), SoundSource.PLAYERS, 0.8F, 1);
    }

    private Blink() {}
}
