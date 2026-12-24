package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellNet;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Every client kit, and all the client events they share. */
public final class ClientKits implements SpellNet.Receiver {
    private static final List<ClientKit> KITS = new ArrayList<>();
    private static ClientLevel seen;

    /** Once, while the client mod is being built. */
    public static void init(IEventBus modBus) {
        SpellNet.receiver = new ClientKits();
        modBus.addListener(SpellKeys::register);
        modBus.addListener(ClientKits::layers);
        NeoForge.EVENT_BUS.addListener(ClientKits::tick);
        NeoForge.EVENT_BUS.addListener(ClientKits::render);
        NeoForge.EVENT_BUS.addListener(ClientKits::loggedOut);
        NeoForge.EVENT_BUS.addListener(ClientKits::movement);
        NeoForge.EVENT_BUS.addListener(SpellKeys::attack);
        NeoForge.EVENT_BUS.addListener(Cutscene::hideHud);
        NeoForge.EVENT_BUS.addListener(Cutscene::lockMouse);
        NeoForge.EVENT_BUS.addListener(Cutscene::ignoreClicks);
        NeoForge.EVENT_BUS.addListener(ScreenFx::angles);
        NeoForge.EVENT_BUS.addListener(ScreenFx::fogColour);
    }

    public static void add(ClientKit kit) {
        KITS.add(kit);
    }

    static ClientKit commanding(LocalPlayer player) {
        return KITS.stream().filter(kit -> kit.commanding(player)).findFirst().orElse(null);
    }

    static void refused(LocalPlayer player) {
        KITS.forEach(kit -> kit.refused(player));
    }

    private static ClientKit of(net.minecraft.resources.ResourceLocation id) {
        return KITS.stream().filter(kit -> kit.kit.id().equals(id)).findFirst().orElse(null);
    }

    @Override
    public void cue(Cue cue) {
        ClientKit kit = of(cue.kit());
        if (kit != null) {
            kit.cue(cue);
        }
    }

    @Override
    public void status(SpellNet.Status status) {
        ClientKit kit = of(status.kit());
        if (kit != null) {
            kit.statusArrived(status);
        }
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != seen) {
            clear();
            seen = level;
        }
        if (level == null || mc.player == null || mc.isPaused()) {
            return;
        }
        SpellKeys.tick(mc);
        Cutscene.tick(mc);
        ClientFlight.tick(mc.player);
        boolean running = SpellClock.running();
        if (running) {
            SpellClock.advance();
            ScreenFx.tick();
        }
        for (ClientKit kit : KITS) {
            kit.tick(mc);
            if (running) {
                kit.effects.tick(level, SpellClock.now());
            }
        }
    }

    private static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || mc.level == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float time = SpellClock.time(partial);
        Canvas canvas = new Canvas(event.getCamera());
        for (ClientKit kit : KITS) {
            kit.draw(canvas, time, partial);
            kit.effects.draw(canvas, time, partial);
        }
        ScreenFx.skyReplaced(canvas.skyAlpha() > 0.15F);
        if (canvas.empty()) {
            return;
        }
        RenderSystem.depthMask(true);
        canvas.draw(event.getPoseStack(), mc.renderBuffers().bufferSource());
        RenderSystem.depthMask(false);
    }

    private static void layers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(AbilityBar.LAYER, ClientKits::hud);
        event.registerAboveAll(Cutscene.LAYER, Cutscene::render);
    }

    private static void hud(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || player.isSpectator() || mc.screen instanceof ChatScreen) {
            return;
        }
        float partial = delta.getGameTimeDeltaPartialTick(false);
        for (ClientKit kit : KITS) {
            if (kit.showsBar(player)) {
                AbilityBar.draw(graphics, kit, partial);
            }
            kit.hud(graphics, partial);
        }
    }

    private static void movement(MovementInputUpdateEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && (Cutscene.filming() || KITS.stream().anyMatch(kit -> kit.rooted(player)))) {
            var input = event.getInput();
            input.forwardImpulse = input.leftImpulse = 0;
            input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
        }
    }

    private static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
        seen = null;
    }

    private static void clear() {
        KITS.forEach(ClientKit::reset);
        Cutscene.clear();
        ScreenFx.clear();
        ClientFlight.stayDown();
    }
}
