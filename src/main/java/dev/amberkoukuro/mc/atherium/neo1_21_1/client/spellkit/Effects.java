package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.client.multiplayer.ClientLevel;

/** A kit's effects now playing. {@link ClientKits} ticks them, draws them and clears them away. */
public final class Effects {
    /** For effects a caster has at most one of. */
    private record Key(String name, int owner) {}

    private final Map<Object, Effect> playing = new LinkedHashMap<>();

    public void add(Effect effect) {
        playing.put(new Object(), effect);
    }

    /** Replaces whatever {@code owner} had under that name. */
    public void put(String name, int owner, Effect effect) {
        playing.put(new Key(name, owner), effect);
    }

    /** What {@code owner} has under that name, or null. */
    @SuppressWarnings("unchecked")
    public <T extends Effect> T get(String name, int owner) {
        return (T) playing.get(new Key(name, owner));
    }

    public <T extends Effect> Stream<T> all(Class<T> type) {
        return playing.values().stream().filter(type::isInstance).map(type::cast);
    }

    void tick(ClientLevel level, float time) {
        List.copyOf(playing.values()).forEach(effect -> effect.tick(level, time));
        playing.values().removeIf(effect -> effect.finished(time));
    }

    void draw(Canvas canvas, float time, float partial) {
        playing.values().forEach(effect -> effect.draw(canvas, time, partial));
    }

    void clear() {
        playing.clear();
    }
}
