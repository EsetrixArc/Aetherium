package dev.amberkoukuro.mc.atherium.neo1_21_1.client.realm;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.AbilityBar;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ClientFlight;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ClientKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Cutscene;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.SpellClock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Xform;
import dev.amberkoukuro.mc.atherium.neo1_21_1.realm.RealmCombo;
import dev.amberkoukuro.mc.atherium.neo1_21_1.realm.Realms;
import dev.amberkoukuro.mc.atherium.neo1_21_1.realm.TwinAstrolabeItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/** The client half of Realm Collapse: everyone who holds the seam, the effects and the screen. */
public final class RealmClient extends ClientKit {
    public static final RealmClient KIT = new RealmClient();
    static final ResourceLocation SMOKE = Atherium.id("textures/effect/smoke.png");

    /** One player in the form. */
    private static final class Seamed {
        int form;
        float since, ascendedAt, leftAt;
    }

    private final Map<Integer, Seamed> seamed = new HashMap<>();

    private RealmClient() {
        super(Realms.KIT);
    }

    // --- what the server says -------------------------------------------------

    @Override
    public void cue(Cue cue) {
        int caster = cue.caster();
        float start = SpellClock.now() - cue.age();
        switch (cue.name()) {
            case Realms.FORM_CUE -> form(cue);
            case Realms.MOVE_CUE -> effects.add(new MoveVisual(cue, start));
            case Realms.INVERSION_CUE -> effects.put("inversion", caster, new SkillVisuals.Inversion(cue, start));
            case Realms.GATE_CUE -> effects.put("gate", caster, new SkillVisuals.Gate(cue, start));
            case Realms.BEAM_CUE -> {
                SkillVisuals.Gate gate = effects.get("gate", caster);
                if (gate != null) {
                    gate.fire(cue.point(0), SpellClock.now());
                }
            }
            case Realms.ASCEND_CUE -> {
                effects.put("ascend", caster, new SkillVisuals.Ascend(cue, start));
                Cutscene.play(cue, RealmScenes.ascend(cue), Realms.ASCENSION_CAST);
            }
            case Realms.COLLAPSE_CUE -> {
                effects.put("collapse", caster, new CollapseVisual(cue, start));
                holds.put(caster, new Hold(start, Realms.COLLAPSE_LENGTH - 30));
                Cutscene.play(cue, RealmScenes.collapse(cue), Realms.COLLAPSE_LENGTH);
            }
            case Realms.ZERO_CUE -> {
                effects.put("zero", caster, new ZeroHourVisual(cue, start));
                holds.put(caster, new Hold(start, Realms.ZERO_LENGTH - 30));
                Cutscene.play(cue, RealmScenes.zeroHour(cue), Realms.ZERO_LENGTH);
            }
            case Realms.END_CUE -> {
                holds.remove(caster);
                for (String name : new String[] {"inversion", "gate", "ascend", "collapse", "zero"}) {
                    effects.put(name, caster, new Done());
                }
            }
            default -> {}
        }
    }

    /** Takes the place of an effect to be rid of it. */
    private static final class Done implements dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Effect {
        @Override
        public boolean finished(float time) {
            return true;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {}
    }

    /** An ultimate under way: the caster stands in majesty and cannot move. */
    private record Hold(float start, float length) {}

    private final Map<Integer, Hold> holds = new HashMap<>();

    private void form(Cue cue) {
        Seamed s = seamed.computeIfAbsent(cue.caster(), id -> new Seamed());
        float now = SpellClock.now();
        boolean taken = s.form == Realms.NONE && cue.value() != Realms.NONE;
        if (taken) {
            s.since = now - cue.age();
        }
        if (cue.value() == Realms.ASCENDED && s.form != Realms.ASCENDED) {
            // The wings wait for the burst, unless this player only just came into sight.
            s.ascendedAt = cue.age() > Realms.ASCENSION_CAST ? now - 100 : now + Realms.ASCENSION_BURST;
        }
        if (cue.value() == Realms.NONE && s.form != Realms.NONE) {
            s.leftAt = now;
        }
        s.form = cue.value();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && cue.caster() == player.getId()) {
            if (taken) {
                ClientFlight.takeOff();
            } else if (cue.value() == Realms.NONE) {
                ClientFlight.stayDown();
            }
        }
    }

