package dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit;

import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Creature;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class Stasis {
    private static final Set<Integer> SERVER = ConcurrentHashMap.newKeySet(), CLIENT = ConcurrentHashMap.newKeySet();

    private Stasis() {
    }

    private static Set<Integer> side(boolean client) {
        return client ? CLIENT : SERVER;
    }

    public static boolean holds(Entity entity) {
        Set<Integer> held = side(entity.level().isClientSide);
        return !held.isEmpty() && held.contains(entity.getId()) && !(entity instanceof Player)
                && entity.countPlayerPassengers() <= 0;
    }

    public static void hold(Level level, int id) {
        side(level.isClientSide).add(id);
    }

    public static void release(Level level, int id) {
        side(level.isClientSide).remove(id);
    }

    public static void clear(boolean client) {
        side(client).clear();
    }

    public static final class Field {
        private static final int FLIGHT = 4;
        public final Vec3 centre;
        public final double radius;
        private final Set<Integer> held = new LinkedHashSet<>();

        public Field(Vec3 centre, double radius) {
            this.centre = centre;
            this.radius = radius;
        }

        public static boolean tooGreat(Entity entity) {
            return entity instanceof Creature creature && creature.creature().showsBossBar();
        }

        public List<Integer> tick(ServerPlayer owner) {
            ServerLevel level = owner.serverLevel();
            List<Integer> caught = new ArrayList<>();
            for (Entity e : level.getEntities((Entity) null, new AABB(centre, centre).inflate(radius),
                    e -> e.position().distanceTo(centre) <= radius && e != owner)) {
                if (tooGreat(e)) {
                    ((LivingEntity) e).addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 3, false,
                            false));
                } else if (e instanceof Player other) {
                    if (Targeting.isEnemy(owner, other)) {
                        other.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 2, false, false));
                    }
                } else if (held.contains(e.getId())) {
                    if (e instanceof LivingEntity living && living.invulnerableTime > 0) {
                        living.invulnerableTime--;
                    }
                    hold(level, e.getId());
                } else if (!(e instanceof HangingEntity) && e.countPlayerPassengers() == 0
                        && (!(e instanceof Projectile) || e.tickCount >= FLIGHT)) {
                    held.add(e.getId());
                    hold(level, e.getId());
                    caught.add(e.getId());
                }
            }
            return caught;
        }

        public Set<Integer> held() {
            return held;
        }

        public void release(ServerLevel level) {
            held.forEach(id -> Stasis.release(level, id));
            held.clear();
        }
    }
}
