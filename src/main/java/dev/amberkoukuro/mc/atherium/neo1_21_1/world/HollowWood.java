package dev.amberkoukuro.mc.atherium.neo1_21_1.world;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Hollow King's forest of dead trees. */
public final class HollowWood {
    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, Atherium.id("hollow_wood"));
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, Atherium.MODID);
    public static final DeferredHolder<Feature<?>, DecrepitTreeFeature> TREE =
            FEATURES.register("decrepit_tree", () -> new DecrepitTreeFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredRegister<StructureType<?>> STRUCTURES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, Atherium.MODID);
    public static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, Atherium.MODID);
    /** The one structure type behind every building in the mod. */
    public static final DeferredHolder<StructureType<?>, StructureType<SiteStructure>> SITE =
            STRUCTURES.register("site", () -> () -> SiteStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> SITE_PIECE =
            PIECES.register("site", () -> (StructurePieceType) SitePiece::new);

    /** True while vanilla builds its built-in registries; see the two mixins. */
    public static final ThreadLocal<Boolean> BOOTSTRAPPING = ThreadLocal.withInitial(() -> false);

    private HollowWood() {}
}
