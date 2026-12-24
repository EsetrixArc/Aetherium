package dev.amberkoukuro.mc.atherium.neo1_21_1.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** One generated blueprint. Each chunk it covers draws the whole thing and keeps its own share. */
public class SitePiece extends StructurePiece {
    private final Blueprint design;
    private final BlockPos origin;
    private final Direction back;
    private final long seed;
    private Builder.Drawing drawing;

    SitePiece(Blueprint design, BlockPos origin, Direction back, long seed) {
        super(HollowWood.SITE_PIECE.get(), 0, bounds(design, origin, back));
        this.design = design;
        this.origin = origin;
        this.back = back;
        this.seed = seed;
    }

    public SitePiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(HollowWood.SITE_PIECE.get(), tag);
        this.design = Blueprint.byId(tag.getString("design"));
        this.origin = BlockPos.of(tag.getLong("origin"));
        this.back = Direction.from2DDataValue(tag.getInt("back"));
        this.seed = tag.getLong("seed");
    }

    private static BoundingBox bounds(Blueprint design, BlockPos origin, Direction back) {
        Direction right = back.getClockWise();
        BlockPos a = origin.relative(right, -design.halfWidth() - 1).relative(back, -2).below(design.below() + 12);
        BlockPos b = origin.relative(right, design.halfWidth() + 1).relative(back, design.depth() + 1)
                .above(design.height() + 1);
        return BoundingBox.fromCorners(a, b);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("design", design.id());
        tag.putLong("origin", origin.asLong());
        tag.putInt("back", back.get2DDataValue());
        tag.putLong("seed", seed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
            RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        synchronized (this) {
            if (drawing == null) {
                drawing = Builder.draw(design, origin, back, seed);
            }
        }
        drawing.place(level, box);
    }
}
