package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Ability;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

public abstract class ClientKit {
    public final SpellKit kit;
    public final Effects effects = new Effects();

    private int[] cooldowns = {}, values = {};
    private float statusAt;

    protected ClientKit(SpellKit kit) {
        this.kit = kit;
    }

    public static Vec3 tracked(int entityId, Vec3 otherwise, float partial) {
        var level = Minecraft.getInstance().level;
        Entity entity = level == null || entityId < 0 ? null : level.getEntity(entityId);
        return entity == null ? otherwise : entity.getPosition(partial).add(0, entity.getBbHeight() / 2, 0);
    }

    public void cue(Cue cue) {
    }

    public void tick(Minecraft mc) {
    }

    public void draw(Canvas canvas, float time, float partial) {
    }

    public void clear() {
    }

    public boolean commanding(LocalPlayer player) {
        return false;
    }

    public void attackDown() {
    }

    public void attackUp() {
    }

    public void attack(boolean held) {
        send(held ? SpellKit.HOLD : SpellKit.TAP);
    }

    public void ability(int index) {
        if (index < kit.abilities().size()) {
            send(SpellKit.ABILITY + index);
        }
    }

    public void refused(LocalPlayer player) {
    }

    public boolean rooted(LocalPlayer player) {
        return false;
    }

    public boolean showsBar(LocalPlayer player) {
        return commanding(player);
    }

    public void hud(GuiGraphics graphics, float partial) {
    }

    public Component keyLabel(int ability) {
        return SpellKeys.ability(ability).getTranslatedKeyMessage();
    }

    public ResourceLocation icon(Ability ability) {
        return Atherium.id("textures/gui/" + kit.id().getPath() + "/" + ability.id() + ".png");
    }

    protected final void send(int button) {
        PacketDistributor.sendToServer(new SpellNet.Input(kit.id(), button));
    }

    public final float cooldownLeft(int ability, float partial) {
        return ability < cooldowns.length ? Math.max(0, cooldowns[ability] - sinceStatus(partial)) : 0;
    }

    public final int status(int i) {
        return i < values.length ? values[i] : 0;
    }

    public final float sinceStatus(float partial) {
        return SpellClock.time(partial) - statusAt;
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
