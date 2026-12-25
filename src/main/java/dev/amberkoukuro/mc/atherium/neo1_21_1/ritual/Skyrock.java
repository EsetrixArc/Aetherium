package dev.amberkoukuro.mc.atherium.neo1_21_1.ritual;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Skyrock {
    public static final int HEIGHT = 26;
    private static final int RADIUS = 6, DEPTH = 7;
    private static final List<Rising> RISING = new ArrayList<>();

    private Skyrock() {
    }

    static void reset() {
        RISING.clear();
    }

    public static boolean roomFor(ServerLevel level, BlockPos focus) {
        if (focus.getY() + HEIGHT + 9 >= level.getMaxBuildHeight()) {
            return false;
        }
        int solid = 0;
        for (BlockPos pos : BlockPos.betweenClosed(focus.offset(-RADIUS - 1, HEIGHT - DEPTH, -RADIUS - 1),
                focus.offset(RADIUS + 1, HEIGHT + 8, RADIUS + 1))) {
            if (!level.getBlockState(pos).isAir()) {
                solid++;
            }
        }
        return solid < 20;
    }

    static void begin(ServerLevel level, BlockPos focus) {
        BlockPos top = focus.above(HEIGHT);
        List<Map.Entry<BlockPos, BlockState>> blocks = new ArrayList<>(shape(top, focus.getY(), level.getRandom())
                .entrySet());
        blocks.sort((a, b) -> Boolean.compare(hangs(a.getValue()), hangs(b.getValue())) != 0
                ? Boolean.compare(hangs(a.getValue()), hangs(b.getValue()))
                : hangs(a.getValue()) ? Integer.compare(b.getKey().getY(), a.getKey().getY())
                : Integer.compare(a.getKey().getY(), b.getKey().getY()));
        RISING.add(new Rising(level.dimension(), top, blocks, new int[1]));
    }

    private static boolean hangs(BlockState state) {
        return state.is(Blocks.CAVE_VINES) || state.is(Blocks.CAVE_VINES_PLANT);
    }

    static void tick(ServerLevel level) {
        RISING.removeIf(rising -> {
            if (rising.dimension != level.dimension()) {
                return false;
            }
            int from = rising.placed[0], to = Math.min(rising.blocks.size(), from + 16);
            for (int i = from; i < to; i++) {
                var entry = rising.blocks.get(i);
                if (level.getBlockState(entry.getKey()).isAir()) {
                    level.setBlock(entry.getKey(), entry.getValue(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
                if (i % 6 == 0) {
                    level.sendParticles(ParticleTypes.CLOUD, entry.getKey().getX() + 0.5, entry.getKey().getY() + 0.5,
                            entry.getKey().getZ() + 0.5, 2, 0.4, 0.4, 0.4, 0.02);
                }
            }
            rising.placed[0] = to;
            return to >= rising.blocks.size();
        });
    }

    private static Map<BlockPos, BlockState> shape(BlockPos top, int ground, RandomSource random) {
        Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                double r = Math.hypot(x, z) + random.nextDouble() * 0.7;
                if (r > RADIUS) {
                    continue;
                }
                int deep = Math.max(1, (int) Math.round((1 - r / RADIUS) * DEPTH + random.nextDouble() * 1.6));
                for (int d = 0; d <= Math.min(deep, DEPTH); d++) {
                    BlockState state = d == 0 ? Blocks.GRASS_BLOCK.defaultBlockState()
                            : d < 3 ? Blocks.DIRT.defaultBlockState()
                            : random.nextInt(9) == 0 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState()
                            : Blocks.STONE.defaultBlockState();
                    out.put(top.offset(x, -d, z), state);
                }
                if (r > 3 && random.nextInt(14) == 0) {
                    out.put(top.offset(x, -Math.min(deep, DEPTH) - 1, z), Blocks.AMETHYST_CLUSTER.defaultBlockState()
                            .setValue(AmethystClusterBlock.FACING, Direction.DOWN));
                } else if (random.nextInt(9) == 0 && x * x + z * z > 8) {
                    out.put(top.offset(x, 1, z), (random.nextBoolean() ? Blocks.SHORT_GRASS
                            : random.nextBoolean() ? Blocks.ALLIUM : Blocks.AZURE_BLUET).defaultBlockState());
                }
            }
        }
        for (int[] at : new int[][]{{2, 2}, {3, 2}, {2, 3}}) {
            out.put(top.offset(at[0], 0, at[1]), Blocks.WATER.defaultBlockState());
            out.put(top.offset(at[0], -1, at[1]), Blocks.STONE.defaultBlockState());
            out.remove(top.offset(at[0], 1, at[1]));
        }
        for (int[] at : new int[][]{{1, 2}, {1, 3}, {2, 1}, {3, 1}, {4, 2}, {3, 3}, {2, 4}}) {
            out.putIfAbsent(top.offset(at[0], 0, at[1]), Blocks.GRASS_BLOCK.defaultBlockState());
        }
        BlockPos foot = top.offset(-1, 1, -1);
        BlockState log = Blocks.OAK_LOG.defaultBlockState();
        for (int y = 0; y < 5; y++) {
            out.put(foot.above(y), log);
        }
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                for (int y = 3; y <= 6; y++) {
                    if (x * x + z * z + (y - 4) * (y - 4) * 2 <= 6) {
                        out.putIfAbsent(foot.offset(x, y, z), leaves);
                    }
                }
            }
        }
        BlockPos bough = foot.above(2);
        int reach = RADIUS + 1;
        for (int i = 1; i <= reach; i++) {
            out.put(bough.offset(-i, 0, 0), log.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        }
        BlockPos tip = bough.offset(-reach, -1, 0);
        for (BlockPos at = tip; at.getY() >= ground; at = at.below()) {
            boolean last = at.getY() == ground;
            out.put(at, (last ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState()
                    .setValue(CaveVines.BERRIES, at.getY() % 3 == 0));
        }
        return out;
    }

    private record Rising(ResourceKey<Level> dimension, BlockPos centre, List<Map.Entry<BlockPos, BlockState>> blocks,
                          int[] placed) {
    }
}
