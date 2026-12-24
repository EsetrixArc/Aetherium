package dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Spells that reshape land. It never touches blocks that hold things (chests and the like), unbreakable
 * blocks, or anywhere the caster may not build (spawn protection).
 */
public final class Terrain {
    public static boolean mayBreak(ServerPlayer caster, BlockPos pos) {
        var level = caster.serverLevel();
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && !state.hasBlockEntity() && state.getDestroySpeed(level, pos) >= 0
                && level.mayInteract(caster, pos);
    }

    /** Sets a block without drops or neighbour updates, which is what keeps thousands at once quick. */
    public static void set(ServerPlayer caster, BlockPos pos, BlockState state) {
        caster.serverLevel().setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /**
     * The blocks a crater would remove, nearest the middle first: a bowl {@code depth} deep and everything
     * over it up to {@code height}. Nothing is changed; see {@link #clear}.
     */
    public static List<BlockPos> bowl(ServerPlayer caster, Vec3 centre, double radius, double depth, double height) {
        List<BlockPos> found = new ArrayList<>();
        BlockPos middle = BlockPos.containing(centre.x, centre.y - 0.5, centre.z);
        int r = (int) Math.ceil(radius);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-r, (int) -Math.ceil(depth), -r),
                middle.offset(r, (int) Math.ceil(height), r))) {
            double x = pos.getX() + 0.5 - centre.x, z = pos.getZ() + 0.5 - centre.z, y = pos.getY() + 0.5 - centre.y;
            // A rough edge: each column's rim sits a little in or out.
            double rough = 1 + 0.12 * Math.sin(Math.atan2(z, x) * 7 + 2) + 0.06 * Math.sin(Math.atan2(z, x) * 17);
            double flat = (x * x + z * z) / (radius * radius * rough * rough);
            double deep = y < 0 ? y * y / (depth * depth) : y * y / (height * height);
            if (flat + deep <= 1 && mayBreak(caster, pos)) {
                found.add(pos.immutable());
            }
        }
        found.sort(Comparator.comparingDouble(pos -> pos.distToCenterSqr(centre)));
        return found;
    }

    /** Removes part of a {@link #bowl}: blocks {@code from} up to but not including {@code to}. */
    public static void clear(ServerPlayer caster, List<BlockPos> blocks, int from, int to) {
        for (int i = Math.max(0, from); i < Math.min(blocks.size(), to); i++) {
            set(caster, blocks.get(i), Blocks.AIR.defaultBlockState());
        }
    }

    /** The highest solid block in a column, searching down from {@code top}; null if none within 48. */
    public static BlockPos surface(ServerPlayer caster, double x, double z, double top) {
        var level = caster.serverLevel();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 48; i++) {
            at.set(x, top - i, z);
            if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
                return at.immutable();
            }
        }
        return null;
    }

    private Terrain() {}
}
