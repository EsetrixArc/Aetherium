package dev.amberkoukuro.mc.atherium.neo1_21_1.item;

import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.School;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModBlocks;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModComponents;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Casting;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Spell;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.SpellMatrix;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** What the simple items do when used. Each returns false if nothing happened. */
public final class ItemActions {
    public static boolean manaFlask(ServerPlayer player, ItemStack stack) {
        var data = Mana.get(player);
        data.set(data.mana() + 40);
        Mana.sync(player);
        stack.consume(1, player);
        sound(player, SoundEvents.GENERIC_DRINK, 1);
        return true;
    }

    public static boolean ritualDagger(ServerPlayer player, ItemStack stack) {
        if (player.getHealth() <= 4) {
            return false;
        }
        player.hurt(player.damageSources().magic(), 4);
        Mana.get(player).set(Mana.get(player).mana() + 20);
        Mana.sync(player);
        return true;
    }

    public static boolean chalk(ServerPlayer player, ItemStack stack) {
        HitResult hit = player.pick(5, 0, false);
        if (!(hit instanceof BlockHitResult block) || block.getDirection() != Direction.UP) {
            return false;
        }
        BlockPos pos = block.getBlockPos().above();
        var chalk = ((dev.amberkoukuro.mc.atherium.neo1_21_1.block.ChalkBlock) ModBlocks.get("chalk_line"))
                .drawnAt(player.level(), pos, player.getDirection());
        if (!player.level().getBlockState(pos).canBeReplaced() || !chalk.canSurvive(player.level(), pos)) {
            return false;
        }
        player.level().setBlock(pos, chalk, Block.UPDATE_ALL);
        stack.hurtAndBreak(1, player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        return true;
    }

    public static boolean recallStone(ServerPlayer player, ItemStack stack) {
        BlockPos spawn = player.getRespawnPosition();
        if (spawn == null || player.getRespawnDimension() != player.level().dimension()
                || !Mana.tryConsume(player, 30)) {
            return false;
        }
        player.teleportTo(spawn.getX() + 0.5, spawn.getY() + 1, spawn.getZ() + 0.5);
        player.getCooldowns().addCooldown(stack.getItem(), 200);
        return true;
    }

    public static boolean familiarWhistle(ServerPlayer player, ItemStack stack) {
        var familiars = player.serverLevel().getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(
                dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Creature.class), e -> e.isOwnedBy(player));
        familiars.forEach(f -> f.teleportTo(player.getX(), player.getY(), player.getZ()));
        sound(player, SoundEvents.NOTE_BLOCK_FLUTE.value(), 1.5F);
        return !familiars.isEmpty();
    }

    public static boolean starCompass(ServerPlayer player, ItemStack stack) {
        player.displayClientMessage(Component.translatable("message.atherium.moon",
                player.level().getMoonPhase()), true);
        return true;
    }

    public static boolean satchel(ServerPlayer player, ItemStack stack) {
        // TODO give the satchel its own storage; for now it opens the ender chest.
        player.openMenu(new SimpleMenuProvider((id, inventory, p) ->
                ChestMenu.threeRows(id, inventory, p.getEnderChestInventory()), stack.getHoverName()));
        return true;
    }

    public static boolean grimoire(ServerPlayer player, ItemStack stack) {
        // Looking straight down writes the selected spell into the book.
        if (player.getXRot() > 75 || !stack.has(ModComponents.PREPARED)) {
            stack.set(ModComponents.PREPARED, Magic.get(player).selected);
            player.displayClientMessage(Component.translatable("message.atherium.prepared"), true);
            return true;
        }
        Spell spell = Spell.byId(stack.getOrDefault(ModComponents.PREPARED, ""));
        if (spell == null || Casting.cast(player, spell, dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusParts.WAND)
                != dev.amberkoukuro.mc.atherium.neo1_21_1.spell.CastResult.SUCCESS) {
            return false;
        }
        player.getCooldowns().addCooldown(stack.getItem(), spell.cooldownTicks() * 2);
        return true;
    }

    public static boolean scroll(ServerPlayer player, ItemStack stack) {
        SpellMatrix matrix = stack.get(ModComponents.MATRIX);
        if (matrix == null || !Mana.tryConsume(player, matrix.cost())) {
            return false;
        }
        matrix.cast(player);
        stack.consume(1, player);
        return true;
    }

    /** Casts the selected spell now and collects the cost over the next 20 seconds. */
    public static boolean debtHourglass(ServerPlayer player, ItemStack stack) {
        Spell spell = Spell.byId(Magic.get(player).selected);
        if (spell == null || !spell.implemented()) {
            return false;
        }
        var data = Mana.get(player);
        float before = data.mana();
        data.set(dev.amberkoukuro.mc.atherium.neo1_21_1.mana.ManaData.max());
        boolean cast = Casting.cast(player, spell, dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusParts.WAND)
                == dev.amberkoukuro.mc.atherium.neo1_21_1.spell.CastResult.SUCCESS;
        data.set(before);
        Mana.sync(player);
        if (!cast) {
            return false;
        }
        player.getPersistentData().putFloat("atherium:debt", spell.cost());
        player.getCooldowns().addCooldown(stack.getItem(), 400);
        return true;
    }

    public static boolean crackedCell(ServerPlayer player, ItemStack stack) {
        float stored = stack.getOrDefault(ModComponents.CHARGE, 0F);
        if (stored < 1) {
            return false;
        }
        Mana.get(player).set(Mana.get(player).mana() + stored);
        Mana.sync(player);
        stack.set(ModComponents.CHARGE, 0F);
        return true;
    }

    /** Pitch is the school, volume the strength. */
    public static boolean tuningFork(ServerPlayer player, ItemStack stack) {
        School school = RegionData.of(player.serverLevel()).imprint(player.serverLevel(), player.blockPosition());
        sound(player, SoundEvents.NOTE_BLOCK_CHIME.value(), school == null ? 0.5F : 0.6F + school.ordinal() * 0.15F);
        player.displayClientMessage(school == null ? Component.translatable("message.atherium.no_imprint")
                : school.displayName(), true);
        return true;
    }

    public static boolean memorySalt(ServerPlayer player, ItemStack stack) {
        RegionData.of(player.serverLevel()).clearImprint(player.serverLevel(), player.blockPosition());
        stack.consume(1, player);
        return true;
    }

    public static boolean echoPhial(ServerPlayer player, ItemStack stack) {
        var regions = RegionData.of(player.serverLevel());
        String held = stack.getOrDefault(ModComponents.PREPARED, "");
        if (held.isEmpty()) {
            School school = regions.imprint(player.serverLevel(), player.blockPosition());
            if (school == null) {
                return false;
            }
            regions.clearImprint(player.serverLevel(), player.blockPosition());
            stack.set(ModComponents.PREPARED, school.name());
        } else {
            regions.addImprint(player.serverLevel(), player.blockPosition(), School.valueOf(held), 100);
            stack.consume(1, player);
        }
        return true;
    }

    private static void sound(ServerPlayer player, net.minecraft.sounds.SoundEvent sound, float pitch) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 1, pitch);
    }

    private ItemActions() {}
}
