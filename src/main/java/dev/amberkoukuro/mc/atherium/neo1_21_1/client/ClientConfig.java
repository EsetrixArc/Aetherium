package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Accessibility: screen effects can be turned off. */
public final class ClientConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue SCREEN_EFFECTS = BUILDER
            .comment("Screen edge tint from high Entropy and overcasting.")
            .define("screenEffects", true);
    public static final ModConfigSpec.BooleanValue CUTSCENES = BUILDER
            .comment("Let ultimates take the camera. Off: you watch them from your own eyes.")
            .define("cutscenes", true);
    public static final ModConfigSpec SPEC = BUILDER.build();

    private ClientConfig() {}
}
