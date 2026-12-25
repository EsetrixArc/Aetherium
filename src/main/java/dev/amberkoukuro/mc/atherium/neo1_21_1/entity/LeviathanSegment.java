package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class LeviathanSegment extends Mob implements Enemy {
    public static final float SIZE = 3.2F, KNOT_SIZE = 2.1F;
    private static final EntityDataAccessor<Integer> HEAD =
            SynchedEntityData.defineId(LeviathanSegment.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> INDEX =
            SynchedEntityData.defineId(LeviathanSegment.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> KNOT =
            SynchedEntityData.defineId(LeviathanSegment.class, EntityDataSerializers.BOOLEAN);

    public LeviathanSegment(EntityType<? extends LeviathanSegment> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setSilent(true);
        setNoAi(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1024)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(HEAD, -1);
        builder.define(INDEX, 0);
        builder.define(KNOT, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (INDEX.equals(key) || KNOT.equals(key)) {
            refreshDimensions();
        }
    }

    void attach(Leviathan head, int index) {
        entityData.set(HEAD, head.getId());
        entityData.set(INDEX, index);
        entityData.set(KNOT, head.form() == Leviathan.CELESTIAL);
        refreshDimensions();
        follow(head);
    }

    public Leviathan head() {
        return level().getEntity(entityData.get(HEAD)) instanceof Leviathan head ? head : null;
    }

    public int index() {
        return entityData.get(INDEX);
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        float size = knot() ? KNOT_SIZE : SIZE * Leviathan.girth(index());
        return EntityDimensions.scalable(size, size);
    }

    public boolean knot() {
        return entityData.get(KNOT);
    }

    private void follow(Leviathan head) {
        Vec3 at = head.partAt(index(), 1);
        setPos(at.x, at.y - getBbHeight() / 2, at.z);
    }

    @Override
    public void tick() {
        super.tick();
        Leviathan head = head();
        if (head != null && head.isAlive()) {
            follow(head);
        } else if (!level().isClientSide) {
            discard();
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Leviathan head = head();
        return !level().isClientSide && head != null && head.isAlive() && head.hurtAt(index(), source, amount);
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    public void push(Entity other) {
    }

    @Override
    protected void doPush(Entity other) {
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
    }
}
