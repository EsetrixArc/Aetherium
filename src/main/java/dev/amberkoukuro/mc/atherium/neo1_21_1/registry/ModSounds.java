package dev.amberkoukuro.mc.atherium.neo1_21_1.registry;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, Atherium.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> BOLT_CAST = sound("bolt_cast");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOLT_HIT = sound("bolt_hit");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLINK = sound("blink");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHIELD_ON = sound("shield_on");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHIELD_OFF = sound("shield_off");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHIELD_HIT = sound("shield_hit");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIZZLE = sound("fizzle");

    public static final DeferredHolder<SoundEvent, SoundEvent> SWORD_SUMMON = sound("sword_summon");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORD_SWING = sound("sword_swing");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORD_HEAVY = sound("sword_heavy");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORD_HIT = sound("sword_hit");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORD_SHOT = sound("sword_shot");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARRAY_CAST = sound("array_cast");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEAVENFALL_CHARGE = sound("heavenfall_charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEAVENFALL_IMPACT = sound("heavenfall_impact");
    public static final DeferredHolder<SoundEvent, SoundEvent> MYRIAD_DOMAIN = sound("myriad_domain");
    public static final DeferredHolder<SoundEvent, SoundEvent> REALM_FORM = sound("realm_form");
    public static final DeferredHolder<SoundEvent, SoundEvent> REALM_STRIKE = sound("realm_strike");
    public static final DeferredHolder<SoundEvent, SoundEvent> REALM_GREAT = sound("realm_great");
    public static final DeferredHolder<SoundEvent, SoundEvent> REALM_INVERT = sound("realm_invert");
    public static final DeferredHolder<SoundEvent, SoundEvent> REALM_GATE = sound("realm_gate");
    public static final DeferredHolder<SoundEvent, SoundEvent> REALM_ASCEND = sound("realm_ascend");
    public static final DeferredHolder<SoundEvent, SoundEvent> REALM_COLLAPSE = sound("realm_collapse");
    public static final DeferredHolder<SoundEvent, SoundEvent> REALM_SHATTER = sound("realm_shatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> REALM_ZERO = sound("realm_zero");
    public static final DeferredHolder<SoundEvent, SoundEvent> STAR_CALL = sound("star_call");
    public static final DeferredHolder<SoundEvent, SoundEvent> STAR_FALL = sound("star_fall");
    public static final DeferredHolder<SoundEvent, SoundEvent> STAR_IMPACT = sound("star_impact");
    public static final DeferredHolder<SoundEvent, SoundEvent> STAR_FRAGMENT = sound("star_fragment");

    public static final DeferredHolder<SoundEvent, SoundEvent> RITE_BEGIN = sound("rite_begin");
    public static final DeferredHolder<SoundEvent, SoundEvent> RITE_PULSE = sound("rite_pulse");
    public static final DeferredHolder<SoundEvent, SoundEvent> RITE_WAVE = sound("rite_wave");
    public static final DeferredHolder<SoundEvent, SoundEvent> RITE_SUCCESS = sound("rite_success");
    public static final DeferredHolder<SoundEvent, SoundEvent> RITE_FAIL = sound("rite_fail");
    public static final DeferredHolder<SoundEvent, SoundEvent> STAGE_UP = sound("stage_up");

    public static final DeferredHolder<SoundEvent, SoundEvent> NEXUS_AMBIENT = sound("nexus_ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_THEME = sound("boss_theme");

    private ModSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Atherium.id(name)));
    }
}
