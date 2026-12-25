package dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.Entropy;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.School;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Casting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.List;
import java.util.function.Consumer;

public abstract class SpellKit {
    public static final int TAP = 0, HOLD = 1, ABILITY = 2;

    private final ResourceLocation id;

    protected SpellKit(String name) {
        id = Atherium.id(name);
    }

    public static double give(LivingEntity target) {
        return Math.max(0, 1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
    }

    public static void shove(LivingEntity target, double x, double y, double z) {
        double k = give(target);
        if (k > 0) {
            target.push(x * k, y * k, z * k);
            target.hurtMarked = true;
        }
    }

    public static long now(ServerPlayer player) {
        return player.level().getGameTime();
    }

    public final ResourceLocation id() {
        return id;
    }

    public List<? extends Ability> abilities() {
        return List.of();
    }

    public void press(ServerPlayer player, int button) {
    }

    public void tick(ServerPlayer player) {
    }

    public void end(ServerPlayer player) {
    }

    public void show(ServerPlayer viewer, ServerPlayer owner) {
    }

    public void refresh(ServerPlayer player) {
    }

    public void incomingDamage(LivingIncomingDamageEvent event) {
    }

    public void reset() {
    }

    protected ResourceKey<DamageType> damageType() {
        return SpellDamage.ARCANE;
    }

    protected Config.Tuning tuning() {
        return null;
    }

    protected double damageMultiplier() {
        return tuning() == null ? 1 : tuning().damage().get();
    }

    protected double costMultiplier() {
        return tuning() == null ? 1 : tuning().cost().get();
    }

    protected double cooldownMultiplier() {
        return tuning() == null ? 1 : tuning().cooldown().get();
    }

    public final boolean spend(ServerPlayer player, float mana) {
        float cost = mana * (float) costMultiplier();
        if (cost <= 0 || Mana.tryConsume(player, cost)) {
            return true;
        }
        if (Casting.isOvercasting(player)) {
            float shortfall = cost - Mana.get(player).mana();
            Mana.get(player).set(0);
            Mana.sync(player);
            Entropy.add(player, shortfall * 0.5F, School.ARCANA);
            return true;
        }
        player.displayClientMessage(Component.translatable("message.atherium.cast.no_mana"), true);
        return false;
    }

    public final boolean upkeep(ServerPlayer player, double perSecond) {
        float perTick = (float) perSecond / 20;
        if (player.isCreative() || perTick <= 0) {
            return true;
        }
        var mana = Mana.get(player);
        mana.set(mana.mana() - perTick);
        if (now(player) % 4 == 0) {
            Mana.sync(player);
        }
        return mana.mana() > 0;
    }

    public final boolean tryCast(ServerPlayer player, Ability ability) {
        if (cooldownLeft(player, ability) > 0 || !spend(player, ability.mana())) {
            return false;
        }
        SpellKits.cool(player, this, ability, Math.round(ability.cooldown() * cooldownMultiplier()));
        if (!player.isCreative() && ability.entropy() > 0) {
            Entropy.add(player, ability.entropy(), School.ARCANA);
        }
        return true;
    }

    public final int cooldownLeft(ServerPlayer player, Ability ability) {
        return player.isCreative() ? 0 : SpellKits.cooling(player, this, ability);
    }

    public final boolean hurt(ServerPlayer owner, LivingEntity target, float amount, boolean knockback) {
        return SpellDamage.hurt(owner, target, damageType(), amount * (float) damageMultiplier(), knockback);
    }

    public final void later(ServerPlayer owner, int ticks, Consumer<ServerPlayer> run) {
        SpellKits.later(this, owner, ticks, run);
    }

    public final void repeat(ServerPlayer owner, int delay, int times, int gap, Consumer<ServerPlayer> run) {
        for (int i = 0; i < times; i++) {
            later(owner, delay + i * gap, run);
        }
    }

    public final void cancel(ServerPlayer owner) {
        SpellKits.cancel(this, owner);
    }

    public final void sound(ServerPlayer player, Vec3 at, SoundEvent sound, float volume) {
        player.level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume,
                0.95F + player.getRandom().nextFloat() * 0.1F);
    }

    public final void broadcast(ServerPlayer around, Cue.Builder cue) {
        SpellNet.broadcast(around, cue.build(id, around.getId(), false));
    }

    public final void send(ServerPlayer viewer, ServerPlayer caster, Cue.Builder cue) {
        SpellNet.send(viewer, cue.build(id, caster.getId(), false));
    }

    public final void film(ServerPlayer caster, double audience, int length, Cue.Builder cue) {
        for (ServerPlayer viewer : caster.serverLevel().players()) {
            if (viewer != caster && viewer.distanceToSqr(caster) >= SpellNet.SIGHT * SpellNet.SIGHT) {
                continue;
            }
            boolean camera = viewer == caster || !viewer.isSpectator() && viewer.distanceTo(caster) <= audience
                    && !Targeting.isEnemy(caster, viewer);
            if (camera) {
                SpellKits.protect(viewer, length);
            }
            SpellNet.send(viewer, cue.build(id, caster.getId(), camera));
        }
    }

    public final void status(ServerPlayer player, int... values) {
        int[] cooldowns = abilities().stream().mapToInt(a -> cooldownLeft(player, a)).toArray();
        SpellNet.send(player, new SpellNet.Status(id, cooldowns, values));
    }
}
