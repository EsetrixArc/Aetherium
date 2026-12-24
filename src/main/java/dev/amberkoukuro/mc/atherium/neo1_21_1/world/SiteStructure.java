package dev.amberkoukuro.mc.atherium.neo1_21_1.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** A blueprint as a naturally generating structure: {"type": "atherium:site", "design": "..."}. */
public class SiteStructure extends Structure {
    public static final MapCodec<SiteStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance
            .group(settingsCodec(instance), Codec.STRING.fieldOf("design").forGetter(s -> s.design))
            .apply(instance, SiteStructure::new));

    private final String design;

    public SiteStructure(StructureSettings settings, String design) {
        super(settings);
        this.design = design;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        Blueprint blueprint = Blueprint.byId(design);
        if (blueprint == null) {
            return Optional.empty();
        }
        Direction back = Direction.Plane.HORIZONTAL.getRandomDirection(context.random());
        Direction right = back.getClockWise();
        BlockPos middle = new BlockPos(context.chunkPos().getMiddleBlockX(), 0, context.chunkPos().getMiddleBlockZ());
        BlockPos origin = middle.relative(back, -blueprint.depth() / 2);

        // Stand it on the typical height of its footprint, and give up on cliffs and open water.
        int[] heights = new int[9];
        for (int i = 0; i < 9; i++) {
            BlockPos at = origin.relative(right, (i % 3 - 1) * blueprint.halfWidth())
                    .relative(back, i / 3 * blueprint.depth() / 2);
            heights[i] = context.chunkGenerator().getFirstOccupiedHeight(at.getX(), at.getZ(),
                    Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState()) + 1;
        }
        Arrays.sort(heights);
        // Buried designs go by the low side, so no wall sticks out of a slope.
        int y = blueprint.buried() ? heights[0] : heights[4];
        if (heights[7] - heights[1] > 10 || heights[4] <= context.chunkGenerator().getSeaLevel()) {
            return Optional.empty();
        }
        BlockPos placed = origin.atY(y);
        long seed = context.random().nextLong();
        return Optional.of(new GenerationStub(placed,
                builder -> builder.addPiece(new SitePiece(blueprint, placed, back, seed))));
    }

    @Override
    public StructureType<?> type() {
        return HollowWood.SITE.get();
    }
}
