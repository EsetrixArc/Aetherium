package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residue;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Attacks and helpers that several brains use. */
final class Moves {
    static boolean every(Creature self, int ticks) {
        // Offset by id so a group does not act in lockstep.
        return (self.tickCount + self.getId() * 7) % ticks == 0;
    }

    static void particles(ServerLevel level, ParticleOptions type, Vec3 at, int count, double spread) {
        level.sendParticles(type, at.x, at.y, at.z, count, spread, spread, spread, 0.02);
    }

    static void sound(Creature self, SoundEvent sound, float pitch) {
        self.level().playSound(null, self.blockPosition(), sound, SoundSource.HOSTILE, 1, pitch);
    }

    static List<Player> players(Creature self, double radius) {
        return self.level().getEntitiesOfClass(Player.class, self.getBoundingBox().inflate(radius),
                p -> p.isAlive() && !p.isCreative() && !p.isSpectator());
    }

    static <T extends Entity> List<T> near(Creature self, Class<T> type, double radius) {
        return self.level().getEntitiesOfClass(type, self.getBoundingBox().inflate(radius), e -> e != self && e.isAlive());
    }

    /** A shockwave around the creature that hurts and throws players. */
    static void slam(Creature self, ServerLevel level, double radius, float damage) {
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * 2 * i / 40;
            particles(level, ParticleTypes.CLOUD,
                    self.position().add(Math.cos(a) * radius * 0.7, 0.2, Math.sin(a) * radius * 0.7), 1, 0.1);
        }
        sound(self, net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(), 0.6F);
        for (LivingEntity target : near(self, LivingEntity.class, radius)) {
            boolean enemy = self instanceof net.minecraft.world.entity.monster.Enemy
                    ? target instanceof Player
                    : target instanceof net.minecraft.world.entity.monster.Enemy;
            if (enemy && target.hurt(self.damageSources().mobAttack(self), damage)) {
                Vec3 away = target.position().subtract(self.position()).normalize();
                target.push(away.x * 0.9, 0.55, away.z * 0.9);
                target.hurtMarked = true;
            }
        }
    }

    static void bolt(Creature self, LivingEntity target, Residue residue, float power, boolean homing) {
        ArcaneBolt bolt = new ArcaneBolt(self.level(), self);
        bolt.configure(residue, power, homing);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(bolt.position()).normalize();
        bolt.shoot(aim.x, aim.y, aim.z, 1.1F, 1);
        self.level().addFreshEntity(bolt);
        sound(self, net.minecraft.sounds.SoundEvents.ILLUSIONER_CAST_SPELL, 1.4F);
    }

    /** Draws a line of particles, for attacks that have no projectile. */
    static void beam(ServerLevel level, ParticleOptions type, Vec3 from, Vec3 to) {
        Vec3 step = to.subtract(from);
        int count = (int) (step.length() * 3) + 1;
        for (int i = 0; i <= count; i++) {
            particles(level, type, from.add(step.scale(i / (double) count)), 1, 0.02);
        }
    }

    static void teleport(Creature self, double radius) {
        for (int i = 0; i < 12; i++) {
            double x = self.getX() + (self.getRandom().nextDouble() - 0.5) * 2 * radius;
            double z = self.getZ() + (self.getRandom().nextDouble() - 0.5) * 2 * radius;
            Vec3 before = self.position();
            if (self.randomTeleport(x, self.getY() + 2, z, true)) {
                if (self.level() instanceof ServerLevel level) {
                    particles(level, ParticleTypes.PORTAL, before.add(0, 1, 0), 30, 0.3);
                }
                sound(self, net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT, 1.2F);
                return;
            }
        }
    }

    static <T extends Mob> T summon(Creature self, ServerLevel level, EntityType<T> type) {
        T mob = type.spawn(level, spotInSight(self, level, type), MobSpawnType.MOB_SUMMONED);
        if (mob != null) {
            mob.setTarget(self.getTarget());
            mob.getPersistentData().putUUID("atherium:summoner", self.getUUID());
            particles(level, ParticleTypes.SOUL, mob.position().add(0, 0.5, 0), 20, 0.4);
        }
        return mob;
    }

    /**
     * Somewhere near with a floor, room to stand and a clear view of the summoner, so that nothing
     * arrives in the cave next door. Falls back to the summoner's own spot.
     */
    private static BlockPos spotInSight(Creature self, ServerLevel level, EntityType<?> type) {
        var random = self.getRandom();
        for (int attempt = 0; attempt < 48; attempt++) {
            // Close in as attempts fail, for cramped rooms.
            int reach = attempt < 32 ? 5 : 2;
            BlockPos column = self.blockPosition().offset(random.nextInt(reach * 2 + 1) - reach, 0,
                    random.nextInt(reach * 2 + 1) - reach);
            for (int dy = 2; dy >= -3; dy--) {
                BlockPos pos = column.above(dy);
                var floor = level.getBlockState(pos.below()).getCollisionShape(level, pos.below());
                var box = type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                // In the King's arena, nobody is raised on the far side of the ward.
                if (self.stage() == KingEncounter.Stage.FIGHT
                        && self.arena().radius(Vec3.atBottomCenterOf(pos)) > Arena.WARD_INNER - 0.7) {
                    continue;
                }
                if (floor.isEmpty() || !level.noCollision(box) || level.containsAnyLiquid(box)) {
                    continue;
                }
                Vec3 head = new Vec3(pos.getX() + 0.5, pos.getY() + box.getYsize() * 0.85, pos.getZ() + 0.5);
                if (level.clip(new ClipContext(self.getEyePosition(), head, ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, self)).getType() == HitResult.Type.MISS) {
                    return pos;
                }
            }
        }
        return self.blockPosition();
    }

    static List<Mob> minions(Creature self, double radius) {
        return self.level().getEntitiesOfClass(Mob.class, self.getBoundingBox().inflate(radius),
                m -> m.isAlive() && m.getPersistentData().hasUUID("atherium:summoner")
                        && m.getPersistentData().getUUID("atherium:summoner").equals(self.getUUID()));
    }

    private Moves() {}
}
