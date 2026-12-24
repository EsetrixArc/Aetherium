package dev.amberkoukuro.mc.atherium.neo1_21_1.world;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Arena;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Creature;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.CreatureType;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.RelicSword;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModEntities;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Thrones standing empty, and when each gets its King back. */
public final class KingSeats extends SavedData {
    /** Ten minutes of game time. */
    public static final int RESPAWN_TICKS = 10 * 60 * 20;

    private record Empty(Direction back, long due) {}

    private final Map<BlockPos, Empty> empty = new LinkedHashMap<>();

    public static KingSeats of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(KingSeats::new, KingSeats::load), "atherium_kings_seats");
    }

    public void died(ServerLevel level, Arena arena) {
        empty.put(arena.centre(), new Empty(arena.back(), level.getGameTime() + RESPAWN_TICKS));
        setDirty();
    }

    public void forget(BlockPos centre) {
        if (empty.remove(centre) != null) {
            setDirty();
        }
    }

    public boolean waiting(BlockPos centre) {
        return empty.containsKey(centre);
    }

    /** Seats a new King wherever one is due and somebody is near enough for him to exist. */
    public void tick(ServerLevel level) {
        var each = empty.entrySet().iterator();
        while (each.hasNext()) {
            var seat = each.next();
            Arena arena = new Arena(seat.getKey(), seat.getValue().back());
            BlockPos throne = BlockPos.containing(arena.at(0, Arena.THRONE_Y, Arena.THRONE_Z));
            if (level.getGameTime() < seat.getValue().due() || !level.isPositionEntityTicking(throne)) {
                continue;
            }
            // An unclaimed sword goes back with him, so they cannot pile up.
            level.getEntitiesOfClass(RelicSword.class, new AABB(arena.centre()).inflate(24))
                    .forEach(RelicSword::discard);
            Creature king = ModEntities.creature(CreatureType.HOLLOW_KING).create(level);
            var at = arena.at(0, Arena.THRONE_Y + 0.5, Arena.THRONE_Z);
            king.moveTo(at.x, at.y, at.z);
            level.addFreshEntity(king);
            king.encounter().begin(king, arena);
            each.remove();
            setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        empty.forEach((centre, seat) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("centre", centre.asLong());
            entry.putInt("back", seat.back().get2DDataValue());
            entry.putLong("due", seat.due());
            list.add(entry);
        });
        tag.put("empty", list);
        return tag;
    }

    private static KingSeats load(CompoundTag tag, HolderLookup.Provider registries) {
        KingSeats seats = new KingSeats();
        for (Tag raw : tag.getList("empty", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            seats.empty.put(BlockPos.of(entry.getLong("centre")),
                    new Empty(Direction.from2DDataValue(entry.getInt("back")), entry.getLong("due")));
        }
        return seats;
    }

    @EventBusSubscriber(modid = Atherium.MODID)
    static final class Events {
        @SubscribeEvent
        static void tick(LevelTickEvent.Post event) {
            if (event.getLevel() instanceof ServerLevel level) {
                of(level).tick(level);
            }
        }
    }
}
