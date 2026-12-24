package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** The client's side of {@code spellkit.Flight}: hops the player into the air once they may fly. */
public final class ClientFlight {
    private static int waiting;

    /** Take off, as soon as the server's grant arrives. */
    public static void takeOff() {
        waiting = 40;
    }

    /** Changed their mind before it did. */
    public static void stayDown() {
        waiting = 0;
    }

    static void tick(LocalPlayer player) {
        if (waiting <= 0) {
            return;
        }
        waiting--;
        if (player.mayFly() && !player.isPassenger()) {
            waiting = 0;
            if (!player.getAbilities().flying) {
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.setOnGround(false);
                Vec3 motion = player.getDeltaMovement();
                player.setDeltaMovement(motion.x, 0.36, motion.z);
            }
        }
    }

    private ClientFlight() {}
}
