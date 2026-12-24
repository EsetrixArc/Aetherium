package dev.amberkoukuro.mc.atherium.neo1_21_1.world;

import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Arena;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Creature;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.CreatureType;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.KingEncounter;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModBlocks;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/** Candidate seats for the Hollow King. */
public enum HollowStructures implements Blueprint {
    A("Court of Graves", 17, 33, 16, HollowStructures::courtOfGraves),
    B("The Barrow", 16, 31, 20, HollowStructures::barrow),
    C("Bell Cathedral", 13, 35, 28, HollowStructures::cathedral),
    D("The Hollow Tree", 17, 33, 38, HollowStructures::hollowTree),
    E("The King's Seat", 17, 63, 42, HollowStructures::kingsSeat);

    private final String title;
    private final int halfWidth, depth, height;
    private final Consumer<Builder> plan;

    HollowStructures(String title, int halfWidth, int depth, int height, Consumer<Builder> plan) {
        this.title = title;
        this.halfWidth = halfWidth;
        this.depth = depth;
        this.height = height;
        this.plan = plan;
    }

    @Override
    public String id() {
        return this == E ? "kings_seat" : "hollow_" + name().toLowerCase(java.util.Locale.ROOT);
    }

    @Override
    public String title() {
        return title;
    }

    @Override
    public int halfWidth() {
        return halfWidth;
    }

    @Override
    public int depth() {
        return depth;
    }

    @Override
    public int height() {
        return height;
    }

    @Override
    public void draw(Builder b) {
        plan.accept(b);
    }

    private static final int SPACING = 40;

    /** Builds with its entrance at origin, running away from the viewer. */
    public void build(ServerLevel level, BlockPos origin, Direction away) {
        if (this == E) {
            replaceKing(level, new Arena(origin.relative(away, GRAVEYARD), away));
        }
        Builder.draw(this, origin, away, 0x4011077L + ordinal()).place(level, null);
    }

    private static final int GRAVEYARD = 17;

    /** Building again on the same spot must not leave two Kings, or a respawn still waiting. */
    private static void replaceKing(ServerLevel level, Arena arena) {
        level.getEntitiesOfClass(Creature.class, new net.minecraft.world.phys.AABB(arena.centre()).inflate(48),
                c -> c.creature() == CreatureType.HOLLOW_KING && c.stage() != KingEncounter.Stage.NONE
                        && c.arena().centre().equals(arena.centre())).forEach(net.minecraft.world.entity.Entity::discard);
        KingSeats.of(level).forget(arena.centre());
    }

    /** All four side by side, each with a sign saying which it is. */
    public static void buildAll(ServerLevel level, BlockPos origin, Direction away) {
        for (HollowStructures design : values()) {
            BlockPos at = origin.relative(away.getClockWise(), design.ordinal() * SPACING - SPACING * 2);
            design.build(level, at, away);
            Builder b = new Builder(at, away, 0);
            b.sign(2, 0, -1, b.front, "Hollow King", "Model " + design.name(), design.title);
            b.drawing.place(level, null);
        }
    }

    // --- shared pieces ---------------------------------------------------------

    private static BlockState stairs(Block block, Direction ascending, boolean upsideDown) {
        return block.defaultBlockState().setValue(StairBlock.FACING, ascending)
                .setValue(StairBlock.HALF, upsideDown ? Half.TOP : Half.BOTTOM);
    }

