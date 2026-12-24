package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.sword.SwordClient;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.CreatureType;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.CrystalShape;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusAttachment;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusFrame;
import dev.amberkoukuro.mc.atherium.neo1_21_1.item.FocusItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.network.ClientMana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.network.OvercastPayload;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModBlocks;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModEntities;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class ClientEvents {
    static final KeyMapping WHEEL = key("spell_wheel", GLFW.GLFW_KEY_R);
    private static final KeyMapping JOURNAL = key("journal", GLFW.GLFW_KEY_J);
    static final KeyMapping OVERCAST = key("overcast", GLFW.GLFW_KEY_V);
    private static final KeyMapping COMPENDIUM = key("compendium", GLFW.GLFW_KEY_K);
    private static boolean overcasting;

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.atherium." + name, InputConstants.Type.KEYSYM, code, "key.categories.atherium");
    }

    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Atherium.id("mana_bar"), ManaHud::render);
        event.registerAboveAll(KingScene.LAYER, KingScene::render);
    }

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(WHEEL);
        event.register(JOURNAL);
        event.register(OVERCAST);
        event.register(COMPENDIUM);
    }

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.RELIC_SWORD.get(), RelicSwordRenderer::new);
        event.registerEntityRenderer(ModEntities.ARCANE_BOLT.get(),
                context -> new ThrownItemRenderer<>(context, 1, true));
        for (CreatureType creature : CreatureType.values()) {
            event.registerEntityRenderer(ModEntities.creature(creature), CreatureRenderer::new);
        }
        event.registerBlockEntityRenderer(ModBlocks.PEDESTAL_ENTITY.get(), context -> new PedestalRenderer());
    }

    /** Every part model, named exactly as assets-src/generate.py writes them. */
    static List<String> partNames() {
        List<String> names = new ArrayList<>();
        for (FocusFrame.Kind kind : FocusFrame.Kind.values()) {
            names.add("shaft_" + kind.name().toLowerCase());
            if (kind != FocusFrame.Kind.SCEPTRE) {
                names.add("shaft_" + kind.name().toLowerCase() + "_glow");
            }
        }
        for (FocusFrame frame : FocusFrame.values()) {
            names.add("frame_" + frame.id());
            if (frame.kind != FocusFrame.Kind.SCEPTRE) {
                names.add("frame_" + frame.id() + "_glow");
            }
        }
        for (CrystalShape shape : CrystalShape.values()) {
            names.add("crystal_" + shape.id());
        }
        for (FocusAttachment attachment : FocusAttachment.values()) {
            if (attachment != FocusAttachment.NONE) {
                names.add("attachment_" + attachment.id());
            }
        }
        return names;
    }

    public static void registerReloadListeners(net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(CreatureRig.RELOAD);
    }

    public static void registerModels(ModelEvent.RegisterAdditional event) {
        partNames().forEach(name -> event.register(PartModels.location(name)));
    }

    public static void registerItemRenderers(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private FocusRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new FocusRenderer();
                }
                return renderer;
            }
        }, ModItems.APPRENTICE_WAND.get(), ModItems.ARCANE_STAFF.get(), ModItems.NECROTIC_SCEPTRE.get(),
                ModItems.FOCUS_CRYSTAL.get(), ModItems.FOCUS_ATTACHMENT.get(), ModItems.FOCUS_FRAME.get());
        event.registerItem(new IClientItemExtensions() {
            private BladeRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new BladeRenderer();
                }
                return renderer;
            }
        }, ModItems.stack("hollow_kings_blade").getItem());
        event.registerItem(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = SwordClient.bladeRenderer();
                }
                return renderer;
            }
        }, ModItems.stack("ninefold_blade").getItem());
        event.registerItem(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new dev.amberkoukuro.mc.atherium.neo1_21_1.client.realm.AstrolabeRenderer();
                }
                return renderer;
            }
        }, ModItems.stack("twin_astrolabe").getItem());
        event.registerItem(dev.amberkoukuro.mc.atherium.neo1_21_1.client.cataclysm.CataclysmClient.staffExtensions(),
                ModItems.stack("starfall_staff").getItem());
    }

    public static void clientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (player == null) {
            overcasting = false;
            return;
        }
        while (WHEEL.consumeClick()) {
            var held = player.getMainHandItem();
            boolean caster = held.getItem() instanceof FocusItem
                    || player.getOffhandItem().getItem() instanceof FocusItem
                    || held.is(ModItems.stack("grimoire").getItem());
            if (caster && minecraft.screen == null) {
                minecraft.setScreen(new SpellWheelScreen());
            }
        }
        while (JOURNAL.consumeClick()) {
            if (minecraft.screen == null) {
                minecraft.setScreen(new JournalScreen());
            }
        }
        while (COMPENDIUM.consumeClick()) {
            if (minecraft.screen == null) {
                minecraft.setScreen(new CompendiumScreen(null));
            }
        }
        if (OVERCAST.isDown() != overcasting) {
            overcasting = OVERCAST.isDown();
            PacketDistributor.sendToServer(new OvercastPayload(overcasting));
        }
    }

    /** Using the journal item opens the same screen as the key. */
    public static void useJournal(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide
                && event.getItemStack().is(ModItems.stack("research_journal").getItem())) {
            Minecraft.getInstance().setScreen(new JournalScreen());
        }
    }

    /** The compendium key over an Atherium item in any inventory opens that item's page. */
    public static void guideFromInventory(ScreenEvent.KeyPressed.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)
                || !COMPENDIUM.matches(event.getKeyCode(), event.getScanCode())
                || screen.getSlotUnderMouse() == null) {
            return;
        }
        ItemStack stack = screen.getSlotUnderMouse().getItem();
        if (CompendiumScreen.hasPage(stack)) {
            Minecraft.getInstance().pushGuiLayer(new CompendiumScreen(stack));
            event.setCanceled(true);
        }
    }

    public static void guideTooltip(ItemTooltipEvent event) {
        if (event.getEntity() != null && CompendiumScreen.hasPage(event.getItemStack())) {
            event.getToolTip().add(Component.translatable("tooltip.atherium.guide",
                    COMPENDIUM.getTranslatedKeyMessage()).withStyle(ChatFormatting.DARK_AQUA));
        }
    }

    public static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientMana.clear();
    }

    private ClientEvents() {}
}
