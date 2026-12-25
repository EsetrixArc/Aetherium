package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

final class LeviathanDevouring {
    private static final int ANCHORS = 4;
    private static final double ANCHOR_RING = 19, COLLAPSE_REACH = 12;
    private static final int BITES = 3;
    private final LeviathanFight fight;
    private final UUID[] anchors = new UUID[ANCHORS];
    private final int[] bites = new int[ANCHORS];
    private final List<Standing> rocks = new ArrayList<>(), tendrils = new ArrayList<>();
    private final Set<UUID> lashed = new HashSet<>();
    boolean locked;
    private UUID marker;
    private Vec3 point = Vec3.ZERO;
    private double lashFrom;
    private int lashStart = -1;

    LeviathanDevouring(LeviathanFight fight) {
        this.fight = fight;
    }

    private static boolean loose(Entity e) {
        if (e instanceof ItemEntity) {
            return true;
        }
        return e instanceof LivingEntity && !(e instanceof Player) && !(e instanceof LeviathanSegment)
                && !(e instanceof Creature c && (c.creature() == CreatureType.ASTRAL_LEVIATHAN || c.isNoAi()));
    }

    private Creature anchor(ServerLevel level, int i) {
        return anchors[i] != null && level.getEntity(anchors[i]) instanceof Creature c && c.isAlive() ? c : null;
    }

    void raise(Creature self, ServerLevel level) {
        for (int i = 0; i < ANCHORS; i++) {
            if (anchor(level, i) != null) {
                continue;
            }
            double angle = Math.PI / 4 + i * Math.PI / 2;
            Creature made = stand(self, level, CreatureType.ASTRAL_ANCHOR, fight.spot(level, angle, ANCHOR_RING));
            if (made == null) {
                continue;
            }
            anchors[i] = made.getUUID();
            bites[i] = 0;
            if (locked) {
                made.setAction(Creature.Action.EXPOSED);
            }
            BossKit.KIT.beam(level, fight.style(), made.position().add(0, 24, 0), made.position(), 16);
        }
    }

    private Creature stand(Creature self, ServerLevel level, CreatureType type, Vec3 at) {
        Creature made = ModEntities.creature(type).spawn(level, BlockPos.containing(at), MobSpawnType.MOB_SUMMONED);
        if (made != null) {
            made.setNoAi(true);
            made.setScripted(true);
            made.moveTo(at.x, at.y, at.z, self.getRandom().nextFloat() * 360, 0);
            made.getPersistentData().putUUID(LeviathanProps.OF, self.getUUID());
        }
        return made;
    }

    void light(Creature self, ServerLevel level, Creature anchor, ServerPlayer player) {
        int which = -1;
        for (int i = 0; i < ANCHORS; i++) {
            if (anchor.getUUID().equals(anchors[i])) {
                which = i;
            }
        }
        if (which < 0 || anchor.action() == Creature.Action.EXPOSED) {
            return;
        }
        bites[which] = 0;
        anchor.setAction(Creature.Action.EXPOSED);
        BossKit.KIT.burst(level, fight.style(), anchor.position().add(0, 2.4, 0), 4);
        anchor.playSound(SoundEvents.BEACON_ACTIVATE, 1.6F, 1.2F);
        int lit = lit(level);
        fight.announce(level, "message.atherium.boss.leviathan.anchor_lit", lit, ANCHORS);
        if (lit == ANCHORS && !locked) {
            locked = true;
            fight.announce(level, "message.atherium.boss.leviathan.anchors_all");
            for (int i = 0; i < ANCHORS; i++) {
                BossKit.KIT.beam(level, fight.style(), anchor(level, i).position().add(0, 2.6, 0), self.position()
                        .add(0, self.getBbHeight() / 2, 0), 30);
            }
            fight.anchorsAll(self, level);
        }
    }

    int lit(ServerLevel level) {
        int n = 0;
        for (int i = 0; i < ANCHORS; i++) {
            Creature anchor = anchor(level, i);
            if (anchor != null && anchor.action() == Creature.Action.EXPOSED) {
                n++;
            }
        }
        return n;
    }

