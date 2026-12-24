package dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.Entropy;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.School;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Casting;
import java.util.List;
import java.util.function.Consumer;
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

/**
 * The server half of a big spell: what it costs, what it does and what it hits. Subclass it, register one
 * instance with {@link SpellKits#register}, and give it a look in a {@code client.spellkit.ClientKit}.
 * {@code spellkit.example.PulseDemo} is the smallest complete one.
 */
public abstract class SpellKit {
    /** Buttons every kit's client sends: a tap or hold of attack, then the ability keys in order. */
    public static final int TAP = 0, HOLD = 1, ABILITY = 2;

    private final ResourceLocation id;

    protected SpellKit(String name) {
        id = Atherium.id(name);
    }

    public final ResourceLocation id() {
        return id;
    }

    // --- what a spell may override --------------------------------------------

    /** In the order the ability bar and the ability keys use. */
    public List<? extends Ability> abilities() {
        return List.of();
    }

    /** A button from this spell's client half. It came over the network: check it. */
    public void press(ServerPlayer player, int button) {}

    /** Every server tick, for every living player. */
    public void tick(ServerPlayer player) {}

    /** Death, logout or a change of dimension: drop whatever this player had going. */
    public void end(ServerPlayer player) {}

    /** {@code owner} came into {@code viewer}'s view: {@link #send} whatever is going on. */
    public void show(ServerPlayer viewer, ServerPlayer owner) {}

    /** Something outside changed this player's numbers: send {@link #status} again. */
    public void refresh(ServerPlayer player) {}

    /** Every hit on every living thing, for damage bonuses and the like. */
    public void incomingDamage(LivingIncomingDamageEvent event) {}

    /** The server stopped: forget every player. */
    public void reset() {}

    protected ResourceKey<DamageType> damageType() {
        return SpellDamage.ARCANE;
    }

    protected double damageMultiplier() {
        return 1;
    }

    protected double costMultiplier() {
        return 1;
    }

    protected double cooldownMultiplier() {
        return 1;
    }

    // --- paying ----------------------------------------------------------------

    /** Takes mana, or Entropy if overcasting. False, with a message, if neither will do. */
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

    /** A little mana every tick, for something kept going. False when there is none left. */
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

    /** If the ability is off cooldown and paid for: starts its cooldown, adds its Entropy, returns true. */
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

    /** Ticks until the ability may be used again. Creative players never wait. */
    public final int cooldownLeft(ServerPlayer player, Ability ability) {
        return player.isCreative() ? 0 : SpellKits.cooling(player, this, ability);
    }

    // --- doing -----------------------------------------------------------------

    /** Damage with this kit's type and multiplier. It ignores hurt-immunity frames, so volleys count. */
    public final boolean hurt(ServerPlayer owner, LivingEntity target, float amount, boolean knockback) {
        return SpellDamage.hurt(owner, target, damageType(), amount * (float) damageMultiplier(), knockback);
    }

    /** How much of a throw something takes: 1 for most, 0 for what cannot be moved. */
    public static double give(LivingEntity target) {
        return Math.max(0, 1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
    }

    /** Throws something about, less the more it resists knockback. */
    public static void shove(LivingEntity target, double x, double y, double z) {
        double k = give(target);
        if (k > 0) {
            target.push(x * k, y * k, z * k);
            target.hurtMarked = true;
        }
    }

    /** Runs after some ticks, unless the owner dies, leaves or changes dimension first. */
    public final void later(ServerPlayer owner, int ticks, Consumer<ServerPlayer> run) {
        SpellKits.later(this, owner, ticks, run);
    }

    /** {@link #later} {@code times} times, {@code gap} ticks apart. */
    public final void repeat(ServerPlayer owner, int delay, int times, int gap, Consumer<ServerPlayer> run) {
        for (int i = 0; i < times; i++) {
            later(owner, delay + i * gap, run);
        }
    }

    /** Drops everything this kit had scheduled for a player. */
    public final void cancel(ServerPlayer owner) {
        SpellKits.cancel(this, owner);
    }

    public final void sound(ServerPlayer player, Vec3 at, SoundEvent sound, float volume) {
        player.level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume,
                0.95F + player.getRandom().nextFloat() * 0.1F);
    }

    // --- telling the clients ----------------------------------------------------

    /** Tells {@code around} and everyone near enough to see them. */
    public final void broadcast(ServerPlayer around, Cue.Builder cue) {
        SpellNet.broadcast(around, cue.build(id, around.getId(), false));
    }

    /** Tells one player about something of {@code caster}'s. */
    public final void send(ServerPlayer viewer, ServerPlayer caster, Cue.Builder cue) {
        SpellNet.send(viewer, cue.build(id, caster.getId(), false));
    }

    /**
     * A cutscene. Those within {@code audience} blocks get the cue with {@link Cue#camera} set and cannot
     * be hurt for {@code length} ticks. Others nearby, opponents among them, get it without: they see what
     * happens in the world, keep their own view, and can run.
     */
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

    /** The owner's own numbers: this kit's cooldowns, and whatever else its HUD wants. */
    public final void status(ServerPlayer player, int... values) {
        int[] cooldowns = abilities().stream().mapToInt(a -> cooldownLeft(player, a)).toArray();
        SpellNet.send(player, new SpellNet.Status(id, cooldowns, values));
    }

    public static long now(ServerPlayer player) {
        return player.level().getGameTime();
    }
}
