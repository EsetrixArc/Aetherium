package dev.amberkoukuro.mc.atherium.neo1_21_1.registry;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.BlockActions;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.DeskBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.EntropySinkBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.InteractiveBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.PedestalBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.PedestalEntity;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.RuneBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.SeedCrystalBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.TickingBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.ritual.Rituals;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Atherium.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Atherium.MODID);
    private static final Map<String, DeferredBlock<?>> BY_ID = new LinkedHashMap<>();
    private static final Map<String, DeferredItem<?>> ITEMS_BY_ID = new LinkedHashMap<>();

    /** The Hollow King's ward. No item: only his encounter places it. */
    public static final DeferredBlock<dev.amberkoukuro.mc.atherium.neo1_21_1.block.WardBlock> WARD = BLOCKS.register(
            "kings_ward", () -> new dev.amberkoukuro.mc.atherium.neo1_21_1.block.WardBlock(
                    BlockBehaviour.Properties.of().strength(-1, 3600000).noCollission().noOcclusion().noLootTable()
                            .lightLevel(s -> 7).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));

    static {
        add("deciphering_desk", () -> new DeskBlock(stone().noOcclusion().lightLevel(s -> 8)));
        add("grounding_rod", () -> new TickingBlock(stone().noOcclusion(), Block.box(6, 0, 6, 10, 16, 10),
                (level, pos, state) -> {
                    RegionData.of(level).addEntropy(level, pos, -2);
                    level.getEntitiesOfClass(ServerPlayer.class,
                            new net.minecraft.world.phys.AABB(pos).inflate(4)).forEach(player -> {
                        Magic.get(player).entropy = Math.max(0, Magic.get(player).entropy - 2);
                    });
                }));
        add("entropy_sink", () -> new EntropySinkBlock(stone()));
        add("aether_bloom", () -> new TickingBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ALLIUM),
                Block.box(3, 0, 3, 13, 12, 13),
                (level, pos, state) -> RegionData.of(level).drain(level, pos, -1, null)));
        // TODO move Aether between regions.
        add("aether_conduit", () -> new Block(stone()));
        add("resonance_pylon", () -> new Block(stone().noOcclusion()));
        for (RuneBlock.Type type : RuneBlock.Type.values()) {
            add(type.name().toLowerCase(java.util.Locale.ROOT) + "_rune",
                    () -> new RuneBlock(flat(), type));
        }
        add("chalk_line", () -> new dev.amberkoukuro.mc.atherium.neo1_21_1.block.ChalkBlock(flat()));
        add("ritual_focus", () -> new InteractiveBlock(stone(), Block.box(0, 0, 0, 16, 8, 16), Rituals::perform));
        add("ritual_pillar", () -> new dev.amberkoukuro.mc.atherium.neo1_21_1.block.PillarBlock(stone()));
        add("pedestal", () -> new PedestalBlock(stone().noOcclusion()));
        add("telescope", () -> new InteractiveBlock(stone().noOcclusion(), Block.box(4, 0, 4, 12, 16, 12),
                BlockActions::telescope));
        add("orrery", () -> new Block(stone().noOcclusion()));
        add("standing_stone", () -> new InteractiveBlock(stone(), Block.box(3, 0, 3, 13, 16, 13),
                BlockActions::standingStone));
        add("witness_candle", () -> new Block(flat().lightLevel(s -> 9)) {});
        add("seed_crystal", () -> new SeedCrystalBlock(stone().noOcclusion().instabreak()));
        add("withered_wood", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_WOOD)));
        add("talking_skull", () -> new InteractiveBlock(stone().noOcclusion(), Block.box(4, 0, 4, 12, 8, 12),
                BlockActions::skull));
        add("stilled_hourglass", () -> timeField(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN));
        add("racing_hourglass", () -> timeField(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED));
        // Looks like stone and is not there.
        add("mirage_sandstone", () -> new Block(BlockBehaviour.Properties.of().strength(0.2F).noCollission()
                .noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));
        add("broken_reactor", () -> new TickingBlock(stone().noOcclusion().lightLevel(s -> 10),
                Block.box(1, 0, 1, 15, 14, 15), (level, pos, state) -> {
                    RegionData.of(level).addEntropy(level, pos, 1.5F);
                    level.sendParticles(net.minecraft.core.particles.ParticleTypes.WITCH, pos.getX() + 0.5,
                            pos.getY() + 1, pos.getZ() + 0.5, 12, 0.6, 0.5, 0.6, 0.02);
                }));
    }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PedestalEntity>> PEDESTAL_ENTITY =
            BLOCK_ENTITIES.register("pedestal", () -> BlockEntityType.Builder
                    .of(PedestalEntity::new, get("pedestal")).build(null));

    public static Block get(String id) {
        return BY_ID.get(id).get();
    }

    /** Every block that has an item, in registration order. */
    public static List<String> ids() {
        return List.copyOf(BY_ID.keySet());
    }

    private static void add(String name, Supplier<? extends Block> factory) {
        DeferredBlock<?> block = BLOCKS.register(name, factory);
        BY_ID.put(name, block);
        ITEMS_BY_ID.put(name, ModItems.ITEMS.registerSimpleBlockItem(name, block));
    }

    /** A hole in time: everyone standing near it moves at its pace. */
    private static Block timeField(net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect) {
        return new TickingBlock(stone().lightLevel(s -> 7), net.minecraft.world.phys.shapes.Shapes.block(),
                (level, pos, state) -> level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                                new net.minecraft.world.phys.AABB(pos).inflate(5, 0, 5).expandTowards(0, 6, 0))
                        .forEach(e -> e.addEffect(new net.minecraft.world.effect.MobEffectInstance(effect, 60, 1))));
    }

    private static BlockBehaviour.Properties stone() {
        return BlockBehaviour.Properties.of().strength(1.5F);
    }

    private static BlockBehaviour.Properties flat() {
        return BlockBehaviour.Properties.of().instabreak().noCollission().noOcclusion();
    }

    private ModBlocks() {}
}
