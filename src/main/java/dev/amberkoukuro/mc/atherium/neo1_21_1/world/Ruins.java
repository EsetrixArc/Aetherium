package dev.amberkoukuro.mc.atherium.neo1_21_1.world;

import dev.amberkoukuro.mc.atherium.neo1_21_1.block.ChalkBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.CreatureType;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModBlocks;
import dev.amberkoukuro.mc.atherium.neo1_21_1.ritual.Circle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntPredicate;

public enum Ruins implements Blueprint {
    RUINED_OBSERVATORY("Ruined Observatory", 10, 21, 18, Ruins::observatory),
    SUNKEN_LIBRARY("Sunken Library", 12, 27, 7, Ruins::library),
    WIZARD_TOWER("Wizard's Tower", 7, 15, 34, Ruins::tower),
    OVERGROWN_GREENHOUSE("Overgrown Greenhouse", 8, 19, 10, Ruins::greenhouse),
    CATACOMB("Catacomb", 12, 29, 7, Ruins::catacomb),
    FROZEN_CLOCKTOWER("Frozen Clocktower", 6, 13, 36, Ruins::clocktower),
    MIRAGE_PALACE("Mirage Palace", 11, 23, 14, Ruins::palace),
    FAILED_LABORATORY("Failed Laboratory", 10, 21, 10, Ruins::laboratory),
    STANDING_STONES("Standing Stones", 7, 15, 7, Ruins::stones),
    BROKEN_CIRCLE("Broken Circle", 4, 9, 4, Ruins::brokenCircle),
    MOON_ALTAR("Moon Altar", 5, 11, 6, Ruins::moonAltar),
    TITHE_SHRINE("Tithe Shrine", 4, 9, 6, Ruins::shrine);

    private final String title;
    private final int halfWidth, depth, height;
    private final Consumer<Builder> plan;

    Ruins(String title, int halfWidth, int depth, int height, Consumer<Builder> plan) {
        this.title = title;
        this.halfWidth = halfWidth;
        this.depth = depth;
        this.height = height;
        this.plan = plan;
    }

