package dev.amberkoukuro.mc.atherium.neo1_21_1.network;

import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.ritual.Rites;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Casting;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellNet;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class Network {
    private Network() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("4");
        registrar.playToClient(ManaSyncPayload.TYPE, ManaSyncPayload.STREAM_CODEC,
                (payload, context) -> ClientMana.accept(payload));
        registrar.playToClient(MagicSyncPayload.TYPE, MagicSyncPayload.STREAM_CODEC,
                (payload, context) -> ClientMagic.accept(payload));
        registrar.playToServer(SelectSpellPayload.TYPE, SelectSpellPayload.STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                Magic.select(player, payload.spell());
            }
        });
        registrar.playToServer(OvercastPayload.TYPE, OvercastPayload.STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                Casting.setOvercasting(player, payload.held());
            }
        });
        registrar.playToServer(ShowCirclePayload.TYPE, ShowCirclePayload.STREAM_CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player && player.isAlive()) {
                Rites.showCircle(player, payload.ritual());
            }
        });
        SpellNet.register(registrar);
    }
}
