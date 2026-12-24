package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusAttachment;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusParts;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;

/**
 * Everything in the mod, by category: what it is, how to get it and how to craft it. The text comes
 * from assets/atherium/compendium.json; recipes are read live, so data packs show through.
 */
class CompendiumScreen extends Screen {
    private record Entry(String id, Component name, String text, String source, ResourceLocation icon,
            ResourceLocation texture, ResourceLocation item) {
        ItemStack stack() {
            if (icon == null) {
                return ItemStack.EMPTY;
            }
            // A bare attachment is nothing to look at: show one with something on it.
            var attachment = ModItems.FOCUS_ATTACHMENT.get();
            return icon.equals(BuiltInRegistries.ITEM.getKey(attachment))
                    ? attachment.of(FocusParts.WAND.withAttachment(FocusAttachment.WINGS))
                    : new ItemStack(BuiltInRegistries.ITEM.get(icon));
        }
    }

    private record Category(String title, List<Entry> entries) {}

    private static final int ROW = 18, LIST_WIDTH = 132;

    private final List<Category> categories = load();
    private int category;
    private Entry selected;
    private int listScroll, textScroll, textHeight, recipePage;
    private EditBox search;
    private int left, top, panelWidth, panelHeight;
    private ItemStack hovered = ItemStack.EMPTY;

    /** @param about an item to open at, or null for the first guide page */
    CompendiumScreen(ItemStack about) {
        super(Component.translatable("screen.atherium.compendium"));
        ResourceLocation wanted = about == null ? null : BuiltInRegistries.ITEM.getKey(about.getItem());
        for (int i = 0; i < categories.size() && selected == null; i++) {
            for (Entry entry : categories.get(i).entries) {
                if (wanted == null || wanted.equals(entry.item) || (i > 0 && wanted.equals(entry.icon)
                        && wanted.getPath().endsWith("_spawn_egg"))) {
                    category = i;
                    selected = entry;
                    break;
                }
            }
        }
    }

    static boolean hasPage(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getNamespace().equals(Atherium.MODID) && load().stream().flatMap(c -> c.entries.stream())
                .anyMatch(e -> id.equals(e.item) || (id.equals(e.icon) && id.getPath().endsWith("_spawn_egg")));
    }

    private static List<Category> cache;
    private static Object cacheOwner;

    private static List<Category> load() {
        var resources = Minecraft.getInstance().getResourceManager();
        var file = resources.getResource(Atherium.id("compendium.json")).orElse(null);
        if (file == null) {
            return List.of();
        }
        // Reread after a resource reload, which hands out new pack objects.
        if (cache != null && cacheOwner == file.source()) {
            return cache;
        }
        List<Category> loaded = new ArrayList<>();
        try (Reader reader = file.openAsReader()) {
            for (JsonElement element : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("categories")) {
                JsonObject json = element.getAsJsonObject();
                List<Entry> entries = new ArrayList<>();
                for (JsonElement each : json.getAsJsonArray("entries")) {
                    JsonObject e = each.getAsJsonObject();
                    entries.add(new Entry(GsonHelper.getAsString(e, "id"),
                            Component.translatable(GsonHelper.getAsString(e, "name")),
                            GsonHelper.getAsString(e, "text"), GsonHelper.getAsString(e, "source"),
                            location(e, "icon"), location(e, "texture"), location(e, "item")));
                }
                loaded.add(new Category(GsonHelper.getAsString(json, "title"), entries));
            }
        } catch (IOException | RuntimeException e) {
            com.mojang.logging.LogUtils.getLogger().error("Could not read the compendium", e);
        }
        cache = loaded;
        cacheOwner = file.source();
        return loaded;
    }

    private static ResourceLocation location(JsonObject json, String key) {
        return json.has(key) ? ResourceLocation.parse(json.get(key).getAsString()) : null;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(420, width - 8);
        panelHeight = Math.min(250, height - 8);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        String typed = search == null ? "" : search.getValue();
        search = new EditBox(font, left + 6, top + 22, LIST_WIDTH, 14,
                Component.translatable("screen.atherium.compendium.search"));
        search.setHint(search.getMessage());
        search.setValue(typed);
        search.setResponder(value -> listScroll = 0);
        addRenderableWidget(search);
    }

