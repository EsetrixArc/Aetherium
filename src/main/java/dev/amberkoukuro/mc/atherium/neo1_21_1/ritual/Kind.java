package dev.amberkoukuro.mc.atherium.neo1_21_1.ritual;

public enum Kind {
    CLEAR_WEATHER(0xFFD27A), STORM(0x6F8CE0), SANCTIFY(0xFFF2B0), FORGET(0xC8D0E0), BLOOM(0x62D27A),
    ITEM(0x7FE0D0), ATTUNE(0xB89CFF), FAMILIAR(0x8FD0FF), SUMMON(0xD8405A), METEOR(0xFF8A3C),
    DAWN(0xFFB858), DUSK(0x6C78E8), WARD(0x90F0DC), RECALL(0x70C0FF), DREAM(0xD0F0A0), SKYROCK(0xA8E870),
    BARGAIN(0xF0C850), VIGIL(0xC8D8FF);

    public final int color;

    Kind(int color) {
        this.color = color;
    }

    public static Kind of(Ritual ritual) {
        return switch (ritual.kind()) {
            case "clear_weather" -> CLEAR_WEATHER;
            case "storm" -> STORM;
            case "sanctify" -> SANCTIFY;
            case "forget" -> FORGET;
            case "bloom" -> BLOOM;
            case "attune" -> ATTUNE;
            case "familiar" -> FAMILIAR;
            case "summon" -> SUMMON;
            case "meteor" -> METEOR;
            case "time" -> ritual.argument().equals("day") ? DAWN : DUSK;
            case "ward" -> WARD;
            case "recall" -> RECALL;
            case "dream" -> DREAM;
            case "skyrock" -> SKYROCK;
            case "bargain" -> BARGAIN;
            case "vigil" -> VIGIL;
            default -> ITEM;
        };
    }
}
