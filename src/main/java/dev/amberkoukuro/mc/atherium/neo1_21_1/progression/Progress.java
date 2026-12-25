package dev.amberkoukuro.mc.atherium.neo1_21_1.progression;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.MagicData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

public final class Progress {
    public static final String EXEMPT = "atherium:exempt";

    private Progress() {
    }

    public static Stage stage(MagicData data) {
        return Stage.values()[Math.clamp(data.count("stage"), 0, Stage.values().length - 1)];
    }

    public static boolean done(MagicData data, Milestone milestone) {
        return data.count("done." + milestone.id()) > 0;
    }

    public static boolean compendiumOpen(MagicData data) {
        return done(data, Milestone.FIRST_CAST) || done(data, Milestone.FIRST_FOCUS);
    }

    public static boolean allows(ServerPlayer player, Stage needed) {
        if (open(player, needed)) {
            return true;
        }
        player.displayClientMessage(Component.translatable("message.atherium.progress.locked", needed.displayName())
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return false;
    }

    public static boolean open(ServerPlayer player, Stage needed) {
        return player.isCreative() || !Config.GATING.get() || player.getPersistentData().getBoolean(EXEMPT)
                || stage(Magic.get(player)).ordinal() >= needed.ordinal();
    }

    public static void complete(ServerPlayer player, Milestone milestone) {
        MagicData data = Magic.get(player);
        if (player.getPersistentData().getBoolean(EXEMPT) || done(data, milestone)) {
            return;
        }
        boolean shut = !compendiumOpen(data);
        data.counters.put("done." + milestone.id(), 1);
        Advancements.grant(player, milestone.id());
        player.sendSystemMessage(Component.translatable("message.atherium.progress.milestone", milestone.title())
                .withStyle(ChatFormatting.GOLD));
        if (shut && compendiumOpen(data)) {
            player.sendSystemMessage(Component.translatable("message.atherium.compendium.opened",
                    Component.keybind("key.atherium.compendium")).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        advance(player);
        if (milestone.stage == Stage.BEYOND && Milestone.of(Stage.BEYOND).stream().allMatch(m -> done(data, m))) {
            Advancements.grant(player, "path_complete");
            player.sendSystemMessage(Component.translatable("message.atherium.progress.complete")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        Magic.sync(player);
    }

    private static void advance(ServerPlayer player) {
        MagicData data = Magic.get(player);
        Stage stage = stage(data);
        while (stage != Stage.BEYOND && Milestone.of(stage).stream().allMatch(m -> done(data, m))) {
            stage = Stage.values()[stage.ordinal() + 1];
            data.counters.put("stage", stage.ordinal());
            announce(player, stage);
        }
    }

    private static void announce(ServerPlayer player, Stage stage) {
        Advancements.grant(player, "stage_" + stage.id());
        refreshMana(player);
        if (player.connection != null) {
            player.connection.send(new ClientboundSetTitleTextPacket(stage.displayName().copy()
                    .withStyle(s -> s.withColor(stage.color))));
            player.connection.send(new ClientboundSetSubtitleTextPacket(
                    Component.translatable("stage.atherium." + stage.id() + ".unlocks")));
        }
        player.sendSystemMessage(Component.translatable("message.atherium.progress.stage", stage.displayName())
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.STAGE_UP.get(),
                SoundSource.PLAYERS, 1, 1);
    }

    public static void refreshMana(ServerPlayer player) {
        var mana = Mana.get(player);
        mana.setBonus(stage(Magic.get(player)).ordinal() * Config.MANA_PER_STAGE.get().floatValue());
        Mana.sync(player);
    }

    public static void set(ServerPlayer player, Stage stage) {
        MagicData data = Magic.get(player);
        data.counters.put("stage", stage.ordinal());
        for (Milestone milestone : Milestone.values()) {
            if (milestone.stage.ordinal() < stage.ordinal()) {
                data.counters.put("done." + milestone.id(), 1);
                Advancements.grant(player, milestone.id());
            } else {
                data.counters.remove("done." + milestone.id());
                Advancements.revoke(player, milestone.id());
            }
        }
        for (Stage each : Stage.values()) {
            if (each.ordinal() <= stage.ordinal() && each != Stage.AWAKENING) {
                Advancements.grant(player, "stage_" + each.id());
            } else if (each != Stage.AWAKENING) {
                Advancements.revoke(player, "stage_" + each.id());
            }
        }
        Advancements.revoke(player, "path_complete");
        refreshMana(player);
        Magic.sync(player);
    }

    static final class Advancements {
        static void grant(ServerPlayer player, String name) {
            change(player, name, true);
        }

        static void revoke(ServerPlayer player, String name) {
            change(player, name, false);
        }

        private static void change(ServerPlayer player, String name, boolean on) {
            var holder = player.server.getAdvancements().get(Atherium.id("progress/" + name));
            if (holder == null) {
                return;
            }
            if (on) {
                player.getAdvancements().award(holder, "done");
            } else {
                player.getAdvancements().revoke(holder, "done");
            }
        }
    }
}
