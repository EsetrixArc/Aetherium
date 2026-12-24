package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** The Hollow King's retinue: the eight who kneel in his graveyard, four of them at a time. */
@EventBusSubscriber(modid = Atherium.MODID)
final class Court {
    private record Enchant(ResourceKey<Enchantment> key, int level) {}

    /** Raises the next four, in the order their graves are numbered. */
    static void summon(Creature king, ServerLevel level, int wave) {
        for (int i = 0; i < 4; i++) {
            raise(king, level, (wave % 2) * 4 + i);
        }
    }

    private static void raise(Creature king, ServerLevel level, int grave) {
        Enchant protection = new Enchant(Enchantments.PROTECTION, 3);
        switch (grave) {
            case 0 -> {
                Mob aldric = member(king, level, EntityType.ZOMBIE, grave, 60);
                if (aldric != null) {
                    armour(aldric, Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS,
                            Items.DIAMOND_BOOTS, protection);
                    equip(aldric, EquipmentSlot.MAINHAND, Items.DIAMOND_SWORD, new Enchant(Enchantments.SHARPNESS, 3));
                    equip(aldric, EquipmentSlot.OFFHAND, Items.SHIELD);
                }
            }
            case 1 -> {
                Mob maud = member(king, level, EntityType.SKELETON, grave, 36);
                if (maud != null) {
                    armour(maud, Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS,
                            Items.CHAINMAIL_BOOTS, protection);
                    equip(maud, EquipmentSlot.MAINHAND, Items.BOW, new Enchant(Enchantments.POWER, 3),
                            new Enchant(Enchantments.PUNCH, 1));
                }
            }
            case 2 -> {
                Mob tomas = member(king, level, EntityType.ZOMBIE, grave, 60);
                if (tomas != null) {
                    armour(tomas, Items.IRON_HELMET, Items.NETHERITE_CHESTPLATE, Items.CHAINMAIL_LEGGINGS,
                            Items.IRON_BOOTS, protection);
                    equip(tomas, EquipmentSlot.MAINHAND, Items.NETHERITE_AXE,
                            new Enchant(Enchantments.SHARPNESS, 3), new Enchant(Enchantments.KNOCKBACK, 2));
                }
            }
            case 3 -> {
                Mob ysolde = member(king, level, EntityType.SKELETON, grave, 36);
                if (ysolde != null) {
                    armour(ysolde, Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS,
                            Items.IRON_BOOTS, protection);
                    equip(ysolde, EquipmentSlot.MAINHAND, Items.BOW, new Enchant(Enchantments.POWER, 2),
                            new Enchant(Enchantments.FLAME, 1));
                    equip(ysolde, EquipmentSlot.OFFHAND, Items.CANDLE);
                }
            }
            case 4 -> {
                Mob perrin = member(king, level, EntityType.ZOMBIE, grave, 60);
                if (perrin != null) {
                    armour(perrin, Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS,
                            protection);
                    equip(perrin, EquipmentSlot.MAINHAND, Items.MACE, new Enchant(Enchantments.KNOCKBACK, 2));
                    equip(perrin, EquipmentSlot.OFFHAND, Items.BELL);
                }
            }
            case 5 -> {
                Mob hawise = member(king, level, EntityType.SKELETON, grave, 36);
                if (hawise != null) {
                    armour(hawise, Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS,
                            Items.LEATHER_BOOTS, protection);
                    equip(hawise, EquipmentSlot.MAINHAND, Items.BOW, new Enchant(Enchantments.POWER, 2));
                    // Her quills: a skeleton shoots whatever arrows it holds in the other hand.
                    ItemStack quills = PotionContents.createItemStack(Items.TIPPED_ARROW, Potions.SLOWNESS);
                    quills.setCount(64);
                    hawise.setItemSlot(EquipmentSlot.OFFHAND, quills);
                    hawise.setDropChance(EquipmentSlot.OFFHAND, 0);
                }
            }
            case 6 -> {
                Mob odo = member(king, level, EntityType.ZOMBIE, grave, 60);
                if (odo != null) {
                    armour(odo, Items.CHAINMAIL_HELMET, Items.IRON_CHESTPLATE, Items.CHAINMAIL_LEGGINGS,
                            Items.IRON_BOOTS, protection);
                    equip(odo, EquipmentSlot.MAINHAND, Items.IRON_SWORD, new Enchant(Enchantments.SHARPNESS, 4));
                    equip(odo, EquipmentSlot.OFFHAND, Items.OMINOUS_TRIAL_KEY);
                }
            }
            default -> {
                Mob wren = member(king, level, EntityType.ZOMBIE, grave, 30);
                if (wren != null) {
                    ((Zombie) wren).setBaby(true);
                    armour(wren, Items.GOLDEN_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS,
                            Items.LEATHER_BOOTS, protection);
                    equip(wren, EquipmentSlot.MAINHAND, Items.GOLDEN_SWORD, new Enchant(Enchantments.SHARPNESS, 2));
                    equip(wren, EquipmentSlot.OFFHAND, Items.POTION);
                }
            }
        }
    }

    private static <T extends Mob> T member(Creature king, ServerLevel level, EntityType<T> type, int grave,
            double health) {
        T mob = Moves.summon(king, level, type);
        if (mob == null) {
            return null;
        }
        // Vanilla may roll a baby riding a chicken, which is no way to attend a king.
        if (mob instanceof Zombie zombie) {
            zombie.setBaby(false);
            zombie.stopRiding();
        }
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.5);
        mob.setHealth(mob.getMaxHealth());
        mob.setCustomName(Component.translatable("entity.atherium.court." + Arena.COURT[grave].id()));
        // At his seat they climb out of their own graves.
        if (king.stage() == KingEncounter.Stage.FIGHT) {
            Vec3 at = king.arena().grave(grave);
            mob.moveTo(at.x, at.y, at.z, mob.getYRot(), 0);
            level.sendParticles(ParticleTypes.SOUL, at.x, at.y + 0.6, at.z, 25, 0.3, 0.6, 0.3, 0.03);
        }
        mob.setPersistenceRequired();
        mob.setCanPickUpLoot(false);
        return mob;
    }

    private static void armour(Mob mob, Item head, Item chest, Item legs, Item feet, Enchant... enchants) {
        equip(mob, EquipmentSlot.HEAD, head, enchants);
        equip(mob, EquipmentSlot.CHEST, chest, enchants);
        equip(mob, EquipmentSlot.LEGS, legs, enchants);
        equip(mob, EquipmentSlot.FEET, feet, enchants);
    }

    private static void equip(Mob mob, EquipmentSlot slot, Item item, Enchant... enchants) {
        ItemStack stack = new ItemStack(item);
        var registry = mob.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        for (Enchant enchant : enchants) {
            stack.enchant(registry.getOrThrow(enchant.key()), enchant.level());
        }
        // Helmets would otherwise wear out in daylight, and none of it should be farmable.
        stack.set(DataComponents.UNBREAKABLE, new Unbreakable(false));
        mob.setItemSlot(slot, stack);
        mob.setDropChance(slot, 0);
    }

    /** Stray arrows must not set the court on itself. */
    @SubscribeEvent
    static void noFriendlyFire(LivingIncomingDamageEvent event) {
        Entity attacker = event.getSource().getEntity();
        var victim = event.getEntity().getPersistentData();
        if (attacker != null && victim.hasUUID("atherium:summoner")) {
            var master = victim.getUUID("atherium:summoner");
            var other = attacker.getPersistentData();
            if (other.hasUUID("atherium:summoner") && other.getUUID("atherium:summoner").equals(master)) {
                event.setCanceled(true);
            }
        }
    }
}
