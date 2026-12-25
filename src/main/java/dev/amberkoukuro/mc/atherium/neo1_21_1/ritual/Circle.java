package dev.amberkoukuro.mc.atherium.neo1_21_1.ritual;

import dev.amberkoukuro.mc.atherium.neo1_21_1.block.ChalkBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.PedestalBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.PedestalEntity;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.PillarBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public final class Circle {
    private Circle() {
    }

    public static List<BlockPos> ring(BlockPos focus, int radius) {
        List<BlockPos> out = new ArrayList<>();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (inside(x, z, radius) && edge(x, z, radius)) {
                    out.add(focus.offset(x, 0, z));
                }
            }
        }
        return out;
    }

    public static boolean inside(double x, double z, int radius) {
        return x * x + z * z <= (radius + 0.5) * (radius + 0.5);
    }

    private static boolean edge(int x, int z, int radius) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!inside(x + dx, z + dz, radius)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static List<BlockPos> pedestals(Level level, BlockPos focus, int radius) {
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(focus.offset(-radius, -1, -radius),
                focus.offset(radius, 1, radius))) {
            if (inside(pos.getX() - focus.getX(), pos.getZ() - focus.getZ(), radius)
                    && level.getBlockEntity(pos) instanceof PedestalEntity) {
                out.add(pos.immutable());
            }
        }
        return out;
    }

    public static List<Gap> gaps(Level level, BlockPos focus, Tier tier) {
        List<Gap> out = new ArrayList<>();
        for (BlockPos spot : ring(focus, tier.radius)) {
            if (!marked(level, spot)) {
                out.add(new Gap(spot, Part.CHALK));
            }
        }
        for (int[] at : tier.pillars()) {
            BlockPos base = stands(level, focus.offset(at[0], 0, at[1]));
            for (int y = 0; y < tier.pillarHeight; y++) {
                BlockPos block = base.above(y);
                if (!level.getBlockState(block).is(ModBlocks.get("ritual_pillar"))) {
                    out.add(new Gap(block, Part.PILLAR));
                }
            }
        }
        return out;
    }

    private static boolean marked(Level level, BlockPos spot) {
        for (int y = -1; y <= 1; y++) {
            BlockState state = level.getBlockState(spot.above(y));
            if (state.getBlock() instanceof ChalkBlock || state.getBlock() instanceof PedestalBlock
                    || state.getBlock() instanceof PillarBlock) {
                return true;
            }
        }
        return false;
    }

    public static BlockPos stands(Level level, BlockPos spot) {
        for (int y : new int[]{-1, 0, 1}) {
            if (level.getBlockState(spot.above(y)).is(ModBlocks.get("ritual_pillar"))) {
                return spot.above(y);
            }
        }
        return spot;
    }

    public enum Part {CHALK, PILLAR, PEDESTAL, FOCUS}

    public record Gap(BlockPos pos, Part part) {
    }
}
