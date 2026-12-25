package dev.amberkoukuro.mc.atherium.neo1_21_1.ritual;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellNet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class RiteKit extends SpellKit {
    public static final RiteKit KIT = new RiteKit();

    public static final String STATE = "state", SUCCESS = "success", FAIL = "fail";
    public static final String GHOST = "ghost";
    public static final String WARD = "ward";

    private RiteKit() {
        super("rite");
    }

    void near(ServerPlayer caster, Vec3 at, Cue.Builder cue) {
        for (ServerPlayer viewer : caster.serverLevel().players()) {
            if (viewer == caster || viewer.position().distanceTo(at) < SpellNet.SIGHT) {
                send(viewer, caster, cue);
            }
        }
    }

    @Override
    public void reset() {
        Rites.reset();
    }
}
