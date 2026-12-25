package dev.amberkoukuro.mc.atherium.neo1_21_1.ritual;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;

public final class Dreams {
    public static final int RADIUS = 32;

    private Dreams() {
    }

    static boolean already(ServerLevel level, BlockPos focus, Dream dream) {
        return level.getBiome(focus).is(dream.key());
    }

    static void begin(ServerLevel level, BlockPos focus, Dream dream) {
        Holder<Biome> biome = level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(dream.key());
        List<ChunkAccess> changed = new ArrayList<>();
        for (int cx = focus.getX() - RADIUS >> 4; cx <= focus.getX() + RADIUS >> 4; cx++) {
            for (int cz = focus.getZ() - RADIUS >> 4; cz <= focus.getZ() + RADIUS >> 4; cz++) {
                ChunkAccess chunk = level.getChunk(cx, cz, ChunkStatus.FULL, false);
                if (chunk == null) {
                    continue;
                }
                chunk.fillBiomesFromNoise((x, y, z, sampler) -> {
                    double dx = QuartPos.toBlock(x) + 2 - focus.getX(), dz = QuartPos.toBlock(z) + 2 - focus.getZ();
                    return dx * dx + dz * dz <= RADIUS * RADIUS ? biome : chunk.getNoiseBiome(x, y, z);
                }, level.getChunkSource().randomState().sampler());
                chunk.setUnsaved(true);
                changed.add(chunk);
            }
        }
        level.getChunkSource().chunkMap.resendBiomesForChunks(changed);
        dress(level, focus, dream);
    }

    private static void dress(ServerLevel level, BlockPos focus, Dream dream) {
        RandomSource random = level.getRandom();
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                if (x * x + z * z > RADIUS * RADIUS) {
                    continue;
                }
                BlockPos column = focus.offset(x, 0, z);
                if (!level.isLoaded(column)) {
                    continue;
                }
                BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
                if (Math.abs(at.getY() - focus.getY()) > 12) {
                    continue;
                }
                column(level, at, dream, random);
            }
        }
    }

    private static void column(ServerLevel level, BlockPos at, Dream dream, RandomSource random) {
        BlockPos under = at.below();
        BlockState ground = level.getBlockState(under), here = level.getBlockState(at);
        boolean turf = ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.PODZOL) || ground.is(Blocks.MYCELIUM);
        boolean open = here.isAir() || here.canBeReplaced() && here.getFluidState().isEmpty();
        switch (dream) {
            case WINTER -> {
                if (ground.getFluidState().is(FluidTags.WATER) && ground.getBlock() instanceof LiquidBlock
                        && ground.getFluidState().isSource() && here.isAir()) {
                    level.setBlock(under, Blocks.ICE.defaultBlockState(), Block.UPDATE_ALL);
                } else if (open && (turf || ground.is(BlockTags.DIRT))
                        && Blocks.SNOW.defaultBlockState().canSurvive(level, at)) {
                    clear(level, at, here);
                    level.setBlock(at, Blocks.SNOW.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
            case BLOSSOM -> {
                if (turf && here.isAir() && random.nextInt(3) == 0) {
                    level.setBlock(at, Blocks.PINK_PETALS.defaultBlockState()
                            .setValue(PinkPetalsBlock.AMOUNT, 1 + random.nextInt(4)), Block.UPDATE_ALL);
                }
            }
            case JUNGLE -> {
                if (turf && here.isAir() && random.nextInt(3) == 0) {
                    if (random.nextInt(4) == 0 && level.getBlockState(at.above()).isAir()) {
                        DoublePlantBlock.placeAt(level, Blocks.LARGE_FERN.defaultBlockState(), at, Block.UPDATE_ALL);
                    } else {
                        level.setBlock(at, Blocks.FERN.defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
            }
            case DESERT -> {
                if (turf && open) {
                    clear(level, at, here);
                    boolean hollow = level.getBlockState(under.below()).isAir();
                    level.setBlock(under, (hollow ? Blocks.SANDSTONE : Blocks.SAND).defaultBlockState(),
                            Block.UPDATE_ALL);
                    if (!hollow && random.nextInt(60) == 0) {
                        level.setBlock(at, Blocks.DEAD_BUSH.defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
            }
            case SPORES -> {
                if (turf && open) {
                    clear(level, at, here);
                    level.setBlock(under, Blocks.MYCELIUM.defaultBlockState(), Block.UPDATE_ALL);
                    if (random.nextInt(24) == 0) {
                        level.setBlock(at, (random.nextBoolean() ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM)
                                .defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
            }
        }
    }

    private static void clear(ServerLevel level, BlockPos at, BlockState here) {
        if (!here.isAir()) {
            if (here.getBlock() instanceof DoublePlantBlock) {
                level.setBlock(at.above(), Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    public enum Dream {
        WINTER("snowy_plains", 0xD8F0FF),
        BLOSSOM("cherry_grove", 0xFF9CC8),
        JUNGLE("sparse_jungle", 0x58C848),
        DESERT("desert", 0xF0CC70),
        SPORES("mushroom_fields", 0xC078D8);

        public final String biome;
        public final int colour;

        Dream(String biome, int colour) {
            this.biome = biome;
            this.colour = colour;
        }

        static Dream of(String biome) {
            String path = ResourceLocation.parse(biome).getPath();
            for (Dream dream : values()) {
                if (dream.biome.equals(path)) {
                    return dream;
                }
            }
            throw new IllegalArgumentException("No dream of " + biome);
        }

        ResourceKey<Biome> key() {
            return ResourceKey.create(Registries.BIOME, ResourceLocation.withDefaultNamespace(biome));
        }
    }
}
