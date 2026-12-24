package dev.amberkoukuro.mc.atherium.neo1_21_1.mana;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** A player's personal mana. Mutable, server-authoritative. */
public final class ManaData {
    public static final Codec<ManaData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("mana").forGetter(d -> d.mana),
            Codec.BOOL.optionalFieldOf("shield", false).forGetter(d -> d.shield)
    ).apply(instance, ManaData::new));

    private float mana;
    private boolean shield;

    /** A negative value means "full"; the config is not necessarily loaded when data is created. */
    public ManaData() {
        this(-1, false);
    }

    private ManaData(float mana, boolean shield) {
        this.mana = mana;
        this.shield = shield;
    }

    public static float max() {
        return Config.MAX_MANA.get().floatValue();
    }

    public float mana() {
        return mana < 0 ? max() : Math.min(mana, max());
    }

    public void set(float value) {
        mana = Math.clamp(value, 0, max());
    }

    public boolean shield() {
        return shield;
    }

    public void setShield(boolean value) {
        shield = value;
    }
}
