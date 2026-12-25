package dev.amberkoukuro.mc.atherium.neo1_21_1.focus;

import net.minecraft.network.chat.Component;

import java.util.Locale;

public enum CrystalShape {
    ORB, CLUSTER, CUBE, STAR, CRESCENT, SHARD;

    public int shots() {
        return this == CLUSTER ? 3 : 1;
    }

    public boolean homing() {
        return this == ORB;
    }

    public float boltSpeed() {
        return this == CUBE ? 0.9F : 1.8F;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("shape.atherium." + id());
    }
}
