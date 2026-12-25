package dev.amberkoukuro.mc.atherium.neo1_21_1.mana;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;

public final class ManaData {
    public static final Codec<ManaData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("mana").forGetter(d -> d.mana),
            Codec.BOOL.optionalFieldOf("shield", false).forGetter(d -> d.shield),
            Codec.FLOAT.optionalFieldOf("bonus", 0F).forGetter(d -> d.bonus)
    ).apply(instance, ManaData::new));

    private float mana;
    private boolean shield;
    private float bonus;
    private float tide;

    public ManaData() {
        this(-1, false, 0);
    }

    private ManaData(float mana, boolean shield, float bonus) {
        this.mana = mana;
        this.shield = shield;
        this.bonus = bonus;
    }

    public static float max() {
        return Config.MAX_MANA.get().floatValue();
    }

    public float cap() {
        return max() + bonus + tide;
    }

    public void setBonus(float value) {
        if (mana >= cap()) {
            mana = -1;
        }
        bonus = Math.max(0, value);
    }

    public void setTide(float value) {
        tide = Math.max(0, value);
    }

    public float tide() {
        return tide;
    }

    public float mana() {
        return mana < 0 ? cap() : Math.min(mana, cap());
    }

    public void set(float value) {
        mana = Math.clamp(value, 0, cap());
    }

    public boolean shield() {
        return shield;
    }

    public void setShield(boolean value) {
        shield = value;
    }
}
