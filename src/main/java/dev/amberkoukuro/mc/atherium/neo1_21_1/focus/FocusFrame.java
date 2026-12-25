package dev.amberkoukuro.mc.atherium.neo1_21_1.focus;

import net.minecraft.network.chat.Component;

import java.util.Locale;

public enum FocusFrame {
    PRONGS(Kind.WAND),
    WINGED(Kind.STAFF), CROOK(Kind.STAFF), RINGED(Kind.STAFF), BLACK_FORK(Kind.STAFF),
    ENTWINED(Kind.STAFF), TWIN(Kind.STAFF),
    SKULL(Kind.SCEPTRE), CAGED_HEART(Kind.SCEPTRE), REAPER(Kind.SCEPTRE), BLOOD_MOON(Kind.SCEPTRE),
    WATCHER(Kind.SCEPTRE);

    public final Kind kind;

    FocusFrame(Kind kind) {
        this.kind = kind;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("frame.atherium." + id());
    }

    public enum Kind {WAND, STAFF, SCEPTRE}
}
