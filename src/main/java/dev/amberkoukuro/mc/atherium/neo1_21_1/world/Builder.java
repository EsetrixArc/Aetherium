package dev.amberkoukuro.mc.atherium.neo1_21_1.world;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Arena;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Creature;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.CreatureType;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModEntities;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a structure in its own coordinates: x to the builder's right, y up from the ground, z away from
 * the entrance. The ground surface is y = -1. Nothing touches the world until {@link Drawing#place}.
 */
public final class Builder {
    private record Spawn(CreatureType type, Vec3 at, float yaw) {}

    /** Everything a blueprint asked for, in world coordinates. */
    public static final class Drawing {
        private final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        private final Map<BlockPos, String[]> signs = new LinkedHashMap<>();
        private final Map<BlockPos, ResourceKey<LootTable>> loot = new LinkedHashMap<>();
        private final List<Spawn> spawns = new ArrayList<>();
        /** Columns to fill downwards until they meet the ground. */
        private final Set<BlockPos> footings = new LinkedHashSet<>();
        private Arena throne;

        /** Writes whatever falls inside the box, or everything if the box is null. */
        public void place(WorldGenLevel level, BoundingBox box) {
            boolean live = level instanceof ServerLevel;
            HolderLookup.Provider registries = level.registryAccess();
            // Keep water still and lanterns unsupported while the rest goes up.
            int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
            List<BlockPos> written = new ArrayList<>();
            blocks.forEach((pos, state) -> {
                if (inside(level, box, pos)) {
                    level.setBlock(pos, state, flags);
                    written.add(pos);
                }
            });
            for (BlockPos foot : footings) {
                if (box != null && !(box.minX() <= foot.getX() && foot.getX() <= box.maxX()
                        && box.minZ() <= foot.getZ() && foot.getZ() <= box.maxZ())) {
                    continue;
                }
                BlockPos.MutableBlockPos down = foot.mutable();
                for (int i = 0; i < 12 && !level.isOutsideBuildHeight(down) && level.getBlockState(down).canBeReplaced();
                        i++) {
                    level.setBlock(down, Blocks.DIRT.defaultBlockState(), flags);
                    down.move(Direction.DOWN);
                }
            }
            for (BlockPos pos : written) {
                BlockState state = level.getBlockState(pos);
                Block block = state.getBlock();
                if (!(block instanceof CrossCollisionBlock || block instanceof WallBlock || block instanceof StairBlock
                        || block instanceof ChestBlock)) {
                    continue;
                }
                if (live) {
                    BlockState shaped = Block.updateFromNeighbourShapes(state, level, pos);
                    if (shaped != state && !shaped.isAir()) {
                        level.setBlock(pos, shaped, flags);
                    }
                } else {
                    level.getChunk(pos).markPosForPostprocessing(pos);
                }
            }
            signs.forEach((pos, lines) -> {
                if (inside(level, box, pos) && level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
                    write(sign, registries, lines);
                    if (live) {
                        BlockState state = level.getBlockState(pos);
                        ((ServerLevel) level).sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
                    }
                }
            });
            loot.forEach((pos, table) -> {
                if (inside(level, box, pos)) {
                    RandomizableContainer.setBlockEntityLootTable(level, level.getRandom(), pos, table);
                }
            });
            for (Spawn spawn : spawns) {
                if (inside(level, box, BlockPos.containing(spawn.at))) {
                    spawn(level, spawn);
                }
            }
        }

        private static boolean inside(WorldGenLevel level, BoundingBox box, BlockPos pos) {
            return !level.isOutsideBuildHeight(pos) && (box == null || box.isInside(pos));
        }

        private static void write(SignBlockEntity sign, HolderLookup.Provider registries, String[] lines) {
            SignText text = new SignText().setHasGlowingText(true).setColor(DyeColor.WHITE);
            for (int i = 0; i < lines.length && i < 4; i++) {
                text = text.setMessage(i, Component.literal(lines[i]));
            }
            // Loaded as data: during world generation the sign has no level to tell about a change.
            CompoundTag tag = new CompoundTag();
            tag.put("front_text", SignText.DIRECT_CODEC
                    .encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), text).getOrThrow());
            // Waxed, so a right click reads it and does not open the editor.
            tag.putBoolean("is_waxed", true);
            sign.loadWithComponents(tag, registries);
        }

        private void spawn(WorldGenLevel level, Spawn spawn) {
            Creature creature = ModEntities.creature(spawn.type).create(level.getLevel());
            creature.moveTo(spawn.at.x, spawn.at.y, spawn.at.z, spawn.yaw, 0);
            creature.setPersistenceRequired();
            if (spawn.type == CreatureType.HOLLOW_KING && throne != null) {
                creature.encounter().seat(creature, throne);
            } else {
                creature.finalizeSpawn(level, level.getCurrentDifficultyAt(creature.blockPosition()),
                        MobSpawnType.STRUCTURE, null);
            }
            level.addFreshEntity(creature);
        }

        public BlockState get(BlockPos pos) {
            return blocks.getOrDefault(pos, Blocks.AIR.defaultBlockState());
        }

        public void set(BlockPos pos, BlockState state) {
            blocks.put(pos.immutable(), state);
        }
    }

    public final Drawing drawing;
    public final RandomSource random;
    private final BlockPos origin;
    /** Towards the back of the structure, and to its right. */
    final Direction back, front, right, left;

    public Builder(BlockPos origin, Direction back, long seed) {
        this(new Drawing(), origin, back, RandomSource.create(seed));
    }

    private Builder(Drawing drawing, BlockPos origin, Direction back, RandomSource random) {
        this.drawing = drawing;
        this.origin = origin;
        this.back = back;
        this.front = back.getOpposite();
        this.right = back.getClockWise();
        this.left = right.getOpposite();
        this.random = random;
    }

    /** Draws a whole blueprint, ground and all. */
    public static Drawing draw(Blueprint design, BlockPos origin, Direction back, long seed) {
        Builder b = new Builder(origin, back, seed);
        if (!design.buried()) {
            b.prepare(design.halfWidth(), design.depth(), design.height());
        }
        design.draw(b);
        return b.drawing;
    }

    /** The same builder, raised and moved back. */
    Builder shifted(int up, int along) {
        return new Builder(drawing, origin.relative(back, along).above(up), back, random);
    }

    BlockPos at(int x, int y, int z) {
        return origin.relative(right, x).relative(back, z).above(y);
    }

    void set(int x, int y, int z, BlockState state) {
        drawing.set(at(x, y, z), state);
    }

    void set(int x, int y, int z, Block block) {
        set(x, y, z, block.defaultBlockState());
    }

    BlockState get(int x, int y, int z) {
        return drawing.get(at(x, y, z));
    }

    void box(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
        for (int x = x1; x <= x2; x++) {
            for (int y = y1; y <= y2; y++) {
                for (int z = z1; z <= z2; z++) {
                    set(x, y, z, block);
                }
            }
        }
    }

    /** One of the blocks at random, weighted towards the first: the usual way to age a surface. */
    Block worn(Block main, Block... others) {
        return random.nextInt(4) == 0 ? others[random.nextInt(others.length)] : main;
    }

    /** Clears the space above a footprint and gives it something to stand on. */
    private void prepare(int halfWidth, int depth, int height) {
        for (int x = -halfWidth; x <= halfWidth; x++) {
            for (int z = -1; z <= depth; z++) {
                for (int y = 0; y <= height; y++) {
                    set(x, y, z, Blocks.AIR);
                }
                set(x, -1, z, worn(Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT, Blocks.PODZOL));
                drawing.footings.add(at(x, -2, z));
            }
        }
    }

    void sign(int x, int y, int z, Direction facing, String... lines) {
        set(x, y, z, Blocks.DARK_OAK_SIGN.defaultBlockState()
                .setValue(StandingSignBlock.ROTATION, RotationSegment.convertToSegment(facing)));
        drawing.signs.put(at(x, y, z), lines);
    }

    /** A chest that fills itself from atherium:chests/&lt;table&gt; when first opened. */
    void chest(int x, int y, int z, Direction facing, String table) {
        set(x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
        drawing.loot.put(at(x, y, z), ResourceKey.create(Registries.LOOT_TABLE, Atherium.id("chests/" + table)));
    }

    void spawn(CreatureType type, int x, int y, int z) {
        drawing.spawns.add(new Spawn(type, Vec3.atBottomCenterOf(at(x, y, z)), front.toYRot()));
    }

    /** The Hollow King, seated, for the arena measured from (x, 0, z). */
    void throne(int x, int z, Vec3 seat) {
        drawing.throne = new Arena(at(x, 0, z), back);
        drawing.spawns.add(new Spawn(CreatureType.HOLLOW_KING, seat, front.toYRot()));
    }
}
