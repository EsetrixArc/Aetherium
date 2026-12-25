package dev.amberkoukuro.mc.atherium.neo1_21_1.world;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Set;

public final class AstralWastes {
    public static final ResourceKey<Level> LEVEL =
            ResourceKey.create(Registries.DIMENSION, Atherium.id("astral_wastes"));

    private AstralWastes() {
    }

    public static boolean travel(ServerPlayer player) {
        boolean there = player.level().dimension().equals(LEVEL);
        ServerLevel to = player.server.getLevel(there ? Level.OVERWORLD : LEVEL);
        if (to == null) {
            return false;
        }
        BlockPos at = there ? to.getSharedSpawnPos() : BlockPos.containing(player.getX(), 0, player.getZ());
        to.getChunkAt(at);
        int y = to.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
        player.teleportTo(to, at.getX() + 0.5, y, at.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot());
        return true;
    }
}
