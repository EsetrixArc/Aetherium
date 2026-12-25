package dev.amberkoukuro.mc.atherium.neo1_21_1.maw;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class AbyssalMaw extends SpellKit {
    public static final AbyssalMaw KIT = new AbyssalMaw();

    public static final String CAST_CUE = "cast", GRAB_CUE = "grab", END_CUE = "end";
    public static final ResourceKey<DamageType> DAMAGE = SpellDamage.type("abyss");
    public static final int CRACKS = 30, OPENS = 60, COLLAPSE = 220, IMPLODE = 236, LENGTH = 280, FILMED = 100;
    public static final double RANGE = 48, RADIUS = 7, PULL = 16, BLAST = 11;
    public static final float BITE = 5, IMPLOSION = 70;
    private final Map<UUID, Maw> maws = new HashMap<>();

    private AbyssalMaw() {
        super("maw");
    }

    public static boolean open(ServerPlayer player) {
        return KIT.openAt(player, Targeting.lookGround(player, RANGE));
    }

    private static double flat(Vec3 a, Vec3 b) {
        return Targeting.flat(a, b);
    }

    private static void pull(ServerPlayer owner, Vec3 centre, LivingEntity e, boolean collapsing) {
        double far = flat(e.position(), centre);
        e.fallDistance = 0;
        if (Stasis.Field.tooGreat(e)) {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 15, 2, false, false));
            return;
        }
        Vec3 in = new Vec3(centre.x - e.getX(), 0, centre.z - e.getZ());
        in = in.lengthSqr() < 0.01 ? Vec3.ZERO : in.normalize();
        double give = Math.max(0.35, give(e));
        Vec3 motion = e.getDeltaMovement();
        if (far <= RADIUS) {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 15, 5, false, false));
            double drag = collapsing ? 0.45 : Math.min(0.09, far * 0.03);
            e.setDeltaMovement(motion.x * 0.3 + in.x * drag * give, Math.min(motion.y, 0.05),
                    motion.z * 0.3 + in.z * drag * give);
        } else {
            double drag = (collapsing ? 0.2 : 0.1) * give;
            Vec3 pulled = motion.add(in.x * drag, 0, in.z * drag);
            double speed = pulled.horizontalDistance();
            if (speed > 0.6) {
                pulled = new Vec3(pulled.x * 0.6 / speed, pulled.y, pulled.z * 0.6 / speed);
            }
            e.setDeltaMovement(pulled);
        }
        e.hurtMarked = true;
    }

    @Override
    public List<MawAbility> abilities() {
        return List.of(MawAbility.values());
    }

    @Override
    protected ResourceKey<DamageType> damageType() {
        return DAMAGE;
    }

    @Override
    protected Config.Tuning tuning() {
        return Config.MAW;
    }

    public boolean openAt(ServerPlayer player, Vec3 target) {
        if (!player.isAlive() || player.isSpectator() || maws.containsKey(player.getUUID())
                || !tryCast(player, MawAbility.VOID_BELOW)) {
            return false;
        }
        maws.put(player.getUUID(), new Maw(target, now(player), player.level().dimension()));
        film(player, 48, FILMED, Cue.of(CAST_CUE).at(target).points(player.position()).yaw(player.getYRot()));
        sound(player, target, SoundEvents.PORTAL_TRIGGER, 1.5F);
        later(player, CRACKS, owner -> sound(owner, target, SoundEvents.SCULK_SHRIEKER_SHRIEK, 1.5F));
        later(player, OPENS, owner -> sound(owner, target, SoundEvents.WARDEN_EMERGE, 2));
        later(player, COLLAPSE, owner -> sound(owner, target, SoundEvents.WARDEN_SONIC_CHARGE, 3));
        later(player, IMPLODE, owner -> implode(owner, target));
        status(player);
        return true;
    }

    private void implode(ServerPlayer owner, Vec3 centre) {
        sound(owner, centre, SoundEvents.WARDEN_SONIC_BOOM, 4);
        sound(owner, centre, SoundEvents.GENERIC_EXPLODE.value(), 3);
        for (LivingEntity e : Targeting.enemies(owner, centre.add(0, 1, 0), BLAST)) {
            if (hurt(owner, e, IMPLOSION, false)) {
                e.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                shove(e, 0, 0.9, 0);
            }
        }
    }

    @Override
    public void tick(ServerPlayer player) {
        Maw maw = maws.get(player.getUUID());
        if (maw == null) {
            return;
        }
        if (maw.dimension != player.level().dimension()) {
            cancel(player);
            end(player);
            return;
        }
        long age = now(player) - maw.start;
        if (age >= LENGTH) {
            maws.remove(player.getUUID());
        }
        if (age < OPENS || age >= IMPLODE) {
            return;
        }
        List<LivingEntity> near = Targeting.enemies(player, maw.centre.add(0, 1, 0), PULL);
        for (LivingEntity e : near) {
            pull(player, maw.centre, e, age >= COLLAPSE);
        }
        if ((age - OPENS) % 10 == 0) {
            for (LivingEntity e : near) {
                if (flat(e.position(), maw.centre) <= RADIUS + e.getBbWidth() / 2) {
                    hurt(player, e, BITE, false);
                }
            }
            broadcast(player, Cue.of(GRAB_CUE).at(maw.centre)
                    .entities(near.stream().filter(e -> flat(e.position(), maw.centre) <= RADIUS + 3)
                            .limit(12).mapToInt(LivingEntity::getId).toArray()));
        }
    }

    @Override
    public void end(ServerPlayer player) {
        if (maws.remove(player.getUUID()) != null) {
            broadcast(player, Cue.of(END_CUE));
        }
    }

    @Override
    public void show(ServerPlayer viewer, ServerPlayer owner) {
        Maw maw = maws.get(owner.getUUID());
        if (maw != null) {
            send(viewer, owner, Cue.of(CAST_CUE).at(maw.centre).points(owner.position())
                    .age(now(owner) - maw.start));
        }
    }

    @Override
    public void reset() {
        maws.clear();
    }

    @Override
    public void refresh(ServerPlayer player) {
        status(player);
    }

    private record Maw(Vec3 centre, long start, ResourceKey<Level> dimension) {
    }
}
