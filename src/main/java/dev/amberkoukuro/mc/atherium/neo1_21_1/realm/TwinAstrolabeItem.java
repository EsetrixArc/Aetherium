package dev.amberkoukuro.mc.atherium.neo1_21_1.realm;

import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Milestone;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Progress;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Stage;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class TwinAstrolabeItem extends Item {
    public TwinAstrolabeItem() {
        super(new Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.pass(stack);
        }
        if (user instanceof ServerPlayer player) {
            if (!Realms.formed(player) && !Progress.allows(player, Stage.BEYOND)) {
                return InteractionResultHolder.fail(stack);
            }
            Realms.use(player);
            Progress.complete(player, Milestone.GRAND_ARCANA);
        }
        user.getCooldowns().addCooldown(this, 12);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.atherium.twin_astrolabe.hint").withStyle(ChatFormatting.GRAY));
    }
}
