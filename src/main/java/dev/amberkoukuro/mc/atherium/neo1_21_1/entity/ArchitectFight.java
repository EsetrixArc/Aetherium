package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class ArchitectFight extends GreatFight {
    static final String IMAGE = "atherium:image";
    private static final double HALF = 1.5;
    private static final int MOST = 10;

    private final List<Vec3> voids = new ArrayList<>();
    private final List<UUID> images = new ArrayList<>();
    private int mirrored;
    private float struckWhileMirrored;

    private static boolean over(Vec3 hole, Vec3 at) {
        return Math.abs(at.x - hole.x) <= HALF && Math.abs(at.z - hole.z) <= HALF && at.y - hole.y < 1.2
                && at.y - hole.y > -2;
    }

    public static boolean rebuild(ServerPlayer player, BlockPos looked) {
        ServerLevel level = player.serverLevel();
        for (Creature boss : level.getEntitiesOfClass(Creature.class, player.getBoundingBox().inflate(48),
                c -> c.brain() instanceof ArchitectFight)) {
            ArchitectFight fight = (ArchitectFight) boss.brain();
            Vec3 at = Vec3.atBottomCenterOf(looked);
            var hole = fight.voids.stream()
                    .filter(v -> Math.abs(at.x - v.x) <= HALF && Math.abs(at.z - v.z) <= HALF
                            && Math.abs(at.y - v.y) < 3)
                    .findFirst();
            if (hole.isPresent()) {
                fight.voids.remove(hole.get());
                BossKit.KIT.burst(level, BossKit.Style.ARCHITECT, hole.get(), 2);
                BossKit.KIT.beam(level, BossKit.Style.ARCHITECT, hole.get(), boss.position().add(0, 2, 0), 14);
                boss.hurt(level.damageSources().indirectMagic(player, player), 16);
                Moves.sound(boss, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F);
                return true;
            }
        }
        return false;
    }

    @Override
    BossKit.Style style() {
        return BossKit.Style.ARCHITECT;
    }

    @Override
    public double chaseSpeed() {
        return 0.8;
    }

    @Override
    void felt(Creature self, float amount) {
        if (mirrored > 0) {
            struckWhileMirrored += amount;
        }
    }

    public List<Vec3> voids() {
        return voids;
    }

    @Override
    void movement(Creature self, ServerLevel level) {
        announce(level, phase == 2 ? "message.atherium.boss.ruled" : "message.atherium.boss.mirror");
        if (phase == 3) {
            later(30, () -> mirror(self, level));
        }
    }

    @Override
    void act(Creature self, ServerLevel level) {
        ServerPlayer target = nearest(self, level);
        holes(self, level);
        if (mirrored > 0 && (--mirrored == 0 || struckWhileMirrored >= 30)) {
            collapse(level);
        }
        if (target == null) {
            return;
        }
        if (mirrored == 0 && age % 110 == 55 && self.distanceTo(target) < 6) {
            Vec3 to = spot(level, self.getRandom().nextDouble() * Math.PI * 2, 6 + self.getRandom().nextDouble() * 4);
            BossKit.KIT.burst(level, style(), self.position().add(0, 1.6, 0), 2);
            self.teleportTo(to.x, to.y, to.z);
            sound(self, SoundEvents.PISTON_CONTRACT, 0.6F);
        }
        int unmake = phase == 1 ? 80 : phase == 2 ? 66 : 56;
        if (age % unmake == 20) {
            var all = fighters(level).stream().filter(p -> !p.isCreative()).toList();
            if (!all.isEmpty()) {
                unmake(self, level, all.get(self.getRandom().nextInt(all.size())).position());
            }
        }
        if (age % 120 == 70) {
            rule(self, level, target);
        }
        if (age % 230 == 180 && mirrored == 0) {
            fold(self, level);
        }
        if (age % 55 == 5 && self.distanceTo(target) > 4) {
            self.windup(12, () -> Moves.bolt(self, target, null, 1.1F, true));
        }
        if (phase == 3 && mirrored == 0 && age % 360 == 0) {
            mirror(self, level);
        }
    }

    void unmake(Creature self, ServerLevel level, Vec3 under) {
        double x = Math.floor(under.x) + 0.5, z = Math.floor(under.z) + 0.5;
        Vec3 at = new Vec3(x, floor(level, x, z), z);
        if (voids.stream().anyMatch(v -> Math.abs(v.x - x) < 2 && Math.abs(v.z - z) < 2)) {
            return;
        }
        BossKit.KIT.warn(level, style(), BossKit.SQUARE, at, at, HALF, 45);
        later(45, () -> {
            voids.add(at);
            if (voids.size() > MOST) {
                voids.remove(0);
            }
            sound(self, SoundEvents.DEEPSLATE_TILES_BREAK, 0.5F);
        });
    }

    private void holes(Creature self, ServerLevel level) {
        if (age % 10 != 0 || voids.isEmpty()) {
            return;
        }
        for (ServerPlayer player : fighters(level)) {
            if (!player.isCreative() && voids.stream().anyMatch(v -> over(v, player.position()))
                    && harm(self, player, 5)) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
            }
        }
    }

    private void rule(Creature self, ServerLevel level, ServerPlayer target) {
        double turn = self.getRandom().nextInt(4) * Math.PI / 4;
        sound(self, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.6F);
        ruled(self, level, target.position(), turn, 0);
        if (phase >= 2) {
            ruled(self, level, target.position(), turn, 6);
            ruled(self, level, target.position(), turn, -6);
        }
        if (phase == 3) {
            later(18, () -> ruled(self, level, target.position(), turn + Math.PI / 2, 0));
        }
    }

    private void ruled(Creature self, ServerLevel level, Vec3 through, double angle, double aside) {
        Vec3 along = new Vec3(Math.cos(angle), 0, Math.sin(angle));
        Vec3 at = through.add(-along.z * aside, 0, along.x * aside);
        line(self, level, at.subtract(along.scale(RADIUS)), at.add(along.scale(RADIUS)), 1.1, 32, 12);
    }

    private void fold(Creature self, ServerLevel level) {
        sound(self, SoundEvents.PISTON_EXTEND, 0.5F);
        BossKit.KIT.circle(level, style(), middle(), RADIUS - 2, 40);
        later(40, () -> {
            for (ServerPlayer player : fighters(level)) {
                Vec3 from = player.position().subtract(middle());
                Vec3 to = middle().add(-from.z, from.y, from.x);
                if (!player.isCreative() && level.noCollision(player,
                        player.getBoundingBox().move(to.subtract(player.position())))) {
                    BossKit.KIT.burst(level, style(), player.position().add(0, 1, 0), 1.5);
                    player.connection.teleport(to.x, to.y, to.z, player.getYRot() + 90, player.getXRot());
                }
            }
            sound(self, SoundEvents.PISTON_CONTRACT, 0.5F);
        });
    }

    void mirror(Creature self, ServerLevel level) {
        collapse(level);
        int mine = self.getRandom().nextInt(4);
        for (int i = 0; i < 4; i++) {
            Vec3 at = spot(level, Math.PI / 2 * i, 9);
            if (i == mine) {
                self.teleportTo(at.x, at.y, at.z);
                continue;
            }
            Creature image = ModEntities.creature(CreatureType.PALE_ARCHITECT).create(level);
            if (image != null) {
                image.getPersistentData().putBoolean(IMAGE, true);
                image.getPersistentData().putUUID("atherium:summoner", self.getUUID());
                image.moveTo(at.x, at.y, at.z, (float) (90 * i + 90), 0);
                image.finalizeSpawn(level, level.getCurrentDifficultyAt(image.blockPosition()),
                        MobSpawnType.MOB_SUMMONED, null);
                image.setNoAi(true);
                image.setSilent(true);
                level.addFreshEntity(image);
                images.add(image.getUUID());
            }
            BossKit.KIT.burst(level, style(), at.add(0, 1.6, 0), 2);
        }
        mirrored = 280;
        struckWhileMirrored = 0;
        sound(self, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.6F);
    }

    private void collapse(ServerLevel level) {
        mirrored = 0;
        for (Creature image : images(level)) {
            BossKit.KIT.burst(level, style(), image.position().add(0, 1.6, 0), 2);
            image.discard();
        }
        images.clear();
    }

    private List<Creature> images(ServerLevel level) {
        return level.getEntitiesOfClass(Creature.class, new AABB(centre()).inflate(32),
                c -> images.contains(c.getUUID()));
    }

    @Override
    public float incoming(Creature self, DamageSource source, float amount) {
        if (!self.getPersistentData().getBoolean(IMAGE)) {
            return super.incoming(self, source, amount);
        }
        if (source.getEntity() == null && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return 0;
        }
        if (self.level() instanceof ServerLevel level && self.getPersistentData().hasUUID("atherium:summoner")
                && level.getEntity(self.getPersistentData().getUUID("atherium:summoner")) instanceof Creature boss
                && boss.brain() instanceof ArchitectFight fight) {
            fight.circle(boss, level, self.position(), 4, 16, 9, null);
            fight.images.remove(self.getUUID());
        }
        self.discard();
        return 0;
    }

    @Override
    public void death(Creature self, ServerLevel level) {
        if (!self.getPersistentData().getBoolean(IMAGE)) {
            super.death(self, level);
        }
    }

    @Override
    void cleanup(Creature self, ServerLevel level) {
        voids.clear();
        collapse(level);
    }

    @Override
    void describe(Creature self, List<Vec3> points, List<Integer> numbers) {
        points.addAll(voids);
        numbers.add(voids.size());
        numbers.add(mirrored > 0 ? 1 : 0);
        images((ServerLevel) self.level()).forEach(i -> points.add(i.position()));
    }
}