    List<Vec3> domes(ServerLevel level) {
        List<Vec3> domes = new ArrayList<>();
        for (int i = 0; i < ANCHORS; i++) {
            Creature anchor = anchor(level, i);
            if (anchor != null && anchor.action() == Creature.Action.EXPOSED) {
                domes.add(anchor.position());
            }
        }
        return domes;
    }

    boolean sheltered(ServerLevel level, Vec3 at) {
        return domes(level).stream()
                .anyMatch(d -> Math.hypot(at.x - d.x, at.z - d.z) <= LeviathanFight.DOME);
    }

    boolean threatened(ServerLevel level) {
        return !locked && lit(level) > 0;
    }

    void bite(ServerLevel level, UUID id) {
        for (int i = 0; i < ANCHORS; i++) {
            Creature anchor = anchor(level, i);
            if (anchor == null || !id.equals(anchors[i]) || anchor.action() != Creature.Action.EXPOSED || locked) {
                continue;
            }
            anchor.playSound(SoundEvents.AMETHYST_BLOCK_BREAK, 1.6F, 0.6F);
            if (++bites[i] >= BITES) {
                bites[i] = 0;
                anchor.setAction(Creature.Action.IDLE);
                fight.announce(level, "message.atherium.boss.leviathan.anchor_dark");
            }
        }
    }