    private static void disc(int centre, double radius, Cell cell) {
        int reach = (int) Math.ceil(radius);
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double r = Math.hypot(x, z);
                if (r <= radius) {
                    cell.at(x, centre + z, r);
                }
            }
        }
    }

    private static Block block(String id) {
        return ModBlocks.get(id);
    }

    private static BlockState hanging(Block lantern) {
        return lantern.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    private static BlockState stairs(Block stairs, Direction ascending) {
        return stairs.defaultBlockState().setValue(StairBlock.FACING, ascending);
    }

    private static void chain(Builder b, int x, int top, int z, int length, Block end) {
        for (int i = 0; i < length; i++) {
            b.set(x, top - i, z, Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y));
        }
        b.set(x, top - length, z, hanging(end));
    }

    private static void cobwebs(Builder b, int halfWidth, int z1, int z2, int y1, int y2, int tries) {
        for (int i = 0; i < tries; i++) {
            int x = b.random.nextInt(halfWidth * 2 + 1) - halfWidth;
            int y = y1 + b.random.nextInt(y2 - y1 + 1), z = z1 + b.random.nextInt(z2 - z1 + 1);
            if (b.get(x, y, z).isAir() && (b.get(x - 1, y, z).isSolid() || b.get(x + 1, y, z).isSolid())) {
                b.set(x, y, z, Blocks.COBWEB);
            }
        }
    }

    private static void observatory(Builder b) {
        int c = 10;
        disc(c, 8.4, (x, z, r) -> {
            boolean star = b.random.nextInt(14) == 0 && r < 6.5;
            b.set(x, -1, z, star ? Blocks.SEA_LANTERN : Math.abs(r - 4.5) < 0.6 ? Blocks.LAPIS_BLOCK
                    : Blocks.POLISHED_DEEPSLATE);
            if (r > 7.3) {
                for (int y = 0; y <= 6; y++) {
                    boolean window = y >= 2 && y <= 4 && (Math.abs(x) <= 1 || Math.abs(z - c) <= 1);
                    b.set(x, y, z, window ? Blocks.AIR : b.worn(Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS,
                            Blocks.MOSSY_STONE_BRICKS));
                }
                b.set(x, 7, z, Blocks.CHISELED_STONE_BRICKS);
            }
        });

        for (int y = 8; y <= 15; y++) {
            int level = y;
            double radius = Math.sqrt(Math.max(0, 70 - (y - 7) * (y - 7)));
            disc(c, radius, (x, z, r) -> {
                boolean shell = r > Math.sqrt(Math.max(0, 70 - (level - 6) * (level - 6))) - 0.2;
                boolean fallen = x > 0 && z > c && b.random.nextInt(6) != 0;
                boolean slit = Math.abs(x) <= 1 && z < c;
                if (shell && !fallen && !slit) {
                    b.set(x, level, z, Math.abs(x) == 2 || x == 0 ? Blocks.WAXED_OXIDIZED_CUT_COPPER
                            : Blocks.WAXED_WEATHERED_CUT_COPPER);
                }
            });
        }
        b.box(-1, 0, 1, 1, 3, 3, Blocks.AIR);
        for (int side = -1; side <= 1; side += 2) {
            b.box(side * 2, 0, 1, side * 2, 4, 1, Blocks.POLISHED_DEEPSLATE);
            b.set(side * 2, 5, 1, Blocks.LANTERN);
        }
        b.box(-2, 0, c - 1, 2, 0, c + 1, Blocks.DARK_OAK_PLANKS);
        b.set(0, 1, c, Blocks.GOLD_BLOCK);
        b.set(0, 2, c, block("telescope"));
        for (int i = 1; i <= 4; i++) {
            b.set(0, 2 + i, c - i, Blocks.WAXED_COPPER_BLOCK);
        }
        b.set(-4, 0, c + 3, Blocks.POLISHED_DEEPSLATE);
        b.set(-4, 1, c + 3, block("orrery"));
        chain(b, 0, 13, c + 2, 4, Blocks.SOUL_LANTERN);
        b.set(2, 6, c + 2, Blocks.SHROOMLIGHT);
        b.set(-3, 5, c - 1, Blocks.PRISMARINE);
        b.set(-2, 7, c + 4, Blocks.MAGMA_BLOCK);
        for (int i = 0; i < 26; i++) {
            int x = 1 + b.random.nextInt(5), z = c + 1 + b.random.nextInt(5);
            if (Math.hypot(x, z - c) < 7) {
                b.set(x, b.get(x, 0, z).isAir() ? 0 : 1, z,
                        b.worn(Blocks.COBBLESTONE, Blocks.STONE_BRICK_SLAB, Blocks.WAXED_WEATHERED_COPPER));
            }
        }
        for (int z = c - 3; z <= c + 3; z++) {
            b.box(-7, 0, z, -7, 2, z, z % 2 == 0 ? Blocks.BOOKSHELF : Blocks.CHISELED_BOOKSHELF);
        }
        b.set(-5, 0, c - 2, Blocks.LECTERN);
        b.chest(-5, 0, c + 5, b.right, "observatory");
        b.chest(6, 0, c - 2, b.left, "observatory");
        cobwebs(b, 7, c - 6, c + 6, 0, 8, 40);
        b.spawn(CreatureType.CLOCKWORK_OWL, 3, 0, c - 4);
    }

    private static void library(Builder b) {
        for (int x = -3; x <= 3; x++) {
            for (int z = 0; z <= 7; z++) {
                b.set(x, -1, z, b.worn(Blocks.MOSSY_STONE_BRICKS, Blocks.MOSSY_COBBLESTONE, Blocks.STONE_BRICKS));
            }
        }
        for (int x = -3; x <= 3; x += 6) {
            for (int z = 1; z <= 7; z += 3) {
                b.box(x, 0, z, x, z == 4 ? 1 : 3, z, Blocks.MOSSY_STONE_BRICKS);
            }
        }
        b.box(-3, 4, 1, 3, 4, 1, Blocks.PRISMARINE_BRICKS);
        for (int x = -11; x <= 11; x++) {
            for (int z = 8; z <= 27; z++) {
                for (int y = -10; y <= -2; y++) {
                    boolean shell = Math.abs(x) == 11 || z == 8 || z == 27 || y == -10 || y == -2 || z == 21;
                    b.set(x, y, z, shell ? b.worn(Blocks.PRISMARINE_BRICKS, Blocks.MOSSY_STONE_BRICKS,
                            Blocks.DARK_PRISMARINE) : z < 21 && y <= -5 ? Blocks.WATER : Blocks.AIR);
                }
            }
        }
        for (int step = 0; step < 8; step++) {
            int y = -1 - step, z = 2 + step;
            b.box(-1, y + 1, z, 1, y + 3, z, Blocks.AIR);
            for (int x = -1; x <= 1; x++) {
                b.set(x, y, z, stairs(Blocks.STONE_BRICK_STAIRS, b.front));
                b.set(x, y - 1, z, Blocks.STONE_BRICKS);
            }
            b.box(-2, y, z, -2, Math.min(-1, y + 3), z, Blocks.STONE_BRICKS);
            b.box(2, y, z, 2, Math.min(-1, y + 3), z, Blocks.STONE_BRICKS);
        }
        b.box(-1, -8, 10, 1, -6, 10, Blocks.WATER);
        for (int x = -10; x <= 10; x++) {
            for (int z = 9; z <= 20; z++) {
                if (Math.abs(x) >= 9 || z >= 19) {
                    b.set(x, -5, z, Blocks.DARK_OAK_SLAB);
                }
            }
        }
        for (int row = 11; row <= 17; row += 3) {
            for (int x = -8; x <= 8; x++) {
                if (Math.abs(x) <= 1) {
                    continue;
                }
                int tall = b.random.nextInt(7) == 0 ? 1 : 3;
                b.box(x, -9, row, x, -10 + tall + 1, row, Blocks.BOOKSHELF);
            }
        }
        for (int x = -7; x <= 7; x += 7) {
            for (int z = 12; z <= 18; z += 6) {
                b.set(x, -9, z, Blocks.SEA_LANTERN);
                chain(b, x, -3, z, 1, Blocks.SOUL_LANTERN);
            }
        }
        b.chest(-9, -9, 19, b.front, "library");
        b.chest(9, -9, 13, b.left, "library");
        b.box(-10, -5, 20, 10, -5, 20, Blocks.DARK_OAK_PLANKS);
        BlockState door = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, b.back);
        b.set(0, -4, 21, door);
        b.set(0, -3, 21, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        b.set(1, -4, 21, Blocks.CHISELED_STONE_BRICKS);
        b.set(1, -4, 20, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL)
                .setValue(LeverBlock.FACING, b.front));
        b.set(1, -4, 19, Blocks.BOOKSHELF);
        b.set(1, -3, 19, Blocks.BOOKSHELF);
        b.set(3, -4, 20, Blocks.BOOKSHELF);
        b.set(-3, -4, 20, Blocks.BOOKSHELF);
        b.sign(-1, -4, 20, b.front, "Sealed stacks", "The keeper hid", "the way behind", "the right book");
        b.box(-10, -5, 22, 10, -5, 26, Blocks.DARK_OAK_PLANKS);
        for (int x = -10; x <= 10; x++) {
            b.box(x, -4, 26, x, -3, 26, x % 4 == 0 ? Blocks.CHISELED_BOOKSHELF : Blocks.BOOKSHELF);
        }
        b.set(0, -4, 24, block("deciphering_desk"));
        b.chest(-6, -4, 25, b.front, "library_vault");
        b.chest(6, -4, 25, b.front, "library_vault");
        chain(b, -4, -3, 23, 0, Blocks.LANTERN);
        chain(b, 4, -3, 23, 0, Blocks.LANTERN);
        b.spawn(CreatureType.MIMIC_GRIMOIRE, 4, -4, 24);
    }

    private static void tower(Builder b) {
        int c = 8;
        String[][] floors = {{"Runes", "Chalk remembers"}, {"Ritual", "Offer, then light"},
                {"Restraint", "Entropy must go", "somewhere"}, {"Reading", "Ink and patience"}};
        disc(c, 6.4, (x, z, r) -> {
            b.set(x, -1, z, Blocks.COBBLESTONE);
            for (int y = 0; y <= 27; y++) {
                if (r > 5.3) {
                    boolean window = y % 7 == 3 && (x == 0 || z == c);
                    b.set(x, y, z, window ? Blocks.PURPLE_STAINED_GLASS_PANE : y % 7 == 6 ? Blocks.DARK_OAK_WOOD
                            : b.worn(Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS));
                } else if (y % 7 == 6) {
                    b.set(x, y, z, Blocks.SPRUCE_PLANKS);
                }
            }
        });
        for (int y = 28; y <= 34; y++) {
            int level = y;
            disc(c, Math.max(0.5, 7.4 - (y - 28) * 1.15), (x, z, r) -> b.set(x, level, z, Blocks.DEEPSLATE_TILES));
        }
        b.box(-1, 0, 1, 1, 2, 3, Blocks.AIR);
        b.set(0, 3, 2, Blocks.CHISELED_STONE_BRICKS);
        for (int y = 0; y <= 27; y++) {
            b.set(0, y, c + 5, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, b.front));
            b.set(0, y, c + 6, Blocks.STONE_BRICKS);
        }
        for (int floor = 0; floor < 4; floor++) {
            int y = floor * 7;
            b.sign(2, y, c + 4, b.front, floors[floor]);
            chain(b, -2, y + 5, c - 2, 1, Blocks.LANTERN);
            chain(b, 2, y + 5, c - 2, 1, Blocks.LANTERN);
        }
        b.set(-2, 0, c, block("source_rune"));
        b.set(-1, 0, c, block("chalk_line"));
        b.set(1, 0, c, block("chalk_line"));
        b.set(2, 0, c, block("effect_rune"));
        b.chest(-4, 0, c + 2, b.right, "tower_runes");
        b.set(0, 7, c, block("ritual_focus"));
        disc(c, 3.3, (x, z, r) -> {
            if (r > 2.3) {
                b.set(x, 7, z, block("chalk_line"));
            }
        });
        for (int[] p : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {
            b.set(p[0], 7, c + p[1], block("pedestal"));
            b.set(p[0], 8, c + p[1], block("witness_candle"));
        }
        b.chest(4, 7, c, b.left, "tower_ritual");
        for (int x = -3; x <= 3; x += 3) {
            b.set(x, 14, c - 2, block("entropy_sink"));
        }
        b.set(-4, 14, c, block("grounding_rod"));
        b.set(3, 14, c + 2, block("broken_reactor"));
        b.spawn(CreatureType.FAILED_APPRENTICE, 0, 14, c);
        for (int x = -4; x <= 4; x++) {
            for (int z = c - 4; z <= c + 3; z++) {
                double r = Math.hypot(x, z - c);
                if (r > 4.2 && r <= 5.3) {
                    b.box(x, 21, z, x, 23, z, Blocks.BOOKSHELF);
                }
            }
        }
        b.set(0, 21, c - 1, block("deciphering_desk"));
        b.set(-2, 21, c, Blocks.ENCHANTING_TABLE);
        b.set(2, 21, c, Blocks.LECTERN);
        b.chest(0, 21, c - 3, b.back, "tower_study");
        cobwebs(b, 5, c - 5, c + 5, 0, 26, 90);
    }

    private static void greenhouse(Builder b) {
        for (int x = -7; x <= 7; x++) {
            for (int z = 2; z <= 18; z++) {
                boolean edge = Math.abs(x) == 7 || z == 2 || z == 18;
                boolean frame = Math.abs(x) == 7 && z % 4 == 2 || (z == 2 || z == 18) && x % 3 == 0;
                b.set(x, -1, z, Math.abs(x) <= 1 ? Blocks.MOSSY_STONE_BRICKS
                        : b.worn(Blocks.MOSS_BLOCK, Blocks.ROOTED_DIRT, Blocks.GRASS_BLOCK));
                if (edge) {
                    b.set(x, 0, z, Blocks.MOSSY_COBBLESTONE);
                    for (int y = 1; y <= 5; y++) {
                        b.set(x, y, z, frame ? Blocks.STRIPPED_OAK_WOOD : b.random.nextInt(5) == 0 ? Blocks.AIR
                                : Blocks.GLASS);
                    }
                }
            }
        }
        for (int i = 0; i <= 3; i++) {
            for (int z = 2; z <= 18; z++) {
                for (int side = -1; side <= 1; side += 2) {
                    int x = side * (7 - i * 2);
                    boolean rib = z % 4 == 2;
                    b.set(x, 6 + i, z, rib ? Blocks.STRIPPED_OAK_WOOD : b.random.nextInt(4) == 0 ? Blocks.AIR
                            : Blocks.GLASS);
                    b.set(x - side, 6 + i, z, rib ? Blocks.STRIPPED_OAK_WOOD : Blocks.AIR);
                }
                b.set(0, 9, z, Blocks.STRIPPED_OAK_WOOD);
            }
        }
        b.box(-1, 0, 2, 1, 2, 2, Blocks.AIR);
        for (int z = 4; z <= 14; z += 5) {
            for (int side = -1; side <= 1; side += 2) {
                for (int x = 3; x <= 5; x++) {
                    for (int dz = 0; dz <= 2; dz++) {
                        b.set(side * x, -1, z + dz, Blocks.ROOTED_DIRT);
                        Block plant = switch (b.random.nextInt(6)) {
                            case 0 -> block("aether_bloom");
                            case 1 -> Blocks.FERN;
                            case 2 -> Blocks.BLUE_ORCHID;
                            case 3 -> Blocks.ALLIUM;
                            case 4 -> Blocks.FLOWERING_AZALEA;
                            default -> Blocks.SHORT_GRASS;
                        };
                        b.set(side * x, 0, z + dz, plant);
                    }
                }
                b.set(side * 6, 0, z + 1, Blocks.COMPOSTER);
            }
        }
        for (int x = -5; x <= 5; x++) {
            for (int z = 14; z <= 17; z++) {
                if (b.random.nextInt(3) != 0 && !(x == 0 && z == 16)) {
                    b.set(x, -1, z, Blocks.ROOTED_DIRT);
                    b.set(x, 0, z, Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 3));
                }
            }
        }
        b.set(0, -1, 16, Blocks.MOSS_BLOCK);
        b.chest(0, 0, 16, b.front, "greenhouse_heart");
        b.chest(-6, 0, 4, b.right, "greenhouse");
        for (int i = 0; i < 26; i++) {
            int x = b.random.nextInt(13) - 6, z = 3 + b.random.nextInt(15), y = 4 + b.random.nextInt(2);
            b.set(x, y, z, Blocks.AZALEA_LEAVES.defaultBlockState()
                    .setValue(LeavesBlock.PERSISTENT, true));
        }
        for (int z = 6; z <= 14; z += 4) {
            chain(b, 0, 8, z, 2, Blocks.LANTERN);
        }
        b.spawn(CreatureType.MOSS_TORTOISE, -2, 0, 9);
        b.spawn(CreatureType.SPORE_SPRITE, 2, 0, 12);
    }

    private static void catacomb(Builder b) {
        for (int x = -3; x <= 3; x++) {
            for (int z = 1; z <= 7; z++) {
                b.set(x, -1, z, Blocks.DEEPSLATE_TILES);
                boolean edge = Math.abs(x) == 3 || z == 7;
                b.box(x, 0, z, x, 4, z, edge ? Blocks.DEEPSLATE_BRICKS : Blocks.AIR);
                b.set(x, 5, z, Blocks.DEEPSLATE_TILE_SLAB);
            }
        }
        b.set(0, 6, 4, Blocks.SKELETON_SKULL);
        for (int step = 0; step < 9; step++) {
            int y = -1 - step, z = 3 + step;
            for (int x = -2; x <= 2; x++) {
                b.box(x, y - 1, z, x, Math.min(-2, y + 4), z, Blocks.DEEPSLATE_BRICKS);
            }
            b.box(-1, y + 1, z, 1, y + 3, z, Blocks.AIR);
            for (int x = -1; x <= 1; x++) {
                b.set(x, y, z, stairs(Blocks.DEEPSLATE_BRICK_STAIRS, b.front));
            }
        }
        room(b, -3, 3, 12, 22);
        room(b, -11, -4, 14, 20);
        room(b, 4, 11, 14, 20);
        room(b, -6, 6, 23, 29);
        b.box(-4, -9, 16, -3, -7, 18, Blocks.AIR);
        b.box(3, -9, 16, 4, -7, 18, Blocks.AIR);
        b.box(-1, -9, 22, 1, -7, 23, Blocks.AIR);
        b.box(-1, -9, 11, 1, -7, 12, Blocks.AIR);
        for (int z = 13; z <= 21; z += 2) {
            if (z >= 16 && z <= 18) {
                continue;
            }
            for (int side = -1; side <= 1; side += 2) {
                b.set(side * 3, -8, z, b.random.nextBoolean() ? Blocks.BONE_BLOCK : Blocks.SKELETON_SKULL);
                b.set(side * 3, -9, z, Blocks.CHISELED_DEEPSLATE);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int z = 15; z <= 19; z += 4) {
                b.box(side * 7, -9, z, side * 9, -9, z, Blocks.POLISHED_DEEPSLATE);
                b.box(side * 7, -8, z, side * 9, -8, z, Blocks.DEEPSLATE_BRICK_SLAB);
                b.set(side * 10, -9, z, Blocks.SKELETON_SKULL);
            }
            b.chest(side * 10, -9, 17, side < 0 ? b.right : b.left, "catacomb");
        }
        chain(b, 0, -5, 17, 0, Blocks.SOUL_LANTERN);
        chain(b, -7, -5, 17, 0, Blocks.SOUL_LANTERN);
        chain(b, 7, -5, 17, 0, Blocks.SOUL_LANTERN);
        b.box(-1, -9, 27, 1, -9, 27, Blocks.CHISELED_DEEPSLATE);
        b.set(0, -8, 27, block("talking_skull"));
        b.set(-1, -8, 27, block("witness_candle"));
        b.set(1, -8, 27, block("witness_candle"));
        for (int x = -5; x <= 5; x++) {
            b.box(x, -9, 28, x, -9 + b.random.nextInt(3), 28, Blocks.BONE_BLOCK);
        }
        b.chest(-5, -9, 24, b.right, "catacomb_ossuary");
        b.chest(5, -9, 24, b.left, "catacomb_ossuary");
        cobwebs(b, 10, 13, 28, -9, -6, 90);
        b.spawn(CreatureType.ENTROPY_HUSK, -6, -9, 17);
        b.spawn(CreatureType.HOLLOW_CHOIR, 0, -9, 25);
    }

    private static void room(Builder b, int x1, int x2, int z1, int z2) {
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                for (int y = -10; y <= -5; y++) {
                    boolean shell = x == x1 || x == x2 || z == z1 || z == z2 || y == -10 || y == -5;
                    b.set(x, y, z, shell ? b.worn(Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS,
                            Blocks.COBBLED_DEEPSLATE) : Blocks.AIR);
                }
            }
        }
    }

    private static void clocktower(Builder b) {
        for (int x = -5; x <= 5; x++) {
            for (int z = 2; z <= 12; z++) {
                boolean edge = Math.abs(x) == 5 || z == 2 || z == 12;
                boolean corner = Math.abs(x) == 5 && (z == 2 || z == 12);
                b.set(x, -1, z, Blocks.PACKED_ICE);
                for (int y = 0; y <= 29; y++) {
                    if (edge) {
                        b.set(x, y, z, corner ? Blocks.POLISHED_DEEPSLATE : y % 8 == 3 && (x == 0 || z == 7)
                                ? Blocks.LIGHT_BLUE_STAINED_GLASS_PANE
                                : b.worn(Blocks.STONE_BRICKS, Blocks.PACKED_ICE, Blocks.CRACKED_STONE_BRICKS));
                    } else if (y % 8 == 7) {
                        b.set(x, y, z, Blocks.SPRUCE_PLANKS);
                    }
                }
                b.set(x, 30, z, Blocks.POLISHED_DEEPSLATE);
            }
        }
        for (int i = 0; i <= 5; i++) {
            for (int x = -5 + i; x <= 5 - i; x++) {
                for (int z = 2 + i; z <= 12 - i; z++) {
                    b.set(x, 31 + i, z, i == 5 ? Blocks.BLUE_ICE : Blocks.DEEPSLATE_TILES);
                }
            }
        }
        b.box(-1, 0, 2, 1, 2, 2, Blocks.AIR);
        for (int x = -4; x <= 4; x++) {
            for (int y = 21; y <= 29; y++) {
                double r = Math.hypot(x, y - 25);
                if (r <= 4.3) {
                    b.set(x, y, 2, r > 3.3 ? Blocks.GOLD_BLOCK : Blocks.SMOOTH_QUARTZ);
                }
            }
        }
        for (int i = 0; i <= 3; i++) {
            b.set(0, 25 + i, 1, Blocks.POLISHED_BLACKSTONE_BUTTON.defaultBlockState()
                    .setValue(ButtonBlock.FACE, AttachFace.WALL)
                    .setValue(ButtonBlock.FACING, b.front));
        }
        b.set(0, 25, 2, Blocks.COAL_BLOCK);
        b.set(0, 26, 2, Blocks.COAL_BLOCK);
        b.set(0, 27, 2, Blocks.COAL_BLOCK);
        b.set(-1, 26, 2, Blocks.COAL_BLOCK);
        for (int y = 0; y <= 29; y++) {
            b.set(0, y, 11, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, b.front));
        }
        String[][] rooms = {{"The slow hour"}, {"The quick hour"}, {"The hour that", "drags"}};
        for (int floor = 0; floor < 3; floor++) {
            int y = floor * 8;
            b.set(0, y - 1, 7, block(floor == 1 ? "racing_hourglass" : "stilled_hourglass"));
            b.sign(3, y, 4, b.right, rooms[floor]);
            b.set(-4, y, 4, Blocks.SOUL_LANTERN);
            b.set(4, y, 10, Blocks.SOUL_LANTERN);
            b.chest(-4, y, 9, b.right, "clocktower");
            for (int i = 0; i < 9; i++) {
                b.set(b.random.nextInt(7) - 3, y + 2 + b.random.nextInt(4), 4 + b.random.nextInt(6),
                        Blocks.END_ROD);
            }
        }
        b.set(0, 29, 7, Blocks.SPRUCE_PLANKS);
        b.set(0, 28, 7, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING));
        b.chest(3, 24, 9, b.left, "clocktower_top");
        b.set(-3, 24, 9, block("orrery"));
        b.spawn(CreatureType.CLOCKWORK_OWL, 2, 24, 7);
    }

    private static void palace(Builder b) {
        Block unreal = block("mirage_sandstone");
        for (int x = -10; x <= 10; x++) {
            for (int z = 2; z <= 22; z++) {
                boolean edge = Math.abs(x) == 10 || z == 2 || z == 22;
                b.set(x, -1, z, (x + z) % 2 == 0 ? Blocks.SMOOTH_SANDSTONE : Blocks.CUT_SANDSTONE);
                if (edge) {
                    boolean ghost = (Math.floorMod(x + z, 7) < 2) && Math.abs(x) != Math.abs(z - 12);
                    for (int y = 0; y <= 7; y++) {
                        b.set(x, y, z, ghost && y <= 2 ? unreal : y == 5 ? Blocks.CHISELED_SANDSTONE
                                : y >= 3 && y <= 4 && (x + z) % 3 == 0 ? Blocks.MAGENTA_STAINED_GLASS_PANE
                                : Blocks.CUT_SANDSTONE);
                    }
                    if ((x + z) % 2 == 0) {
                        b.set(x, 8, z, Blocks.SANDSTONE_WALL);
                    }
                }
            }
        }
        b.box(-2, 0, 2, 2, 4, 2, Blocks.AIR);
        for (int cx = -10; cx <= 10; cx += 20) {
            for (int cz = 2; cz <= 22; cz += 20) {
                for (int y = 0; y <= 11; y++) {
                    b.set(cx, y, cz, Blocks.SMOOTH_SANDSTONE);
                }
                b.set(cx, 12, cz, Blocks.GOLD_BLOCK);
                b.set(cx, 13, cz, Blocks.LIGHTNING_ROD);
            }
        }
        for (int z = 6; z <= 18; z += 4) {
            for (int x = -6; x <= 6; x += 4) {
                Block of = (x + z) % 8 == 0 ? unreal : Blocks.SMOOTH_QUARTZ;
                b.box(x, 0, z, x, 5, z, of);
                b.set(x, 6, z, Blocks.CHISELED_SANDSTONE);
            }
        }
        for (int z = 3; z <= 17; z++) {
            b.box(-1, 0, z, 1, 0, z, Blocks.PURPLE_CARPET);
        }
        for (int x = -6; x <= 6; x += 6) {
            Block dais = x == 6 ? Blocks.CHISELED_SANDSTONE : unreal;
            b.box(x - 1, 0, 19, x + 1, 0, 21, dais);
            b.set(x, 1, 21, Blocks.GOLD_BLOCK);
        }
        b.chest(6, 1, 20, b.front, "mirage");
        b.box(-8, -5, 9, -6, -3, 11, Blocks.AIR);
        b.box(-9, -6, 8, -5, -6, 12, Blocks.CUT_SANDSTONE);
        b.box(-8, -2, 9, -6, -1, 11, unreal);
        b.chest(-7, -5, 11, b.front, "mirage_hidden");
        b.set(-8, -5, 9, Blocks.SOUL_LANTERN);
        for (int y = -5; y <= -1; y++) {
            b.set(-6, y, 9, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, b.left));
            b.set(-5, y, 9, Blocks.CUT_SANDSTONE);
        }
        b.spawn(CreatureType.MIMIC_GRIMOIRE, -6, 1, 20);
        b.spawn(CreatureType.MAGE_ECHO, 0, 0, 14);
    }

    private static void laboratory(Builder b) {
        for (int x = -9; x <= 9; x++) {
            for (int z = 2; z <= 20; z++) {
                double blast = Math.hypot(x - 2, z - 12);
                b.set(x, -1, z, blast < 4 ? b.worn(Blocks.SCULK, Blocks.CRYING_OBSIDIAN, Blocks.BLACKSTONE)
                        : b.worn(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS,
                        Blocks.SCULK));
                if (Math.abs(x) == 9 || z == 2 || z == 20) {
                    for (int y = 0; y <= 6; y++) {
                        boolean breach = Math.hypot(x - 9, z - 13) + Math.abs(y - 3) * 0.8 < 5;
                        boolean crumbled = y > 3 && b.random.nextInt(9 - y) == 0;
                        if (!breach && !crumbled) {
                            b.set(x, y, z, b.worn(Blocks.POLISHED_BLACKSTONE_BRICKS,
                                    Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.GILDED_BLACKSTONE));
                        }
                    }
                }
            }
        }
        b.box(-1, 0, 2, 1, 2, 2, Blocks.AIR);
        b.box(1, -1, 11, 3, -1, 13, Blocks.CRYING_OBSIDIAN);
        b.set(2, 0, 12, block("broken_reactor"));
        for (int[] p : new int[][]{{-1, 9}, {5, 9}, {-1, 15}, {5, 15}}) {
            b.box(p[0], 0, p[1], p[0], b.random.nextInt(3) + 1, p[1], Blocks.POLISHED_BLACKSTONE_WALL);
            b.set(p[0], b.random.nextInt(2) + 3, p[1], Blocks.AMETHYST_BLOCK);
        }
        for (int z = 4; z <= 17; z++) {
            b.set(-8, 0, z, Blocks.DARK_OAK_PLANKS);
            Block on = switch (b.random.nextInt(7)) {
                case 0 -> Blocks.BREWING_STAND;
                case 1 -> Blocks.CAULDRON;
                case 2 -> block("entropy_sink");
                case 3 -> Blocks.FLOWER_POT;
                case 4 -> Blocks.SKELETON_SKULL;
                default -> Blocks.AIR;
            };
            b.set(-8, 1, z, on);
        }
        b.set(-5, 0, 18, block("grounding_rod"));
        b.set(-3, 0, 18, block("ritual_focus"));
        b.sign(-3, 0, 4, b.front, "Trial 41", "Containment holds.", "Do not ground it.");
        b.chest(-7, 0, 19, b.front, "laboratory");
        b.chest(7, 0, 4, b.left, "laboratory");
        cobwebs(b, 8, 3, 19, 0, 5, 50);
        b.spawn(CreatureType.ENTROPY_HUSK, -3, 0, 12);
        b.spawn(CreatureType.ENTROPY_HUSK, 6, 0, 16);
        b.spawn(CreatureType.SPELL_EATER, 2, 0, 17);
    }

    private static void stones(Builder b) {
        int c = 7;
        disc(c, 6.4, (x, z, r) -> {
            if (Math.abs(r - 3) < 0.5 || (x == 0 || z == c) && r <= 6) {
                b.set(x, -1, z, b.worn(Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE, Blocks.MOSS_BLOCK));
            }
        });
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            int x = (int) Math.round(Math.sin(a) * 5.6), z = c + (int) Math.round(Math.cos(a) * 5.6);
            int tall = i % 2 == 0 ? 3 : 2;
            b.box(x, -1, z, x, tall - 1, z, Blocks.MOSSY_STONE_BRICKS);
            b.set(x, tall, z, block("standing_stone"));
        }
        b.set(0, -1, c, Blocks.CHISELED_STONE_BRICKS);
        b.set(0, 0, c, block("standing_stone"));
        b.chest(0, -3, c, b.front, "standing_stones");
        b.set(0, -2, c, Blocks.MOSS_BLOCK);
    }

    private static void chalk(Builder b, int y, int centre, int radius, IntPredicate kept) {
        Block line = block("chalk_line");
        List<BlockPos> marks = Circle.ring(new BlockPos(0, y, centre), radius);
        List<BlockPos> drawn = new ArrayList<>();
        for (int i = 0; i < marks.size(); i++) {
            if (kept.test(i)) {
                BlockPos at = b.at(marks.get(i).getX(), y, marks.get(i).getZ());
                b.drawing.set(at, line.defaultBlockState());
                drawn.add(at);
            }
        }
        for (BlockPos at : drawn) {
            BlockState state = b.drawing.get(at);
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                state = state.setValue(ChalkBlock.side(direction), b.drawing.get(at.relative(direction)).is(line));
            }
            b.drawing.set(at, state);
        }
    }

    private static void brokenCircle(Builder b) {
        int c = 4;
        disc(c, 3.8, (x, z, r) -> b.set(x, -1, z, b.worn(Blocks.MOSS_BLOCK, Blocks.MOSSY_COBBLESTONE,
                Blocks.COARSE_DIRT, Blocks.MOSSY_STONE_BRICKS)));
        chalk(b, 0, c, 2, i -> i < 3 || i > 6 && i < 11 || i == 13);
        b.set(0, 0, c, block("ritual_focus"));
        b.set(-1, 0, c, block("pedestal"));
        b.set(1, 0, c, block("pedestal"));
        b.box(-3, 0, c + 2, -3, 1, c + 2, Blocks.MOSSY_STONE_BRICK_WALL);
        b.set(3, 0, c - 2, Blocks.MOSSY_STONE_BRICK_WALL);
        b.set(3, 0, c + 3, Blocks.MOSSY_STONE_BRICK_SLAB);
        b.sign(0, 0, c + 3, b.front, "A clock and a", "torch, by night,", "bring on the", "morning.");
        b.chest(-2, 0, c + 3, b.front, "broken_circle");
    }

    private static void moonAltar(Builder b) {
        int c = 5;
        disc(c, 4.6, (x, z, r) -> {
            b.set(x, -1, z, Blocks.STONE_BRICKS);
            b.set(x, 0, z, r > 3.8 ? b.worn(Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS,
                    Blocks.MOSSY_STONE_BRICKS) : Math.abs(r - 2) < 0.5 ? Blocks.CHISELED_DEEPSLATE
                    : Blocks.POLISHED_DEEPSLATE);
        });
        for (int x = -1; x <= 1; x++) {
            b.set(x, 0, 0, stairs(Blocks.STONE_BRICK_STAIRS, b.back));
            b.set(x, -1, 0, Blocks.STONE_BRICKS);
        }
        chalk(b, 1, c, 3, i -> i % 5 != 2);
        b.set(0, 1, c, block("ritual_focus"));
        b.set(-2, 1, c, block("pedestal"));
        b.set(2, 1, c, block("pedestal"));
        b.set(0, 1, c + 2, block("pedestal"));
        for (int[] at : new int[][]{{-3, -3}, {-3, 3}, {3, 3}}) {
            b.box(at[0], 1, c + at[1], at[0], 2, c + at[1], block("ritual_pillar"));
        }
        b.set(3, 1, c - 3, block("ritual_pillar"));
        b.set(5, 0, c - 3, block("ritual_pillar"));
        b.sign(1, 1, c + 4, b.front, "Full moon.", "Glass, amethyst,", "phantom skin:", "keep the vigil.");
        b.chest(-1, 1, c + 4, b.front, "moon_altar");
        cobwebs(b, 4, c - 4, c + 4, 1, 3, 12);
    }

    private static void shrine(Builder b) {
        int c = 4;
        for (int x = -3; x <= 3; x++) {
            for (int z = c - 3; z <= c + 3; z++) {
                b.set(x, -1, z, Math.abs(x) < 3 && Math.abs(z - c) < 3 ? Blocks.SPRUCE_PLANKS : Blocks.COBBLESTONE);
            }
        }
        for (int z = -1; z < c - 3; z++) {
            b.set(0, -1, z, Blocks.DIRT_PATH);
        }
        for (int x = -2; x <= 2; x += 4) {
            for (int z = c - 2; z <= c + 2; z += 4) {
                b.box(x, 0, z, x, 2, z, Blocks.DARK_OAK_LOG);
            }
        }
        for (int z = c - 3; z <= c + 3; z++) {
            for (int x = 1; x <= 3; x++) {
                b.set(-x, 5 - x, z, stairs(Blocks.DEEPSLATE_TILE_STAIRS, b.right));
                b.set(x, 5 - x, z, stairs(Blocks.DEEPSLATE_TILE_STAIRS, b.left));
            }
            b.set(0, 5, z, Blocks.DEEPSLATE_TILE_SLAB);
            b.set(0, 4, z, Blocks.DARK_OAK_PLANKS);
        }
        b.set(0, 3, c, hanging(Blocks.LANTERN));
        b.set(0, 0, c, block("ritual_focus"));
        chalk(b, 0, c, 2, i -> i % 4 != 1);
        b.set(-1, 0, c, block("pedestal"));
        b.set(1, 0, c, block("pedestal"));
        b.set(-1, 0, c + 3, Blocks.BARREL);
        b.set(1, 0, c + 3, Blocks.BARREL);
        b.set(1, 1, c + 3, Blocks.CANDLE);
        b.chest(0, 0, c + 3, b.front, "tithe_shrine");
        b.sign(2, 0, c - 3, b.front, "Lay an emerald", "and gold. The", "Keeper will come", "to deal.");
    }

    @Override
    public String id() {
        return name().toLowerCase(Locale.ROOT);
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
    public int below() {
        return buried() ? 12 : 8;
    }

    @Override
    public boolean buried() {
        return this == SUNKEN_LIBRARY || this == CATACOMB;
    }

    @Override
    public void draw(Builder b) {
        plan.accept(b);
    }

    private interface Cell {
        void at(int x, int z, double r);
    }
}
