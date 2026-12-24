package dev.amberkoukuro.mc.atherium.neo1_21_1.registry;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.CrystalColor;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.CrystalShape;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusAttachment;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusFrame;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusParts;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The creative tabs. Each item sits in exactly one. An item or block that is not named here lands in
 * "Tools &amp; Relics" or "Building &amp; Devices", so something new is never missing from creative.
 */
public final class ModTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Atherium.MODID);
    /** In the order they are shown. */
    public static final List<DeferredHolder<CreativeModeTab, CreativeModeTab>> ALL = new ArrayList<>();

    private static final List<String> WEARABLES = List.of("apprentice_hood", "apprentice_robe",
            "apprentice_trousers", "apprentice_slippers", "grounding_charm", "echo_ring", "moonstone_pendant",
            "soul_locket", "mirror_ward", "rune_bulwark", "living_bark_shield");
    private static final List<String> MATERIALS = List.of("manuscript_page", "memory_salt", "suture_thread",
            "hollow_crown_core", "rewind_core", "folding_staff_part", "dreamstone", "symbiote_gear");
    private static final List<String> RITUAL_BLOCKS = List.of("ritual_focus", "ritual_pillar", "pedestal",
            "witness_candle", "seed_crystal");

    /** The ones that need a whole cutscene. */
    private static final List<String> GRAND = List.of("ninefold_blade", "twin_astrolabe", "starfall_staff");

    static {
        add("wands", "Wands & Customization", () -> ModItems.APPRENTICE_WAND.get().getDefaultInstance(),
                ModTabs::foci);
        add("grand", "Grand Arcana", () -> ModItems.stack("twin_astrolabe"),
                out -> GRAND.forEach(id -> out.accept(ModItems.stack(id))));
        add("wearables", "Wearables", () -> ModItems.stack("apprentice_hood"),
                out -> WEARABLES.forEach(id -> out.accept(ModItems.stack(id))));
        add("tools", "Tools & Relics", () -> ModItems.stack("grimoire"), out -> ModItems.named().forEach((id, item) -> {
            if (!WEARABLES.contains(id) && !MATERIALS.contains(id) && !GRAND.contains(id) && !id.equals("chalk")) {
                out.accept(new ItemStack(item));
            }
        }));
        add("materials", "Materials & Boss Loot", () -> ModItems.stack("manuscript_page"),
                out -> MATERIALS.forEach(id -> out.accept(ModItems.stack(id))));
        add("rituals", "Rituals & Runes", () -> ModItems.stack("chalk"), out -> {
            out.accept(ModItems.stack("chalk"));
            ModBlocks.ids().stream().filter(ModTabs::ritual)
                    .forEach(id -> out.accept(new ItemStack(ModBlocks.get(id))));
        });
        add("building", "Building & Devices", () -> new ItemStack(ModBlocks.get("deciphering_desk")),
                out -> ModBlocks.ids().stream().filter(id -> !ritual(id))
                        .forEach(id -> out.accept(new ItemStack(ModBlocks.get(id)))));
        add("creatures", "Creatures", () -> new ItemStack(ModEntities.eggs().getFirst()),
                out -> ModEntities.eggs().forEach(egg -> out.accept(new ItemStack(egg))));
    }

    private static boolean ritual(String block) {
        return block.endsWith("_rune") || block.equals("chalk_line") || RITUAL_BLOCKS.contains(block);
    }

    private static void foci(CreativeModeTab.Output out) {
        for (var focus : List.of(ModItems.APPRENTICE_WAND, ModItems.ARCANE_STAFF, ModItems.NECROTIC_SCEPTRE)) {
            out.accept(focus.get().getDefaultInstance());
        }
        for (CrystalColor color : CrystalColor.values()) {
            for (CrystalShape shape : CrystalShape.values()) {
                out.accept(ModItems.FOCUS_CRYSTAL.get().of(FocusParts.WAND.withCrystal(color, shape)));
            }
        }
        for (FocusAttachment attachment : FocusAttachment.values()) {
            if (attachment != FocusAttachment.NONE) {
                out.accept(ModItems.FOCUS_ATTACHMENT.get().of(FocusParts.WAND.withAttachment(attachment)));
            }
        }
        for (FocusFrame frame : FocusFrame.values()) {
            out.accept(ModItems.FOCUS_FRAME.get().of(FocusParts.WAND.withFrame(frame)));
        }
    }

    private static void add(String name, String title, Supplier<ItemStack> icon,
            Consumer<CreativeModeTab.Output> contents) {
        // Without an explicit "after", NeoForge does not keep mod tabs in registration order.
        var previous = ALL.isEmpty() ? CreativeModeTabs.SPAWN_EGGS : ALL.getLast().getKey();
        ALL.add(TABS.register(name, () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.atherium." + name))
                .icon(icon)
                .withTabsBefore(previous)
                .displayItems((params, output) -> contents.accept(output))
                .build()));
    }

    private ModTabs() {}
}
