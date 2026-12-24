package dev.amberkoukuro.mc.atherium.neo1_21_1.item;

import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusAttachment;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusFrame;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusParts;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModComponents;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** Focus + part = focus with that part; the part it replaces is handed back. */
public class AssemblyRecipe extends CustomRecipe {
    public AssemblyRecipe(CraftingBookCategory category) {
        super(category);
    }

    private record Match(ItemStack focus, int partSlot, PartItem part, FocusParts incoming) {}

    private static Match find(CraftingInput input) {
        ItemStack focus = null;
        ItemStack part = null;
        int partSlot = -1;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof FocusItem && focus == null) {
                focus = stack;
            } else if (stack.getItem() instanceof PartItem && part == null) {
                part = stack;
                partSlot = i;
            } else {
                return null;
            }
        }
        if (focus == null || part == null) {
            return null;
        }
        PartItem item = (PartItem) part.getItem();
        FocusParts incoming = PartItem.parts(part);
        FocusFrame.Kind kind = ((FocusItem) focus.getItem()).parts(focus).frame().kind;
        boolean fits = switch (item.slot) {
            case CRYSTAL -> true;
            case ATTACHMENT -> incoming.attachment().forSceptre() == (kind == FocusFrame.Kind.SCEPTRE);
            case FRAME -> incoming.frame().kind == kind;
        };
        return fits ? new Match(focus, partSlot, item, incoming) : null;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return find(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        Match match = find(input);
        if (match == null) {
            return ItemStack.EMPTY;
        }
        ItemStack result = match.focus().copyWithCount(1);
        FocusParts old = ((FocusItem) result.getItem()).parts(result);
        FocusParts in = match.incoming();
        result.set(ModComponents.PARTS, switch (match.part().slot) {
            case CRYSTAL -> old.withCrystal(in.color(), in.shape());
            case ATTACHMENT -> old.withAttachment(in.attachment());
            case FRAME -> old.withFrame(in.frame());
        });
        return result;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        Match match = find(input);
        if (match != null) {
            FocusParts old = ((FocusItem) match.focus().getItem()).parts(match.focus());
            boolean bare = match.part().slot == PartItem.Slot.ATTACHMENT && old.attachment() == FocusAttachment.NONE;
            if (!bare) {
                remaining.set(match.partSlot(), match.part().of(old));
            }
        }
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModItems.ASSEMBLY.get();
    }
}
