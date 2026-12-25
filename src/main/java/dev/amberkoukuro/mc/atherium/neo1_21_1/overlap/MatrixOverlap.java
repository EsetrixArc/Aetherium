package dev.amberkoukuro.mc.atherium.neo1_21_1.overlap;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residues;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellDamage;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Targeting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.*;

public final class MatrixOverlap extends SpellKit {
    public static final MatrixOverlap KIT = new MatrixOverlap();

    public static final String FIRE_CUE = "fire", LOCK_CUE = "lock", END_CUE = "end";
    public static final ResourceKey<DamageType> DAMAGE = SpellDamage.type("overlap");
    public static final int PICK = 10, ADVANCE = 20, BACK = 21, CANCEL = 22;
    public static final int NONE = 0, MARKING = 1, CHOOSING = 2;
    public static final int TARGETS = 3, CHOICES = 2, TIME = 400;
    public static final double RANGE = 48;
    public static final float DAMAGE_AMOUNT = 10;
    private final Map<UUID, Session> sessions = new HashMap<>();

    private MatrixOverlap() {
        super("overlap");
    }

    public static boolean active(ServerPlayer player) {
        return KIT.sessions.containsKey(player.getUUID());
    }

    public static int phase(ServerPlayer player) {
        Session s = KIT.sessions.get(player.getUUID());
        return s == null ? NONE : s.phase;
    }

    public static void use(ServerPlayer player) {
        KIT.click(player);
    }

    private static boolean allowed(ServerPlayer player, LivingEntity target) {
        return target != player && target.isAlive() && target.isAttackable() && player.hasLineOfSight(target)
                && (!(target instanceof Player other) || player.canHarmPlayer(other) && !other.isCreative());
    }

    private static List<LivingEntity> living(ServerPlayer player, Session s) {
        List<LivingEntity> found = new ArrayList<>();
        for (UUID id : s.targets) {
            if (player.serverLevel().getEntity(id) instanceof LivingEntity target && target.isAlive()
                    && target.distanceTo(player) < RANGE * 1.5) {
                found.add(target);
            }
        }
        return found;
    }

    private static boolean holding(ServerPlayer player) {
        return player.getMainHandItem().is(ModItems.stack("overlap_lens").getItem());
    }

    @Override
    public List<OverlapAbility> abilities() {
        return List.of(OverlapAbility.values());
    }

    @Override
    protected ResourceKey<DamageType> damageType() {
        return DAMAGE;
    }

    @Override
    protected Config.Tuning tuning() {
        return Config.OVERLAP;
    }

    private void click(ServerPlayer player) {
        Session s = sessions.get(player.getUUID());
        if (s == null) {
            begin(player);
        } else if (s.phase == CHOOSING) {
            press(player, BACK);
        } else if (s.targets.isEmpty()) {
            close(player);
        } else {
            press(player, ADVANCE);
        }
    }

    private void begin(ServerPlayer player) {
        if (cooldownLeft(player, OverlapAbility.MATRIX_OVERLAP) > 0) {
            player.displayClientMessage(Component.translatable("message.atherium.spell.cooling",
                    (cooldownLeft(player, OverlapAbility.MATRIX_OVERLAP) + 19) / 20), true);
            return;
        }
        if (!player.isCreative()
                && Mana.get(player).mana() < OverlapAbility.MATRIX_OVERLAP.mana() * costMultiplier()) {
            player.displayClientMessage(Component.translatable("message.atherium.cast.no_mana"), true);
            return;
        }
        Session s = new Session();
        s.until = now(player) + TIME;
        s.dimension = player.level().dimension();
        sessions.put(player.getUUID(), s);
        sound(player, player.position(), SoundEvents.BEACON_ACTIVATE, 0.8F);
        hud(player, s);
    }

    @Override
    public void press(ServerPlayer player, int button) {
        Session s = sessions.get(player.getUUID());
        if (s == null || !holding(player)) {
            return;
        }
        if (button == CANCEL) {
            close(player);
        } else if (button == ADVANCE && s.phase == MARKING && !s.targets.isEmpty()) {
            s.phase = CHOOSING;
            sound(player, player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1);
            hud(player, s);
        } else if (button == BACK && s.phase == CHOOSING) {
            s.phase = MARKING;
            s.picks = 0;
            hud(player, s);
        } else if (s.phase == MARKING && (button == TAP || button == HOLD)) {
            mark(player, s);
        } else if (s.phase == CHOOSING && button >= PICK && button < PICK + Residue.values().length) {
            s.picks ^= 1 << button - PICK;
            sound(player, player.position(), SoundEvents.AMETHYST_CLUSTER_HIT, 1);
            if (Integer.bitCount(s.picks) >= CHOICES) {
                fire(player, s);
            } else {
                hud(player, s);
            }
        }
    }

