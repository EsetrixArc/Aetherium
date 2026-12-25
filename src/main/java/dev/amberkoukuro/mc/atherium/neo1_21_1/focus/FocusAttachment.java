package dev.amberkoukuro.mc.atherium.neo1_21_1.focus;

import net.minecraft.network.chat.Component;

import java.util.Locale;

public enum FocusAttachment {
    NONE, WINGS, RUNE_HALO, CLOTH_WRAPS, SIDE_BLADE, LANTERN,
    CHAINED_SKULL, THORN_VINES, BLOOD_VIAL, TORN_BANNER;

    public boolean forSceptre() {
        return ordinal() >= CHAINED_SKULL.ordinal();
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("attachment.atherium." + id());
    }
}