    /** The list: this category, or every match in all of them while searching. */
    private List<Entry> shown() {
        String query = search == null ? "" : search.getValue().toLowerCase(Locale.ROOT).trim();
        if (query.isEmpty()) {
            return categories.isEmpty() ? List.of() : categories.get(category).entries;
        }
        return categories.stream().flatMap(c -> c.entries.stream())
                .filter(e -> e.name.getString().toLowerCase(Locale.ROOT).contains(query)).toList();
    }

    private int listTop() {
        return top + 40;
    }

    private int rows() {
        return (top + panelHeight - 4 - listTop()) / ROW;
    }

    private int tabWidth() {
        return (panelWidth - 8) / Math.max(1, categories.size());
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        graphics.fill(0, 0, width, height, 0x90000000);
        graphics.fill(left - 1, top - 1, left + panelWidth + 1, top + panelHeight + 1, 0xFF8A6FD0);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xF2181424);
        graphics.fill(left + LIST_WIDTH + 10, top + 20, left + LIST_WIDTH + 11, top + panelHeight - 4, 0xFF4A3C70);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        super.render(graphics, mouseX, mouseY, partial);
        hovered = ItemStack.EMPTY;
        for (int i = 0; i < categories.size(); i++) {
            int x = left + 4 + i * tabWidth();
            boolean on = i == category && search.getValue().isEmpty();
            graphics.fill(x + 1, top + 3, x + tabWidth() - 1, top + 17, on ? 0xFF5A48A0 : 0xFF2A2440);
            graphics.drawCenteredString(font, categories.get(i).title, x + tabWidth() / 2, top + 6,
                    on ? 0xFFFFE8C0 : 0xFFB0A8C8);
        }
        List<Entry> list = shown();
        for (int row = 0; row < rows() && row + listScroll < list.size(); row++) {
            Entry entry = list.get(row + listScroll);
            int y = listTop() + row * ROW;
            boolean over = mouseX >= left + 6 && mouseX < left + 6 + LIST_WIDTH && mouseY >= y && mouseY < y + ROW;
            if (entry == selected || over) {
                graphics.fill(left + 6, y, left + 6 + LIST_WIDTH, y + ROW, entry == selected ? 0xFF3C3064 : 0xFF2A2440);
            }
            icon(graphics, entry, left + 7, y + 1);
            graphics.drawString(font, font.plainSubstrByWidth(entry.name.getString(), LIST_WIDTH - 22), left + 26,
                    y + 5, 0xFFE0DCF0);
        }
        if (selected != null) {
            page(graphics, mouseX, mouseY);
        }
        if (!hovered.isEmpty()) {
            graphics.renderTooltip(font, hovered, mouseX, mouseY);
        }
    }

    private static void icon(GuiGraphics graphics, Entry entry, int x, int y) {
        if (entry.texture != null) {
            graphics.blit(entry.texture, x, y, 0, 0, 16, 16, 16, 16);
        } else {
            graphics.renderItem(entry.stack(), x, y);
        }
    }

    private int pageLeft() {
        return left + LIST_WIDTH + 18;
    }

    private void page(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = pageLeft(), y = top + 22, w = left + panelWidth - 8 - x;
        icon(graphics, selected, x, y);
        graphics.drawString(font, selected.name, x + 22, y + 4, 0xFFFFE8C0);
        int from = y + 22, to = top + panelHeight - 4;
        graphics.enableScissor(x, from, x + w, to);
        int line = from - textScroll;
        line = paragraph(graphics, selected.text, x, line, w, 0xFFE0DCF0);
        if (!selected.source.isEmpty()) {
            line = paragraph(graphics, selected.source, x, line + 6, w, 0xFF9FD8F0);
        }
        List<RecipeHolder<CraftingRecipe>> recipes = recipes();
        if (!recipes.isEmpty()) {
            line = recipe(graphics, recipes, x, line + 8, mouseX, mouseY >= from && mouseY < to ? mouseY : -100);
        }
        textHeight = line + textScroll - from;
        graphics.disableScissor();
    }

    private int paragraph(GuiGraphics graphics, String text, int x, int y, int w, int colour) {
        for (FormattedCharSequence line : font.split(Component.literal(text), w)) {
            graphics.drawString(font, line, x, y, colour);
            y += 10;
        }
        return y;
    }

    private List<RecipeHolder<CraftingRecipe>> recipes() {
        if (selected.item == null || minecraft.level == null) {
            return List.of();
        }
        return minecraft.level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                .filter(r -> !r.value().isSpecial() && BuiltInRegistries.ITEM
                        .getKey(r.value().getResultItem(minecraft.level.registryAccess()).getItem())
                        .equals(selected.item))
                .sorted((a, b) -> a.id().compareTo(b.id())).toList();
    }

    /** Draws a 3x3 grid and its result; arrows page between several recipes. Returns the bottom. */
    private int recipe(GuiGraphics graphics, List<RecipeHolder<CraftingRecipe>> recipes, int x, int y, int mouseX,
            int mouseY) {
        int count = recipes.size();
        recipePage = Math.floorMod(recipePage, count);
        CraftingRecipe recipe = recipes.get(recipePage).value();
        graphics.drawString(font, Component.translatable("screen.atherium.compendium.craft"), x, y, 0xFFB0A8C8);
        if (count > 1) {
            graphics.drawString(font, "<  " + (recipePage + 1) + "/" + count + "  >", x + 60, y, 0xFFFFE8C0);
        }
        y += 11;
        int wide = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
        List<Ingredient> ingredients = recipe.getIngredients();
        long turn = System.currentTimeMillis() / 1000;
        for (int slot = 0; slot < 9; slot++) {
            int sx = x + slot % 3 * 18, sy = y + slot / 3 * 18;
            graphics.fill(sx, sy, sx + 17, sy + 17, 0xFF2A2440);
            int index = slot % 3 < wide ? slot / 3 * wide + slot % 3 : -1;
            if (index >= 0 && index < ingredients.size() && !ingredients.get(index).isEmpty()) {
                ItemStack[] options = ingredients.get(index).getItems();
                slot(graphics, options[(int) (turn % options.length)], sx, sy, mouseX, mouseY);
            }
        }
        graphics.drawString(font, "->", x + 60, y + 23, 0xFFFFFFFF);
        graphics.fill(x + 76, y + 18, x + 93, y + 35, 0xFF3C3064);
        ItemStack result = recipe.getResultItem(minecraft.level.registryAccess());
        slot(graphics, result, x + 76, y + 18, mouseX, mouseY);
        graphics.renderItemDecorations(font, result, x + 76, y + 18);
        return y + 56;
    }

    private void slot(GuiGraphics graphics, ItemStack stack, int x, int y, int mouseX, int mouseY) {
        graphics.renderItem(stack, x, y);
        if (mouseX >= x && mouseX < x + 17 && mouseY >= y && mouseY < y + 17) {
            hovered = stack;
        }
    }

    private void select(Entry entry) {
        selected = entry;
        textScroll = 0;
        recipePage = 0;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (super.mouseClicked(x, y, button)) {
            return true;
        }
        if (y >= top + 3 && y < top + 17 && x >= left + 4) {
            int tab = (int) (x - left - 4) / tabWidth();
            if (tab < categories.size()) {
                category = tab;
                search.setValue("");
                listScroll = 0;
                select(categories.get(tab).entries.get(0));
                return true;
            }
        }
        List<Entry> list = shown();
        if (x >= left + 6 && x < left + 6 + LIST_WIDTH && y >= listTop()) {
            int row = (int) (y - listTop()) / ROW;
            if (row < rows() && row + listScroll < list.size()) {
                select(list.get(row + listScroll));
                return true;
            }
        }
        // Either half of the recipe pager.
        if (x >= pageLeft() + 56 && x < pageLeft() + 130 && x < left + panelWidth) {
            recipePage += x < pageLeft() + 84 ? -1 : 1;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        int step = (int) Math.signum(scrollY);
        if (x < left + LIST_WIDTH + 10) {
            listScroll = Mth.clamp(listScroll - step * 3, 0, Math.max(0, shown().size() - rows()));
        } else {
            textScroll = Mth.clamp(textScroll - step * 12, 0, Math.max(0, textHeight - (panelHeight - 48)));
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
