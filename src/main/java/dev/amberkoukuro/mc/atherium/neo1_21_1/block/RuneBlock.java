package dev.amberkoukuro.mc.atherium.neo1_21_1.block;

import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;

/**
 * A rune drawn on the ground. Touching runes form an array, which only works while it contains a
 * Source and its region has Aether. Redstone into any rune switches the array off.
 * TODO: glowing connection lines, blueprint scrolls, Logic gates and leaks from bad layouts.
 */
public class RuneBlock extends TickingBlock {
    public enum Type { SOURCE, SENSOR, LOGIC, EFFECT, SINK }

    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private final Type type;

    public RuneBlock(Properties properties, Type type) {
        super(properties, Block.box(0, 0, 0, 16, 1, 16), RuneBlock::run);
        this.type = type;
        registerDefaultState(stateDefinition.any().setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWERED);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return type == Type.SENSOR;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return type == Type.SENSOR && state.getValue(POWERED) ? 15 : 0;
    }

    public static Map<BlockPos, Type> array(ServerLevel level, BlockPos start) {
        Map<BlockPos, Type> found = new LinkedHashMap<>();
        var queue = new ArrayDeque<BlockPos>();
        queue.add(start);
        while (!queue.isEmpty() && found.size() < 32) {
            BlockPos pos = queue.remove();
            if (found.containsKey(pos) || !(level.getBlockState(pos).getBlock() instanceof RuneBlock rune)) {
                continue;
            }
            found.put(pos, rune.type);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                queue.add(pos.relative(side));
            }
        }
        return found;
    }

    private static void run(ServerLevel level, BlockPos pos, BlockState state) {
        Type type = ((RuneBlock) state.getBlock()).type;
        var array = array(level, pos);
        boolean powered = array.containsValue(Type.SOURCE) && array.keySet().stream()
                .noneMatch(p -> level.hasNeighborSignal(p)
                        && !(level.getBlockState(p).getValue(POWERED) && array.get(p) == Type.SENSOR));
        var regions = RegionData.of(level);
        if (!powered || regions.aether(level, pos) < 1) {
            if (type == Type.SENSOR && state.getValue(POWERED)) {
                level.setBlock(pos, state.setValue(POWERED, false), Block.UPDATE_ALL);
            }
            return;
        }
        switch (type) {
            case SOURCE -> level.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 0.8,
                    pos.getZ() + 0.5, 6, 0.3, 0.2, 0.3, 0.1);
            case SENSOR -> {
                boolean sees = !level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(5),
                        e -> e instanceof Enemy).isEmpty();
                level.setBlock(pos, state.setValue(POWERED, sees), Block.UPDATE_ALL);
            }
            case EFFECT -> {
                // The growth effect from the farm example: feeds crops beside the rune.
                for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
                    BlockState crop = level.getBlockState(near);
                    if (crop.getBlock() instanceof BonemealableBlock plant && level.random.nextInt(4) == 0
                            && plant.isValidBonemealTarget(level, near, crop)) {
                        plant.performBonemeal(level, level.random, near.immutable(), crop);
                        regions.drain(level, pos, 2, "rune array");
                    }
                }
            }
            case SINK -> regions.addEntropy(level, pos, -1);
            case LOGIC -> {
            }
        }
    }
}
