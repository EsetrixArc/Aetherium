package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ui.Rpg;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.FormKit;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

public abstract class FormClient extends ClientKit {
    protected final Map<Integer, Holder> holders = new HashMap<>();
    private final Map<Integer, Float> rootedUntil = new HashMap<>();
    private final FormKit<?> form;
    private final int colour;

    protected FormClient(FormKit<?> form, int colour) {
        super(form);
        this.form = form;
        this.colour = colour;
    }

    protected void scene(Cue cue) {
    }

    protected void ended(int caster) {
    }

    protected void drawForm(Canvas canvas, Player player, Holder holder, float time, float partial, float grown,
                            boolean own, boolean inTheWay) {
    }

    protected void formHud(GuiGraphics graphics, LocalPlayer player, float partial) {
    }

    protected void formTick(Minecraft mc) {
    }

    protected void forget() {
    }

    public final boolean formed(int entity) {
        Holder h = holders.get(entity);
        return h != null && h.formed;
    }

    protected final boolean holds(Player player) {
        return form.isItem(player.getMainHandItem());
    }

    protected final void root(int caster, float ticks) {
        rootedUntil.put(caster, SpellClock.now() + ticks);
    }

    protected final String kitName() {
        return form.id().getPath();
    }

    @Override
    public final void cue(Cue cue) {
        switch (cue.name()) {
            case FormKit.FORM_CUE -> {
                Holder h = holders.computeIfAbsent(cue.caster(), id -> new Holder());
                float now = SpellClock.now();
                if (cue.value() != 0 && !h.formed) {
                    h.since = now - cue.age();
                } else if (cue.value() == 0 && h.formed) {
                    h.leftAt = now;
                }
                h.formed = cue.value() != 0;
            }
            case FormKit.END_CUE -> {
                rootedUntil.remove(cue.caster());
                ended(cue.caster());
            }
            default -> scene(cue);
        }
    }

    @Override
    public boolean commanding(LocalPlayer player) {
        return formed(player.getId()) && holds(player);
    }

    @Override
    public void refused(LocalPlayer player) {
        if (holds(player)) {
            player.playSound(SoundEvents.DISPENSER_FAIL, 0.5F, 1.4F);
        }
    }

    @Override
    public boolean rooted(LocalPlayer player) {
        Float until = rootedUntil.get(player.getId());
        return until != null && SpellClock.now() < until;
    }

    @Override
    public boolean showsBar(LocalPlayer player) {
        return formed(player.getId());
    }

    @Override
    public void attackDown() {
        send(FormKit.DOWN);
    }

    @Override
    public void attackUp() {
        send(FormKit.UP);
    }

    @Override
    public final void hud(GuiGraphics graphics, float partial) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!formed(player.getId())) {
            if (holds(player)) {
                Rpg.prompt(graphics, mc.font, Component.translatable("hud.atherium." + kitName() + ".draw"), colour);
            }
            return;
        }
        if (holds(player) && !Cutscene.filming()) {
            int state = status(1) - sinceStatus(partial) > 0 ? status(0) : 0;
            Component hint = Component.translatable("hud.atherium.form.tap", move(state, FormKit.Press.TAP))
                    .append("   ")
                    .append(Component.translatable("hud.atherium.form.hold", move(state, FormKit.Press.HOLD)));
            Rpg.prompt(graphics, mc.font, hint, colour);
        }
        formHud(graphics, player, partial);
    }

    private Component move(int state, FormKit.Press press) {
        return Component.translatable("move.atherium." + kitName() + "." + form.next(state, press).move().id());
    }

    @Override
    public final void tick(Minecraft mc) {
        float now = SpellClock.now();
        holders.values().removeIf(h -> !h.formed && now - h.leftAt > 20);
        rootedUntil.values().removeIf(until -> now > until);
        formTick(mc);
    }

    @Override
    public final void clear() {
        holders.clear();
        rootedUntil.clear();
        forget();
    }

    @Override
    public void draw(Canvas canvas, float time, float partial) {
        Minecraft mc = Minecraft.getInstance();
        holders.forEach((id, holder) -> {
            if (!(mc.level.getEntity(id) instanceof Player player) || player.isSpectator()
                    || player.isInvisible() && player != mc.player) {
                return;
            }
            float grown = holder.formed ? Xform.ramp(time - holder.since, 0, 16) : 1 - (time - holder.leftAt) / 12;
            if (grown <= 0.01F) {
                return;
            }
            boolean own = player == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
            boolean inTheWay = player == mc.player && !Cutscene.filming()
                    && mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK;
            drawForm(canvas, player, holder, time, partial, Math.min(1, grown), own, inTheWay);
        });
    }

    public static final class Holder {
        public float since, leftAt;
        public boolean formed;
    }
}
