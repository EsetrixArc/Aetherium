package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Ability;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The client half of a {@link SpellKit}: what it looks like and how it is worked. Subclass it, make one
 * instance and give it to {@link ClientKits#add}. Override only what the spell needs.
 */
public abstract class ClientKit {
    public final SpellKit kit;
    /** Ticked, drawn and cleared for you. */
    public final Effects effects = new Effects();

    private int[] cooldowns = {}, values = {};
    private float statusAt;

    protected ClientKit(SpellKit kit) {
        this.kit = kit;
    }

    // --- what a kit may override -------------------------------------------------

    /** The server says something happens. Usually: start an {@link Effect}, or {@link Cutscene#play}. */
    public void cue(Cue cue) {}

    /** Every client tick, before the effects. */
    public void tick(Minecraft mc) {}

    /** Every frame, for what is not an {@link Effect}. */
    public void draw(Canvas canvas, float time, float partial) {}

    /** The world was left: forget everything. Effects and status are cleared for you. */
    public void clear() {}

    /** Whether the attack button and ability keys are this kit's just now. */
    public boolean commanding(LocalPlayer player) {
        return false;
    }

    /** Attack was pressed while commanding: a tap, or held. */
    public void attack(boolean held) {
        send(held ? SpellKit.HOLD : SpellKit.TAP);
    }

    /** An ability key while commanding. */
    public void ability(int index) {
        if (index < kit.abilities().size()) {
            send(SpellKit.ABILITY + index);
        }
    }

    /** An ability key while no kit commands: the chance to say why nothing happened. */
    public void refused(LocalPlayer player) {}

    /** Mid-cast: the player cannot move. Cutscenes hold them anyway. */
    public boolean rooted(LocalPlayer player) {
        return false;
    }

    public boolean showsBar(LocalPlayer player) {
        return commanding(player);
    }

    /** Anything else on screen. Position it with {@link AbilityBar#left} and {@link AbilityBar#top}. */
    public void hud(GuiGraphics graphics, float partial) {}

    /** What the bar prints on the i-th icon. */
    public net.minecraft.network.chat.Component keyLabel(int ability) {
        return SpellKeys.ability(ability).getTranslatedKeyMessage();
    }

    /** A 32x32 picture, by default {@code textures/gui/<kit>/<ability>.png}. */
    public ResourceLocation icon(Ability ability) {
        return Atherium.id("textures/gui/" + kit.id().getPath() + "/" + ability.id() + ".png");
    }

    // --- what it can use ------------------------------------------------------------

    /** Sends a button to {@link SpellKit#press}. */
    protected final void send(int button) {
        PacketDistributor.sendToServer(new SpellNet.Input(kit.id(), button));
    }

    /** Ticks left on the i-th ability. */
    public final float cooldownLeft(int ability, float partial) {
        return ability < cooldowns.length ? Math.max(0, cooldowns[ability] - sinceStatus(partial)) : 0;
    }

    /** The i-th of the extra numbers last sent by {@link SpellKit#status}, or 0. */
    public final int status(int i) {
        return i < values.length ? values[i] : 0;
    }

    /** Ticks since those numbers arrived: take it from any that are counting down. */
    public final float sinceStatus(float partial) {
        return SpellClock.time(partial) - statusAt;
    }

    /** The middle of an entity, drawn smoothly; {@code otherwise} if there is none. */
    public static Vec3 tracked(int entityId, Vec3 otherwise, float partial) {
        var level = Minecraft.getInstance().level;
        Entity entity = level == null || entityId < 0 ? null : level.getEntity(entityId);
        return entity == null ? otherwise : entity.getPosition(partial).add(0, entity.getBbHeight() / 2, 0);
    }

    final void statusArrived(SpellNet.Status status) {
        cooldowns = status.cooldowns();
        values = status.values();
        statusAt = SpellClock.now();
    }

    final void reset() {
        cooldowns = new int[0];
        values = new int[0];
        effects.clear();
        clear();
    }
}
