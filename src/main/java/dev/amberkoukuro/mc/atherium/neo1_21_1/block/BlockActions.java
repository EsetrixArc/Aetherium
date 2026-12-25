package dev.amberkoukuro.mc.atherium.neo1_21_1.block;

import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Inquiry;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Milestone;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Progress;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Stage;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModSounds;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Spell;
import dev.amberkoukuro.mc.atherium.neo1_21_1.stars.StarCartographer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Arrays;

public final class BlockActions {
    private static final int SKULL_LINES = 8;

    private BlockActions() {
    }

    public static boolean decipher(ServerPlayer player, BlockPos pos) {
        ItemStack page = player.getMainHandItem();
        ItemStack ink = player.getOffhandItem();
        if (!page.is(ModItems.stack("manuscript_page").getItem()) || !ink.is(Items.INK_SAC)) {
            player.displayClientMessage(Component.translatable("message.atherium.desk"), true);
            return false;
        }
        if (!Progress.allows(player, Stage.STUDY)) {
            return false;
        }
        var unknown = Arrays.stream(Spell.values())
                .filter(s -> s.implemented() && !s.granted() && !Magic.get(player).known.contains(s.id())
                        && Progress.open(player, s.stage()))
                .toList();
        if (unknown.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.atherium.desk.nothing"), true);
            return false;
        }
        page.consume(1, player);
        ink.consume(1, player);
        Progress.complete(player, Milestone.DECIPHER);
        return Magic.learn(player, unknown.get(player.getRandom().nextInt(unknown.size())));
    }

    public static boolean telescope(ServerPlayer player, BlockPos pos) {
        Inquiry.used(player, "telescope");
        player.getPersistentData().putLong(StarCartographer.STARSIGHT,
                player.level().getGameTime() + 12000);
        player.displayClientMessage(Component.translatable("message.atherium.moon",
                player.level().getMoonPhase()), true);
        return true;
    }

    public static boolean standingStone(ServerPlayer player, BlockPos pos) {
        Inquiry.used(player, "standing_stone");
        var level = player.serverLevel();
        player.displayClientMessage(Component.translatable("message.atherium.aether",
                Math.round(RegionData.of(level).fraction(level, pos) * 100)), true);
        level.playSound(null, pos, ModSounds.NEXUS_AMBIENT.get(), SoundSource.RECORDS, 1, 1);
        return true;
    }

    public static boolean skull(ServerPlayer player, BlockPos pos) {
        Inquiry.used(player, "talking_skull");
        player.sendSystemMessage(Component.translatable("message.atherium.skull."
                + player.getRandom().nextInt(SKULL_LINES)));
        player.playNotifySound(SoundEvents.SKELETON_AMBIENT,
                SoundSource.BLOCKS, 1, 0.6F);
        return true;
    }
}
