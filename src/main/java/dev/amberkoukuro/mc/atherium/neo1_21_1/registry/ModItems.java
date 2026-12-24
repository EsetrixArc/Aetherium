package dev.amberkoukuro.mc.atherium.neo1_21_1.registry;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusParts;
import dev.amberkoukuro.mc.atherium.neo1_21_1.item.AssemblyRecipe;
import dev.amberkoukuro.mc.atherium.neo1_21_1.item.FocusItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.item.ItemActions;
import dev.amberkoukuro.mc.atherium.neo1_21_1.item.PartItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.item.UtilityItem;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Atherium.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPES =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Atherium.MODID);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AssemblyRecipe>> ASSEMBLY =
            RECIPES.register("assembly", () -> new SimpleCraftingRecipeSerializer<>(AssemblyRecipe::new));

    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, Atherium.MODID);
    /** As tough as leather; textured from textures/models/armor/apprentice_layer_*.png. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> APPRENTICE_CLOTH = ARMOR_MATERIALS.register(
            "apprentice", () -> new ArmorMaterial(ArmorMaterials.LEATHER.value().defense(), 18,
                    SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(Items.LEATHER),
                    List.of(new ArmorMaterial.Layer(Atherium.id("apprentice"))), 0, 0));

    private static final Map<String, DeferredItem<?>> BY_ID = new LinkedHashMap<>();

    public static final DeferredItem<FocusItem> APPRENTICE_WAND =
            focus("apprentice_wand", FocusParts.WAND);
    public static final DeferredItem<FocusItem> ARCANE_STAFF = focus("arcane_staff", FocusParts.STAFF);
    public static final DeferredItem<FocusItem> NECROTIC_SCEPTRE = focus("necrotic_sceptre", FocusParts.SCEPTRE);
    public static final DeferredItem<PartItem> FOCUS_CRYSTAL = part("focus_crystal", PartItem.Slot.CRYSTAL);
    public static final DeferredItem<PartItem> FOCUS_ATTACHMENT = part("focus_attachment", PartItem.Slot.ATTACHMENT);
    public static final DeferredItem<PartItem> FOCUS_FRAME = part("focus_frame", PartItem.Slot.FRAME);
    /** Only used as the sprite of the arcane bolt projectile. */
    public static final DeferredItem<Item> ARCANE_BOLT = ITEMS.registerSimpleItem("arcane_bolt");

    static {
        BY_ID.put("hollow_kings_blade", ITEMS.register("hollow_kings_blade", () -> new net.minecraft.world.item.SwordItem(
                net.minecraft.world.item.Tiers.NETHERITE, new Item.Properties().fireResistant()
                        .rarity(net.minecraft.world.item.Rarity.EPIC)
                        .attributes(net.minecraft.world.item.SwordItem.createAttributes(
                                net.minecraft.world.item.Tiers.NETHERITE, 5, -2.6F))) {
            @Override
            public void postHurtEnemy(net.minecraft.world.item.ItemStack stack,
                    net.minecraft.world.entity.LivingEntity target, net.minecraft.world.entity.LivingEntity attacker) {
                super.postHurtEnemy(stack, target, attacker);
                if (attacker instanceof net.minecraft.server.level.ServerPlayer player) {
                    dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residues.apply(target,
                            dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residue.ENTROPY, player, 3);
                }
            }
        }));
        BY_ID.put("ninefold_blade", ITEMS.register("ninefold_blade",
                dev.amberkoukuro.mc.atherium.neo1_21_1.sword.NinefoldBladeItem::new));
        BY_ID.put("twin_astrolabe", ITEMS.register("twin_astrolabe",
                dev.amberkoukuro.mc.atherium.neo1_21_1.realm.TwinAstrolabeItem::new));
        BY_ID.put("starfall_staff", ITEMS.register("starfall_staff",
                dev.amberkoukuro.mc.atherium.neo1_21_1.cataclysm.StarfallStaffItem::new));
        // Progression
        plain("manuscript_page");
        item("research_journal", null);
        item("spell_scroll", 16, ItemActions::scroll);
        item("grimoire", ItemActions::grimoire);
        // Utilities
        item("aether_lens", null);
        item("soul_jar", null);
        BY_ID.put("chalk", ITEMS.register("chalk",
                () -> new UtilityItem(new Item.Properties().durability(64), ItemActions::chalk)));
        item("mana_flask", 16, ItemActions::manaFlask);
        item("recall_stone", ItemActions::recallStone);
        item("familiar_whistle", ItemActions::familiarWhistle);
        item("star_compass", ItemActions::starCompass);
        item("enchanted_satchel", ItemActions::satchel);
        // Amulets and rings
        item("grounding_charm", null);
        item("echo_ring", null);
        item("moonstone_pendant", null);
        item("soul_locket", null);
        // Other foci
        item("ritual_dagger", ItemActions::ritualDagger);
        item("spell_gauntlet", null);
        item("floating_tome", null);
        // New items
        item("cracked_mana_cell", ItemActions::crackedCell);
        item("debt_hourglass", ItemActions::debtHourglass);
        item("tuning_fork", ItemActions::tuningFork);
        item("memory_salt", 16, ItemActions::memorySalt);
        item("echo_phial", ItemActions::echoPhial);
        item("suture_thread", 16, null);
        item("quiet_bell", null);
        // Boss rewards
        item("hollow_crown_core", 16, null);
        item("rewind_core", 16, null);
        item("folding_staff_part", 16, null);
        item("dreamstone", 16, null);
        item("symbiote_gear", 16, null);
        // Shields: all block like a vanilla shield; their specialities are partly stubbed.
        for (String shield : List.of("mirror_ward", "rune_bulwark", "living_bark_shield")) {
            BY_ID.put(shield, ITEMS.register(shield, () -> new ShieldItem(new Item.Properties().durability(336))));
        }
        for (ArmorItem.Type type : new ArmorItem.Type[] {ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE,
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

    /** The plain items and gear, by id, in registration order (not foci, parts, blocks or eggs). */
    static Map<String, Item> named() {
        Map<String, Item> items = new LinkedHashMap<>();
        BY_ID.forEach((id, item) -> items.put(id, item.get()));
        return items;
    }

    public static ItemStack stack(String id) {
        return new ItemStack(BY_ID.get(id).get());
    }

    public static boolean has(ServerPlayer player, String id) {
        return player.getInventory().contains(stack(id));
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

    /** A tool, trinket or book: kept, not used up, so one to a slot. */
    private static void item(String name, BiFunction<ServerPlayer, ItemStack, Boolean> action) {
        item(name, 1, action);
    }

    private static void item(String name, int stack, BiFunction<ServerPlayer, ItemStack, Boolean> action) {
        BY_ID.put(name, ITEMS.register(name, () -> new UtilityItem(new Item.Properties().stacksTo(stack), action)));
    }

    private ModItems() {}
}
