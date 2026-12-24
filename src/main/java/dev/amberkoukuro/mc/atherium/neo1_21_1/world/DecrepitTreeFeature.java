package dev.amberkoukuro.mc.atherium.neo1_21_1.world;

import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.Vec3;

/** A dead tree: a leaning, crooked trunk with bare drooping limbs, or sometimes just a snapped stump. */
public class DecrepitTreeFeature extends Feature<NoneFeatureConfiguration> {
    public DecrepitTreeFeature(com.mojang.serialization.Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos base = context.origin();
        if (!level.getBlockState(base.below()).is(BlockTags.DIRT)) {
            return false;
        }
        grow(of(level), base, context.random());
        return true;
    }

    private static void grow(Ground level, BlockPos base, RandomSource random) {
        BlockState wood = ModBlocks.get("withered_wood").defaultBlockState();

        // The soil around a dead tree is dead too.
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-3, -2, -3), base.offset(3, 0, 3))) {
            if (level.get(pos).is(Blocks.GRASS_BLOCK) && random.nextInt(3) == 0) {
                level.set(pos, (random.nextBoolean() ? Blocks.COARSE_DIRT : Blocks.PODZOL).defaultBlockState());
            }
        }

        boolean snapped = random.nextInt(5) == 0;
        boolean thick = !snapped && random.nextInt(4) == 0;
        int height = snapped ? 2 + random.nextInt(3) : 6 + random.nextInt(6);
        Vec3 lean = new Vec3(random.nextDouble() - 0.5, 0, random.nextDouble() - 0.5).scale(0.5);
        Vec3 at = Vec3.atCenterOf(base);
        for (int y = -1; y < height; y++) {
            BlockPos pos = BlockPos.containing(at.x, base.getY() + y, at.z);
            put(level, pos, wood);
            put(level, BlockPos.containing(at.x - lean.x, pos.getY(), at.z - lean.z), wood);
            if (thick && y < height / 2) {
                put(level, pos.east(), wood);
                put(level, pos.south(), wood);
                put(level, pos.east().south(), wood);
            }
            // Kinks in the trunk.
            if (y > 2 && random.nextInt(3) == 0) {
                lean = lean.add((random.nextDouble() - 0.5) * 0.7, 0, (random.nextDouble() - 0.5) * 0.7);
            }
            at = at.add(lean.x, 0, lean.z);
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (random.nextBoolean()) {
                BlockPos root = base.relative(side);
                put(level, root, wood);
                put(level, root.below(), wood);
                if (random.nextBoolean()) {
                    put(level, root.relative(side).below(), wood);
                }
            }
        }
        if (snapped) {
            return;
        }
        Vec3 crown = at.subtract(lean);
        int limbs = 3 + random.nextInt(3);
        double turn = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < limbs; i++) {
            turn += Math.PI * 2 / limbs + random.nextDouble() - 0.5;
            int start = i == 0 ? height - 1 : height / 2 + random.nextInt(height / 2);
            double back = (height - 1 - start);
            Vec3 tip = new Vec3(crown.x - lean.x * back, base.getY() + start, crown.z - lean.z * back);
            double rise = 0.7;
            int length = 3 + random.nextInt(3);
            for (int step = 0; step < length; step++) {
                Vec3 next = tip.add(Math.cos(turn) * 0.9, rise, Math.sin(turn) * 0.9);
                line(level, tip, next, wood);
                tip = next;
                // Limbs reach up and then sag.
                rise -= 0.3;
                turn += (random.nextDouble() - 0.5) * 0.7;
            }
            BlockPos end = BlockPos.containing(tip);
            if (random.nextInt(4) == 0 && level.get(end.below()).isAir()) {
                put(level, end.below(), Blocks.COBWEB.defaultBlockState());
            }
        }
    }

    /** Steps one axis at a time so limbs never break into disconnected blocks. */
    private static void line(Ground level, Vec3 from, Vec3 to, BlockState state) {
        BlockPos pos = BlockPos.containing(from);
        BlockPos end = BlockPos.containing(to);
        for (int guard = 0; guard < 12 && !pos.equals(end); guard++) {
            int dx = end.getX() - pos.getX(), dy = end.getY() - pos.getY(), dz = end.getZ() - pos.getZ();
            if (Math.abs(dx) >= Math.abs(dy) && Math.abs(dx) >= Math.abs(dz)) {
                pos = pos.offset(Integer.signum(dx), 0, 0);
            } else if (Math.abs(dz) >= Math.abs(dy)) {
                pos = pos.offset(0, 0, Integer.signum(dz));
            } else {
                pos = pos.offset(0, Integer.signum(dy), 0);
            }
            put(level, pos, state);
        }
    }

    private static void put(Ground level, BlockPos pos, BlockState state) {
        BlockState there = level.get(pos);
        if (there.canBeReplaced() || there.is(BlockTags.DIRT) || there.is(Blocks.COBWEB)) {
            level.set(pos, state);
        }
    }

    /** What a tree grows into: the world, or a structure still being drawn. */
    private interface Ground {
        BlockState get(BlockPos pos);

        void set(BlockPos pos, BlockState state);
    }

    private static Ground of(WorldGenLevel level) {
        return new Ground() {
            @Override
            public BlockState get(BlockPos pos) {
                return level.getBlockState(pos);
            }

            @Override
            public void set(BlockPos pos, BlockState state) {
                level.setBlock(pos, state, 2);
            }
        };
    }

    public static void plant(WorldGenLevel level, BlockPos base, RandomSource random) {
        grow(of(level), base, random);
    }

    /** For structures that want a tree on a particular spot. */
    static void plant(Builder.Drawing drawing, BlockPos base, RandomSource random) {
        grow(new Ground() {
            @Override
            public BlockState get(BlockPos pos) {
                return drawing.get(pos);
            }

            @Override
            public void set(BlockPos pos, BlockState state) {
                drawing.set(pos, state);
            }
        }, base, random);
    }
}
