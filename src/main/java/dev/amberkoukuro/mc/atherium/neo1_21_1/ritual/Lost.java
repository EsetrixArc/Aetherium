package dev.amberkoukuro.mc.atherium.neo1_21_1.ritual;

import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Creature;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Servants;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public final class Lost extends SavedData {
    private static final int KEPT = 5;
    private static final String[] CARRIED = {"ArmorItems", "HandItems", "body_armor_item", "SaddleItem", "Items",
            "ArmorItem", "DecorItem", "Leash", "leash", "ChestedHorse"};

    private final CompoundTag owners = new CompoundTag();

    private static Lost of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(Lost::new, Lost::load, null), "atherium_lost");
    }

    private static Lost load(CompoundTag tag, HolderLookup.Provider registries) {
        Lost data = new Lost();
        data.owners.merge(tag.getCompound("owners"));
        return data;
    }

    private static UUID owner(LivingEntity entity) {
        if (entity instanceof TamableAnimal pet) {
            return pet.isTame() ? pet.getOwnerUUID() : null;
        }
        if (entity instanceof AbstractHorse steed) {
            return steed.isTamed() ? steed.getOwnerUUID() : null;
        }
        if (entity instanceof Creature creature) {
            return creature.ownerId();
        }
        return entity instanceof OwnableEntity owned ? owned.getOwnerUUID() : null;
    }

    static void died(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level) || Servants.servant(entity)) {
            return;
        }
        UUID owner = owner(entity);
        String id = entity.getEncodeId();
        if (owner == null || id == null) {
            return;
        }
        CompoundTag tag = new CompoundTag();
        entity.saveWithoutId(tag);
        tag.putString("id", id);
        for (String key : CARRIED) {
            tag.remove(key);
        }
        for (String key : new String[]{"Health", "DeathTime", "HurtTime", "HurtByTimestamp", "Fire", "FallDistance",
                "Motion", "UUID", "Passengers"}) {
            tag.remove(key);
        }
        Lost data = of(level);
        ListTag list = data.owners.getList(owner.toString(), Tag.TAG_COMPOUND);
        list.add(tag);
        while (list.size() > KEPT) {
            list.remove(0);
        }
        data.owners.put(owner.toString(), list);
        data.setDirty();
    }

    public static boolean waiting(ServerPlayer player) {
        return !of(player.serverLevel()).owners.getList(player.getUUID().toString(), Tag.TAG_COMPOUND).isEmpty();
    }

    static Entity recall(ServerLevel level, ServerPlayer player, Vec3 at) {
        Lost data = of(level);
        String key = player.getUUID().toString();
        ListTag list = data.owners.getList(key, Tag.TAG_COMPOUND);
        if (list.isEmpty()) {
            return null;
        }
        CompoundTag tag = list.getCompound(list.size() - 1).copy();
        Entity back = EntityType.loadEntityRecursive(tag, level, entity -> {
            entity.moveTo(at.x, at.y, at.z, player.getYRot() + 180, 0);
            return entity;
        });
        if (back instanceof LivingEntity living) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                living.setItemSlot(slot, ItemStack.EMPTY);
            }
            living.setHealth(living.getMaxHealth());
            living.deathTime = 0;
        }
        if (back instanceof Mob mob) {
            mob.setPersistenceRequired();
        }
        if (back == null || !level.addFreshEntity(back)) {
            return null;
        }
        list.remove(list.size() - 1);
        data.owners.put(key, list);
        data.setDirty();
        return back;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("owners", owners.copy());
        return tag;
    }
}
