package dev.amberkoukuro.mc.atherium.neo1_21_1.registry;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.ArcaneBolt;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Creature;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.CreatureType;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.RelicSword;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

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
            "relic_sword", () -> EntityType.Builder.<RelicSword>of(RelicSword::new, MobCategory.MISC)
                    .sized(0.5F, 1.4F)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .build("relic_sword"));

    private static final Map<CreatureType, DeferredHolder<EntityType<?>, EntityType<Creature>>> CREATURES =
            new EnumMap<>(CreatureType.class);
    private static final List<DeferredItem<?>> EGGS = new ArrayList<>();

    // No natural spawning yet: that waits until each creature has its own behaviour.
    static {
        for (CreatureType creature : CreatureType.values()) {
            var holder = ENTITIES.register(creature.id(), () -> EntityType.Builder.<Creature>of(
                            (type, level) -> creature.hostile()
                                    ? new Creature.Hostile(type, level, creature)
                                    : new Creature(type, level, creature),
                            creature.hostile() ? MobCategory.MONSTER : MobCategory.CREATURE)
                    .sized(creature.width, creature.height)
                    .clientTrackingRange(10)
                    .build(creature.id()));
            CREATURES.put(creature, holder);
            EGGS.add(ModItems.ITEMS.register(creature.id() + "_spawn_egg", () -> new DeferredSpawnEggItem(
                    holder, creature.primary, creature.secondary, new Item.Properties())));
        }
    }

    public static EntityType<Creature> creature(CreatureType creature) {
        return CREATURES.get(creature).get();
    }

    public static List<Item> eggs() {
        return EGGS.stream().<Item>map(DeferredItem::get).toList();
    }

    public static void attributes(EntityAttributeCreationEvent event) {
        for (CreatureType creature : CreatureType.values()) {
            event.put(creature(creature), Creature.attributes(creature).build());
        }
    }

    private ModEntities() {}
}
