package dev.amberkoukuro.mc.atherium.neo1_21_1.spell;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.School;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Stage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.Locale;

import static dev.amberkoukuro.mc.atherium.neo1_21_1.magic.School.*;

public enum Spell {
    ARCANE_BOLT(ARCANA, 10, 10, SpellEffects::arcaneBolt),
    BLINK(ARCANA, 20, 30, SpellEffects::blink),
    MANA_SHIELD(ARCANA, 5, 10, SpellEffects::manaShield),
    TELEKINESIS(ARCANA, 8, 10, SpellEffects::telekinesis),
    COUNTERSPELL(ARCANA, 15, 100, SpellEffects::counterspell),
    FIRE_LASH(ELEMENTALISM, 14, 20, SpellEffects::fireLash),
    FROST_BURST(ELEMENTALISM, 18, 60, SpellEffects::frostBurst),
    ICE_BRIDGE(ELEMENTALISM, 15, 40, GrantedEffects::iceBridge),
    STONE_PILLAR(ELEMENTALISM, 15, 40, GrantedEffects::stonePillar),
    CHAIN_LIGHTNING(ELEMENTALISM, 22, 60, GrantedEffects::chainLightning),
    ROOT_SNARE(VERDANCY, 15, 60, SpellEffects::rootSnare),
    OVERGROWTH(VERDANCY, 20, 40, SpellEffects::overgrowth),
    BLOOM_HEAL(VERDANCY, 25, 100, SpellEffects::bloomHeal),
    SPORE_CLOUD(VERDANCY, 18, 80, GrantedEffects::sporeCloud),
    VINE_SWING(VERDANCY, 10, 20, GrantedEffects::vineSwing),
    LIFEDRAIN(NECROMANCY, 16, 40, SpellEffects::lifedrain),
    RAISE_DEAD(NECROMANCY, 30, 200, GrantedEffects::raiseDead),
    SPECTRAL_STEP(NECROMANCY, 20, 100, SpellEffects::spectralStep),
    SPEAK_WITH_DEAD(NECROMANCY, 10, 100, null),
    HASTE(CHRONOMANCY, 12, 200, SpellEffects::haste),
    STASIS_BUBBLE(CHRONOMANCY, 30, 300, GrantedEffects::stasisBubble),
    REWIND(CHRONOMANCY, 35, 400, GrantedEffects::rewind),
    TIME_ECHO(CHRONOMANCY, 25, 300, null),
    GRAVITY_WELL(ASTRAL, 25, 100, SpellEffects::gravityWell),
    WEIGHTLESSNESS(ASTRAL, 15, 100, SpellEffects::weightlessness),
    METEOR(ASTRAL, 45, 200, GrantedEffects::meteor),
    ASTRAL_PROJECTION(ASTRAL, 30, 400, null),
    INVISIBILITY(ILLUSION, 25, 300, SpellEffects::invisibility),
    DECOY(ILLUSION, 20, 200, GrantedEffects::decoy),
    FALSE_SOUND(ILLUSION, 5, 40, SpellEffects::falseSound),
    PHANTOM_BRIDGE(ILLUSION, 20, 100, GrantedEffects::phantomBridge),
    REPAIR(THAUMATURGY, 20, 100, SpellEffects::repair),
    ANIMATE_TOOL(THAUMATURGY, 30, 200, null),
    LINK_CHESTS(THAUMATURGY, 10, 20, null),
    WARD_AREA(THAUMATURGY, 30, 200, GrantedEffects::wardArea),
    TENTACLE_GRASP(OCCULT, 25, 100, SpellEffects::tentacleGrasp),
    VOID_DOOR(OCCULT, 40, 400, GrantedEffects::voidDoor),
    SIGHT_BEYOND(OCCULT, 15, 200, SpellEffects::sightBeyond),
    BORROWED_FORM(OCCULT, 35, 600, null),
    LIGHT_ORB(ARCANA, 5, 20, SpellEffects::lightOrb),
    FEATHER_FALL(ASTRAL, 8, 100, SpellEffects::featherFall),
    WATER_BREATHING(ELEMENTALISM, 10, 200, SpellEffects::waterBreathing),
    FETCH_ITEM(ARCANA, 6, 20, SpellEffects::fetchItem),
    MARK_AND_RECALL(ARCANA, 30, 100, SpellEffects::markAndRecall),
    SUMMON_RAIN(ELEMENTALISM, 60, 1200, SpellEffects::summonRain),
    MEND_TOOL(THAUMATURGY, 15, 100, SpellEffects::repair),
    SMELT_IN_HAND(ELEMENTALISM, 12, 20, SpellEffects::smeltInHand),
    ORE_WHISPER(THAUMATURGY, 10, 100, GrantedEffects::oreWhisper),
    POCKET_CRAFTING(THAUMATURGY, 5, 20, GrantedEffects::pocketCrafting),
    SORT_CHEST(THAUMATURGY, 5, 20, GrantedEffects::sortChest);

    public final School school;
    final SpellEffects.Effect effect;
    private final float baseCost;
    private final int baseCooldown;

    Spell(School school, float cost, int cooldown, SpellEffects.Effect effect) {
        this.school = school;
        this.baseCost = cost;
        this.baseCooldown = cooldown;
        this.effect = effect;
    }

    public static Spell byId(String id) {
        for (Spell spell : values()) {
            if (spell.id().equals(id)) {
                return spell;
            }
        }
        return null;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Stage stage() {
        return baseCost >= 30 ? Stage.MASTERY : baseCost >= 25 ? Stage.PRACTICE : Stage.STUDY;
    }

    public boolean granted() {
        return switch (this) {
            case RAISE_DEAD, DECOY, REWIND, VOID_DOOR, SPORE_CLOUD, CHAIN_LIGHTNING, WARD_AREA -> true;
            default -> false;
        };
    }

    public boolean implemented() {
        return effect != null;
    }

    public float cost() {
        return switch (this) {
            case ARCANE_BOLT -> Config.BOLT_COST.get().floatValue();
            case BLINK -> Config.BLINK_COST.get().floatValue();
            case MANA_SHIELD -> Config.SHIELD_COST.get().floatValue();
            default -> baseCost;
        };
    }

    public int cooldownTicks() {
        return switch (this) {
            case ARCANE_BOLT -> Config.BOLT_COOLDOWN.get();
            case BLINK -> Config.BLINK_COOLDOWN.get();
            case MANA_SHIELD -> Config.SHIELD_COOLDOWN.get();
            default -> baseCooldown;
        };
    }

    public Component displayName() {
        return Component.translatable("spell.atherium." + id());
    }

    public ResourceLocation icon() {
        return Atherium.id("textures/gui/spell/" + id() + ".png");
    }
}
