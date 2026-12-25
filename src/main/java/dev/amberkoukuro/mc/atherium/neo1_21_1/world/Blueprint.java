package dev.amberkoukuro.mc.atherium.neo1_21_1.world;

public interface Blueprint {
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

    String id();

    String title();

    int halfWidth();

    int depth();

    int height();

    default int below() {
        return 8;
    }

    default boolean buried() {
        return false;
    }

    void draw(Builder b);
}
