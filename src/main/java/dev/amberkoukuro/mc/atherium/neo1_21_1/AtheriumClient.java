package dev.amberkoukuro.mc.atherium.neo1_21_1;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ClientConfig;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ClientEvents;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.KingScene;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ClientKits;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.example.PulseDemoClient;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.sword.SwordClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Atherium.MODID, dist = Dist.CLIENT)
public class AtheriumClient {
    public AtheriumClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        modBus.addListener(ClientEvents::registerLayers);
        modBus.addListener(ClientEvents::registerKeys);
        modBus.addListener(ClientEvents::registerRenderers);
        modBus.addListener(ClientEvents::registerModels);
        modBus.addListener(ClientEvents::registerReloadListeners);
        modBus.addListener(ClientEvents::registerItemRenderers);
        NeoForge.EVENT_BUS.addListener(ClientEvents::clientTick);
        NeoForge.EVENT_BUS.addListener(KingScene::tick);
        NeoForge.EVENT_BUS.addListener(KingScene::input);
        NeoForge.EVENT_BUS.addListener(KingScene::hideHud);
        NeoForge.EVENT_BUS.addListener(KingScene::lockMouse);
        NeoForge.EVENT_BUS.addListener(KingScene::ignoreClicks);
        NeoForge.EVENT_BUS.addListener(ClientEvents::useJournal);
        NeoForge.EVENT_BUS.addListener(ClientEvents::loggedOut);
        NeoForge.EVENT_BUS.addListener(ClientEvents::guideFromInventory);
        NeoForge.EVENT_BUS.addListener(ClientEvents::guideTooltip);

        // Big spells. One line each; see docs/SPELLKIT.md.
        ClientKits.init(modBus);
        ClientKits.add(SwordClient.KIT);
        ClientKits.add(dev.amberkoukuro.mc.atherium.neo1_21_1.client.realm.RealmClient.KIT);
        ClientKits.add(dev.amberkoukuro.mc.atherium.neo1_21_1.client.cataclysm.CataclysmClient.KIT);
        ClientKits.add(new PulseDemoClient());
    }
}