    private static BlockState slab(Block block, boolean top) {
        return block.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    private static BlockState hanging(Block lantern) {
        return lantern.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    private static void chandelier(Builder b, int x, int ceiling, int z, int length) {
        for (int y = ceiling; y > ceiling - length; y--) {
            b.set(x, y, z, Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y));
        }
        b.set(x, ceiling - length, z, hanging(Blocks.SOUL_LANTERN));
    }

    /** A crowned seat facing the entrance; (x, y, z) is the floor it stands on. */
    private static void throne(Builder b, int x, int y, int z) {
        b.set(x, y, z, stairs(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, b.back, false));
        for (int side = -1; side <= 1; side += 2) {
            b.set(x + side, y, z, Blocks.CHISELED_POLISHED_BLACKSTONE);
            b.set(x + side, y + 1, z, Blocks.SKELETON_SKULL);
            b.box(x + side, y, z + 1, x + side, y + 3, z + 1, Blocks.POLISHED_BLACKSTONE_BRICKS);
            b.set(x + side, y + 4, z + 1, Blocks.GOLD_BLOCK);
        }
        b.box(x, y, z + 1, x, y + 3, z + 1, Blocks.GILDED_BLACKSTONE);
        b.set(x, y + 4, z + 1, Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
        b.set(x, y + 5, z + 1, Blocks.GOLD_BLOCK);
    }

    /** A headstone with a name on it: the notes have the player collect his court's names. */
    private static void grave(Builder b, int x, int z, Direction facing, String name, String role) {
        b.set(x, 0, z + 1, Blocks.POLISHED_BLACKSTONE_WALL);
        b.set(x, 1, z + 1, slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
        b.set(x, -1, z, Blocks.SOUL_SOIL);
        b.sign(x, 0, z, facing, "Here kneels", name, role);
    }

    private static final String[][] COURT = {
            {"Sir Aldric", "the Shield"}, {"Maud Vey", "the Arrow"}, {"Old Tomas", "the Axe"},
            {"Lady Ysolde", "the Candle"}, {"Perrin", "the Bell"}, {"Hawise", "the Quill"},
            {"Brother Odo", "the Keys"}, {"Little Wren", "the Cup"}};

    // --- A: an open-air ring of broken pillars and named graves -----------------

    private static void courtOfGraves(Builder b) {
        courtyard(b);
        aisle(b, 22);
        // Dais in three steps, then the throne.
        for (int step = 0; step < 3; step++) {
            int half = 7 - step * 2;
            int z0 = 23 + step;
            b.box(-half, step, z0, half, step, 30, Blocks.DEEPSLATE_BRICKS);
            for (int x = -half; x <= half; x++) {
                b.set(x, step, z0, stairs(Blocks.DEEPSLATE_BRICK_STAIRS, b.back, false));
            }
        }
        throne(b, 0, 3, 27);
        for (int side = -1; side <= 1; side += 2) {
            b.set(side * 3, 3, 28, Blocks.POLISHED_BLACKSTONE_WALL);
            b.set(side * 3, 4, 28, Blocks.SOUL_LANTERN);
        }
        // The court, buried facing the aisle.
        for (int i = 0; i < 8; i++) {
            int side = i % 2 == 0 ? -1 : 1;
            grave(b, side * 6, 7 + i / 2 * 4, side < 0 ? b.right : b.left, COURT[i][0], COURT[i][1]);
        }
        deadTrees(b, new int[][] {{-10, 9}, {10, 22}, {-9, 24}, {11, 10}});
    }

    private static void aisle(Builder b, int end) {
        for (int z = 0; z <= end; z++) {
            for (int x = -1; x <= 1; x++) {
                b.set(x, -1, z, x == 0 ? Blocks.GILDED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS);
                if (x == 0 && b.random.nextInt(5) != 0) {
                    b.set(x, 0, z, Blocks.PURPLE_CARPET);
                }
            }
        }
    }

    private static void deadTrees(Builder b, int[][] spots) {
        for (int[] spot : spots) {
            b.set(spot[0], -1, spot[1], Blocks.DIRT);
            DecrepitTreeFeature.plant(b.drawing, b.at(spot[0], 0, spot[1]), b.random);
        }
    }

    /** The paving and ring of pillars that models A and E share. */
    private static void courtyard(Builder b) {
        int centre = GRAVEYARD;
        for (int x = -16; x <= 16; x++) {
            for (int z = 1; z <= 33; z++) {
                double r = Math.hypot(x, z - centre);
                if (r <= 15.5) {
                    b.set(x, -1, z, b.worn(Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES,
                            Blocks.COBBLED_DEEPSLATE, Blocks.MOSS_BLOCK));
                }
                if (r > 14.5 && r <= 15.5 && b.random.nextInt(3) != 0 && !(Math.abs(x) < 4 && z < centre)) {
                    b.set(x, 0, z, Blocks.DEEPSLATE_BRICK_WALL);
                }
            }
        }
        // Twelve pillars around the rim, most of them broken.
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * (i + 0.5) / 12;
            int x = (int) Math.round(Math.sin(a) * 13);
            int z = centre + (int) Math.round(Math.cos(a) * 13);
            boolean whole = i % 3 != 1;
            int tall = whole ? 9 : 2 + b.random.nextInt(4);
            b.box(x - 1, 0, z - 1, x + 1, 0, z + 1, Blocks.POLISHED_DEEPSLATE);
            for (int y = 1; y < tall; y++) {
                b.set(x, y, z, b.worn(Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS));
            }
            if (whole) {
                b.set(x, tall, z, Blocks.CHISELED_DEEPSLATE);
                b.set(x, tall + 1, z, Blocks.SOUL_LANTERN);
            }
        }
    }

    // --- E: the graveyard of A leading up into the tree of D ---------------------

    private static void kingsSeat(Builder b) {
        courtyard(b);
        aisle(b, 31);
        // A grave each for the court around the edge of the ward, markers turned to the middle.
        for (Arena.Grave grave : Arena.COURT) {
            boolean sideways = Math.abs(grave.x()) > Math.abs(grave.z());
            int dx = sideways ? Integer.signum(grave.x()) : 0, dz = sideways ? 0 : Integer.signum(grave.z());
            Direction inward = sideways ? (dx < 0 ? b.right : b.left) : (dz < 0 ? b.back : b.front);
            int x = grave.x(), z = GRAVEYARD + grave.z();
            b.set(x + dx, -1, z + dz, Blocks.SOUL_SOIL);
            b.set(x + dx, 0, z + dz, Blocks.POLISHED_BLACKSTONE_WALL);
            b.set(x + dx, 1, z + dz, slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
            b.set(x, -1, z, Blocks.SOUL_SOIL);
            b.sign(x, 0, z, inward, "Here kneels", grave.name(), grave.role());
            // What they were buried with, under the marker.
            b.chest(x, -2, z, inward, "grave/" + grave.id());
            b.set(x, -3, z, Blocks.COBBLED_DEEPSLATE);
        }
        // Outside the ward, so no branch breaks up its wall.
        deadTrees(b, new int[][] {{-13, 10}, {13, 20}, {-13, 22}, {13, 9}});
        // The tree stands on a bank four blocks high.
        int tree = GRAVEYARD + Arena.TREE_Z;
        for (int x = -16; x <= 16; x++) {
            for (int z = GRAVEYARD + 19; z <= tree + 16; z++) {
                if (Math.hypot(x, z - tree) <= 16) {
                    for (int y = 0; y <= 2; y++) {
                        b.set(x, y, z, y == 2 ? Blocks.DIRT : Blocks.COBBLED_DEEPSLATE);
                    }
                }
            }
        }
        hollowTree(b.shifted(4, tree - 17));
        // Stairs up into the doorway, where model A had its throne. First shave off whatever of the
        // tree's ground and roots hangs out over them.
        b.box(-4, 0, GRAVEYARD + 14, 4, 8, GRAVEYARD + 18, Blocks.AIR);
        for (int x = -16; x <= 16; x++) {
            b.box(x, 3, GRAVEYARD + 12, x, 3, GRAVEYARD + 18, Blocks.AIR);
        }
        for (int step = 0; step < 4; step++) {
            int z = GRAVEYARD + 15 + step;
            for (int x = -4; x <= 4; x++) {
                b.box(x, step + 1, z, x, 8, z, Blocks.AIR);
                if (step > 0) {
                    b.box(x, 0, z, x, step - 1, z, Blocks.DEEPSLATE_BRICKS);
                }
                b.set(x, step, z, Math.abs(x) == 4 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState()
                        : stairs(Blocks.DEEPSLATE_BRICK_STAIRS, b.back, false));
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            b.box(side * 5, 0, GRAVEYARD + 15, side * 5, 4, GRAVEYARD + 15, Blocks.POLISHED_DEEPSLATE);
            b.set(side * 5, 5, GRAVEYARD + 15, Blocks.SOUL_LANTERN);
        }
        // The tree's floor patch stops short of the bank's front edge.
        b.box(-4, 3, GRAVEYARD + 19, 4, 3, GRAVEYARD + 21, Blocks.DEEPSLATE_TILES);
        b.throne(0, GRAVEYARD, new Arena(b.at(0, 0, GRAVEYARD), b.back).at(0, Arena.THRONE_Y + 0.5, Arena.THRONE_Z));
    }

    // --- B: a burial mound with the throne room inside ---------------------------

    private static void barrow(Builder b) {
        int centre = 16;
        for (int x = -15; x <= 15; x++) {
            for (int z = 1; z <= 31; z++) {
                for (int y = 0; y <= 12; y++) {
                    double outer = Math.hypot(Math.hypot(x, z - centre) / 15.0, y / 11.0);
                    double inner = Math.hypot(Math.hypot(x, z - centre) / 11.0, y / 8.0);
                    if (inner <= 1) {
                        b.set(x, y, z, Blocks.AIR);
                    } else if (inner <= 1.2) {
                        b.set(x, y, z, b.worn(Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS,
                                Blocks.MOSSY_COBBLESTONE));
                    } else if (outer <= 1) {
                        boolean top = Math.hypot(Math.hypot(x, z - centre) / 15.0, (y + 1) / 11.0) > 1;
                        b.set(x, y, z, top ? b.worn(Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT, Blocks.MOSS_BLOCK,
                                Blocks.PODZOL) : Blocks.DIRT);
                    }
                }
                if (Math.hypot(x, z - centre) <= 11.5) {
                    b.set(x, -1, z, b.worn(Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES, Blocks.SOUL_SOIL));
                }
            }
        }
        // Passage in, lined with stone, under a doorway of standing stones.
        for (int z = 0; z <= 8; z++) {
            b.box(-2, 0, z, 2, 4, z, Blocks.COBBLED_DEEPSLATE);
            b.box(-1, 0, z, 1, 3, z, Blocks.AIR);
            b.box(-1, -1, z, 1, -1, z, Blocks.DEEPSLATE_TILES);
            if (z % 3 == 1) {
                b.set(0, 3, z, hanging(Blocks.SOUL_LANTERN));
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            b.box(side * 3, 0, 0, side * 3, 5, 1, Blocks.POLISHED_DEEPSLATE);
            b.set(side * 3, 6, 0, Blocks.SKELETON_SKULL);
        }
        b.box(-4, 4, 0, 4, 4, 1, Blocks.DEEPSLATE_TILES);
        b.set(0, 4, 0, Blocks.CHISELED_DEEPSLATE);
        // Eight sarcophagi around the walls, one for each of the court.
        for (int i = 0; i < 8; i++) {
            int side = i < 4 ? -1 : 1;
            int z = 10 + i % 4 * 4;
            int x = side * (i % 4 == 1 || i % 4 == 2 ? 8 : 6);
            b.box(x, 0, z, x, 0, z + 1, Blocks.CHISELED_DEEPSLATE);
            b.set(x, 1, z, slab(Blocks.DEEPSLATE_BRICK_SLAB, false));
            b.set(x, 1, z + 1, Blocks.SKELETON_SKULL);
            b.sign(x - side, 0, z, side < 0 ? b.right : b.left, COURT[i][0], COURT[i][1]);
        }
        b.box(-4, 0, 22, 4, 0, 25, Blocks.POLISHED_BLACKSTONE_BRICKS);
        for (int x = -4; x <= 4; x++) {
            b.set(x, 0, 21, stairs(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, b.back, false));
        }
        throne(b, 0, 1, 23);
        for (int x = -4; x <= 4; x += 8) {
            chandelier(b, x, 6, 13, 2);
            chandelier(b, x, 6, 19, 2);
        }
        chandelier(b, 0, 7, 16, 3);
        for (int i = 0; i < 40; i++) {
            int x = b.random.nextInt(19) - 9, z = centre + b.random.nextInt(19) - 9;
            int y = 0;
            while (y < 9 && b.get(x, y + 1, z).isAir()) {
                y++;
            }
            if (y > 4 && b.get(x, y, z).isAir()) {
                b.set(x, y, z, Blocks.COBWEB);
            }
        }
        // The one tree that grew on top.
        b.set(0, 11, centre, Blocks.DIRT);
        DecrepitTreeFeature.plant(b.drawing, b.at(0, 12, centre), b.random);
    }

    // --- C: a ruined cathedral with a bell tower ---------------------------------

    private static void cathedral(Builder b) {
        Block brick = Blocks.DEEPSLATE_BRICKS;
        for (int x = -8; x <= 8; x++) {
            for (int z = 3; z <= 33; z++) {
                boolean edge = Math.abs(x) == 8 || z == 3 || z == 33;
                b.set(x, -1, z, Math.abs(x) <= 1 ? Blocks.POLISHED_BLACKSTONE_BRICKS
                        : b.worn(Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES, Blocks.COBBLED_DEEPSLATE));
                if (!edge) {
                    continue;
                }
                for (int y = 0; y <= 10; y++) {
                    // The far half has lost the top of its walls.
                    if (z > 18 && z < 33 && y > 7 && b.random.nextInt(3) == 0) {
                        continue;
                    }
                    b.set(x, y, z, b.worn(brick, Blocks.CRACKED_DEEPSLATE_BRICKS));
                }
            }
        }
        // Tall pointed windows and the buttresses between them.
        for (int z = 7; z <= 29; z += 5) {
            for (int side = -1; side <= 1; side += 2) {
                for (int dz = 0; dz <= 1; dz++) {
                    for (int y = 2; y <= 7; y++) {
                        b.set(side * 8, y, z + dz, b.random.nextInt(6) == 0 ? Blocks.AIR
                                : Blocks.PURPLE_STAINED_GLASS_PANE);
                    }
                }
                b.box(side * 9, 0, z - 2, side * 9, 7, z - 2, brick);
                b.box(side * 10, 0, z - 2, side * 10, 3, z - 2, brick);
                b.set(side * 9, 8, z - 2, stairs(Blocks.DEEPSLATE_BRICK_STAIRS, side < 0 ? b.right : b.left, false));
            }
        }
        // Arched doorway and a round window above it.
        b.box(-2, 0, 3, 2, 4, 3, Blocks.AIR);
        b.box(-1, 5, 3, 1, 5, 3, Blocks.AIR);
        for (int x = -2; x <= 2; x++) {
            for (int y = 7; y <= 11; y++) {
                if (Math.hypot(x, y - 9) <= 2.2) {
                    b.set(x, y, 3, Blocks.PURPLE_STAINED_GLASS_PANE);
                }
            }
        }
        // Pitched roof: whole over the entrance, ribs only further in.
        for (int z = 3; z <= 33; z++) {
            boolean rib = z % 5 == 2 || z == 33 || z == 3;
            for (int i = 0; i <= 8; i++) {
                for (int side = -1; side <= 1; side += 2) {
                    boolean whole = z <= 14 || z >= 30 || rib || b.random.nextInt(9) == 0;
                    if (whole) {
                        b.set(side * (8 - i), 11 + i, z, i == 8 ? Blocks.DEEPSLATE_TILES.defaultBlockState()
                                : stairs(Blocks.DEEPSLATE_TILE_STAIRS, side < 0 ? b.right : b.left, false));
                    }
                }
            }
        }
        // Fill the gable ends.
        for (int z : new int[] {3, 33}) {
            for (int y = 11; y <= 18; y++) {
                for (int x = -(18 - y); x <= 18 - y; x++) {
                    if (b.get(x, y, z).isAir()) {
                        b.set(x, y, z, brick);
                    }
                }
            }
        }
        // Bell tower at the front left.
        for (int x = -12; x <= -8; x++) {
            for (int z = 1; z <= 5; z++) {
                boolean edge = x == -12 || x == -8 || z == 1 || z == 5;
                boolean corner = (x == -12 || x == -8) && (z == 1 || z == 5);
                for (int y = -1; y <= 23; y++) {
                    boolean opening = y >= 18 && y <= 21 && !corner;
                    b.set(x, y, z, edge && !opening ? b.worn(brick, Blocks.CRACKED_DEEPSLATE_BRICKS) : Blocks.AIR);
                }
                b.set(x, 17, z, Blocks.DARK_OAK_PLANKS);
                b.set(x, 23, z, brick);
            }
        }
        for (int i = 0; i <= 2; i++) {
            for (int x = -12 + i; x <= -8 - i; x++) {
                for (int z = 1 + i; z <= 5 - i; z++) {
                    b.set(x, 24 + i, z, Blocks.DEEPSLATE_TILES);
                }
            }
        }
        b.set(-10, 27, 3, Blocks.DEEPSLATE_TILE_WALL);
        b.set(-10, 28, 3, Blocks.SOUL_LANTERN);
        b.set(-10, 22, 3, Blocks.DARK_OAK_PLANKS);
        b.set(-10, 21, 3, Blocks.BELL.defaultBlockState().setValue(net.minecraft.world.level.block.BellBlock.ATTACHMENT,
                net.minecraft.world.level.block.state.properties.BellAttachType.CEILING));
        b.box(-8, 0, 3, -8, 2, 3, Blocks.AIR);
        // Pews, broken here and there.
        for (int z = 8; z <= 22; z += 2) {
            for (int x = 3; x <= 6; x++) {
                for (int side = -1; side <= 1; side += 2) {
                    if (b.random.nextInt(5) != 0) {
                        b.set(side * x, 0, z, stairs(Blocks.DARK_OAK_STAIRS, b.front, false));
                    }
                }
            }
        }
        for (int z = 3; z <= 24; z++) {
            b.set(0, 0, z, Blocks.PURPLE_CARPET);
        }
        b.box(-6, 0, 26, 6, 0, 32, Blocks.POLISHED_BLACKSTONE_BRICKS);
        for (int x = -6; x <= 6; x++) {
            b.set(x, 0, 25, stairs(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, b.back, false));
        }
        throne(b, 0, 1, 29);
        for (int side = -1; side <= 1; side += 2) {
            b.set(side * 4, 1, 30, Blocks.POLISHED_BLACKSTONE_WALL);
            b.set(side * 4, 2, 30, Blocks.SOUL_LANTERN);
        }
        for (int z = 9; z <= 24; z += 5) {
            b.box(-7, 10, z, 7, 10, z, Blocks.DARK_OAK_FENCE);
            chandelier(b, -4, 9, z, 2);
            chandelier(b, 4, 9, z, 2);
        }
    }

    // --- D: a dead tree large enough to hold court in ------------------------------

    private static void hollowTree(Builder b) {
        Block wood = ModBlocks.get("withered_wood");
        int centre = 17;
        for (int x = -16; x <= 16; x++) {
            for (int z = 1; z <= 33; z++) {
                if (Math.hypot(x, z - centre) <= 16) {
                    b.set(x, -1, z, b.worn(Blocks.PODZOL, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.SOUL_SOIL));
                }
            }
        }
        // The shell of the trunk: ridged, and narrowing as it rises.
        for (int y = 0; y <= 22; y++) {
            double radius = 10.5 - y * 0.17 + (y < 3 ? (3 - y) * 0.6 : 0);
            for (int x = -13; x <= 13; x++) {
                for (int z = centre - 13; z <= centre + 13; z++) {
                    double angle = Math.atan2(x, z - centre);
                    double ridged = radius + Math.sin(angle * 9 + y * 0.25) * 0.8;
                    double r = Math.hypot(x, z - centre);
                    boolean ragged = y > 18 && b.random.nextInt(23 - y) == 0;
                    if (r <= ridged && r > ridged - 2.2 && !ragged) {
                        b.set(x, y, z, wood);
                    }
                }
            }
        }
        // A split in the front for a doorway, coming to a point.
        for (int y = 0; y <= 9; y++) {
            int half = y < 5 ? 3 : Math.max(0, 8 - y);
            b.box(-half, y, 4, half, y, 10, Blocks.AIR);
        }
        // Roots snaking outwards.
        for (int i = 0; i < 9; i++) {
            double a = Math.PI * 2 * (i + 0.5) / 9;
            for (double r = 9; r < 16; r += 0.5) {
                double wave = a + Math.sin(r * 0.8 + i) * 0.08;
                int x = (int) Math.round(Math.sin(wave) * r);
                int z = centre + (int) Math.round(Math.cos(wave) * r);
                if (Math.abs(x) <= 3 && z < centre) {
                    continue;
                }
                int top = (int) Math.max(0, (15 - r) * 0.7);
                b.box(x, -1, z, x, top, z, wood);
            }
        }
        // A crown of seven great limbs, each curving up and tipped with gold.
        for (int i = 0; i < 7; i++) {
            double a = Math.PI * 2 * i / 7 + Math.PI / 7;
            BlockPos last = null;
            for (int step = 0; step <= 60; step++) {
                double t = step / 60.0;
                double r = 7 + Math.sin(t * Math.PI * 0.75) * 8;
                int x = (int) Math.round(Math.sin(a) * r);
                int y = 17 + (int) Math.round(t * t * 16 + t * 3);
                int z = centre + (int) Math.round(Math.cos(a) * r);
                int thick = t < 0.5 ? 1 : 0;
                b.box(x - thick, y, z - thick, x + thick, y + thick, z + thick, wood);
                // Fill the corner of each diagonal step, or the thin upper limb breaks apart.
                if (last != null) {
                    b.set(last.getX(), y, last.getZ(), wood);
                    b.set(x, y, last.getZ(), wood);
                }
                last = new BlockPos(x, y, z);
                if (step == 28) {
                    for (int chain = 1; chain <= 5; chain++) {
                        b.set(x, y - chain, z, Blocks.CHAIN);
                    }
                    b.set(x, y - 6, z, hanging(Blocks.SOUL_LANTERN));
                }
            }
            b.set(last.getX(), last.getY() + 1, last.getZ(), Blocks.GOLD_BLOCK);
        }
        // Inside: a floor of bone and roots, the throne grown out of the far wall.
        for (int x = -8; x <= 8; x++) {
            for (int z = centre - 8; z <= centre + 8; z++) {
                double r = Math.hypot(x, z - centre);
                if (r <= 7.5) {
                    b.set(x, -1, z, (int) Math.round(r) % 3 == 0 ? Blocks.BONE_BLOCK : Blocks.SOUL_SOIL);
                }
            }
        }
        b.box(-4, 0, 21, 4, 0, 23, wood);
        for (int x = -4; x <= 4; x++) {
            b.set(x, 0, 20, stairs(Blocks.DARK_OAK_STAIRS, b.back, false));
        }
        throne(b, 0, 1, 22);
        chandelier(b, 0, 20, centre, 13);
        b.box(-8, 21, centre, 8, 21, centre, wood);
        // The court's skulls, set into the walls.
        for (int i = 0; i < 8; i++) {
            int side = i < 4 ? -1 : 1;
            int z = 13 + i % 4 * 2;
            int x = side * 6;
            b.box(x, 0, z, x, 1, z, wood);
            b.set(x, 2, z, Blocks.SKELETON_SKULL);
            b.sign(x - side, 0, z, side < 0 ? b.right : b.left, COURT[i][0], COURT[i][1]);
        }
        for (int i = 0; i < 90; i++) {
            int x = b.random.nextInt(17) - 8, z = centre + b.random.nextInt(17) - 8;
            int y = 6 + b.random.nextInt(14);
            if (b.get(x, y, z).isAir() && (b.get(x - 1, y, z).is(wood) || b.get(x + 1, y, z).is(wood))) {
                b.set(x, y, z, Blocks.COBWEB);
            }
        }
    }
}
