package dev.amberkoukuro.mc.atherium.neo1_21_1.client.ritual;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ClientKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.SpellClock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.ritual.Kind;
import dev.amberkoukuro.mc.atherium.neo1_21_1.ritual.RiteKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.ritual.Tier;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.core.BlockPos;

public final class RiteClient extends ClientKit {
    public static final RiteClient KIT = new RiteClient();

    private RiteClient() {
        super(RiteKit.KIT);
    }

    @Override
    public void cue(Cue cue) {
        int owner = BlockPos.containing(cue.origin()).hashCode();
        if (cue.name().equals(RiteKit.GHOST)) {
            effects.put("ghost", 0, new GhostVisual(cue));
            return;
        }
        if (cue.name().equals(RiteKit.WARD)) {
            WardVisual ward = effects.get("ward", owner);
            if (ward == null || ward.finished(SpellClock.now())) {
                effects.put("ward", owner, new WardVisual(cue));
            } else {
                ward.hear();
            }
            return;
        }
        RiteVisual rite = effects.get("rite", owner);
        if (rite == null || rite.ended()) {
            int tint = cue.entity(2);
            Kind kind = Kind.values()[cue.entity(1)];
            rite = new RiteVisual(cue.origin(), Tier.values()[cue.entity(0)], kind,
                    tint >= 0 ? tint : kind.color, cue.age(), cue.duration());
            effects.put("rite", owner, rite);
            effects.put("ghost", 0, GhostVisual.NONE);
        }
        rite.hear(cue);
        if (!cue.name().equals(RiteKit.STATE)) {
            rite.end(cue.name().equals(RiteKit.SUCCESS));
        }
    }
}
