package dev.amberkoukuro.mc.atherium.neo1_21_1.block;

import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModSounds;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Spell;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class BlockActions {
    /** A manuscript page in one hand and ink in the other teaches an unknown spell. */
    public static boolean decipher(ServerPlayer player, BlockPos pos) {
        ItemStack page = player.getMainHandItem();
        ItemStack ink = player.getOffhandItem();
        if (!page.is(ModItems.stack("manuscript_page").getItem()) || !ink.is(Items.INK_SAC)) {
            player.displayClientMessage(Component.translatable("message.atherium.desk"), true);
            return false;
        }
        var unknown = Arrays.stream(Spell.values())
                .filter(s -> s.implemented() && !Magic.get(player).known.contains(s.id()))
                .toList();
        if (unknown.isEmpty()) {
            return false;
        }
        // TODO the glyph puzzle, the passage of time and flawed translations.
        page.consume(1, player);
        ink.consume(1, player);
        return Magic.learn(player, unknown.get(player.getRandom().nextInt(unknown.size())));
    }

    public static boolean telescope(ServerPlayer player, BlockPos pos) {
        player.displayClientMessage(Component.translatable("message.atherium.moon",
                player.level().getMoonPhase()), true);
        return true;
    }

    public static boolean standingStone(ServerPlayer player, BlockPos pos) {
        var level = player.serverLevel();
        player.displayClientMessage(Component.translatable("message.atherium.aether",
                Math.round(RegionData.of(level).fraction(level, pos) * 100)), true);
        level.playSound(null, pos, ModSounds.NEXUS_AMBIENT.get(), net.minecraft.sounds.SoundSource.RECORDS, 1, 1);
        return true;
    }

    private static final int SKULL_LINES = 8;

    public static boolean skull(ServerPlayer player, BlockPos pos) {
        player.sendSystemMessage(Component.translatable("message.atherium.skull."
                + player.getRandom().nextInt(SKULL_LINES)));
        player.playNotifySound(net.minecraft.sounds.SoundEvents.SKELETON_AMBIENT,
                net.minecraft.sounds.SoundSource.BLOCKS, 1, 0.6F);
        return true;
    }

    private BlockActions() {}
}
