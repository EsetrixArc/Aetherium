package dev.amberkoukuro.mc.atherium.neo1_21_1.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * A chalk stroke. It joins chalk and ritual blocks on any of its four sides; a stroke with nothing
 * to join runs the way its drawer was facing.
 */
public class ChalkBlock extends CarpetBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final BooleanProperty[] SIDES = {BlockStateProperties.NORTH, BlockStateProperties.EAST,
            BlockStateProperties.SOUTH, BlockStateProperties.WEST};
    private static final Direction[] DIRECTIONS = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    public ChalkBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any().setValue(FACING, Direction.NORTH);
        for (BooleanProperty side : SIDES) {
            state = state.setValue(side, false);
        }
        registerDefaultState(state);
    }

    public static BooleanProperty side(Direction direction) {
        return SIDES[(direction.get2DDataValue() + 2) % 4];
    }

    /** The stroke as it would be drawn at pos by someone facing this way. */
    public BlockState drawnAt(BlockGetter level, BlockPos pos, Direction facing) {
        BlockState state = defaultBlockState().setValue(FACING, facing);
        for (Direction direction : DIRECTIONS) {
            state = state.setValue(side(direction), joins(level.getBlockState(pos.relative(direction))));
        }
        return state;
    }

    private boolean joins(BlockState other) {
        Block block = other.getBlock();
        return block == this || block instanceof RuneBlock;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return drawnAt(context.getLevel(), context.getClickedPos(), context.getHorizontalDirection());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        BlockState kept = super.updateShape(state, direction, neighbor, level, pos, neighborPos);
        if (!kept.is(this) || !direction.getAxis().isHorizontal()) {
            return kept;
        }
        return kept.setValue(side(direction), joins(neighbor));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        for (Direction direction : DIRECTIONS) {
            turned = turned.setValue(side(rotation.rotate(direction)), state.getValue(side(direction)));
        }
        return turned;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING).add(SIDES);
    }
}
