package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import java.util.Locale;

import static dev.amberkoukuro.mc.atherium.neo1_21_1.entity.CreatureType.Kind.*;

public enum CreatureType {
    AETHER_WISP(PASSIVE, 0.5F, 0.5F, 6, 0, 0x8FD0FF, 0xFFFFFF),
    MANA_MOTH(PASSIVE, 0.5F, 0.4F, 4, 0, 0x5A8CE0, 0xD8E8FF),
    MOSS_TORTOISE(PASSIVE, 1.2F, 0.9F, 30, 0, 0x5A7A3C, 0x3CAE72),
    STAR_JELLY(PASSIVE, 0.6F, 0.8F, 8, 0, 0x9FD8F0, 0x8A5CD8),
    WANDERING_SCHOLAR(NEUTRAL, 0.6F, 1.95F, 20, 3, 0x3A405C, 0xD8C8A8),
    GOLEM_GUARDIAN(NEUTRAL, 1.4F, 2.4F, 80, 10, 0x8A8F9C, 0x5A8CE0),
    CRYSTAL_STAG(NEUTRAL, 1.0F, 1.6F, 30, 5, 0xD8E8FF, 0x5A8CE0),
    FAMILIAR_STRAY(NEUTRAL, 0.6F, 0.7F, 10, 2, 0x54506A, 0xE0B94A),
    ENTROPY_HUSK(HOSTILE, 0.6F, 1.95F, 24, 5, 0x2A2240, 0x8A5CD8),
    SPELL_EATER(HOSTILE, 0.9F, 1.2F, 30, 6, 0x3A2440, 0xC22038),
    MIMIC_GRIMOIRE(HOSTILE, 0.8F, 0.6F, 18, 4, 0x6A3A2A, 0xE8DCC0),
    HOLLOW_CHOIR(HOSTILE, 0.8F, 1.8F, 26, 4, 0xC8CCD8, 0x20222C),
    RUNE_CRAWLER(HOSTILE, 0.9F, 0.5F, 16, 3, 0x4A4E62, 0x5A8CE0),
    MAGE_ECHO(HOSTILE, 0.6F, 1.95F, 28, 5, 0x8FB8E8, 0xFFFFFF),
    NIGHTMARE(HOSTILE, 0.8F, 1.2F, 14, 0, 0x1A0F2E, 0x3CF0D8),
    LEY_DEVOURER(FIELD_BOSS, 2.0F, 2.0F, 150, 10, 0x1F3A68, 0x8FD0FF),
    STORM_STAG(FIELD_BOSS, 1.6F, 2.4F, 160, 11, 0x34406A, 0xF0E060),
    BONE_CARAVAN(FIELD_BOSS, 2.2F, 1.8F, 180, 9, 0x6A5A4A, 0xE8DCC0),
    FAILED_APPRENTICE(MINI_BOSS, 0.7F, 2.1F, 90, 7, 0x5A2A6A, 0xD8C8A8),
    LIVING_LIBRARY(MINI_BOSS, 1.6F, 2.4F, 120, 8, 0x6A3A2A, 0xE8DCC0),
    RUNE_COLOSSUS(MINI_BOSS, 1.8F, 3.0F, 140, 12, 0x50566A, 0x8FD0FF),
    HOLLOW_KING(BOSS, 1.2F, 3.0F, 300, 12, 0x202028, 0xE8DCC0),
    ONE_BEYOND(BOSS, 2.0F, 2.4F, 460, 12, 0x6A5AC8, 0xF0E8FF),
    PALE_ARCHITECT(BOSS, 1.4F, 3.2F, 440, 11, 0xE8E8EC, 0x80828C),
    SLEEPER_BELOW(BOSS, 2.4F, 1.6F, 420, 10, 0x1E4A50, 0x9FD8F0),
    STARLESS_MOTHER(BOSS, 2.2F, 2.8F, 500, 11, 0x4A1E30, 0xC86A8A),
    ASTRAL_LEVIATHAN(BOSS, 4.6F, 4.2F, 1024, 14, 0x1A1238, 0x9FD8FF),
    ASTRAL_ORB(HOSTILE, 0.9F, 0.9F, 12, 0, 0x2A1A5A, 0xB8E8FF),
    ASTRAL_ANCHOR(PASSIVE, 1.4F, 3.0F, 200, 0, 0x3A2E6E, 0x8FE8FF),
    METEORITE(PASSIVE, 1.8F, 1.7F, 40, 0, 0x2A2440, 0x9A6CFF),
    COSMIC_TENDRIL(HOSTILE, 1.1F, 3.6F, 50, 0, 0x2C1A66, 0x9FD8FF),
    CELESTIAL_MARKER(HOSTILE, 1.0F, 2.2F, 40, 0, 0x4A3A9C, 0xFFF0B0),
    TITHE_KEEPER(PASSIVE, 0.9F, 2.5F, 100, 0, 0x3A2C4C, 0xF0C850),
    CAT(FAMILIAR, 0.6F, 0.7F, 10, 2, 0x26262E, 0x5AE0A0),
    RAVEN(FAMILIAR, 0.5F, 0.6F, 8, 1, 0x181820, 0x50566A),
    IMP(FAMILIAR, 0.5F, 0.9F, 12, 3, 0xA83028, 0xF0A040),
    SPORE_SPRITE(FAMILIAR, 0.4F, 0.5F, 8, 1, 0x7AC060, 0xE8DCC0),
    CLOCKWORK_OWL(FAMILIAR, 0.5F, 0.7F, 12, 2, 0xB08A40, 0x8FD0FF),
    VOID_THING(FAMILIAR, 0.4F, 0.4F, 10, 2, 0x141020, 0x8A5CD8);

    public final Kind kind;
    public final float width;
    public final float height;
    public final double health;
    public final double damage;
    public final int primary;
    public final int secondary;

    CreatureType(Kind kind, float width, float height, double health, double damage,
                 int primary, int secondary) {
        this.kind = kind;
        this.width = width;
        this.height = height;
        this.health = health;
        this.damage = damage;
        this.primary = primary;
        this.secondary = secondary;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public boolean hostile() {
        return kind == HOSTILE || kind == FIELD_BOSS || kind == MINI_BOSS || kind == BOSS;
    }

    public boolean flies() {
        return switch (this) {
            case AETHER_WISP, MANA_MOTH, STAR_JELLY, HOLLOW_CHOIR, ONE_BEYOND, NIGHTMARE, RAVEN, CLOCKWORK_OWL,
                 SPORE_SPRITE,
                 VOID_THING, ASTRAL_ORB -> true;
            default -> false;
        };
    }

    public boolean showsBossBar() {
        return kind == FIELD_BOSS || kind == MINI_BOSS || kind == BOSS;
    }

    public enum Kind {PASSIVE, NEUTRAL, HOSTILE, FIELD_BOSS, MINI_BOSS, BOSS, FAMILIAR}
}
