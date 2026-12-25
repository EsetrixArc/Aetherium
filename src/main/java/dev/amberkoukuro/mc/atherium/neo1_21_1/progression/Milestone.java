package dev.amberkoukuro.mc.atherium.neo1_21_1.progression;

import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Stage.*;

public enum Milestone {
    TORN_PAGE(AWAKENING), FIRST_FOCUS(AWAKENING), FIRST_CAST(AWAKENING),
    DECIPHER(STUDY), CRYSTAL(STUDY), CHALK(STUDY), FIRST_RITE(STUDY),
    ATTUNE(PRACTICE), STAFF(PRACTICE), TEN_SPELLS(PRACTICE), APPRENTICE(PRACTICE),
    PRACTISED(MASTERY), COMPANION(MASTERY), SECOND_PATH(MASTERY), FIELD_HUNT(MASTERY), HOLLOW_KING(MASTERY),
    GRAND_ARCANA(BEYOND), GRAND_RITE(BEYOND), SLEEPER_BELOW(BEYOND), ONE_BEYOND(BEYOND), PALE_ARCHITECT(BEYOND),
    STARLESS_MOTHER(BEYOND);

    public final Stage stage;

    Milestone(Stage stage) {
        this.stage = stage;
    }

    public static List<Milestone> of(Stage stage) {
        return Arrays.stream(values()).filter(m -> m.stage == stage).toList();
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component title() {
        return Component.translatable("milestone.atherium." + id());
    }
}
