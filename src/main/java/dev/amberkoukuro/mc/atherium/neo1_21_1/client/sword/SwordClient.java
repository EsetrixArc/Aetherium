package dev.amberkoukuro.mc.atherium.neo1_21_1.client.sword;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.AbilityBar;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Body;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ClientFlight;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ClientKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Cutscene;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.MeshItemRenderer;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.SpellClock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Xform;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.Combo;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.NinefoldBladeItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.SwordStrike;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.Swords;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** The client half of the Ninefold Blade: every blade in sight, its effects and its bit of the screen. */
public final class SwordClient extends ClientKit {
    public static final SwordClient KIT = new SwordClient();

    private final Map<Integer, Wielder> wielders = new HashMap<>();

    private SwordClient() {
        super(Swords.KIT);
    }

    /** The blade in hand is the same sword as the nine in the air. */
    public static BlockEntityWithoutLevelRenderer bladeRenderer() {
        return new MeshItemRenderer(SwordMesh.MESH, 1.3F, 0.36F);
    }

    // --- what the server says -------------------------------------------------

    @Override
    public void cue(Cue cue) {
        int caster = cue.caster();
        float start = SpellClock.now() - cue.age();
        switch (cue.name()) {
            case Swords.POSE_CUE -> pose(cue);
            case Swords.STRIKE_CUE -> strike(cue);
            case Swords.ARRAY_CUE -> {
                ArrayVisual array = effects.get("array", caster);
                if (cue.value() == Swords.BEGIN) {
                    effects.put("array", caster, new ArrayVisual(caster, cue.origin(), start, hovering(caster)));
                } else if (array != null) {
                    array.recall(SpellClock.now());
                }
            }
            case Swords.DOMAIN_CUE -> {
                DomainVisual domain = effects.get("domain", caster);
                if (cue.value() == Swords.BEGIN) {
                    effects.put("domain", caster, new DomainVisual(caster, cue.origin(), start));
                } else if (domain != null) {
                    domain.recall(SpellClock.now());
                }
            }
            case Swords.HEAVENFALL_SCENE -> {
                effects.put("fall", caster, new HeavenfallVisual(cue, start, hovering(caster)));
                Cutscene.play(cue, SwordScenes.heavenfall(cue), Swords.FALL_LENGTH);
            }
            case Swords.DOMAIN_SCENE -> Cutscene.play(cue, SwordScenes.domain(cue), Swords.DOMAIN_INTRO + 6);
            default -> {}
        }
    }

