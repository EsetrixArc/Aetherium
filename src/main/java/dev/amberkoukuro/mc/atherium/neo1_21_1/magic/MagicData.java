package dev.amberkoukuro.mc.atherium.neo1_21_1.magic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Everything a player has learnt or become. Kept on death; only personal Entropy is cleared. */
public final class MagicData {
    public static final Codec<MagicData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.listOf().optionalFieldOf("known", List.of()).forGetter(d -> List.copyOf(d.known)),
            Codec.STRING.optionalFieldOf("selected", "arcane_bolt").forGetter(d -> d.selected),
            Codec.FLOAT.optionalFieldOf("entropy", 0F).forGetter(d -> d.entropy),
            Codec.INT.optionalFieldOf("forbidden", 0).forGetter(d -> d.forbidden),
            Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("affinity", Map.of()).forGetter(d -> d.affinity),
            Codec.STRING.listOf().optionalFieldOf("attuned", List.of()).forGetter(d -> d.attuned),
            Codec.STRING.listOf().optionalFieldOf("scars", List.of()).forGetter(d -> d.scars),
            Codec.LONG.optionalFieldOf("lastScar", -1L).forGetter(d -> d.lastScar),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("counters", Map.of()).forGetter(d -> d.counters)
    ).apply(i, MagicData::new));

    /** Spells every new player starts with. */
    public static final List<String> STARTING_SPELLS = List.of("arcane_bolt", "blink", "mana_shield");

    public final Set<String> known = new LinkedHashSet<>();
    public String selected;
    public float entropy;
    public int forbidden;
    public final Map<String, Float> affinity;
    public final List<String> attuned;
    public final List<String> scars;
    public long lastScar;
    /** Spell mastery uses, boss investigation stages, charm counters and the like. */
    public final Map<String, Integer> counters;

    public MagicData() {
        this(STARTING_SPELLS, "arcane_bolt", 0, 0, Map.of(), List.of(), List.of(), -1, Map.of());
    }

    private MagicData(List<String> known, String selected, float entropy, int forbidden, Map<String, Float> affinity,
            List<String> attuned, List<String> scars, long lastScar, Map<String, Integer> counters) {
        this.known.addAll(known.isEmpty() ? STARTING_SPELLS : known);
        this.selected = selected;
        this.entropy = entropy;
        this.forbidden = forbidden;
        this.affinity = new HashMap<>(affinity);
        this.attuned = new ArrayList<>(attuned);
        this.scars = new ArrayList<>(scars);
        this.lastScar = lastScar;
        this.counters = new HashMap<>(counters);
    }

    public int count(String key) {
        return counters.getOrDefault(key, 0);
    }

    public int increment(String key) {
        return counters.merge(key, 1, Integer::sum);
    }
}
