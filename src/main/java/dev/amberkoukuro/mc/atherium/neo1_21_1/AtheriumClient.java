package dev.amberkoukuro.mc.atherium.neo1_21_1;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.AstralSky;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ClientConfig;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ClientEvents;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.KingScene;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.boss.BossClient;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.cataclysm.CataclysmClient;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.chronos.ChronosClient;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.deck.DeckClient;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.divine.DivineClient;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.glass.HallClient;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.hour.HourClient;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.maw.MawClient;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.overlap.OverlapClient;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.realm.RealmClient;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ritual.RiteClient;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ClientKits;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.stars.StarClient;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.sword.SwordClient;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ui.Trim;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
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
        modBus.addListener(ClientEvents::setUp);
        modBus.addListener((RegisterDimensionSpecialEffectsEvent event) ->
                event.register(Atherium.id("astral_wastes"),
                        new AstralSky()));
        NeoForge.EVENT_BUS.addListener(ClientEvents::clientTick);
        NeoForge.EVENT_BUS.addListener(KingScene::tick);
        NeoForge.EVENT_BUS.addListener(KingScene::input);
        NeoForge.EVENT_BUS.addListener(KingScene::lensOf);
        NeoForge.EVENT_BUS.addListener(KingScene::hideHud);
        NeoForge.EVENT_BUS.addListener(KingScene::lockMouse);
        NeoForge.EVENT_BUS.addListener(KingScene::ignoreClicks);
        NeoForge.EVENT_BUS.addListener(ClientEvents::useJournal);
        NeoForge.EVENT_BUS.addListener(ClientEvents::loggedOut);
        NeoForge.EVENT_BUS.addListener(ClientEvents::guideFromInventory);
        NeoForge.EVENT_BUS.addListener(DivineClient::matrices);
        NeoForge.EVENT_BUS.addListener(DivineClient::tooltip);
        NeoForge.EVENT_BUS.addListener(ClientEvents::guideTooltip);
        NeoForge.EVENT_BUS.addListener(Trim::bossBar);
        NeoForge.EVENT_BUS.addListener(Trim::tooltip);

        ClientKits.init(modBus);
        ClientKits.add(SwordClient.KIT);
        ClientKits.add(RealmClient.KIT);
        ClientKits.add(CataclysmClient.KIT);
        ClientKits.add(RiteClient.KIT);
        ClientKits.add(BossClient.KIT);
        ClientKits.add(OverlapClient.KIT);
        ClientKits.add(ChronosClient.KIT);
        ClientKits.add(MawClient.KIT);
        ClientKits.add(HourClient.KIT);
        ClientKits.add(HallClient.KIT);
        ClientKits.add(StarClient.KIT);
        ClientKits.add(DeckClient.KIT);
        ClientKits.add(DivineClient.KIT);
    }
}
