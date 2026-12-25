package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModEntities;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class Leviathan extends Creature implements Enemy {
    public static final int SEGMENTS = 26;
    public static final int CORE = 3;
    public static final double NECK = 3.2, SPACING = 1.7;
    public static final int SERPENT = 0, BREAKING = 1, CELESTIAL = 2;
    public static final int RINGS = 3, KNOTS = 3;
    public static final double[] RING_RADIUS = {5.8, 4.6, 7.0}, RING_TILT = {0.62, -0.5, 0.35};
    private static final double[] RING_SPIN = {0.022, -0.031, 0.017}, RING_WANDER = {0.006, -0.008, 0.004};
    private static final EntityDataAccessor<Integer> FORM =
            SynchedEntityData.defineId(Leviathan.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RING_STATE =
            SynchedEntityData.defineId(Leviathan.class, EntityDataSerializers.INT);
    private static final double GRAIN = 0.25;
    private static final int REMEMBERED = 260;

    private final Deque<Vec3> trail = new ArrayDeque<>();
    private final List<LeviathanSegment> body = new ArrayList<>();
    private final Map<String, Landed> landed = new HashMap<>();
    public float gape, gapeO, chest, chestO;
    public int formAge;
    private boolean fresh;
    private int part = -1;
    private int lastForm = SERPENT;

    public Leviathan(EntityType<? extends Creature> type, Level level) {
        super(type, level, CreatureType.ASTRAL_LEVIATHAN);
        lookControl = new LookControl(this) {
            @Override
            public void tick() {
            }
        };
        noPhysics = true;
        setNoGravity(true);
    }

    public static double ringTurn(int ring, double time) {
        return (time * RING_WANDER[ring] + ring * 2.1) % (Math.PI * 2);
    }

    public static double ringSpin(int ring, double time) {
        return time * RING_SPIN[ring] % (Math.PI * 2);
    }

    public static Vec3 knot(int ring, int knot, double time) {
        double a = ringSpin(ring, time) + knot * Math.PI * 2 / KNOTS, r = RING_RADIUS[ring];
        double x = Math.cos(a) * r, flat = -Math.sin(a) * r;
        double y = -flat * Math.sin(RING_TILT[ring]), z = flat * Math.cos(RING_TILT[ring]);
        double turn = ringTurn(ring, time);
        return new Vec3(x * Math.cos(turn) + z * Math.sin(turn), y, -x * Math.sin(turn) + z * Math.cos(turn));
    }

    public static float girth(int segment) {
        float along = segment / (float) (SEGMENTS - 1);
        return along < 0.3F ? 0.9F + along / 3 : 1 - (along - 0.3F) * 0.78F;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FORM, SERPENT);
        builder.define(RING_STATE, 0b111);
    }

    public int form() {
        return entityData.get(FORM);
    }

    void setForm(int form) {
        entityData.set(FORM, form);
        if (level() instanceof ServerLevel level) {
            grow(level);
        }
    }

    public boolean ringWhole(int ring) {
        return (entityData.get(RING_STATE) >> ring & 1) != 0;
    }

    public boolean ringOpen(int ring) {
        return (entityData.get(RING_STATE) >> 4 + ring & 1) != 0;
    }

    void setRingState(int state) {
        entityData.set(RING_STATE, state);
    }

    public Vec3 partAt(int i, float partial) {
        if (form() != CELESTIAL) {
            return segment(i, partial);
        }
        Vec3 middle = partial >= 1 ? heart() : getPosition(partial).add(0, getBbHeight() / 2, 0);
        if (i >= RINGS * KNOTS) {
            return middle;
        }
        return middle.add(knot(i / KNOTS, i % KNOTS, level().getGameTime() + (partial >= 1 ? 0 : partial)));
    }

    public Vec3 heart() {
        return position().add(0, getBbHeight() / 2, 0);
    }

    public Vec3 along(double distance, float partial) {
        Vec3 last = partial >= 1 ? heart() : getPosition(partial).add(0, getBbHeight() / 2, 0);
        Vec3 way = null;
        double left = distance;
        boolean skip = fresh && partial < 1;
        for (Vec3 point : trail) {
            if (skip) {
                skip = false;
                continue;
            }
            double step = last.distanceTo(point);
            if (step > 1e-4) {
                if (step >= left) {
                    return last.lerp(point, left / step);
                }
                way = point.subtract(last).scale(1 / step);
                left -= step;
                last = point;
            }
        }
        if (way == null) {
            way = Vec3.directionFromRotation(getXRot(), getYRot()).scale(-1);
        }
        return last.add(way.scale(left));
    }

    public Vec3 segment(int i, float partial) {
        return along(NECK + SPACING * i, partial);
    }

    void forget() {
        trail.clear();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            formAge = form() == lastForm ? formAge + 1 : 0;
            lastForm = form();
            gapeO = gape;
            chestO = chest;
            gape = Mth.clamp(gape + (action() == Action.WINDUP ? 0.09F : -0.07F), 0, 1);
            chest = Mth.clamp(chest + (action() == Action.EXPOSED ? 0.05F : -0.06F), 0, 1);
        }
        Vec3 here = heart();
        Vec3 newest = trail.peekFirst();
        if (newest != null && newest.distanceToSqr(here) > 64) {
            trail.clear();
            newest = null;
        }
        fresh = newest == null || newest.distanceToSqr(here) >= GRAIN * GRAIN;
        if (fresh) {
            trail.addFirst(here);
            while (trail.size() > REMEMBERED) {
                trail.removeLast();
            }
        }
        if (level() instanceof ServerLevel level && isAlive() && tickCount % 10 == 1) {
            grow(level);
        }
    }

    private boolean wants(int i) {
        return form() != CELESTIAL || i < RINGS * KNOTS && ringWhole(i / KNOTS);
    }

    private void grow(ServerLevel level) {
        body.removeIf(Entity::isRemoved);
        boolean celestial = form() == CELESTIAL;
        body.removeIf(s -> {
            if (wants(s.index()) && s.knot() == celestial) {
                return false;
            }
            s.discard();
            return true;
        });
        boolean[] there = new boolean[SEGMENTS];
        body.forEach(s -> there[s.index()] = true);
        for (int i = 0; i < SEGMENTS; i++) {
            if (!there[i] && wants(i)) {
                LeviathanSegment segment = ModEntities.LEVIATHAN_SEGMENT.get().create(level);
                segment.attach(this, i);
                level.addFreshEntity(segment);
                body.add(segment);
            }
        }
    }

    public List<LeviathanSegment> body() {
        return body;
    }

    int struckPart() {
        return part;
    }

    boolean hurtAt(int segment, DamageSource source, float amount) {
        part = segment;
        try {
            return hurt(source, amount);
        } finally {
            part = -1;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            Entity by = source.getEntity();
            if (by == null || by == this) {
                return false;
            }
            String key = by.getUUID() + source.getMsgId()
                    + (source.getDirectEntity() == null ? 0 : source.getDirectEntity().getId());
            long now = level().getGameTime();
            if (landed.size() > 64) {
                landed.values().removeIf(at -> at.tick < now);
            }
            Landed before = landed.get(key);
            if (before != null && before.tick == now && before.part != part) {
                return false;
            }
            landed.put(key, new Landed(now, part));
        }
        return super.hurt(source, amount);
    }

    @Override
    public void remove(RemovalReason reason) {
        body.forEach(Entity::discard);
        body.clear();
        super.remove(reason);
    }

    @Override
    public void travel(Vec3 input) {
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
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(NECK + SPACING * SEGMENTS + 4);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256 * 256;
    }

    void barTitle(Component title) {
        barName(title);
    }

    private record Landed(long tick, int part) {
    }
}
