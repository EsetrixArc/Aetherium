package dev.amberkoukuro.mc.atherium.neo1_21_1.registry;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.cataclysm.StarfallStaffItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.chronos.Chronos;
import dev.amberkoukuro.mc.atherium.neo1_21_1.deck.FoolsDeck;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusParts;
import dev.amberkoukuro.mc.atherium.neo1_21_1.glass.HallOfGlass;
import dev.amberkoukuro.mc.atherium.neo1_21_1.hour.ThirteenthHour;
import dev.amberkoukuro.mc.atherium.neo1_21_1.item.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.maw.AbyssalCenserItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.overlap.MatrixOverlap;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Stage;
import dev.amberkoukuro.mc.atherium.neo1_21_1.realm.TwinAstrolabeItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residues;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.GrandItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.stars.StarCartographer;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.NinefoldBladeItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Atherium.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPES =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Atherium.MODID);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AssemblyRecipe>> ASSEMBLY =
            RECIPES.register("assembly", () -> new SimpleCraftingRecipeSerializer<>(AssemblyRecipe::new));

    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, Atherium.MODID);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> APPRENTICE_CLOTH = ARMOR_MATERIALS.register(
            "apprentice", () -> new ArmorMaterial(ArmorMaterials.LEATHER.value().defense(), 18,
                    SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(Items.LEATHER),
                    List.of(new ArmorMaterial.Layer(Atherium.id("apprentice"))), 0, 0));

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> HOLLOW_CROWN = relicArmor("hollow_crown");
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> SYMBIOTE = relicArmor("symbiote");
    public static final DeferredItem<FocusItem> APPRENTICE_WAND =
            focus("apprentice_wand", FocusParts.WAND);
    public static final DeferredItem<FocusItem> ARCANE_STAFF = focus("arcane_staff", FocusParts.STAFF);
    public static final DeferredItem<FocusItem> NECROTIC_SCEPTRE = focus("necrotic_sceptre", FocusParts.SCEPTRE);
    public static final DeferredItem<PartItem> FOCUS_CRYSTAL = part("focus_crystal", PartItem.Slot.CRYSTAL);
    public static final DeferredItem<PartItem> FOCUS_ATTACHMENT = part("focus_attachment", PartItem.Slot.ATTACHMENT);
    public static final DeferredItem<PartItem> FOCUS_FRAME = part("focus_frame", PartItem.Slot.FRAME);
    public static final DeferredItem<Item> ARCANE_BOLT = ITEMS.registerSimpleItem("arcane_bolt");
    private static final Map<String, DeferredItem<?>> BY_ID = new LinkedHashMap<>();

    static {
        BY_ID.put("hollow_kings_blade", ITEMS.register("hollow_kings_blade", () -> new SwordItem(
                Tiers.NETHERITE, new Item.Properties().fireResistant()
                .rarity(Rarity.EPIC)
                .attributes(SwordItem.createAttributes(
                        Tiers.NETHERITE, 5, -2.6F))) {
            @Override
            public void postHurtEnemy(net.minecraft.world.item.ItemStack stack,
                                      LivingEntity target, LivingEntity attacker) {
                super.postHurtEnemy(stack, target, attacker);
                if (attacker instanceof ServerPlayer player) {
                    Residues.apply(target,
                            Residue.ENTROPY, player, 3);
                }
            }
        }));
        BY_ID.put("ninefold_blade", ITEMS.register("ninefold_blade",
                NinefoldBladeItem::new));
        BY_ID.put("twin_astrolabe", ITEMS.register("twin_astrolabe",
                TwinAstrolabeItem::new));
        BY_ID.put("starfall_staff", ITEMS.register("starfall_staff",
                StarfallStaffItem::new));
        BY_ID.put("overlap_lens", ITEMS.register("overlap_lens", () -> new GrandItem(Stage.MASTERY,
                MatrixOverlap::active, MatrixOverlap::use)));
        BY_ID.put("chronos_scepter", ITEMS.register("chronos_scepter", () -> new GrandItem(Stage.BEYOND,
                player -> false, Chronos::use)));
        BY_ID.put("abyssal_censer", ITEMS.register("abyssal_censer",
                AbyssalCenserItem::new));
        BY_ID.put("thirteenth_hour", ITEMS.register("thirteenth_hour", () -> new GrandItem(Stage.BEYOND,
                ThirteenthHour.KIT::isFormed, ThirteenthHour.KIT::use)));
        BY_ID.put("hall_of_glass", ITEMS.register("hall_of_glass", () -> new GrandItem(Stage.BEYOND,
                HallOfGlass.KIT::isFormed, HallOfGlass.KIT::use)));
        BY_ID.put("star_cartographer", ITEMS.register("star_cartographer", () -> new GrandItem(Stage.BEYOND,
                StarCartographer.KIT::isFormed, StarCartographer.KIT::use)));
        BY_ID.put("fools_deck", ITEMS.register("fools_deck", () -> new GrandItem(Stage.BEYOND,
                FoolsDeck.KIT::isFormed, FoolsDeck.KIT::use)));
        plain("manuscript_page");
        item("research_journal", null);
        item("spell_scroll", 16, ItemActions::scroll);
        item("grimoire", ItemActions::grimoire);
        item("aether_lens", ItemActions::aetherLens);
        item("soul_jar", null);
        BY_ID.put("chalk", ITEMS.register("chalk",
                () -> new UtilityItem(new Item.Properties().durability(64), ItemActions::chalk)));
        item("mana_flask", 16, ItemActions::manaFlask);
        item("recall_stone", ItemActions::recallStone);
        item("familiar_whistle", ItemActions::familiarWhistle);
        item("star_compass", ItemActions::starCompass);
        plain("drowned_diary");
        plain("backwards_answer");
        plain("surveyors_folio");
        plain("living_sample");
        item("enchanted_satchel", ItemActions::satchel);
        item("grounding_charm", null);
        item("echo_ring", null);
        item("moonstone_pendant", null);
        item("soul_locket", null);
        item("ritual_dagger", ItemActions::ritualDagger);
        BY_ID.put("spell_gauntlet", ITEMS.register("spell_gauntlet", () -> new UtilityItem(new Item.Properties()
                .stacksTo(1).attributes(SwordItem.createAttributes(
                        Tiers.IRON, 2, -2.2F)), Gear::gauntlet)));
        item("floating_tome", null);
        item("cracked_mana_cell", ItemActions::crackedCell);
        item("debt_hourglass", ItemActions::debtHourglass);
        item("tuning_fork", ItemActions::tuningFork);
        item("memory_salt", 16, ItemActions::memorySalt);
        item("echo_phial", ItemActions::echoPhial);
        item("suture_thread", 16, Gear::suture);
        item("quiet_bell", null);
        item("hollow_crown_core", 16, null);
        item("rewind_core", 16, null);
        item("astral_core", 16, null);
        item("folding_staff_part", 16, null);
        item("dreamstone", 16, null);
        item("symbiote_gear", 16, null);
        item("storm_antler", 16, null);
        item("caravan_bell", 16, null);
        item("ley_heart", 16, null);
        for (String heart : List.of("crowned_tang", "fallen_ember", "twin_sky_heart", "stilled_instant",
                "thirteenth_cog", "unbroken_silver", "lodestar_core", "fated_vellum")) {
            item(heart, 16, null);
        }
        item("causal_band", null);
        item("dreamcatcher", null);
        item("ley_heart_pendant", null);
        item("stormcaller_horn", Gear::stormcallerHorn);
        item("grave_bell", Gear::graveBell);
        BY_ID.put("folding_staff", ITEMS.register("folding_staff",
                () -> new FocusItem(new Item.Properties().rarity(Rarity.EPIC),
                        FocusParts.FOLDING)));
        relic("hollow_crown", ArmorItem.Type.HELMET, HOLLOW_CROWN);
        relic("symbiote_mantle", ArmorItem.Type.CHESTPLATE, SYMBIOTE);
        for (String shield : List.of("mirror_ward", "rune_bulwark", "living_bark_shield")) {
            BY_ID.put(shield, ITEMS.register(shield, () -> new ShieldItem(new Item.Properties().durability(336))));
        }
        for (ArmorItem.Type type : new ArmorItem.Type[]{ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE,
                ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS}) {
            String name = "apprentice_" + switch (type) {
                case HELMET -> "hood";
                case CHESTPLATE -> "robe";
                case LEGGINGS -> "trousers";
                default -> "slippers";
            };
            BY_ID.put(name, ITEMS.register(name, () -> new ArmorItem(APPRENTICE_CLOTH, type,
                    new Item.Properties().durability(type.getDurability(8)))));
        }
    }

    private ModItems() {
    }

    private static DeferredHolder<ArmorMaterial, ArmorMaterial> relicArmor(String name) {
        return ARMOR_MATERIALS.register(name, () -> new ArmorMaterial(ArmorMaterials.DIAMOND.value().defense(), 20,
                SoundEvents.ARMOR_EQUIP_NETHERITE, () -> Ingredient.of(Items.DIAMOND),
                List.of(new ArmorMaterial.Layer(Atherium.id(name))), 2, 0));
    }

    private static void relic(String name, ArmorItem.Type type, DeferredHolder<ArmorMaterial, ArmorMaterial> material) {
        BY_ID.put(name, ITEMS.register(name, () -> new ArmorItem(material, type, new Item.Properties()
                .durability(type.getDurability(35)).rarity(Rarity.EPIC))));
    }

    static Map<String, Item> named() {
        Map<String, Item> items = new LinkedHashMap<>();
        BY_ID.forEach((id, item) -> items.put(id, item.get()));
        return items;
    }

    public static ItemStack stack(String id) {
        return new ItemStack(BY_ID.get(id).get());
    }

    public static boolean has(ServerPlayer player, String id) {
        Item item = BY_ID.get(id).get();
        return player.getInventory().contains(carried -> carried.is(item));
    }

    private static DeferredItem<FocusItem> focus(String name, FocusParts parts) {
        return ITEMS.register(name, () -> new FocusItem(new Item.Properties(), parts));
    }

    private static DeferredItem<PartItem> part(String name, PartItem.Slot slot) {
        return ITEMS.register(name, () -> new PartItem(new Item.Properties(), slot));
    }

    private static void plain(String name) {
        BY_ID.put(name, ITEMS.register(name, () -> new UtilityItem(new Item.Properties(), null)));
    }

    private static void item(String name, BiFunction<ServerPlayer, ItemStack, Boolean> action) {
        item(name, 1, action);
    }

    private static void item(String name, int stack, BiFunction<ServerPlayer, ItemStack, Boolean> action) {
        BY_ID.put(name, ITEMS.register(name, () -> new UtilityItem(new Item.Properties().stacksTo(stack), action)));
    }
}
