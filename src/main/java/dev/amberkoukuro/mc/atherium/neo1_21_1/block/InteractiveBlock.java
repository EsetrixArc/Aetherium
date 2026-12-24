package dev.amberkoukuro.mc.atherium.neo1_21_1.block;

import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A block that does something when right-clicked. */
public class InteractiveBlock extends Block {
    private final BiFunction<ServerPlayer, BlockPos, Boolean> use;
    private final VoxelShape shape;

    public InteractiveBlock(Properties properties, VoxelShape shape, BiFunction<ServerPlayer, BlockPos, Boolean> use) {
        super(properties);
        this.shape = shape;
        this.use = use;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            use.apply(server, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