    void tick(Creature self, ServerLevel level) {
        expire(level, rocks);
        expire(level, tendrils);
        boolean between = fight.move == LeviathanFight.Move.ASCEND || fight.move == LeviathanFight.Move.BREAK;
        if (!between && fight.clock % 40 == 0) {
            raise(self, level);
        }
        if (!between && fight.clock % 500 == 250) {
            fight.announce(level, "message.atherium.boss.leviathan.gravity");
            for (ServerPlayer player : fight.fighters(level)) {
                if (!sheltered(level, player.position())) {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 90, 0, false, false));
                    player.addEffect(new MobEffectInstance(MobEffects.JUMP, 90, 1, false, false));
                }
            }
        }
        lash(self, level);
    }

    private void expire(ServerLevel level, List<Standing> standing) {
        standing.removeIf(s -> {
            Entity entity = level.getEntity(s.id);
            if (entity == null || !entity.isAlive()) {
                return true;
            }
            if (fight.clock < s.until) {
                return false;
            }
            BossKit.KIT.burst(level, fight.style(), entity.position().add(0, 1, 0), 2);
            entity.discard();
            return true;
        });
    }

    private void keep(ServerLevel level, List<Standing> standing, Creature made, int ticks, int most) {
        if (made == null) {
            return;
        }
        standing.add(new Standing(made.getUUID(), fight.clock + ticks));
        if (standing.size() > most) {
            Entity oldest = level.getEntity(standing.remove(0).id);
            if (oldest != null) {
                oldest.discard();
            }
        }
    }

    void collapse(Creature self, ServerLevel level, ServerPlayer target) {
        final int hold = 140;
        double a = fight.t * 0.035;
        fight.fly(self, fight.middle().add(Math.cos(a) * 20, 20, Math.sin(a) * 20), 0.9, 0.09);
        if (fight.t == 1) {
            Vec3 under = fight.within(target.position(), LeviathanFight.ARENA - 14);
            point = new Vec3(under.x, fight.floor(level, under.x, under.z) + 8, under.z);
            self.setAction(Creature.Action.WINDUP);
            fight.sound(self, SoundEvents.PORTAL_TRIGGER, 0.5F);
            fight.announce(level, "message.atherium.boss.leviathan.collapse");
            BossKit.KIT.singularity(level, point, hold);
            BossKit.KIT.circle(level, fight.style(), point.add(0, -8, 0), COLLAPSE_REACH, hold);
        }
        if (fight.t < hold) {
            for (Entity loose : level.getEntitiesOfClass(Entity.class, new AABB(point, point).inflate(16, 10, 16),
                    e -> loose(e))) {
                Vec3 to = point.subtract(loose.position());
                if (to.lengthSqr() > 4) {
                    loose.setDeltaMovement(loose.getDeltaMovement().scale(0.9).add(to.normalize().scale(0.09)));
                    loose.hasImpulse = true;
                }
            }
        }
        if (fight.t == hold) {
            Vec3 under = point.add(0, -8, 0);
            BossKit.KIT.burst(level, fight.style(), point, 6);
            BossKit.KIT.burst(level, fight.style(), under.add(0, 1, 0), COLLAPSE_REACH);
            fight.sound(self, SoundEvents.GENERIC_EXPLODE.value(), 0.4F);
            float damage = 22 * (1 - 0.12F * lit(level));
            for (ServerPlayer player : fight.fighters(level)) {
                if (!sheltered(level, player.position())
                        && Math.hypot(player.getX() - under.x, player.getZ() - under.z) <= COLLAPSE_REACH) {
                    fight.harm(self, player, damage);
                }
            }
        }
        if (fight.t >= hold + 15) {
            fight.done(self);
        }
    }

    void barrage(Creature self, ServerLevel level) {
        double a = fight.t * 0.03;
        fight.fly(self, fight.middle().add(Math.cos(a) * 22, 22, Math.sin(a) * 22), 0.9, 0.09);
        if (fight.t == 1) {
            self.setAction(Creature.Action.WINDUP);
            fight.sound(self, SoundEvents.BEACON_POWER_SELECT, 0.4F);
        }
        if (fight.t >= 15 && fight.t <= 135 && fight.t % 6 == 3) {
            int stone = (fight.t - 15) / 6;
            List<ServerPlayer> here = fight.fighters(level).stream().filter(p -> !p.isCreative()).toList();
            Vec3 at;
            if (!here.isEmpty() && stone % 2 == 0) {
                Vec3 player = here.get(stone / 2 % here.size()).position();
                at = new Vec3(player.x, fight.floor(level, player.x, player.z), player.z);
            } else {
                at = fight.spot(level, self.getRandom().nextDouble() * Math.PI * 2,
                        Math.sqrt(self.getRandom().nextDouble()) * (LeviathanFight.ARENA - 7));
            }
            BossKit.KIT.meteor(level, at, 30);
            fight.circle(self, level, at, 3.2, 30, 12, () -> {
                fight.foul(level, at, at, 2.6, 100);
                if (stone % 4 == 1 && level.getEntitiesOfClass(Player.class, new AABB(at, at).inflate(1.6)).isEmpty()) {
                    keep(level, rocks, stand(self, level, CreatureType.METEORITE, at), 700, 6);
                }
            });
        }
        if (fight.t >= 170) {
            fight.done(self);
        }
    }

    void rend(Creature self, ServerLevel level) {
        double a = fight.t * 0.03;
        fight.fly(self, fight.middle().add(Math.cos(a) * 21, 17, Math.sin(a) * 21), 0.9, 0.09);
        if (fight.t == 1) {
            self.setAction(Creature.Action.WINDUP);
            fight.sound(self, SoundEvents.ENDERMAN_STARE, 0.5F);
            fight.announce(level, "message.atherium.boss.leviathan.rend");
        }
        List<ServerPlayer> here = fight.fighters(level).stream().filter(p -> !p.isCreative()).toList();
        int volleys = here.size() >= 3 ? 4 : 3;
        if (fight.t >= 10 && (fight.t - 10) % 22 == 0 && (fight.t - 10) / 22 < volleys && !here.isEmpty()) {
            Vec3 through = here.get((fight.t - 10) / 22 % here.size()).position();
            double turn = self.getRandom().nextDouble() * Math.PI;
            Vec3 half = new Vec3(Math.cos(turn) * 14, 0, Math.sin(turn) * 14);
            Vec3 from = fight.within(through.add(half), 1), to = fight.within(through.subtract(half), 1);
            double y = fight.floor(level, through.x, through.z);
            Vec3 a0 = new Vec3(from.x, y, from.z), b0 = new Vec3(to.x, y, to.z);
            final int ready = 40;
            BossKit.KIT.rift(level, a0.add(0, 1.5, 0), b0.add(0, 1.5, 0), ready + 12, ready);
            BossKit.KIT.line(level, fight.style(), a0, b0, 1.4, ready);
            fight.later(ready, () -> {
                fight.sound(self, SoundEvents.WARDEN_SONIC_BOOM, 1.3F);
                fight.strikeLine(self, level, a0, b0, 1.4, 18);
            });
        }
        if (fight.t >= 10 + 22 * volleys + 45) {
            fight.done(self);
        }
    }

    void tendrils(Creature self, ServerLevel level, ServerPlayer target) {
        double a = fight.t * 0.03;
        fight.fly(self, fight.middle().add(Math.cos(a) * 24, 14, Math.sin(a) * 24), 0.8, 0.08);
        if (fight.t == 1) {
            self.setAction(Creature.Action.WINDUP);
            fight.sound(self, SoundEvents.WARDEN_EMERGE, 0.8F);
            fight.announce(level, "message.atherium.boss.leviathan.tendrils");
        }
        if (fight.t == 5 || fight.t == 40) {
            for (ServerPlayer player : fight.fighters(level)) {
                if (!player.isCreative()) {
                    erupt(self, level, new Vec3(player.getX(),
                            fight.floor(level, player.getX(), player.getZ()), player.getZ()));
                }
            }
            for (int i = 0; i < 4; i++) {
                erupt(self, level, fight.spot(level, self.getRandom().nextDouble() * Math.PI * 2,
                        4 + self.getRandom().nextDouble() * 20));
            }
        }
        if (fight.t == 50) {
            double turn = self.getRandom().nextDouble() * Math.PI * 2;
            for (int i = 0; i < 3; i++) {
                Vec3 at = fight.spot(level, turn + i * Math.PI * 2 / 3, 9 + 4 * i);
                BossKit.KIT.circle(level, fight.style(), at, 1.4, 25);
                fight.later(25, () -> {
                    BossKit.KIT.burst(level, fight.style(), at, 2);
                    if (level.getEntitiesOfClass(Player.class, new AABB(at, at).inflate(1.2)).isEmpty()) {
                        keep(level, tendrils, stand(self, level, CreatureType.COSMIC_TENDRIL, at), 260, 6);
                    }
                });
            }
        }
        if (fight.t == 80) {
            Vec3 centre = fight.middle();
            lashFrom = Math.atan2(target.getZ() - centre.z, target.getX() - centre.x) - LeviathanFight.LASH_SWEEP / 2;
            lashStart = fight.clock;
            lashed.clear();
            double y = fight.floor(level, centre.x, centre.z);
            Vec3 base = new Vec3(centre.x, y, centre.z);
            BossKit.KIT.lash(level, base, lashFrom);
            BossKit.KIT.line(level, fight.style(), base, base.add(Math.cos(lashFrom) * LeviathanFight.LASH_LENGTH, 0,
                    Math.sin(lashFrom) * LeviathanFight.LASH_LENGTH), 1.1, LeviathanFight.LASH_WARN);
        }
        if (fight.t >= 80 + LeviathanFight.LASH_WARN + LeviathanFight.LASH_TICKS + 10) {
            fight.done(self);
        }
    }

    private void erupt(Creature self, ServerLevel level, Vec3 at) {
        final int ready = 28;
        BossKit.KIT.circle(level, fight.style(), at, 2.2, ready);
        fight.later(ready, () -> {
            BossKit.KIT.tendril(level, at, 24);
            for (ServerPlayer player : fight.fighters(level)) {
                if (Math.hypot(player.getX() - at.x, player.getZ() - at.z) <= 2.2 && Math.abs(player.getY() - at.y) < 3
                        && fight.harm(self, player, 14)) {
                    player.push(0, 0.75, 0);
                    player.hurtMarked = true;
                }
            }
        });
    }

    private void lash(Creature self, ServerLevel level) {
        if (lashStart < 0) {
            return;
        }
        int age = fight.clock - lashStart;
        if (age > LeviathanFight.LASH_WARN + LeviathanFight.LASH_TICKS) {
            lashStart = -1;
            return;
        }
        if (age < LeviathanFight.LASH_WARN) {
            return;
        }
        Vec3 centre = fight.middle();
        double angle = LeviathanFight.lashAngle(lashFrom, age);
        Vec3 end = centre.add(Math.cos(angle) * LeviathanFight.LASH_LENGTH, 0,
                Math.sin(angle) * LeviathanFight.LASH_LENGTH);
        for (ServerPlayer player : fight.fighters(level)) {
            if (!lashed.contains(player.getUUID()) && player.onGround()
                    && GreatFight.distance(player.position(), centre, end) <= 1.1 && fight.harm(self, player, 12)) {
                lashed.add(player.getUUID());
                player.push(-Math.sin(angle) * 0.9, 0.45, Math.cos(angle) * 0.9);
                player.hurtMarked = true;
            }
        }
    }

    void consume(Creature self, ServerLevel level) {
        final int drink = 220;
        if (fight.t == 1) {
            double angle = self.getRandom().nextDouble() * Math.PI * 2;
            point = fight.spot(level, angle, 24);
            Creature made = stand(self, level, CreatureType.CELESTIAL_MARKER, point);
            if (made == null) {
                fight.done(self);
                return;
            }
            marker = made.getUUID();
            self.setAction(Creature.Action.WINDUP);
            fight.sound(self, SoundEvents.BEACON_AMBIENT, 0.5F);
            fight.announce(level, "message.atherium.boss.leviathan.consume");
            BossKit.KIT.link(level, made, self, drink);
        }
        Vec3 back = fight.middle().add(fight.middle().subtract(point).multiply(0.3, 0, 0.3)).add(0, 11, 0);
        fight.fly(self, back, 0.9, 0.12);
        fight.face(self, point.subtract(self.position()));
        Entity light = marker == null ? null : level.getEntity(marker);
        if (light == null || !light.isAlive()) {
            marker = null;
            fight.sound(self, SoundEvents.BEACON_DEACTIVATE, 0.5F);
            fight.announce(level, "message.atherium.boss.leviathan.consume_broken");
            fight.open(90, 2);
        } else if (fight.t >= drink) {
            BossKit.KIT.burst(level, fight.style(), point.add(0, 1.5, 0), 3);
            light.discard();
            marker = null;
            self.setHealth(Math.min(self.getMaxHealth() * 0.66F, self.getHealth() + self.getMaxHealth() * 0.05F));
            fight.announce(level, "message.atherium.boss.leviathan.consume_fed");
            fight.done(self);
        }
    }

    void devour(Creature self, ServerLevel level) {
        fight.circling(self, level);
        if (fight.t == 1) {
            List<Integer> lit = new ArrayList<>();
            for (int i = 0; i < ANCHORS; i++) {
                if (anchor(level, i) != null && anchor(level, i).action() == Creature.Action.EXPOSED) {
                    lit.add(i);
                }
            }
            if (lit.isEmpty()) {
                fight.done(self);
                return;
            }
            UUID prey = anchors[lit.get(self.getRandom().nextInt(lit.size()))];
            self.setAction(Creature.Action.WINDUP);
            fight.sound(self, SoundEvents.ALLAY_HURT, 0.5F);
            fight.announce(level, "message.atherium.boss.leviathan.anchor_hunted");
            fight.later(20, () -> {
                for (int i = -1; i <= 1; i++) {
                    fight.loose(self, level, fight.mouth(self).add(0, i * 0.5, 0)
                            .add(Vec3.directionFromRotation(0, self.getYRot() + 90).scale(i * 2.6)), prey);
                }
            });
        }
        if (fight.t >= 40) {
            fight.done(self);
        }
    }

    void clear(ServerLevel level, boolean keepAnchors) {
        lashStart = -1;
        for (List<Standing> standing : List.of(rocks, tendrils)) {
            standing.forEach(s -> {
                Entity entity = level.getEntity(s.id);
                if (entity != null) {
                    entity.discard();
                }
            });
            standing.clear();
        }
        if (marker != null && level.getEntity(marker) != null) {
            level.getEntity(marker).discard();
        }
        marker = null;
        if (!keepAnchors) {
            for (int i = 0; i < ANCHORS; i++) {
                if (anchor(level, i) != null) {
                    anchor(level, i).discard();
                }
                anchors[i] = null;
            }
        }
    }

    private record Standing(UUID id, int until) {
    }
}
