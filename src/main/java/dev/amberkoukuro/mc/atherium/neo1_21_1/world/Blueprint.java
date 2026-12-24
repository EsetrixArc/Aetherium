package dev.amberkoukuro.mc.atherium.neo1_21_1.world;

/**
 * A structure described in its own coordinates, so that one drawing serves both the command and world
 * generation.
 */
public interface Blueprint {
    String id();

    String title();

    /** How far the footprint reaches to either side of the entrance. */
    int halfWidth();

    /** How far it runs back from the entrance. */
    int depth();

    int height();

    /** How far it digs below the ground. */
    default int below() {
        return 8;
    }

    /** Buried designs leave the surface alone and carve their own rooms. */
    default boolean buried() {
        return false;
    }

    void draw(Builder b);

    static Blueprint byId(String id) {
        for (Blueprint design : HollowStructures.values()) {
            if (design.id().equals(id)) {
                return design;
            }
        }
        for (Blueprint design : Ruins.values()) {
            if (design.id().equals(id)) {
                return design;
            }
        }
        return null;
    }
}
