package dev.amberkoukuro.mc.atherium.neo1_21_1.ritual;

import com.mojang.serialization.Codec;
import net.minecraft.network.chat.Component;

import java.util.Locale;

public enum Tier {
    LESSER(2, 0, 0, 160, 0),
    GREATER(3, 2, 2, 440, 2),
    GRAND(4, 3, 3, 720, 3);

    public static final Codec<Tier> CODEC = Codec.STRING.xmap(s -> valueOf(s.toUpperCase(Locale.ROOT)), Tier::id);

    public final int radius;
    public final int pillarHeight;
    public final int length;
    public final int waves;
    private final int pillarSet;

    Tier(int radius, int pillarHeight, int pillarSet, int length, int waves) {
        this.radius = radius;
        this.pillarHeight = pillarHeight;
        this.pillarSet = pillarSet;
        this.length = length;
        this.waves = waves;
    }

    public int[][] pillars() {
        return switch (pillarSet) {
            case 2 -> new int[][]{{3, 3}, {-3, 3}, {-3, -3}, {3, -3}};
            case 3 -> new int[][]{{5, 2}, {2, 5}, {-2, 5}, {-5, 2}, {-5, -2}, {-2, -5}, {2, -5}, {5, -2}};
            default -> new int[0][];
        };
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("tier.atherium." + id());
    }
}
