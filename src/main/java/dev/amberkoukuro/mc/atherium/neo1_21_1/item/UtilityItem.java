package dev.amberkoukuro.mc.atherium.neo1_21_1.item;

import java.util.List;
import java.util.function.BiFunction;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A simple item. With a use action it does something server-side; without one it is either passive
 * (handled by events) or a stub. The tooltip says which.
 */
public class UtilityItem extends Item {
    private final BiFunction<ServerPlayer, ItemStack, Boolean> action;

    public UtilityItem(Properties properties, BiFunction<ServerPlayer, ItemStack, Boolean> action) {
        super(properties);
        this.action = action;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (action == null) {
            return InteractionResultHolder.pass(stack);
        }
        if (user instanceof ServerPlayer player) {
            return action.apply(player, stack)
                    ? InteractionResultHolder.success(stack) : InteractionResultHolder.fail(stack);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
