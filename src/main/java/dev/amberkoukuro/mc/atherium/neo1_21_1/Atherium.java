package dev.amberkoukuro.mc.atherium.neo1_21_1;

import dev.amberkoukuro.mc.atherium.neo1_21_1.command.AtheriumCommand;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.WorldEvents;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.ManaEvents;
import dev.amberkoukuro.mc.atherium.neo1_21_1.network.Network;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModAttachments;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModBlocks;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModComponents;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModEntities;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModSounds;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModTabs;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Crits;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.ResidueEffects;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.ResidueEvents;
import dev.amberkoukuro.mc.atherium.neo1_21_1.ritual.Rituals;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellKits;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.example.PulseDemo;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.SwordEffects;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.Swords;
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
        // Class-load order matters: blocks and entities add their items to ModItems.ITEMS.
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
        dev.amberkoukuro.mc.atherium.neo1_21_1.world.HollowWood.FEATURES.register(modBus);
        dev.amberkoukuro.mc.atherium.neo1_21_1.world.HollowWood.STRUCTURES.register(modBus);
        dev.amberkoukuro.mc.atherium.neo1_21_1.world.HollowWood.PIECES.register(modBus);
        ResidueEffects.EFFECTS.register(modBus);
        SwordEffects.EFFECTS.register(modBus);
        dev.amberkoukuro.mc.atherium.neo1_21_1.realm.RealmEffects.EFFECTS.register(modBus);
        // Big spells. One line each; see docs/SPELLKIT.md.
        NeoForge.EVENT_BUS.register(SpellKits.class);
        SpellKits.register(Swords.KIT);
        SpellKits.register(dev.amberkoukuro.mc.atherium.neo1_21_1.realm.Realms.KIT);
        SpellKits.register(dev.amberkoukuro.mc.atherium.neo1_21_1.cataclysm.Cataclysms.KIT);
        SpellKits.register(PulseDemo.KIT);
        Crits.ATTRIBUTES.register(modBus);
        modBus.addListener(Network::register);
        modBus.addListener(ModEntities::attributes);
        modBus.addListener(Crits::addToPlayers);
        modBus.addListener(Rituals::register);

        NeoForge.EVENT_BUS.register(ManaEvents.class);
        NeoForge.EVENT_BUS.register(WorldEvents.class);
        NeoForge.EVENT_BUS.register(ResidueEvents.class);
        NeoForge.EVENT_BUS.addListener(AtheriumCommand::register);

        container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
