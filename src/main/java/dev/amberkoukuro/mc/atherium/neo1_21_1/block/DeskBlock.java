package dev.amberkoukuro.mc.atherium.neo1_21_1.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.Shapes;

/** The deciphering desk: faces whoever places it, with a candle and glyphs rising off the page. */
public class DeskBlock extends InteractiveBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public DeskBlock(Properties properties) {
        super(properties, Shapes.or(Block.box(1, 0, 1, 15, 10, 15), Block.box(0, 10, 0, 16, 13, 16)),
                BlockActions::decipher);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        // The candle stands at the back right of the desk, as seen from the front.
        Direction front = state.getValue(FACING);
        Direction right = front.getCounterClockWise();
        double x = pos.getX() + 0.5 + right.getStepX() * 0.3125 - front.getStepX() * 0.3125;
        double z = pos.getZ() + 0.5 + right.getStepZ() * 0.3125 - front.getStepZ() * 0.3125;
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.SMALL_FLAME, x, pos.getY() + 1.08, z, 0, 0, 0);
        }
        if (random.nextInt(4) == 0) {
            // Enchant glyphs fly from the offset back to the given point: here, into the page.
            level.addParticle(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5,
                    random.nextDouble() - 0.5, random.nextDouble() * 0.4 - 0.5, random.nextDouble() - 0.5);
        }
    }
}