    private void mark(ServerPlayer player, Session s) {
        LivingEntity target = Targeting.aim(player, RANGE).target();
        if (target == null || !allowed(player, target)) {
            return;
        }
        if (!s.targets.remove(target.getUUID())) {
            s.targets.add(target.getUUID());
        }
        sound(player, player.position(), SoundEvents.NOTE_BLOCK_BIT.value(), 1);
        if (s.targets.size() >= TARGETS) {
            s.phase = CHOOSING;
        }
        hud(player, s);
    }

    private void fire(ServerPlayer player, Session s) {
        List<LivingEntity> targets = living(player, s);
        if (targets.isEmpty() || !tryCast(player, OverlapAbility.MATRIX_OVERLAP)) {
            close(player);
            return;
        }
        List<Residue> chosen = new ArrayList<>();
        for (Residue residue : Residue.values()) {
            if ((s.picks & 1 << residue.ordinal()) != 0) {
                chosen.add(residue);
            }
        }
        broadcast(player, Cue.of(FIRE_CUE).at(player.getEyePosition()).value(s.picks)
                .entities(targets.stream().mapToInt(Entity::getId).toArray())
                .points(targets.stream().map(t -> t.getBoundingBox().getCenter()).toList()));
        sound(player, player.position(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 1.5F);
        later(player, 8, owner -> {
            for (LivingEntity target : targets) {
                if (!target.isAlive() || target.level() != owner.level()) {
                    continue;
                }
                hurt(owner, target, DAMAGE_AMOUNT, false);
                for (int i = 0; i < 3; i++) {
                    Residues.apply(target, chosen.get(0), owner, DAMAGE_AMOUNT);
                }
                Residues.apply(target, chosen.get(1), owner, DAMAGE_AMOUNT);
                sound(owner, target.position(), SoundEvents.AMETHYST_BLOCK_BREAK, 1.2F);
            }
        });
        sessions.remove(player.getUUID());
        over(player);
    }

    private void close(ServerPlayer player) {
        if (sessions.remove(player.getUUID()) != null) {
            sound(player, player.position(), SoundEvents.BEACON_DEACTIVATE, 0.6F);
            over(player);
        }
    }

    private void over(ServerPlayer player) {
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        status(player, NONE, 0, 0, -1, -1, -1);
    }

    private void hud(ServerPlayer player, Session s) {
        int[] ids = {-1, -1, -1};
        List<LivingEntity> targets = living(player, s);
        for (int i = 0; i < targets.size() && i < TARGETS; i++) {
            ids[i] = targets.get(i).getId();
        }
        status(player, s.phase, s.picks, (int) Math.max(0, s.until - now(player)), ids[0], ids[1], ids[2]);
    }

    @Override
    public void tick(ServerPlayer player) {
        Session s = sessions.get(player.getUUID());
        if (s == null) {
            return;
        }
        if (now(player) > s.until || !holding(player) || s.dimension != player.level().dimension()) {
            close(player);
            return;
        }
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 2, false, false, false));
        if (now(player) % 5 == 0) {
            s.targets.removeIf(id -> !(player.serverLevel().getEntity(id) instanceof LivingEntity e && e.isAlive()));
            if (s.targets.isEmpty() && s.phase == CHOOSING) {
                s.phase = MARKING;
            }
            hud(player, s);
        }
    }

    @Override
    public void end(ServerPlayer player) {
        close(player);
    }

    @Override
    public void reset() {
        sessions.clear();
    }

    @Override
    public void refresh(ServerPlayer player) {
        Session s = sessions.get(player.getUUID());
        if (s != null) {
            hud(player, s);
        } else {
            status(player, NONE, 0, 0, -1, -1, -1);
        }
    }

    private static final class Session {
        final List<UUID> targets = new ArrayList<>();
        int phase = MARKING, picks;
        long until;
        ResourceKey<Level> dimension;
    }
}
