package dev.amberkoukuro.mc.atherium.neo1_21_1.registry;

import com.mojang.serialization.Codec;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusParts;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.SpellMatrix;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Atherium.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<FocusParts>> PARTS =
            COMPONENTS.registerComponentType("parts",
                    b -> b.persistent(FocusParts.CODEC).networkSynchronized(FocusParts.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> LAST_CAST =
            COMPONENTS.registerComponentType("last_cast",
                    b -> b.persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SOULS =
            COMPONENTS.registerComponentType("souls",
                    b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> PREPARED =
            COMPONENTS.registerComponentType("prepared",
                    b -> b.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SpellMatrix>> MATRIX =
            COMPONENTS.registerComponentType("matrix",
                    b -> b.persistent(SpellMatrix.CODEC).networkSynchronized(SpellMatrix.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> CHARGE =
            COMPONENTS.registerComponentType("charge",
                    b -> b.persistent(Codec.FLOAT).networkSynchronized(ByteBufCodecs.FLOAT));

    private ModComponents() {
    }
}
