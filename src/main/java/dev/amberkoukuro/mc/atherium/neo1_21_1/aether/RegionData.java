package dev.amberkoukuro.mc.atherium.neo1_21_1.aether;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.School;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Per-region Aether, local Entropy, Land Imprint and drain ledger.
 * A region is 4x4 chunks. Regeneration and fading are worked out lazily when a region is read.
 */
public final class RegionData extends SavedData {
    public static final int REGION_CHUNKS = 4;

    public static final class Region {
        private float aether = -1;
        private float entropy;
        private long updated;
        private final float[] imprint = new float[School.values().length];
        /** Who drained this region and how much: for server admins tracing griefing. */
        public final Map<String, Float> ledger = new HashMap<>();
    }

    private final Map<Long, Region> regions = new HashMap<>();

    public static RegionData of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(RegionData::new, RegionData::load, null), "atherium_regions");
    }

    private Region region(ServerLevel level, BlockPos pos) {
        ChunkPos chunk = new ChunkPos(pos);
        long key = ChunkPos.asLong(Math.floorDiv(chunk.x, REGION_CHUNKS), Math.floorDiv(chunk.z, REGION_CHUNKS));
        Region region = regions.computeIfAbsent(key, k -> new Region());
        long now = level.getGameTime();
        float cap = Config.AETHER_CAPACITY.get().floatValue();
        if (region.aether < 0) {
            region.aether = cap;
            region.updated = now;
        }
        float seconds = Math.max(0, now - region.updated) / 20F;
        if (seconds >= 1) {
            region.aether = Math.min(cap, region.aether + seconds * Config.AETHER_REGEN.get().floatValue());
            region.entropy = Math.max(0, region.entropy - seconds * 0.05F);
            for (int i = 0; i < region.imprint.length; i++) {
                region.imprint[i] = Math.max(0, region.imprint[i] - seconds * 0.01F);
            }
            region.updated = now;
            setDirty();
        }
        return region;
    }

    public float aether(ServerLevel level, BlockPos pos) {
        return region(level, pos).aether;
    }

    public float fraction(ServerLevel level, BlockPos pos) {
        return aether(level, pos) / Config.AETHER_CAPACITY.get().floatValue();
    }

    /** Positive drains, negative restores. Returns how much actually moved. */
    public float drain(ServerLevel level, BlockPos pos, float amount, String who) {
        if (amount > 0 && !Config.AETHER_DEPLETION.get()) {
            return amount;
        }
        Region region = region(level, pos);
        float before = region.aether;
        region.aether = Mth.clamp(before - amount, 0, Config.AETHER_CAPACITY.get().floatValue());
        if (amount > 0 && who != null) {
            region.ledger.merge(who, before - region.aether, Float::sum);
        }
        setDirty();
        return before - region.aether;
    }

    public float entropy(ServerLevel level, BlockPos pos) {
        return region(level, pos).entropy;
    }

    public void addEntropy(ServerLevel level, BlockPos pos, float amount) {
        Region region = region(level, pos);
        region.entropy = Mth.clamp(region.entropy + amount, 0, 100);
        setDirty();
    }

    public void addImprint(ServerLevel level, BlockPos pos, School school, float amount) {
        region(level, pos).imprint[school.ordinal()] += amount;
        setDirty();
    }

    /** The school the land remembers most, once it passes the threshold. */
    public School imprint(ServerLevel level, BlockPos pos) {
        if (!Config.LAND_IMPRINT.get()) {
            return null;
        }
        float[] scores = region(level, pos).imprint;
        School best = null;
        float top = Config.IMPRINT_THRESHOLD.get().floatValue();
        for (School school : School.values()) {
            if (scores[school.ordinal()] >= top) {
                top = scores[school.ordinal()];
                best = school;
            }
        }
        return best;
    }

    public void clearImprint(ServerLevel level, BlockPos pos) {
        java.util.Arrays.fill(region(level, pos).imprint, 0);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        regions.forEach((key, region) -> {
            CompoundTag entry = new CompoundTag();
            entry.putFloat("aether", region.aether);
            entry.putFloat("entropy", region.entropy);
            entry.putLong("updated", region.updated);
            for (School school : School.values()) {
                entry.putFloat("imprint_" + school.id(), region.imprint[school.ordinal()]);
            }
            CompoundTag ledger = new CompoundTag();
            region.ledger.forEach(ledger::putFloat);
            entry.put("ledger", ledger);
            tag.put(Long.toString(key), entry);
        });
        return tag;
    }

    private static RegionData load(CompoundTag tag, HolderLookup.Provider registries) {
        RegionData data = new RegionData();
        for (String key : tag.getAllKeys()) {
            CompoundTag entry = tag.getCompound(key);
            Region region = new Region();
            region.aether = entry.getFloat("aether");
            region.entropy = entry.getFloat("entropy");
            region.updated = entry.getLong("updated");
            for (School school : School.values()) {
                region.imprint[school.ordinal()] = entry.getFloat("imprint_" + school.id());
            }
            CompoundTag ledger = entry.getCompound("ledger");
            ledger.getAllKeys().forEach(name -> region.ledger.put(name, ledger.getFloat(name)));
            data.regions.put(Long.parseLong(key), region);
        }
        return data;
    }
}
