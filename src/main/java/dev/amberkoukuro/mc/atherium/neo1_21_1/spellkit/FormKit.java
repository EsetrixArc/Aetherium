package dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public abstract class FormKit<S extends FormKit.Form> extends SpellKit {
    public static final String FORM_CUE = "form", END_CUE = "end";
    public static final int DOWN = 100, UP = 101;
    public static final int OWN = 110;
    protected final Map<UUID, S> forms = new HashMap<>();

    protected FormKit(String name) {
        super(name);
    }

    protected abstract S newForm();

    public abstract boolean isItem(ItemStack stack);

    public abstract Step next(int state, Press press);

    protected abstract void perform(ServerPlayer player, S form, Move move);

    protected void skill(ServerPlayer player, S form, Ability ability) {
    }

    protected float takeCost() {
        return 10;
    }

    protected double upkeepPerSecond() {
        return 1;
    }

    protected boolean flies() {
        return false;
    }

    protected boolean costsUpkeep(S form) {
        return true;
    }

    protected int chainWindow() {
        return 10;
    }

    protected void taken(ServerPlayer player, S form) {
    }

    protected void closing(ServerPlayer player, S form) {
    }

    protected void lost(ServerPlayer player, S form) {
    }

    protected void formTick(ServerPlayer player, S form) {
    }

    protected void lingering(ServerPlayer player, S form) {
    }

    protected boolean pay(ServerPlayer player, S form, Move move) {
        return spend(player, move.mana());
    }

    protected boolean pressed(ServerPlayer player, S form, Press press) {
        return false;
    }

    protected void buttonDown(ServerPlayer player, S form) {
    }

    protected void other(ServerPlayer player, S form, int button) {
    }

    protected void buttonUp(ServerPlayer player, S form) {
    }

    protected int[] numbers(ServerPlayer player, S form) {
        return new int[0];
    }

    protected void showMore(ServerPlayer viewer, ServerPlayer owner, S form) {
    }

    protected void cleared() {
    }

    public final boolean isFormed(ServerPlayer player) {
        S s = forms.get(player.getUUID());
        return s != null && s.taken;
    }

    public final S form(ServerPlayer player) {
        return forms.get(player.getUUID());
    }

    public final void use(ServerPlayer player) {
        S s = forms.computeIfAbsent(player.getUUID(), id -> newForm());
        if (s.busyUntil > now(player) || player.isSpectator()) {
            return;
        }
        if (s.taken) {
            drop(player, s);
            return;
        }
        if (!spend(player, takeCost())) {
            return;
        }
        s.taken = true;
        s.since = now(player);
        s.dimension = player.level().dimension();
        s.combo = 0;
        s.buffered = null;
        s.down = false;
        if (flies()) {
            Flight.grant(player, id());
        }
        broadcast(player, Cue.of(FORM_CUE).value(1));
        taken(player, s);
        hud(player, s);
    }

    public final void drop(ServerPlayer player, S s) {
        if (s.taken) {
            closing(player, s);
            stop(player, s);
        }
    }

    private void stop(ServerPlayer player, S s) {
        s.taken = false;
        s.buffered = null;
        s.combo = 0;
        s.down = false;
        if (flies()) {
            Flight.revoke(player, id());
        }
        broadcast(player, Cue.of(FORM_CUE).value(0));
        hud(player, s);
    }

    @Override
    public final void press(ServerPlayer player, int button) {
        S s = forms.get(player.getUUID());
        if (s == null || !s.taken || !player.isAlive() || player.isSpectator()) {
            return;
        }
        if (button == UP) {
            if (s.down) {
                s.down = false;
                buttonUp(player, s);
            }
            return;
        }
        if (button >= OWN) {
            other(player, s, button);
            return;
        }
        if (!isItem(player.getMainHandItem()) || s.busyUntil > now(player)) {
            return;
        }
        if (button == DOWN) {
            s.down = true;
            buttonDown(player, s);
        } else if (button == TAP || button == HOLD) {
            Press press = button == TAP ? Press.TAP : Press.HOLD;
            if (!pressed(player, s, press)) {
                chain(player, s, press);
            }
        } else if (button >= ABILITY && button - ABILITY < abilities().size()) {
            skill(player, s, abilities().get(button - ABILITY));
            hud(player, s);
        }
    }

    protected final void chain(ServerPlayer player, S s, Press press) {
        long now = now(player);
        if (now < s.moveAt + s.lockout) {
            s.buffered = press;
            return;
        }
        s.buffered = null;
        if (now > s.moveAt + s.lockout + chainWindow()) {
            s.combo = 0;
        }
        Step step = next(s.combo, press);
        if (!pay(player, s, step.move())) {
            return;
        }
        s.combo = step.next();
        s.moveAt = now;
        s.lockout = step.move().lockout();
        perform(player, s, step.move());
        player.swing(InteractionHand.MAIN_HAND, true);
        hud(player, s);
    }

    public final void hud(ServerPlayer player, S s) {
        int[] more = numbers(player, s);
        int[] all = new int[2 + more.length];
        all[0] = s.combo;
        all[1] = (int) Math.max(0, s.moveAt + s.lockout + chainWindow() - now(player));
        System.arraycopy(more, 0, all, 2, more.length);
        status(player, all);
    }

    @Override
    public void tick(ServerPlayer player) {
        S s = forms.get(player.getUUID());
        if (s == null) {
            return;
        }
        long now = now(player);
        if (s.dimension != null && s.dimension != player.level().dimension()) {
            cancel(player);
            end(player);
            return;
        }
        if (s.taken) {
            if (!carries(player)) {
                drop(player, s);
            } else if (s.busyUntil <= now && costsUpkeep(s) && !upkeep(player, upkeepPerSecond())) {
                player.displayClientMessage(Component.translatable("message.atherium.form.spent"), true);
                drop(player, s);
            } else {
                formTick(player, s);
                if (s.taken && s.buffered != null && now >= s.moveAt + s.lockout && s.busyUntil <= now) {
                    chain(player, s, s.buffered);
                }
            }
            if (now % 10 == 0) {
                hud(player, s);
            }
        }
        lingering(player, s);
    }

    private boolean carries(ServerPlayer player) {
        return player.getInventory().contains(this::isItem) || isItem(player.containerMenu.getCarried());
    }

    @Override
    public void end(ServerPlayer player) {
        S s = forms.get(player.getUUID());
        if (s == null) {
            return;
        }
        broadcast(player, Cue.of(END_CUE));
        lost(player, s);
        if (s.taken) {
            stop(player, s);
        }
        forms.remove(player.getUUID());
    }

    @Override
    public void reset() {
        forms.clear();
        cleared();
    }

    @Override
    public void show(ServerPlayer viewer, ServerPlayer owner) {
        S s = forms.get(owner.getUUID());
        if (s != null && s.taken) {
            send(viewer, owner, Cue.of(FORM_CUE).value(1).age(now(owner) - s.since));
            showMore(viewer, owner, s);
        }
    }

    @Override
    public void refresh(ServerPlayer player) {
        S s = forms.get(player.getUUID());
        if (s != null) {
            hud(player, s);
        }
    }

    public enum Press {TAP, HOLD}

    public interface Move {
        String id();

        float mana();

        int lockout();
    }

    public record Step(Move move, int next) {
    }

    public static class Form {
        public boolean taken;
        public long since, busyUntil, moveAt = -1000;
        public int combo, lockout;
        public boolean down;
        Press buffered;
        ResourceKey<Level> dimension;
    }
}
