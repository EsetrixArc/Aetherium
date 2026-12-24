package dev.amberkoukuro.mc.atherium.neo1_21_1.block;

import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Creature;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.KingEncounter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * What the Hollow King's ward looks like. It has no shape at all, so it cannot be targeted or broken;
 * the pushing is done by the encounter.
 */
public class WardBlock extends Block {
    public WardBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    /** No faces between two ward blocks, so the column reads as one sheet. */
    @Override
    protected boolean skipRendering(BlockState state, BlockState neighbour, Direction side) {
        return neighbour.is(this) || super.skipRendering(state, neighbour, side);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        level.scheduleTick(pos, this, 40);
    }

    /** A ward with no fight behind it (a crash, a removed King) takes itself down. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean held = !level.getEntitiesOfClass(Creature.class, new AABB(pos).inflate(26, 24, 26),
                k -> k.isAlive() && k.stage() == KingEncounter.Stage.FIGHT).isEmpty();
        if (held) {
            level.scheduleTick(pos, this, 40);
        } else {
            level.removeBlock(pos, false);
        }
    }
}
