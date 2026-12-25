package dev.amberkoukuro.mc.atherium.neo1_21_1;

import dev.amberkoukuro.mc.atherium.neo1_21_1.cataclysm.Cataclysms;
import dev.amberkoukuro.mc.atherium.neo1_21_1.chronos.Chronos;
import dev.amberkoukuro.mc.atherium.neo1_21_1.command.AtheriumCommand;
import dev.amberkoukuro.mc.atherium.neo1_21_1.deck.FoolsDeck;
import dev.amberkoukuro.mc.atherium.neo1_21_1.divine.Divinity;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.BossKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.glass.HallOfGlass;
import dev.amberkoukuro.mc.atherium.neo1_21_1.hour.ThirteenthHour;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.WorldEvents;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.ManaEvents;
import dev.amberkoukuro.mc.atherium.neo1_21_1.maw.AbyssalMaw;
import dev.amberkoukuro.mc.atherium.neo1_21_1.network.Network;
import dev.amberkoukuro.mc.atherium.neo1_21_1.overlap.MatrixOverlap;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.ProgressEvents;
import dev.amberkoukuro.mc.atherium.neo1_21_1.realm.RealmEffects;
import dev.amberkoukuro.mc.atherium.neo1_21_1.realm.Realms;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Crits;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.ResidueEffects;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.ResidueEvents;
import dev.amberkoukuro.mc.atherium.neo1_21_1.ritual.RiteEffects;
import dev.amberkoukuro.mc.atherium.neo1_21_1.ritual.RiteKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.ritual.Rites;
import dev.amberkoukuro.mc.atherium.neo1_21_1.ritual.Rituals;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellKits;
import dev.amberkoukuro.mc.atherium.neo1_21_1.stars.StarCartographer;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.SwordEffects;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.Swords;
import dev.amberkoukuro.mc.atherium.neo1_21_1.world.HollowWood;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

@Mod(Atherium.MODID)
public class Atherium {
    public static final String MODID = "atherium";

    public Atherium(IEventBus modBus, ModContainer container) {
        ModBlocks.BLOCKS.register(modBus);
        ModBlocks.BLOCK_ENTITIES.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModItems.ARMOR_MATERIALS.register(modBus);
        ModTabs.TABS.register(modBus);
        ModItems.RECIPES.register(modBus);
        ModAttachments.ATTACHMENTS.register(modBus);
        ModComponents.COMPONENTS.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        HollowWood.FEATURES.register(modBus);
        HollowWood.STRUCTURES.register(modBus);
        HollowWood.PIECES.register(modBus);
        ResidueEffects.EFFECTS.register(modBus);
        RiteEffects.EFFECTS.register(modBus);
        SwordEffects.EFFECTS.register(modBus);
        RealmEffects.EFFECTS.register(modBus);
        Crits.ATTRIBUTES.register(modBus);

        NeoForge.EVENT_BUS.register(SpellKits.class);
        SpellKits.register(Swords.KIT);
        SpellKits.register(Realms.KIT);
        SpellKits.register(Cataclysms.KIT);
        SpellKits.register(RiteKit.KIT);
        SpellKits.register(BossKit.KIT);
        SpellKits.register(MatrixOverlap.KIT);
        SpellKits.register(Chronos.KIT);
        SpellKits.register(AbyssalMaw.KIT);
        SpellKits.register(ThirteenthHour.KIT);
        SpellKits.register(HallOfGlass.KIT);
        SpellKits.register(StarCartographer.KIT);
        SpellKits.register(FoolsDeck.KIT);
        SpellKits.register(Divinity.KIT);

        modBus.addListener(Network::register);
        modBus.addListener(ModEntities::attributes);
        modBus.addListener(Crits::addToPlayers);
        modBus.addListener(Rituals::register);

        NeoForge.EVENT_BUS.register(ManaEvents.class);
        NeoForge.EVENT_BUS.register(WorldEvents.class);
        NeoForge.EVENT_BUS.register(ResidueEvents.class);
        NeoForge.EVENT_BUS.register(ProgressEvents.class);
        NeoForge.EVENT_BUS.register(Rites.class);
        NeoForge.EVENT_BUS.addListener(AtheriumCommand::register);

        container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
