package dev.amberkoukuro.mc.atherium.neo1_21_1.divine;

import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Stage;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

public enum Relic {
    NINEFOLD("ninefold_blade", Stage.MASTERY, 0xD8E4FF, 15, 400, 0),
    ASTROLABE("twin_astrolabe", Stage.BEYOND, 0xFFD27A, 25, 600, 4800),
    STAR("starfall_staff", Stage.BEYOND, 0xFF8A30, 30, 900, 6000),
    LENS("overlap_lens", Stage.MASTERY, 0xC080FF, 20, 800, 3600),
    SCEPTER("chronos_scepter", Stage.BEYOND, 0x8FE8DC, 20, 900, 2400),
    CENSER("abyssal_censer", Stage.MASTERY, 0x9060E0, 20, 600, 4800),
    HOUR("thirteenth_hour", Stage.BEYOND, 0xE8B860, 15, 600, 6000),
    GLASS("hall_of_glass", Stage.BEYOND, 0xD0ECFF, 20, 500, 2400),
    SEXTANT("star_cartographer", Stage.BEYOND, 0xFFE9A0, 10, 120, 4800),
    DECK("fools_deck", Stage.BEYOND, 0xF0607C, 20, 400, 3600);

    public final String item;
    public final Stage stage;
    public final int colour;
    public final float mana;
    public final int miracleRest, defianceRest;

    Relic(String item, Stage stage, int colour, float mana, int miracleRest, int defianceRest) {
        this.item = item;
        this.stage = stage;
        this.colour = colour;
        this.mana = mana;
        this.miracleRest = miracleRest;
        this.defianceRest = defianceRest;
    }

    public static Relic of(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        for (Relic relic : values()) {
            if (stack.is(ModItems.stack(relic.item).getItem())) {
                return relic;
            }
        }
        return null;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Gift miracle() {
        return Gift.ALL.get(ordinal() * 2);
    }

    public Gift defiance() {
        return Gift.ALL.get(ordinal() * 2 + 1);
    }
}
