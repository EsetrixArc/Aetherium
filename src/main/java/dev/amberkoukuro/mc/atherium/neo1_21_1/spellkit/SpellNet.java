package dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** The three messages all kits share: buttons up, {@link Cue}s and {@link Status} down. */
public final class SpellNet {
    /** How far away a player can be and still be told what a caster does. */
    public static final double SIGHT = 128;

    public record Input(ResourceLocation kit, int button) implements CustomPacketPayload {
        public static final Type<Input> TYPE = new Type<>(Atherium.id("spell_input"));
        public static final StreamCodec<FriendlyByteBuf, Input> CODEC = StreamCodec.of((b, p) -> {
            b.writeResourceLocation(p.kit);
            b.writeByte(p.button);
        }, b -> new Input(b.readResourceLocation(), b.readByte()));

        @Override
        public Type<Input> type() {
            return TYPE;
        }
    }

    /** A player's own numbers: ticks left on each ability, and the kit's extras. */
    public record Status(ResourceLocation kit, int[] cooldowns, int[] values) implements CustomPacketPayload {
        public static final Type<Status> TYPE = new Type<>(Atherium.id("spell_status"));
        public static final StreamCodec<FriendlyByteBuf, Status> CODEC = StreamCodec.of((b, p) -> {
            b.writeResourceLocation(p.kit);
            b.writeVarIntArray(p.cooldowns);
            b.writeVarIntArray(p.values);
        }, b -> new Status(b.readResourceLocation(), b.readVarIntArray(), b.readVarIntArray()));

        @Override
        public Type<Status> type() {
            return TYPE;
        }
    }

    /** Filled in by the client; a dedicated server never loads the classes behind it. */
    public interface Receiver {
        void cue(Cue cue);

        void status(Status status);
    }

    public static Receiver receiver;

    public static void register(PayloadRegistrar registrar) {
        registrar.playToServer(Input.TYPE, Input.CODEC, (payload, context) -> {
            SpellKit kit = SpellKits.get(payload.kit());
            if (kit != null && payload.button() >= 0 && context.player() instanceof ServerPlayer player
                    && player.isAlive() && !player.isSpectator()) {
                kit.press(player, payload.button());
            }
        });
        registrar.playToClient(Cue.TYPE, Cue.CODEC, (cue, context) -> receiver.cue(cue));
        registrar.playToClient(Status.TYPE, Status.CODEC, (status, context) -> receiver.status(status));
    }

    /** Test players and clients without the mod never agreed to the channel. */
    static void send(ServerPlayer to, CustomPacketPayload payload) {
        if (to.connection != null && to.connection.hasChannel(payload.type())) {
            PacketDistributor.sendToPlayer(to, payload);
        }
    }

    static void broadcast(ServerPlayer around, CustomPacketPayload payload) {
        for (ServerPlayer other : around.serverLevel().players()) {
            if (other == around || other.distanceToSqr(around) < SIGHT * SIGHT) {
                send(other, payload);
            }
        }
    }

    private SpellNet() {}
}
