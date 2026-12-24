package dev.amberkoukuro.mc.atherium.neo1_21_1.focus;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Crystal shape decides how spells behave. Slots are for the spell matrix. */
public enum CrystalShape {
    ORB(3), CLUSTER(3), CUBE(4), STAR(4), CRESCENT(3), SHARD(2);

    public final int slots;

    CrystalShape(int slots) {
        this.slots = slots;
    }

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
