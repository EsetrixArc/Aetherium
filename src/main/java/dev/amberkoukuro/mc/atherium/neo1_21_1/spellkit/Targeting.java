package dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit;

import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Creature;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Who a spell may hurt, and where to send it. */
public final class Targeting {
    public record Aim(Vec3 point, LivingEntity target) {}

    /** How long a player you struck stays an opponent. */
    private static final int GRUDGE = 200;

    /**
     * What a spell may go after on its own: monsters, whatever is after you, and whatever you are fighting.
     * Never your pets or the livestock, and never a player who is only standing nearby.
     */
    public static boolean isEnemy(ServerPlayer owner, LivingEntity e) {
        if (e == owner || !e.isAlive() || !e.isAttackable()) {
            return false;
        }
        if (e instanceof Player other) {
            // Aiming at someone still reaches them; see victims. This is only about picking.
            boolean fighting = other == owner.getLastHurtByMob() || other == owner.getLastHurtMob()
                    && owner.tickCount - owner.getLastHurtMobTimestamp() < GRUDGE;
            return fighting && !other.isSpectator() && !other.isCreative() && owner.canHarmPlayer(other);
        }
        if (e instanceof OwnableEntity pet && owner.getUUID().equals(pet.getOwnerUUID())
                || e instanceof Creature creature && creature.isOwnedBy(owner)) {
            return false;
        }
        return e instanceof Enemy || e instanceof Mob mob && mob.getTarget() == owner
                || e == owner.getLastHurtByMob() || e == owner.getLastHurtMob();
    }

    /** Nearest first. */
    public static List<LivingEntity> enemies(ServerPlayer owner, Vec3 centre, double radius) {
        List<LivingEntity> found = new ArrayList<>(owner.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(centre, centre).inflate(radius), e -> isEnemy(owner, e)
                        && e.getBoundingBox().getCenter().distanceTo(centre) <= radius + e.getBbWidth() / 2));
        found.sort(Comparator.comparingDouble(e -> e.distanceToSqr(centre)));
        return found;
    }

    /** Enemies within reach of a blow, and whatever was aimed at even if it is harmless. */
    public static List<LivingEntity> victims(ServerPlayer owner, Vec3 centre, double radius, LivingEntity marked) {
        List<LivingEntity> found = enemies(owner, centre, radius);
        if (marked != null && marked != owner && marked.isAlive() && !found.contains(marked)
                && marked.getBoundingBox().getCenter().distanceTo(centre) <= radius) {
            found.add(marked);
        }
        return found;
    }

    /**
     * What is under the crosshair; failing that the enemy nearest to it in front; failing that the ground
     * or air ahead.
     */
    public static Aim aim(ServerPlayer owner, double range) {
        Vec3 eye = owner.getEyePosition(), look = owner.getLookAngle(), end = eye.add(look.scale(range));
        var block = owner.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        Vec3 stop = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(owner, eye, stop,
                new AABB(eye, stop).inflate(1), e -> e instanceof LivingEntity && e.isPickable() && !e.isSpectator(),
                range * range);
        if (hit != null && hit.getEntity() instanceof LivingEntity target) {
            return new Aim(target.getBoundingBox().getCenter(), target);
        }
        LivingEntity near = null;
        double best = Math.cos(Math.toRadians(25));
        for (LivingEntity e : enemies(owner, eye, range - 4)) {
            double dot = e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look);
            if (dot > best && owner.hasLineOfSight(e)) {
                best = dot;
                near = e;
            }
        }
        if (near != null) {
            return new Aim(near.getBoundingBox().getCenter(), near);
        }
        return new Aim(eye.add(look.scale(Math.min(7, eye.distanceTo(stop)))), null);
    }

    /** The ground under the crosshair out to {@code range}, or under that far point if it meets nothing. */
    public static Vec3 lookGround(Player owner, double range) {
        Vec3 eye = owner.getEyePosition(), end = eye.add(owner.getLookAngle().scale(range));
        var hit = owner.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, owner));
        Vec3 at = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
        var down = owner.level().clip(new ClipContext(at.add(0, 0.5, 0), at.add(0, -96, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, owner));
        return down.getType() == HitResult.Type.MISS ? at : down.getLocation();
    }

    /**
     * Picks {@code count} spots for area strikes: each in turn on the thickest remaining knot of enemies,
     * then any left over in a ring around the first.
     */
    public static List<Vec3> clusters(List<Vec3> enemies, Vec3 fallback, int count, double radius) {
        List<Vec3> left = new ArrayList<>(enemies), points = new ArrayList<>();
        while (points.size() < count && !left.isEmpty()) {
            Vec3 best = null;
            List<Vec3> covered = List.of();
            for (Vec3 candidate : left) {
                List<Vec3> group = left.stream().filter(p -> flat(p, candidate) <= radius).toList();
                if (group.size() > covered.size() || group.size() == covered.size() && best != null
                        && candidate.distanceToSqr(fallback) < best.distanceToSqr(fallback)) {
                    best = candidate;
                    covered = group;
                }
            }
            Vec3 middle = Vec3.ZERO;
            for (Vec3 p : covered) {
                middle = middle.add(p);
            }
            middle = middle.scale(1.0 / covered.size());
            // The middle of a crescent-shaped crowd can miss its ends; the chosen member cannot.
            Vec3 point = flat(middle, best) <= radius / 2 ? middle : best;
            points.add(point);
            left.removeIf(p -> flat(p, point) <= radius);
            left.removeAll(covered);
        }
        Vec3 centre = points.isEmpty() ? fallback : points.getFirst();
        int spare = count - points.size();
        for (int i = 0; i < spare; i++) {
            double angle = Math.PI * 2 * i / spare + 0.4;
            double reach = radius * (points.isEmpty() ? 1.6 : 1.4);
            points.add(centre.add(Math.cos(angle) * reach, 0, Math.sin(angle) * reach));
        }
        return points;
    }

    /** Distance ignoring height. */
    public static double flat(Vec3 a, Vec3 b) {
        return Math.hypot(a.x - b.x, a.z - b.z);
    }

    /** The level direction of a vector, or where the player faces if it points straight up or down. */
    public static Vec3 heading(ServerPlayer player, Vec3 vector) {
        Vec3 flat = vector.multiply(1, 0, 1);
        return flat.lengthSqr() < 0.04 ? Vec3.directionFromRotation(0, player.getYRot()) : flat.normalize();
    }

    /** The floor under a point, looked for from a little above it. */
    public static Vec3 ground(ServerPlayer owner, Vec3 point) {
        var hit = owner.level().clip(new ClipContext(point.add(0, 3, 0), point.add(0, -16, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, owner));
        return hit.getType() == HitResult.Type.MISS ? point : hit.getLocation();
    }

    private Targeting() {}
}