    // --- controls ---------------------------------------------------------------

    private static boolean holdsAstrolabe(LocalPlayer player) {
        return player.getMainHandItem().getItem() instanceof TwinAstrolabeItem;
    }

    private boolean formed(int entity) {
        Seamed s = seamed.get(entity);
        return s != null && s.form != Realms.NONE;
    }

    @Override
    public boolean commanding(LocalPlayer player) {
        return formed(player.getId()) && holdsAstrolabe(player);
    }

    @Override
    public void refused(LocalPlayer player) {
        if (holdsAstrolabe(player)) {
            player.displayClientMessage(Component.translatable("hud.atherium.realm.draw"), true);
        }
    }

    @Override
    public boolean rooted(LocalPlayer player) {
        Hold hold = holds.get(player.getId());
        return hold != null && SpellClock.now() - hold.start < hold.length;
    }

    @Override
    public boolean showsBar(LocalPlayer player) {
        return formed(player.getId());
    }

    @Override
    public void hud(GuiGraphics graphics, float partial) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        if (!formed(player.getId())) {
            if (holdsAstrolabe(player)) {
                graphics.drawCenteredString(mc.font, Component.translatable("hud.atherium.realm.draw"), width / 2,
                        height - 62, 0xFFE6B0);
            }
            return;
        }
        float passed = sinceStatus(partial);
        float ascended = status(0) - passed;
        if (ascended > 0) {
            Component text = Component.translatable("hud.atherium.realm.ascended", (int) Math.ceil(ascended / 20));
            graphics.drawString(mc.font, text, AbilityBar.left(graphics) - 1, AbilityBar.top(graphics) - 11, 0xFFD27A);
        }
        if (status(2) - passed > 0 && holdsAstrolabe(player)) {
            int combo = status(1);
            Component next = Component.translatable("hud.atherium.realm.tap", move(combo, RealmCombo.Press.TAP))
                    .append("   ")
                    .append(Component.translatable("hud.atherium.realm.hold", move(combo, RealmCombo.Press.HOLD)));
            graphics.drawCenteredString(mc.font, next, width / 2, height - 72, 0xFFE6B0);
        }
    }

    private static Component move(int combo, RealmCombo.Press press) {
        return Component.translatable("move.atherium.realm."
                + RealmCombo.next(combo, press).move().name().toLowerCase(java.util.Locale.ROOT));
    }

    // --- the form ------------------------------------------------------------------

    @Override
    public void tick(Minecraft mc) {
        float now = SpellClock.now();
        for (Iterator<Seamed> it = seamed.values().iterator(); it.hasNext();) {
            Seamed s = it.next();
            if (s.form == Realms.NONE && now - s.leftAt > 20) {
                it.remove();
            }
        }
        holds.values().removeIf(hold -> now - hold.start > hold.length);
    }

    @Override
    public void clear() {
        seamed.clear();
        holds.clear();
    }

    @Override
    public void draw(Canvas canvas, float time, float partial) {
        Minecraft mc = Minecraft.getInstance();
        seamed.forEach((id, s) -> {
            if (!(mc.level.getEntity(id) instanceof Player player) || player.isSpectator()
                    || player.isInvisible() && player != mc.player) {
                return;
            }
            float grown = s.form == Realms.NONE ? 1 - (time - s.leftAt) / 12 : Xform.ramp(time - s.since, 0, 16);
            float wings = s.form == Realms.ASCENDED ? Xform.ramp(time - s.ascendedAt, 0, 12) : 0;
            Hold hold = holds.get(id);
            float majesty = 1;
            if (hold != null) {
                float age = time - hold.start;
                majesty += 0.8F * Xform.ramp(age, 4, 40) * (1 - Xform.ramp(age, hold.length - 20, hold.length));
            }
            boolean own = player == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
            // Seen from behind, your own halo is what you have to aim through.
            boolean inTheWay = player == mc.player && !Cutscene.filming()
                    && mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK;
            FormArt.draw(canvas, player, time, partial, grown, wings, own, majesty, inTheWay ? 0.4F : 1);
        });
    }
}
