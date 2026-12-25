package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ui.Rpg;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ui.RpgButton;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ui.RpgTab;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusAttachment;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusParts;
import dev.amberkoukuro.mc.atherium.neo1_21_1.network.ClientMagic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.network.ShowCirclePayload;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Progress;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

class CompendiumScreen extends Screen {
    private static final int ROW = 18, LIST_WIDTH = 132;
    private static final int INDEX = LIST_WIDTH + 16;
    private static List<Category> cache;
    private static Object cacheOwner;
    private final List<Category> categories = load();
    private int category;
    private Entry selected;
    private int listScroll, textScroll, textHeight, recipePage;
    private EditBox search;
    private int left, top, panelWidth, panelHeight;
    private ItemStack hovered = ItemStack.EMPTY;
    private int showButton = -1, pagerY = -1;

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

    static boolean unlocked() {
        var player = Minecraft.getInstance().player;
        return player != null && (player.isCreative() || !Config.GATING.get()
                || Progress.compendiumOpen(ClientMagic.get()));
    }

    static void refuse() {
        var player = Minecraft.getInstance().player;
        if (player != null) {
            player.displayClientMessage(Component.translatable("message.atherium.compendium.locked"), true);
            player.playSound(SoundEvents.CHEST_LOCKED, 0.6F, 1.2F);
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

    private static List<Category> load() {
        var resources = Minecraft.getInstance().getResourceManager();
        var file = resources.getResource(Atherium.id("compendium.json")).orElse(null);
        if (file == null) {
            return List.of();
        }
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
                            location(e, "icon"), location(e, "texture"), location(e, "item"), location(e, "ritual")));
                }
                loaded.add(new Category(GsonHelper.getAsString(json, "id"), GsonHelper.getAsString(json, "title"),
                        entries));
            }
        } catch (IOException | RuntimeException e) {
            LogUtils.getLogger().error("Could not read the compendium", e);
        }
        cache = loaded;
        cacheOwner = file.source();
        return loaded;
    }

    private static ResourceLocation location(JsonObject json, String key) {
        return json.has(key) ? ResourceLocation.parse(json.get(key).getAsString()) : null;
    }

    private static void icon(GuiGraphics graphics, Entry entry, int x, int y) {
        if (entry.texture != null) {
            graphics.blit(entry.texture, x, y, 0, 0, 16, 16, 16, 16);
        } else {
            graphics.renderItem(entry.stack(), x, y);
        }
    }

    @Override
    protected void init() {
        panelWidth = Math.min(448, width - 8);
        panelHeight = Math.min(262, height - 26);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2 + 9;
        String typed = search == null ? "" : search.getValue();
        search = new EditBox(font, indexLeft() + 11, pageTop() + 10, INDEX - 22, 10,
                Component.translatable("screen.atherium.compendium.search"));
        search.setBordered(false);
        search.setTextColor(Rpg.CREAM);
        search.setHint(search.getMessage());
        search.setValue(typed);
        search.setResponder(value -> listScroll = 0);
        addRenderableWidget(search);
        int count = Math.max(1, categories.size());
        int words = categories.stream().mapToInt(c -> font.width(c.title) + 3).sum();
        int spare = panelWidth - 16 - words;
        int x = left + 8;
        for (int i = 0; i < categories.size(); i++) {
            int index = i;
            int w = font.width(categories.get(i).title) + 3 + Math.floorDiv(spare + i, count);
            addRenderableWidget(new RpgTab(x, top - 16, w - 1, 18, Component.literal(categories.get(i).title),
                    () -> index == category && search.getValue().isEmpty(), button -> turnTo(index)));
            x += w;
        }
    }

    private void turnTo(int index) {
        category = index;
        search.setValue("");
        setFocused(null);
        listScroll = 0;
        List<Entry> open = categories.get(index).open();
        select(open.isEmpty() ? null : open.get(0));
    }

    private List<Entry> shown() {
        String query = search == null ? "" : search.getValue().toLowerCase(Locale.ROOT).trim();
        if (query.isEmpty()) {
            return categories.isEmpty() ? List.of() : categories.get(category).open();
        }
        return categories.stream().flatMap(c -> c.open().stream())
                .filter(e -> e.name.getString().toLowerCase(Locale.ROOT).contains(query)).toList();
    }

    private int unlearnt() {
        if (categories.isEmpty() || !search.getValue().isEmpty() || !categories.get(category).spells()) {
            return 0;
        }
        Category spells = categories.get(category);
        return spells.entries.size() - spells.open().size();
    }

    private int length() {
        return shown().size() + (unlearnt() > 0 ? 1 : 0);
    }

    private int indexLeft() {
        return left + 8;
    }

    private int pageLeft() {
        return indexLeft() + INDEX + 4;
    }

    private int pageTop() {
        return top + 9;
    }

    private int pageBottom() {
        return top + panelHeight - 8;
    }

    private int pageWidth() {
        return left + panelWidth - 8 - pageLeft();
    }

    private int listTop() {
        return pageTop() + 26;
    }

    private int rows() {
        return (pageBottom() - 6 - listTop()) / ROW;
    }

    private int textTop() {
        return pageTop() + 33;
    }

    private int textBottom() {
        return pageBottom() - 7;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        graphics.fill(0, 0, width, height, 0x90000000);
        Rpg.window(graphics, left, top, panelWidth, panelHeight);
        Rpg.page(graphics, indexLeft(), pageTop(), INDEX, pageBottom() - pageTop());
        Rpg.page(graphics, pageLeft(), pageTop(), pageWidth(), pageBottom() - pageTop());
        graphics.fill(pageLeft() - 4, pageTop(), pageLeft() - 2, pageBottom(), 0x60000000);
        graphics.fill(pageLeft() - 2, pageTop(), pageLeft(), pageBottom(), 0x30000000);
        Rpg.plate(graphics, indexLeft() + 6, pageTop() + 6, INDEX - 12, 16);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        super.render(graphics, mouseX, mouseY, partial);
        hovered = ItemStack.EMPTY;
        List<Entry> list = shown();
        listScroll = Mth.clamp(listScroll, 0, Math.max(0, length() - rows()));
        for (int row = 0; row < rows() && row + listScroll < length(); row++) {
            int y = listTop() + row * ROW, index = row + listScroll;
            if (index >= list.size()) {
                Rpg.sprite(graphics, "unknown", indexLeft() + 9, y + 1, 16, 16);
                Rpg.write(graphics, font, Component.translatable("screen.atherium.compendium.unknown", unlearnt())
                        .withStyle(ChatFormatting.ITALIC), indexLeft() + 29, y + 5, Rpg.FADED);
                continue;
            }
            Entry entry = list.get(index);
            boolean over = overRow(mouseX, mouseY, y);
            if (entry == selected || over) {
                graphics.fill(indexLeft() + 6, y, indexLeft() + INDEX - 9, y + ROW,
                        entry == selected ? 0x60845A20 : 0x30845A20);
            }
            if (entry == selected) {
                Rpg.sprite(graphics, "gem", indexLeft() + 3, y + 6, 7, 7);
            }
            icon(graphics, entry, indexLeft() + 11, y + 1);
            String name = Rpg.fit(font, entry.name.getString(), INDEX - 40);
            graphics.drawString(font, name, indexLeft() + 30, y + 5, entry == selected ? Rpg.TITLE : Rpg.INK, false);
        }
        Rpg.scrollbar(graphics, indexLeft() + INDEX - 9, listTop(), rows() * ROW, listScroll, rows(), length());
        showButton = -1;
        pagerY = -1;
        if (selected != null) {
            page(graphics, mouseX, mouseY);
        }
        if (!hovered.isEmpty()) {
            graphics.renderTooltip(font, hovered, mouseX, mouseY);
        }
    }

    private boolean overRow(double x, double y, int row) {
        return x >= indexLeft() + 6 && x < indexLeft() + INDEX - 9 && y >= row && y < row + ROW;
    }

    private void page(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = pageLeft() + 10, y = pageTop() + 7, w = pageWidth() - 22;
        Rpg.slot(graphics, x, y);
        icon(graphics, selected, x + 1, y + 1);
        graphics.drawString(font, Rpg.fit(font, selected.name.getString(), w - 24), x + 24, y + 5, Rpg.TITLE, false);
        Rpg.divider(graphics, x, y + 21, w);
        int from = textTop(), to = textBottom();
        graphics.enableScissor(x, from, x + w, to);
        int line = from - textScroll;
        line = Rpg.paragraph(graphics, font, Component.literal(selected.text), x, line, w, Rpg.INK);
        if (!selected.source.isEmpty()) {
            line = Rpg.paragraph(graphics, font, Component.literal(selected.source), x, line + 6, w, Rpg.ARCANE);
        }
        List<RecipeHolder<CraftingRecipe>> recipes = recipes();
        if (!recipes.isEmpty()) {
            line = recipe(graphics, recipes, x, line + 8, mouseX, mouseY >= from && mouseY < to ? mouseY : -100);
        }
        if (selected.ritual != null) {
            showButton = line + 8;
            RpgButton.face(graphics, x, showButton, 114, 17,
                    Component.translatable("screen.atherium.journal.show"), true, overShow(mouseX, mouseY));
            line = showButton + 20;
        }
        textHeight = line + textScroll - from;
        graphics.disableScissor();
        textScroll = Mth.clamp(textScroll, 0, Math.max(0, textHeight - (to - from)));
        Rpg.scrollbar(graphics, pageLeft() + pageWidth() - 9, from, to - from, textScroll, to - from, textHeight);
    }

    private boolean overShow(double x, double y) {
        return showButton >= 0 && x >= pageLeft() + 10 && x < pageLeft() + 124 && y >= showButton
                && y < showButton + 17 && y >= textTop() && y < textBottom();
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

    private int recipe(GuiGraphics graphics, List<RecipeHolder<CraftingRecipe>> recipes, int x, int y, int mouseX,
                       int mouseY) {
        int count = recipes.size();
        recipePage = Math.floorMod(recipePage, count);
        CraftingRecipe recipe = recipes.get(recipePage).value();
        Rpg.write(graphics, font, Component.translatable("screen.atherium.compendium.craft"), x, y, Rpg.TITLE);
        if (count > 1) {
            pagerY = y;
            graphics.drawString(font, "<  " + (recipePage + 1) + "/" + count + "  >", x + 60, y, Rpg.ARCANE, false);
        }
        y += 11;
        int wide = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
        List<Ingredient> ingredients = recipe.getIngredients();
        long turn = System.currentTimeMillis() / 1000;
        for (int slot = 0; slot < 9; slot++) {
            int sx = x + slot % 3 * 19, sy = y + slot / 3 * 19;
            Rpg.slot(graphics, sx, sy);
            int index = slot % 3 < wide ? slot / 3 * wide + slot % 3 : -1;
            if (index >= 0 && index < ingredients.size() && !ingredients.get(index).isEmpty()) {
                ItemStack[] options = ingredients.get(index).getItems();
                slot(graphics, options[(int) (turn % options.length)], sx + 1, sy + 1, mouseX, mouseY);
            }
        }
        graphics.drawString(font, "->", x + 64, y + 24, Rpg.INK, false);
        Rpg.socket(graphics, x + 80, y + 16);
        ItemStack result = recipe.getResultItem(minecraft.level.registryAccess());
        slot(graphics, result, x + 84, y + 20, mouseX, mouseY);
        graphics.renderItemDecorations(font, result, x + 84, y + 20);
        return y + 59;
    }

    private void slot(GuiGraphics graphics, ItemStack stack, int x, int y, int mouseX, int mouseY) {
        graphics.renderItem(stack, x, y);
        if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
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
        List<Entry> list = shown();
        if (y >= listTop()) {
            int row = (int) (y - listTop()) / ROW;
            if (row < rows() && row + listScroll < list.size() && overRow(x, y, listTop() + row * ROW)) {
                select(list.get(row + listScroll));
                return true;
            }
        }
        if (selected != null && selected.ritual != null && overShow(x, y)) {
            PacketDistributor.sendToServer(new ShowCirclePayload(selected.ritual));
            onClose();
            return true;
        }
        if (pagerY >= 0 && y >= pagerY - 2 && y < pagerY + 10 && x >= pageLeft() + 66 && x < pageLeft() + 130) {
            recipePage += x < pageLeft() + 94 ? -1 : 1;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        int step = (int) Math.signum(scrollY);
        if (x < pageLeft()) {
            listScroll = Mth.clamp(listScroll - step * 3, 0, Math.max(0, length() - rows()));
        } else {
            textScroll = Mth.clamp(textScroll - step * 12, 0,
                    Math.max(0, textHeight - (textBottom() - textTop())));
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private record Entry(String id, Component name, String text, String source, ResourceLocation icon,
                         ResourceLocation texture, ResourceLocation item, ResourceLocation ritual) {
        ItemStack stack() {
            if (icon == null) {
                return ItemStack.EMPTY;
            }
            var attachment = ModItems.FOCUS_ATTACHMENT.get();
            return icon.equals(BuiltInRegistries.ITEM.getKey(attachment))
                    ? attachment.of(FocusParts.WAND.withAttachment(FocusAttachment.WINGS))
                    : new ItemStack(BuiltInRegistries.ITEM.get(icon));
        }
    }

    private record Category(String id, String title, List<Entry> entries) {
        boolean spells() {
            return id.equals("spells");
        }

        List<Entry> open() {
            if (!spells()) {
                return entries;
            }
            var known = ClientMagic.get().known;
            return entries.stream().filter(e -> known.contains(e.id)).toList();
        }
    }
}
