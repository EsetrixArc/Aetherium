package dev.amberkoukuro.mc.atherium.neo1_21_1.magic;

import dev.amberkoukuro.mc.atherium.neo1_21_1.network.MagicSyncPayload;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModAttachments;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Spell;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server-side access to a player's knowledge. */
public final class Magic {
    public static MagicData get(ServerPlayer player) {
        return player.getData(ModAttachments.MAGIC);
    }

    public static boolean learn(ServerPlayer player, Spell spell) {
        if (!get(player).known.add(spell.id())) {
            return false;
        }
        player.sendSystemMessage(Component.translatable("message.atherium.learnt", spell.displayName()));
        sync(player);
        return true;
    }

    public static void select(ServerPlayer player, String id) {
        if (get(player).known.contains(id) && Spell.byId(id) != null) {
            get(player).selected = id;
            sync(player);
        }
    }

    /** Affinity from experience, with diminishing returns so nobody farms lightning strikes. */
    public static void experience(ServerPlayer player, School school) {
        MagicData data = get(player);
        int times = data.increment("affinity." + school.id());
        data.affinity.merge(school.id(), 1F / times, Float::sum);
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        if (player.connection != null && player.connection.hasChannel(MagicSyncPayload.TYPE)) {
            CompoundTag tag = (CompoundTag) MagicData.CODEC.encodeStart(NbtOps.INSTANCE, get(player)).getOrThrow();
            PacketDistributor.sendToPlayer(player, new MagicSyncPayload(tag));
        }
    }

    private Magic() {}
}
