package dev.amberkoukuro.mc.atherium.neo1_21_1.registry;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.glass.MirrorImage;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, Atherium.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<ArcaneBolt>> ARCANE_BOLT = ENTITIES.register(
            "arcane_bolt", () -> EntityType.Builder.<ArcaneBolt>of(ArcaneBolt::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build("arcane_bolt"));

    public static final DeferredHolder<EntityType<?>, EntityType<RelicSword>> RELIC_SWORD = ENTITIES.register(
            "relic_sword", () -> EntityType.Builder.of(RelicSword::new, MobCategory.MISC)
                    .sized(0.5F, 1.4F)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .build("relic_sword"));

    public static final DeferredHolder<EntityType<?>, EntityType<MirrorImage>> MIRROR_IMAGE = ENTITIES.register(
            "mirror_image", () -> EntityType.Builder.of(MirrorImage::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .eyeHeight(1.62F)
                    .noSave()
                    .clientTrackingRange(8)
                    .build("mirror_image"));

    public static final DeferredHolder<EntityType<?>, EntityType<LeviathanSegment>> LEVIATHAN_SEGMENT =
            ENTITIES.register("leviathan_segment", () -> EntityType.Builder
                    .of(LeviathanSegment::new, MobCategory.MISC)
                    .sized(LeviathanSegment.SIZE, LeviathanSegment.SIZE)
                    .fireImmune()
                    .noSave()
                    .clientTrackingRange(16)
                    .updateInterval(20)
                    .build("leviathan_segment"));

    private static final Map<CreatureType, DeferredHolder<EntityType<?>, EntityType<Creature>>> CREATURES =
            new EnumMap<>(CreatureType.class);
    private static final List<DeferredItem<?>> EGGS = new ArrayList<>();

    static {
        for (CreatureType creature : CreatureType.values()) {
            var holder = ENTITIES.register(creature.id(), () -> EntityType.Builder.<Creature>of(
                            (type, level) -> creature == CreatureType.ASTRAL_LEVIATHAN
                                    ? new Leviathan(type, level)
                                    : creature.hostile()
                                    ? new Creature.Hostile(type, level, creature)
                                    : new Creature(type, level, creature),
                            creature.hostile() ? MobCategory.MONSTER : MobCategory.CREATURE)
                    .sized(creature.width, creature.height)
                    .clientTrackingRange(creature == CreatureType.ASTRAL_LEVIATHAN ? 16 : 10)
                    .updateInterval(creature == CreatureType.ASTRAL_LEVIATHAN ? 1 : 3)
                    .build(creature.id()));
            CREATURES.put(creature, holder);
            EGGS.add(ModItems.ITEMS.register(creature.id() + "_spawn_egg", () -> new DeferredSpawnEggItem(
                    holder, creature.primary, creature.secondary, new Item.Properties())));
        }
    }

    private ModEntities() {
    }

    public static EntityType<Creature> creature(CreatureType creature) {
        return CREATURES.get(creature).get();
    }

    public static List<Item> eggs() {
        return EGGS.stream().<Item>map(DeferredItem::get).toList();
    }

    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(MIRROR_IMAGE.get(), MirrorImage.attributes().build());
        event.put(LEVIATHAN_SEGMENT.get(), LeviathanSegment.attributes().build());
        for (CreatureType creature : CreatureType.values()) {
            event.put(creature(creature), Creature.attributes(creature).build());
        }
    }
}
