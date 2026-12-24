package dev.amberkoukuro.mc.atherium.neo1_21_1.block;

import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.Shapes;

/** Soaks up local Entropy until full. Breaking it gives back an empty sink: disposal is a TODO. */
public class EntropySinkBlock extends TickingBlock {
    public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, 4);

    public EntropySinkBlock(Properties properties) {
        super(properties, Shapes.block(), EntropySinkBlock::absorb);
        registerDefaultState(stateDefinition.any().setValue(FILL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FILL);
    }

    private static void absorb(ServerLevel level, BlockPos pos, BlockState state) {
        var regions = RegionData.of(level);
        if (state.getValue(FILL) < 4 && regions.entropy(level, pos) >= 5) {
            regions.addEntropy(level, pos, -5);
            level.setBlock(pos, state.setValue(FILL, state.getValue(FILL) + 1), Block.UPDATE_ALL);
        }
    }
}
