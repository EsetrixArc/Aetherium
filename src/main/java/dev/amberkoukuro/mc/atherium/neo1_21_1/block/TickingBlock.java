package dev.amberkoukuro.mc.atherium.neo1_21_1.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.BlockGetter;

/** A block that does its work every couple of seconds. */
public class TickingBlock extends Block {
    public interface Work {
        void run(ServerLevel level, BlockPos pos, BlockState state);
    }

    private static final int PERIOD = 40;
    private final Work work;
    private final VoxelShape shape;

    public TickingBlock(Properties properties, VoxelShape shape, Work work) {
        super(properties.randomTicks());
        this.shape = shape;
        this.work = work;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        level.scheduleTick(pos, this, PERIOD);
    }

    /** World generation places blocks without {@link #onPlace}; a random tick starts those off. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        work.run(level, pos, state);
        level.scheduleTick(pos, this, PERIOD);
    }
}
