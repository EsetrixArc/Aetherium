package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import net.minecraft.client.multiplayer.ClientLevel;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public final class Effects {
    private final Map<Object, Effect> playing = new LinkedHashMap<>();

    public void add(Effect effect) {
        playing.put(new Object(), effect);
    }

    public void put(String name, int owner, Effect effect) {
        playing.put(new Key(name, owner), effect);
    }

    public void remove(String name, int owner) {
        playing.remove(new Key(name, owner));
    }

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

    private record Key(String name, int owner) {
    }
}
