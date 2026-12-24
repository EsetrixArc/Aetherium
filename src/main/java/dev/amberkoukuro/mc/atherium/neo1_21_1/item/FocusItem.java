package dev.amberkoukuro.mc.atherium.neo1_21_1.item;

import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusAttachment;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusParts;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModComponents;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModSounds;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residues;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.CastResult;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Casting;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Spell;
import java.util.List;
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

/** A wand, staff or sceptre: casts the spell chosen on the radial wheel, shaped by its parts. */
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
        Spell spell = Spell.byId(Magic.get(player).selected);
        CastResult result = spell == null ? CastResult.UNAVAILABLE : Casting.cast(player, spell, parts(stack));
        if (result != CastResult.SUCCESS) {
            player.displayClientMessage(Component.translatable(
                    "message.atherium.cast." + result.name().toLowerCase(java.util.Locale.ROOT))
                    .withStyle(ChatFormatting.RED), true);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.FIZZLE.get(), SoundSource.PLAYERS, 0.6F, 1);
            return InteractionResultHolder.fail(stack);
        }
        // Drives the cast animation for everyone who can see the item.
        stack.set(ModComponents.LAST_CAST, level.getGameTime());
        player.getCooldowns().addCooldown(this, spell.cooldownTicks());
        return InteractionResultHolder.success(stack);
    }

    /** Side blade: melee hits carry the crystal's Residue, for a little mana. */
    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        FocusParts parts = parts(stack);
        if (attacker instanceof ServerPlayer player && parts.attachment() == FocusAttachment.SIDE_BLADE
                && parts.color().residue != null && Mana.tryConsume(player, 5)) {
            Residues.apply(target, parts.color().residue, player, 4);
        }
        return true;
    }

    /** Animating the crystal must not make the item bob as if it had been swapped. */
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
