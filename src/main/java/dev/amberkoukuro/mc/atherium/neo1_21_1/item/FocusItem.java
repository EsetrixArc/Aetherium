package dev.amberkoukuro.mc.atherium.neo1_21_1.item;

import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusAttachment;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusParts;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Progress;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Stage;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModComponents;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModSounds;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residues;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.CastResult;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Casting;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Spell;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Locale;

public class FocusItem extends Item {
    private final FocusParts defaults;

    public FocusItem(Properties properties, FocusParts defaults) {
        super(properties.stacksTo(1).component(ModComponents.PARTS.get(), defaults));
        this.defaults = defaults;
    }

    public FocusParts parts(ItemStack stack) {
        return stack.getOrDefault(ModComponents.PARTS, defaults);
    }

    public FocusParts defaults() {
        return defaults;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!(user instanceof ServerPlayer player)) {
            return InteractionResultHolder.consume(stack);
        }
        if (stack.is(ModItems.stack("folding_staff").getItem()) && player.isShiftKeyDown()) {
            if (player.getCooldowns().isOnCooldown(this)
                    || !player.isCreative() && Mana.get(player).mana() < 10
                    || !Casting.foldStep(player, 10)) {
                return InteractionResultHolder.fail(stack);
            }
            Mana.tryConsume(player, 10);
            player.getPersistentData().putLong(Casting.STEP_KEY, level.getGameTime() + 60);
            player.getCooldowns().addCooldown(this, 60);
            return InteractionResultHolder.success(stack);
        }
        if ((stack.is(ModItems.ARCANE_STAFF.get()) || stack.is(ModItems.NECROTIC_SCEPTRE.get()))
                && !Progress.allows(player, Stage.PRACTICE)) {
            return InteractionResultHolder.fail(stack);
        }
        if (Casting.waiting(player)) {
            return InteractionResultHolder.fail(stack);
        }
        Spell spell = Spell.byId(Magic.get(player).selected);
        CastResult result = spell == null ? CastResult.UNAVAILABLE : Casting.cast(player, spell, parts(stack));
        if (result != CastResult.SUCCESS) {
            player.displayClientMessage(Component.translatable(
                            "message.atherium.cast." + result.name().toLowerCase(Locale.ROOT))
                    .withStyle(ChatFormatting.RED), true);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.FIZZLE.get(), SoundSource.PLAYERS, 0.6F, 1);
            return InteractionResultHolder.fail(stack);
        }
        stack.set(ModComponents.LAST_CAST, level.getGameTime());
        Casting.startWait(player, spell.cooldownTicks());
        return InteractionResultHolder.success(stack);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        FocusParts parts = parts(stack);
        if (attacker instanceof ServerPlayer player && parts.attachment() == FocusAttachment.SIDE_BLADE
                && parts.color().residue != null && Mana.tryConsume(player, 5)) {
            Residues.apply(target, parts.color().residue, player, 4);
        }
        return true;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack from, ItemStack to, boolean slotChanged) {
        return slotChanged || from.getItem() != to.getItem();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        FocusParts parts = parts(stack);
        lines.add(Component.translatable("tooltip.atherium.crystal", parts.color().displayName(),
                parts.shape().displayName()).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("tooltip.atherium.frame", parts.frame().displayName())
                .withStyle(ChatFormatting.GRAY));
        if (parts.attachment() != FocusAttachment.NONE) {
            lines.add(Component.translatable("tooltip.atherium.attachment", parts.attachment().displayName())
                    .withStyle(ChatFormatting.GRAY));
        }
        Integer souls = stack.get(ModComponents.SOULS);
        if (souls != null) {
            lines.add(Component.translatable("tooltip.atherium.souls", souls).withStyle(ChatFormatting.DARK_RED));
        }
        lines.add(Component.translatable("tooltip.atherium.wheel").withStyle(ChatFormatting.DARK_GRAY));
    }
}
