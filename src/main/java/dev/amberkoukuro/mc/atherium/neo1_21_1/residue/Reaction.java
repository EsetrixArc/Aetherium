package dev.amberkoukuro.mc.atherium.neo1_21_1.residue;

import static dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residue.*;

/** Applying a second Residue consumes both. See Debuffs/Reactions.md. */
public enum Reaction {
    FRACTURE(BLAZE, FREEZE),
    OVERLOAD(BLAZE, CURRENT),
    CINDER_ROT(BLAZE, ENTROPY),
    BURNOUT(BLAZE, DEREFERENCE),
    SUPERCONDUCT(FREEZE, CURRENT),
    STILLNESS(FREEZE, ENTROPY),
    SUSPEND(FREEZE, DEREFERENCE),
    SHORT(CURRENT, ENTROPY),
    BROADCAST(CURRENT, DEREFERENCE),
    NULL(ENTROPY, DEREFERENCE);

    private final Residue first;
    private final Residue second;

    Reaction(Residue first, Residue second) {
        this.first = first;
        this.second = second;
    }

    public static Reaction of(Residue a, Residue b) {
        for (Reaction reaction : values()) {
            if ((reaction.first == a && reaction.second == b) || (reaction.first == b && reaction.second == a)) {
                return reaction;
            }
        }
        return null;
    }
}
