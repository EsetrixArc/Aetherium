package dev.amberkoukuro.mc.atherium.neo1_21_1.block;

import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.CrystalColor;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.CrystalShape;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusParts;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

public class SeedCrystalBlock extends Block {
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;

    public SeedCrystalBlock(Properties properties) {
        super(properties.randomTicks());
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    public static CrystalColor colorAt(ServerLevel level, BlockPos pos) {
        float temperature = level.getBiome(pos).value().getBaseTemperature();
        if (temperature >= 1) {
            return CrystalColor.EMBER;
        }
        if (temperature <= 0.2F || pos.getY() > 150) {
            return CrystalColor.FROST;
        }
        if (pos.getY() < 0) {
            return CrystalColor.VOID;
        }
        return level.getBiome(pos).value().getModifiedClimateSettings().downfall() > 0.7F
                ? CrystalColor.VERDANT : CrystalColor.AZURE;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Block.box(4, 0, 4, 12, 4 + state.getValue(AGE) * 4, 12);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        var regions = RegionData.of(level);
        if (state.getValue(AGE) < 3 && random.nextInt(4) == 0 && regions.aether(level, pos) >= 50) {
            regions.drain(level, pos, 50, "seed crystal");
            level.setBlock(pos, state.setValue(AGE, state.getValue(AGE) + 1), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state,
                                                                          LootParams.Builder params) {
        if (state.getValue(AGE) < 3) {
            return List.of(new ItemStack(this));
        }
        BlockPos pos = BlockPos.containing(params.getParameter(
                LootContextParams.ORIGIN));
        CrystalShape shape = CrystalShape.values()[params.getLevel().random.nextInt(CrystalShape.values().length)];
        return List.of(
                ModItems.FOCUS_CRYSTAL.get().of(FocusParts.WAND.withCrystal(colorAt(params.getLevel(), pos), shape)),
                new ItemStack(this));
    }
}