    private void pose(Cue cue) {
        Wielder w = wielders.computeIfAbsent(cue.caster(), id -> new Wielder());
        boolean drawn = w.pose == Swords.NONE && cue.value() == Swords.HOVER && cue.age() == 0;
        w.change((byte) cue.value(), SpellClock.now() - cue.age());
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && cue.caster() == player.getId()) {
            if (drawn) {
                ClientFlight.takeOff();
            } else {
                ClientFlight.stayDown();
            }
        }
    }

    private void strike(Cue cue) {
        if (cue.value() < 0 || cue.value() >= SwordStrike.values().length) {
            return;
        }
        // A shot with nothing to chase just joins those waiting at the array's rim.
        if (cue.value() == SwordStrike.SHOT.ordinal() && cue.entity(0) < 0) {
            ArrayVisual array = effects.get("array", cue.caster());
            if (array != null) {
                array.park(cue.origin(), SpellClock.now());
            }
            return;
        }
        effects.add(new StrikeVisual(cue, SpellClock.now()));
    }

    // --- controls ---------------------------------------------------------------

    private static boolean holds(LocalPlayer player) {
        return player.getMainHandItem().getItem() instanceof NinefoldBladeItem;
    }

    boolean drawn(int entity) {
        Wielder w = wielders.get(entity);
        return w != null && w.pose != Swords.NONE;
    }

    @Override
    public boolean commanding(LocalPlayer player) {
        return drawn(player.getId()) && holds(player);
    }

    @Override
    public void refused(LocalPlayer player) {
        if (holds(player)) {
            player.displayClientMessage(Component.translatable("hud.atherium.blade.draw"), true);
        }
    }

    @Override
    public boolean rooted(LocalPlayer player) {
        ArrayVisual array = effects.get("array", player.getId());
        HeavenfallVisual fall = effects.get("fall", player.getId());
        DomainVisual domain = effects.get("domain", player.getId());
        return array != null && SpellClock.now() - array.start < Swords.ARRAY_CAST
                || fall != null && SpellClock.now() - fall.start < Swords.FALL_LENGTH
                || domain != null && SpellClock.now() - domain.start < Swords.DOMAIN_INTRO;
    }

    @Override
    public boolean showsBar(LocalPlayer player) {
        return drawn(player.getId());
    }

    @Override
    public void hud(GuiGraphics graphics, float partial) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        if (!drawn(player.getId())) {
            if (holds(player)) {
                graphics.drawCenteredString(mc.font, Component.translatable("hud.atherium.blade.draw"), width / 2,
                        height - 62, 0xC8E4FF);
            }
            return;
        }
        float passed = sinceStatus(partial);
        float dance = status(0) - passed;
        if (dance > 0) {
            Component text = Component.translatable("hud.atherium.blade.dance", (int) Math.ceil(dance / 20));
            graphics.drawString(mc.font, text, AbilityBar.left(graphics) - 1, AbilityBar.top(graphics) - 11, 0x9FD8FF);
        }
        int combo = status(1);
        if (status(2) - passed > 0 && holds(player)) {
            Component next = Component.translatable("hud.atherium.blade.tap", move(combo, Combo.Press.TAP))
                    .append("   ")
                    .append(Component.translatable("hud.atherium.blade.hold", move(combo, Combo.Press.HOLD)));
            graphics.drawCenteredString(mc.font, next, width / 2, height - 72, 0xC8E4FF);
        }
    }

    private static Component move(int combo, Combo.Press press) {
        return Component.translatable("move.atherium." + Combo.next(combo, press).move().name().toLowerCase());
    }

    // --- the swords at rest -----------------------------------------------------

    /** Where a player's eight swords are at this moment, to start something from. */
    private Xform[] hovering(int owner) {
        Xform[] from = new Xform[8];
        ClientLevel level = Minecraft.getInstance().level;
        if (drawn(owner) && level != null && level.getEntity(owner) instanceof Player player) {
            for (int i = 0; i < 8; i++) {
                from[i] = Poses.current(player, wielders.get(owner), i + 1, SpellClock.now(), 1);
            }
        }
        return from;
    }

    StrikeVisual.Home home(int owner, float time, float partial) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(owner) instanceof Player player)) {
            return null;
        }
        Wielder w = wielders.getOrDefault(owner, new Wielder());
        byte pose = w.pose == Swords.NONE ? Swords.HOVER : w.pose;
        Body body = Body.of(player, partial);
        return new StrikeVisual.Home() {
            @Override
            public Xform slot(int i) {
                return Poses.slot(body, w, pose, i, time, partial);
            }

            @Override
            public Xform wing(int i) {
                return Poses.slot(body, w, Swords.WINGS, i, time, partial);
            }

            @Override
            public Body body() {
                return body;
            }
        };
    }

    @Override
    public void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        boolean running = level.tickRateManager().runsNormally();
        for (Iterator<Map.Entry<Integer, Wielder>> it = wielders.entrySet().iterator(); it.hasNext();) {
            var entry = it.next();
            Wielder w = entry.getValue();
            if (w.pose == Swords.NONE && SpellClock.now() - w.since > 40) {
                it.remove();
                continue;
            }
            if (!(level.getEntity(entry.getKey()) instanceof Player player)) {
                continue;
            }
            Vec3 moved = new Vec3(player.getX() - player.xo, player.getY() - player.yo, player.getZ() - player.zo);
            if (running) {
                w.dragOld = w.drag;
                w.drag = w.drag.lerp(moved.lengthSqr() > 9 ? Vec3.ZERO : moved, 0.3);
                w.airOld = w.air;
                w.air += ((player.onGround() ? 0 : 1) - w.air) * 0.3F;
            }
            // Standing on a sword, not treading air.
            if (w.pose != Swords.NONE && !player.onGround()) {
                player.walkAnimation.setSpeed(0);
            }
        }
    }

    @Override
    public void clear() {
        wielders.clear();
    }

    @Override
    public void draw(Canvas canvas, float time, float partial) {
        Minecraft mc = Minecraft.getInstance();
        wielders.forEach((id, w) -> {
            if (mc.level.getEntity(id) instanceof Player player && !player.isSpectator()
                    && (!player.isInvisible() || player == mc.player)) {
                swords(canvas, player, w, time, partial);
            }
        });
    }

    private void swords(Canvas canvas, Player player, Wielder w, float time, float partial) {
        boolean leaving = w.pose == Swords.NONE;
        if (leaving && time - w.since > 20) {
            return;
        }
        // While something else is flying them, the hovering copies stay out of sight.
        ArrayVisual array = effects.get("array", player.getId());
        boolean away = effects.get("fall", player.getId()) != null
                || array != null && (array.recalling() || time - array.start < 40);
        for (int i = 0; i <= 8; i++) {
            if (i > 0 && away) {
                continue;
            }
            int slot = i;
            if (w.pose != Swords.WINGS && effects.all(StrikeVisual.class)
                    .anyMatch(s -> s.owner == player.getId() && s.borrows(slot, time))) {
                continue;
            }
            Xform x = Poses.current(player, w, i, time, partial);
            SwordMesh.draw(canvas, x, 0.85F);
            if (w.pose == Swords.WINGS && i > 0 && i % 4 != 0 && !away) {
                // A faint membrane of light from the back to each feather.
                Vec3 root = Body.of(player, partial).point(0, 1.3, -0.32);
                float alpha = 0.28F * Xform.ramp(time - w.since, 4, 16);
                canvas.beam(root, x.at(0.25F), 0.75F, Canvas.colour(Canvas.ICE, alpha * 0.8F));
                if (i == 1) {
                    canvas.sprite(root, 0.6F, Canvas.colour(Canvas.ICE, alpha));
                }
            }
        }
    }
}
