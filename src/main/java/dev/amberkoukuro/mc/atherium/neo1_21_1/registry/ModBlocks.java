package dev.amberkoukuro.mc.atherium.neo1_21_1.registry;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.BroodNestBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.ChalkBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.ConjuredBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.PillarBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.WardBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.ritual.Rites;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Atherium.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Atherium.MODID);
    public static final DeferredBlock<WardBlock> WARD = BLOCKS.register(
            "kings_ward", () -> new WardBlock(
                    BlockBehaviour.Properties.of().strength(-1, 3600000).noCollission().noOcclusion().noLootTable()
                            .lightLevel(s -> 7).pushReaction(PushReaction.BLOCK)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PedestalEntity>> PEDESTAL_ENTITY =
            BLOCK_ENTITIES.register("pedestal", () -> BlockEntityType.Builder
                    .of(PedestalEntity::new, get("pedestal")).build(null));
    private static final Map<String, DeferredBlock<?>> BY_ID = new LinkedHashMap<>();
    private static final Map<String, DeferredItem<?>> ITEMS_BY_ID = new LinkedHashMap<>();

    static {
        add("deciphering_desk", () -> new DeskBlock(stone().noOcclusion().lightLevel(s -> 8)));
        add("grounding_rod", () -> new TickingBlock(stone().noOcclusion(), Block.box(6, 0, 6, 10, 16, 10),
                (level, pos, state) -> {
                    RegionData.of(level).addEntropy(level, pos, -2);
                    level.getEntitiesOfClass(ServerPlayer.class,
                            new AABB(pos).inflate(4)).forEach(player -> {
                        Magic.get(player).entropy = Math.max(0, Magic.get(player).entropy - 2);
                    });
                }));
        add("entropy_sink", () -> new EntropySinkBlock(stone()));
        add("aether_bloom", () -> new TickingBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ALLIUM),
                Block.box(3, 0, 3, 13, 12, 13),
                (level, pos, state) -> RegionData.of(level).drain(level, pos, -1, null)));
        add("aether_conduit", () -> new Block(stone()));
        add("astral_stone", () -> new Block(stone()));
        add("resonance_pylon", () -> new Block(stone().noOcclusion()));
        for (RuneBlock.Type type : RuneBlock.Type.values()) {
            add(type.name().toLowerCase(Locale.ROOT) + "_rune",
                    () -> new RuneBlock(flat(), type));
        }
        add("chalk_line", () -> new ChalkBlock(flat()));
        add("ritual_focus", () -> new InteractiveBlock(stone(), Block.box(0, 0, 0, 16, 8, 16), Rites::use));
        add("ritual_pillar", () -> new PillarBlock(stone()));
        add("pedestal", () -> new PedestalBlock(stone().noOcclusion()));
        add("telescope", () -> new InteractiveBlock(stone().noOcclusion(), Block.box(4, 0, 4, 12, 16, 12),
                BlockActions::telescope));
        add("orrery", () -> new Block(stone().noOcclusion()));
        add("standing_stone", () -> new InteractiveBlock(stone(), Block.box(3, 0, 3, 13, 16, 13),
                BlockActions::standingStone));
        add("witness_candle", () -> new Block(flat().lightLevel(s -> 9)) {
        });
        add("lucid_anchor", () -> new BroodNestBlock.Anchor(
                stone().noOcclusion().lightLevel(s -> 10)));
        add("brood_nest", () -> new BroodNestBlock(
                BlockBehaviour.Properties.of().strength(1.2F).noOcclusion().lightLevel(s -> 5)
                        .sound(SoundType.SLIME_BLOCK)));
        add("seed_crystal", () -> new SeedCrystalBlock(stone().noOcclusion().instabreak()));
        add("withered_wood", () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_WOOD)));
        add("talking_skull", () -> new InteractiveBlock(stone().noOcclusion(), Block.box(4, 0, 4, 12, 8, 12),
                BlockActions::skull));
        add("stilled_hourglass", () -> timeField(MobEffects.MOVEMENT_SLOWDOWN));
        add("racing_hourglass", () -> timeField(MobEffects.MOVEMENT_SPEED));
        add("mirage_sandstone", () -> new Block(BlockBehaviour.Properties.of().strength(0.2F).noCollission()
                .noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));
        add("broken_reactor", () -> new TickingBlock(stone().noOcclusion().lightLevel(s -> 10),
                Block.box(1, 0, 1, 15, 14, 15), (level, pos, state) -> {
            RegionData.of(level).addEntropy(level, pos, 1.5F);
            level.sendParticles(ParticleTypes.WITCH, pos.getX() + 0.5,
                    pos.getY() + 1, pos.getZ() + 0.5, 12, 0.6, 0.5, 0.6, 0.02);
        }));
    }

    static {
        conjured("conjured_ice", 400, BlockBehaviour.Properties.of().strength(0.5F).friction(0.98F).noOcclusion()
                .sound(SoundType.GLASS).lightLevel(s -> 4));
        conjured("conjured_stone", 600, BlockBehaviour.Properties.of().strength(1.5F)
                .sound(SoundType.DEEPSLATE));
        conjured("phantom_plank", 200, BlockBehaviour.Properties.of().strength(0.4F).noOcclusion()
                .sound(SoundType.AMETHYST).lightLevel(s -> 8));
    }

    private ModBlocks() {
    }

    public static Block get(String id) {
        return BY_ID.get(id).get();
    }

    public static List<String> ids() {
        return BY_ID.keySet().stream().filter(ITEMS_BY_ID::containsKey).toList();
    }

    private static void conjured(String name, int lifetime, BlockBehaviour.Properties properties) {
        BY_ID.put(name, BLOCKS.register(name, () -> new ConjuredBlock(
                properties.pushReaction(PushReaction.DESTROY), lifetime)));
    }

    private static void add(String name, Supplier<? extends Block> factory) {
        DeferredBlock<?> block = BLOCKS.register(name, factory);
        BY_ID.put(name, block);
        ITEMS_BY_ID.put(name, ModItems.ITEMS.registerSimpleBlockItem(name, block));
    }

    private static Block timeField(net.minecraft.core.Holder<MobEffect> effect) {
        return new TickingBlock(stone().lightLevel(s -> 7), Shapes.block(),
                (level, pos, state) -> level.getEntitiesOfClass(LivingEntity.class,
                                new AABB(pos).inflate(5, 0, 5).expandTowards(0, 6, 0))
                        .forEach(e -> e.addEffect(new MobEffectInstance(effect, 60, 1))));
    }

    private static BlockBehaviour.Properties stone() {
        return BlockBehaviour.Properties.of().strength(1.5F);
    }

    private static BlockBehaviour.Properties flat() {
        return BlockBehaviour.Properties.of().instabreak().noCollission().noOcclusion();
    }
}
