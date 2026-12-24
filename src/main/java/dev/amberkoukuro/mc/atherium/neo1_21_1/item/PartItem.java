package dev.amberkoukuro.mc.atherium.neo1_21_1.item;

import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusParts;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModComponents;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A loose crystal, attachment or frame. Combine it with a focus in a crafting grid to swap it in. */
public class PartItem extends Item {
    public enum Slot { CRYSTAL, ATTACHMENT, FRAME }

    public final Slot slot;

    public PartItem(Properties properties, Slot slot) {
        super(properties);
        this.slot = slot;
    }

    public static FocusParts parts(ItemStack stack) {
        return stack.getOrDefault(ModComponents.PARTS, FocusParts.WAND);
    }

    public ItemStack of(FocusParts parts) {
        ItemStack stack = new ItemStack(this);
        stack.set(ModComponents.PARTS, parts);
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        FocusParts parts = parts(stack);
        return switch (slot) {
            case CRYSTAL -> Component.translatable("item.atherium.focus_crystal.named",
                    parts.color().displayName(), parts.shape().displayName());
            case ATTACHMENT -> parts.attachment().displayName();
            case FRAME -> parts.frame().displayName();
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.atherium.part"));
    }
}
