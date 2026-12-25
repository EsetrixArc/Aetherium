package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

import java.util.*;

final class LeviathanHorizon {
    static final int GRAVITY = 0, SPACE = 1, CONSUMPTION = 2;
    static final double RING_HEALTH = 600;
    static final double HEIGHT = 5, OUTER = 26, HORIZON_BLAST = 14, IMPLOSION_BLAST = 18;
    private static final float[] WORTH = {1, 0.75F, 0.55F, 0.35F};
    private static final int BREAK_TICKS = 140, ECLIPSE_TICKS = 900, ECLIPSE_AGAIN = 500;

    private final LeviathanFight fight;
    private final double[] rings = {RING_HEALTH, RING_HEALTH, RING_HEALTH};
    private final Map<String, Long> struck = new HashMap<>();
    private final Deque<LeviathanFight.Move> round = new ArrayDeque<>();
    private final List<Vec3> gone = new ArrayList<>(), stars = new ArrayList<>();
    private final List<ServerPlayer> marked = new ArrayList<>();
    private final List<Vec3> marks = new ArrayList<>();
    private Vec3 home;
    private double starBase;
    private int openUntil, blink, eclipseAt = -1, eclipseAfter, eclipses;

    LeviathanHorizon(LeviathanFight fight) {
        this.fight = fight;
    }

    private static void heal(Creature self, float share) {
        float most = self.getMaxHealth() * 0.33F;
        if (self.getHealth() < most) {
            self.setHealth(Math.min(most, self.getHealth() + self.getMaxHealth() * share));
        }
    }

    boolean whole(int ring) {
        return rings[ring] > 0;
    }

    int left() {
        return (whole(0) ? 1 : 0) + (whole(1) ? 1 : 0) + (whole(2) ? 1 : 0);
    }

    double health(int ring) {
        return Math.max(0, rings[ring]);
    }

    boolean open(int ring) {
        return whole(ring) && switch (ring) {
            case GRAVITY -> true;
            case SPACE -> fight.move == LeviathanFight.Move.FRACTURE;
            default -> fight.clock < openUntil;
        };
    }

    private void tellRings(Creature self) {
        int state = 0;
        for (int i = 0; i < Leviathan.RINGS; i++) {
            state |= whole(i) ? 1 << i : 0;
            state |= open(i) ? 1 << 4 + i : 0;
        }
        ((Leviathan) self).setRingState(state);
    }

    float weigh(Creature self, DamageSource source, float amount) {
        int part = ((Leviathan) self).struckPart();
        if (part >= 0 && part < Leviathan.RINGS * Leviathan.KNOTS) {
            strikeRing(self, (ServerLevel) self.level(), part, source, amount);
            return 0;
        }
        if (fight.move == LeviathanFight.Move.IMPLOSION && fight.t < 80) {
            return 0;
        }
        float worth = WORTH[left()];
        if (whole(GRAVITY) && source.is(DamageTypeTags.IS_PROJECTILE)) {
            worth *= 0.5F;
        }
        if (self.action() == Creature.Action.EXPOSED) {
            worth *= fight.openWorth;
        }
        return amount * worth;
    }

    private void strikeRing(Creature self, ServerLevel level, int part, DamageSource source, float amount) {
        int ring = part / Leviathan.KNOTS;
        Entity by = source.getEntity();
        if (by == null || !whole(ring)) {
            return;
        }
        String key = by.getUUID() + ":" + ring;
        long now = level.getGameTime();
        if (now - struck.getOrDefault(key, -100L) < 8) {
            return;
        }
        struck.put(key, now);
        Vec3 at = ((Leviathan) self).partAt(part, 1);
        if (!open(ring)) {
            BossKit.KIT.burst(level, fight.style(), at, 0.7);
            self.playSound(SoundEvents.SHIELD_BLOCK, 1.4F, 0.6F);
            if (by instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("message.atherium.boss.leviathan.sealed."
                        + ring), true);
            }
            return;
        }
        rings[ring] -= Math.min(amount, LeviathanFight.CAP);
        BossKit.KIT.burst(level, fight.style(), at, 1.6);
        self.playSound(SoundEvents.AMETHYST_CLUSTER_HIT, 2, 0.7F);
        if (rings[ring] <= 0) {
            breakRing(self, level, ring);
        }
    }

    void breakRing(Creature self, ServerLevel level, int ring) {
        for (int i = 0; i < Leviathan.KNOTS; i++) {
            BossKit.KIT.burst(level, fight.style(), ((Leviathan) self).partAt(ring * Leviathan.KNOTS + i, 1), 4);
        }
        rings[ring] = 0;
        tellRings(self);
        round.clear();
        fight.sound(self, SoundEvents.GLASS_BREAK, 0.4F);
        fight.sound(self, SoundEvents.ENDER_DRAGON_GROWL, 1.3F);
        fight.announce(level, "message.atherium.boss.leviathan.ring_broken." + ring);
        boolean cut = ring == GRAVITY && fight.move == LeviathanFight.Move.HORIZON
                || ring == SPACE && fight.move == LeviathanFight.Move.FRACTURE
                || ring == CONSUMPTION && fight.move == LeviathanFight.Move.IMPLOSION && fight.t < 80;
        if (cut) {
            gone.clear();
            BossKit.KIT.hush(level, fight.middle());
            fight.done(self);
        }
        if (left() == 0) {
            fight.announce(level, "message.atherium.boss.leviathan.rings_gone");
        }
    }

    void tick(Creature self, ServerLevel level) {
        if (fight.move == LeviathanFight.Move.BREAK) {
            return;
        }
        Leviathan body = (Leviathan) self;
        if (body.form() != Leviathan.CELESTIAL) {
            body.setForm(Leviathan.CELESTIAL);
        }
        tellRings(self);
        if (whole(CONSUMPTION) && fight.clock % 20 == 0) {
            heal(self, 0.001F);
        }
        eclipse(self, level);
    }

    boolean eclipsing() {
        return eclipseAt >= 0;
    }

    int eclipseSeconds() {
        return Math.max(0, eclipseAt - fight.clock + 19) / 20;
    }

    int eclipses() {
        return eclipses;
    }

    void hastenEclipse(int ticks) {
        eclipseAt = fight.clock + ticks;
    }

    private void eclipse(Creature self, ServerLevel level) {
        if (eclipseAt < 0) {
            if (left() == 0 && self.getHealth() <= self.getMaxHealth() * 0.15F && fight.clock >= eclipseAfter) {
                eclipseAt = fight.clock + ECLIPSE_TICKS;
                BossKit.KIT.eclipse(level, fight.middle(), self, ECLIPSE_TICKS);
                fight.sound(self, SoundEvents.WARDEN_SONIC_CHARGE, 0.3F);
                fight.announce(level, "message.atherium.boss.leviathan.eclipse");
            }
            return;
        }
        if (fight.clock < eclipseAt) {
            return;
        }
        eclipseAt = -1;
        eclipseAfter = fight.clock + ECLIPSE_AGAIN;
        eclipses++;
        fight.sound(self, SoundEvents.GENERIC_EXPLODE.value(), 0.3F);
        fight.announce(level, "message.atherium.boss.leviathan.eclipse_struck");
        BossKit.KIT.burst(level, fight.style(), fight.middle().add(0, 1, 0), LeviathanFight.ARENA);
        for (ServerPlayer player : fight.fighters(level)) {
            if (!player.isCreative()) {
                float share = fight.devouring.sheltered(level, player.position()) ? 0.4F : 1;
                player.hurt(self.damageSources().indirectMagic(self, self), 34 * share);
            }
        }
    }

    int rest() {
        return eclipsing() ? 60 : left() > 0 ? 46 : 28;
    }

    LeviathanFight.Move choose(Creature self) {
        if (round.isEmpty()) {
            List<LeviathanFight.Move> next = new ArrayList<>(List.of(LeviathanFight.Move.STARS,
                    LeviathanFight.Move.JUDGMENT));
            if (!eclipsing()) {
                next.add(LeviathanFight.Move.IMPLOSION);
                if (whole(GRAVITY)) {
                    next.add(LeviathanFight.Move.HORIZON);
                }
                if (whole(SPACE)) {
                    next.add(LeviathanFight.Move.FRACTURE);
                }
            }
            Collections.shuffle(next, new Random(self.getRandom().nextLong()));
            round.addAll(next);
        }
        return round.poll();
    }

    Vec3 home(ServerLevel level) {
        if (home == null) {
            Vec3 middle = fight.middle();
            home = new Vec3(middle.x, fight.floor(level, middle.x, middle.z) + HEIGHT, middle.z);
        }
        return home;
    }

    void resting(Creature self, ServerLevel level) {
        Vec3 at = home(level).add(0, 0.25 * Math.sin(fight.clock * 0.05), 0);
        fight.fly(self, at, 0.7, 0.2);
    }

    void after(Creature self, ServerLevel level) {
        Vec3 middle = fight.middle();
        Vec3 centre = new Vec3(middle.x, home(level).y, middle.z);
        Vec3 next = centre;
        if (whole(SPACE)) {
            if (++blink % 2 != 0) {
                return;
            }
            double angle = self.getRandom().nextDouble() * Math.PI * 2, far = 5 + self.getRandom().nextDouble() * 6;
            next = centre.add(Math.cos(angle) * far, 0, Math.sin(angle) * far);
        }
        if (next.distanceToSqr(home) < 1) {
            return;
        }
        home = next;
        BossKit.KIT.burst(level, fight.style(), self.position().add(0, self.getBbHeight() / 2, 0), 5);
        BossKit.KIT.beam(level, fight.style(), ((Leviathan) self).heart(), next, 10);
        self.teleportTo(next.x, next.y - self.getBbHeight() / 2, next.z);
        BossKit.KIT.burst(level, fight.style(), next, 5);
        fight.sound(self, SoundEvents.ENDERMAN_TELEPORT, 0.5F);
    }

    void breaking(Creature self, ServerLevel level) {
        Leviathan body = (Leviathan) self;
        if (fight.t == 1) {
            body.setForm(Leviathan.BREAKING);
            BossKit.KIT.sky(level, fight.middle(), BREAK_TICKS + 30);
            BossKit.KIT.shatter(level, self, BREAK_TICKS);
            fight.sound(self, SoundEvents.ENDER_DRAGON_GROWL, 0.35F);
            fight.sound(self, SoundEvents.WARDEN_DEATH, 0.5F);
        }
        fight.fly(self, home(level), fight.t < 30 ? 1.3 : 0.8, 0.18);
        if (fight.t == 40 || fight.t == 60 || fight.t == 75) {
            BossKit.KIT.burst(level, fight.style(), body.heart(), 8);
            fight.sound(self, SoundEvents.GLASS_BREAK, 0.5F);
        }
        if (fight.t == 95) {
            body.setForm(Leviathan.CELESTIAL);
            tellRings(self);
            BossKit.KIT.burst(level, fight.style(), body.heart(), 16);
            fight.wave(self, level, new Vec3(home.x, home.y - HEIGHT, home.z), 0.8, 6);
            fight.sound(self, SoundEvents.BEACON_ACTIVATE, 0.5F);
            fight.announce(level, "message.atherium.boss.leviathan.core_formed");
        }
        if (fight.t >= BREAK_TICKS) {
            fight.done(self);
        }
    }

    void horizon(Creature self, ServerLevel level) {
        final int hold = 120;
        resting(self, level);
        Vec3 middle = fight.middle();
        Vec3 under = new Vec3(home.x, home.y - HEIGHT, home.z);
        if (fight.t == 1) {
            self.setAction(Creature.Action.WINDUP);
            fight.sound(self, SoundEvents.PORTAL_TRIGGER, 0.4F);
            fight.announce(level, "message.atherium.boss.leviathan.event_horizon");
            BossKit.KIT.horizon(level, self, middle, under.y, OUTER, hold);
            BossKit.KIT.circle(level, fight.style(), under, HORIZON_BLAST, hold);
        }
        if (fight.t > 30 && fight.t < hold && fight.t % 10 == 0) {
            for (ServerPlayer player : fight.fighters(level)) {
                if (fight.flat(player.position()) > OUTER && player.getY() - under.y < 2
                        && !fight.devouring.sheltered(level, player.position())) {
                    fight.harm(self, player, 6);
                }
            }
        }
        if (fight.t == hold) {
            BossKit.KIT.burst(level, fight.style(), under.add(0, 1, 0), HORIZON_BLAST);
            fight.sound(self, SoundEvents.GENERIC_EXPLODE.value(), 0.4F);
            for (ServerPlayer player : fight.fighters(level)) {
                if (Math.hypot(player.getX() - under.x, player.getZ() - under.z) <= HORIZON_BLAST
                        && !fight.devouring.sheltered(level, player.position())) {
                    fight.harm(self, player, 22);
                }
            }
        }
        if (fight.t >= hold + 15) {
            fight.done(self);
        }
    }

    void stars(Creature self, ServerLevel level) {
        resting(self, level);
        int count = left() > 0 ? 5 : 7;
        Vec3 middle = fight.middle();
        Vec3 centre = new Vec3(middle.x, home(level).y - HEIGHT + 2.2, middle.z);
        if (fight.t == 1) {
            self.setAction(Creature.Action.WINDUP);
            fight.sound(self, SoundEvents.BEACON_POWER_SELECT, 1.4F);
            starBase = self.getRandom().nextDouble() * Math.PI * 2;
            BossKit.KIT.stars(level, centre, count, starBase, LeviathanFight.STAR_FREEZE, 100);
        }
        if (fight.t == LeviathanFight.STAR_FREEZE) {
            stars.clear();
            for (int i = 0; i < count; i++) {
                Vec3 star = LeviathanFight.star(centre, i, count, starBase, fight.t);
                Vec3 at = new Vec3(star.x, fight.floor(level, star.x, star.z), star.z);
                stars.add(at);
                BossKit.KIT.circle(level, fight.style(), at, 4.5, 30);
            }
        }
        if (fight.t == LeviathanFight.STAR_FREEZE + 30) {
            for (Vec3 at : stars) {
                BossKit.KIT.burst(level, fight.style(), at.add(0, 1.5, 0), 4.5);
                fight.strike(self, level, at, 4.5, 14);
                fight.foul(level, at, at, 3, 100);
            }
            fight.sound(self, SoundEvents.GENERIC_EXPLODE.value(), 0.8F);
        }
        if (fight.t >= 110) {
            fight.done(self);
        }
    }

    void fracture(Creature self, ServerLevel level) {
        final double half = 2.5;
        resting(self, level);
        if (fight.t == 1) {
            self.setAction(Creature.Action.WINDUP);
            fight.sound(self, SoundEvents.GLASS_BREAK, 0.6F);
            fight.announce(level, "message.atherium.boss.leviathan.fracture");
            gone.clear();
            Vec3 middle = fight.middle();
            ServerPlayer first = fight.nearest(self, level);
            int colour = first == null ? 0
                    : Mth.floor((first.getX() - middle.x + half) / (half * 2))
                    + Mth.floor((first.getZ() - middle.z + half) / (half * 2)) & 1;
            for (int x = -6; x <= 6; x++) {
                for (int z = -6; z <= 6; z++) {
                    double px = middle.x + x * half * 2, pz = middle.z + z * half * 2;
                    if ((x + z & 1) != colour || Math.hypot(x, z) * half * 2 > LeviathanFight.ARENA - 5) {
                        continue;
                    }
                    Vec3 at = new Vec3(px, fight.floor(level, px, pz), pz);
                    boolean underfoot = fight.fighters(level).stream()
                            .anyMatch(p -> Math.abs(p.getX() - px) <= half && Math.abs(p.getZ() - pz) <= half);
                    if (underfoot || self.getRandom().nextFloat() < 0.6F) {
                        gone.add(at);
                        BossKit.KIT.warn(level, fight.style(), BossKit.SQUARE, at, at, half - 0.1, 40);
                    }
                }
            }
            BossKit.KIT.voids(level, middle, gone, half, 150);
        }
        if (fight.t > 40 && fight.t < 140 && fight.t % 10 == 0) {
            for (ServerPlayer player : fight.fighters(level)) {
                if (gone.stream().anyMatch(v -> Math.abs(player.getX() - v.x) <= half
                        && Math.abs(player.getZ() - v.z) <= half && player.getY() - v.y < 1.2)
                        && fight.harm(self, player, 6)) {
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 15, 1));
                }
            }
        }
        if (fight.t >= 155) {
            gone.clear();
            fight.done(self);
        }
    }

    void judgment(Creature self, ServerLevel level) {
        final int follow = 44, strike = 66;
        resting(self, level);
        if (fight.t == 1) {
            List<ServerPlayer> here = new ArrayList<>(fight.fighters(level).stream()
                    .filter(p -> !p.isCreative()).toList());
            Collections.shuffle(here, new Random(self.getRandom().nextLong()));
            marked.clear();
            marks.clear();
            marked.addAll(here.subList(0, Math.min(here.size(), left() > 0 ? 1 : 2)));
            self.setAction(Creature.Action.WINDUP);
            fight.sound(self, SoundEvents.BELL_RESONATE, 0.6F);
            for (ServerPlayer player : marked) {
                BossKit.KIT.mark(level, player, strike);
                player.displayClientMessage(Component.translatable("message.atherium.boss.leviathan.judged"), true);
            }
        }
        if (fight.t == follow) {
            for (ServerPlayer player : marked) {
                Vec3 at = new Vec3(player.getX(), fight.floor(level, player.getX(), player.getZ()), player.getZ());
                marks.add(at);
                BossKit.KIT.circle(level, fight.style(), at, 3.5, strike - follow);
            }
        }
        if (fight.t == strike) {
            for (Vec3 at : marks) {
                BossKit.KIT.skybeam(level, at, 3.5, 18);
                BossKit.KIT.burst(level, fight.style(), at.add(0, 0.5, 0), 6);
                for (ServerPlayer player : fight.fighters(level)) {
                    double away = Math.hypot(player.getX() - at.x, player.getZ() - at.z);
                    if (away <= 3.5 && !player.isCreative()) {
                        fight.harm(self, player, 24);
                    } else if (away <= 8 && !player.isCreative()) {
                        Vec3 out = player.position().subtract(at).multiply(1, 0, 1).normalize();
                        player.push(out.x, 0.45, out.z);
                        player.hurtMarked = true;
                    }
                }
                fight.foul(level, at, at, 3, 100);
            }
            fight.sound(self, SoundEvents.TRIDENT_THUNDER.value(), 0.6F);
        }
        if (fight.t >= strike + 24) {
            fight.done(self);
        }
    }

    void implosion(Creature self, ServerLevel level) {
        final int draw = 80;
        resting(self, level);
        Vec3 under = new Vec3(home.x, home.y - HEIGHT, home.z);
        if (fight.t == 1) {
            self.setAction(Creature.Action.WINDUP);
            fight.sound(self, SoundEvents.WARDEN_SONIC_CHARGE, 0.45F);
            fight.announce(level, "message.atherium.boss.leviathan.implosion");
            BossKit.KIT.implode(level, self, under, draw);
            BossKit.KIT.circle(level, fight.style(), under, IMPLOSION_BLAST, draw);
        }
        if (fight.t == draw) {
            BossKit.KIT.burst(level, fight.style(), ((Leviathan) self).heart(), IMPLOSION_BLAST);
            fight.sound(self, SoundEvents.GENERIC_EXPLODE.value(), 0.35F);
            fight.wave(self, level, under, 0.9, 12);
            for (ServerPlayer player : fight.fighters(level)) {
                if (Math.hypot(player.getX() - under.x, player.getZ() - under.z) <= IMPLOSION_BLAST
                        && !fight.devouring.sheltered(level, player.position())) {
                    fight.harm(self, player, 24);
                }
            }
            if (whole(CONSUMPTION)) {
                heal(self, 0.02F);
                openUntil = fight.clock + 220;
                fight.announce(level, "message.atherium.boss.leviathan.consumption_open");
            }
        }
        if (fight.t >= draw + 20) {
            fight.done(self);
        }
    }

    void dying(Creature self, ServerLevel level, int time) {
        if (time == 40) {
            for (ServerPlayer player : fight.fighters(level)) {
                player.removeEffect(MobEffects.SLOW_FALLING);
                player.removeEffect(MobEffects.JUMP);
                player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            }
        }
        if (time == 40 || time == 70) {
            fight.sound(self, SoundEvents.BEACON_DEACTIVATE, time == 40 ? 0.8F : 0.5F);
        }
        if (time == 110) {
            fight.sound(self, SoundEvents.GENERIC_EXPLODE.value(), 0.3F);
        }
        if (time == 160) {
            Vec3 middle = fight.middle();
            ItemEntity piece = new ItemEntity(level, middle.x, fight.floor(level, middle.x, middle.z) + 26, middle.z,
                    ModItems.stack("astral_core"), 0, 0, 0);
            piece.setUnlimitedLifetime();
            piece.setGlowingTag(true);
            level.addFreshEntity(piece);
            BossKit.KIT.fragment(level, piece, 100);
        }
        if (time == 210) {
            fight.announce(level, "message.atherium.boss.leviathan.after");
        }
    }

    void clear() {
        gone.clear();
        stars.clear();
        marked.clear();
        marks.clear();
        round.clear();
        eclipseAt = -1;
    }

    void save(CompoundTag tag) {
        for (int i = 0; i < rings.length; i++) {
            tag.putDouble("ring" + i, rings[i]);
        }
    }

    void load(CompoundTag tag) {
        for (int i = 0; i < rings.length; i++) {
            if (tag.contains("ring" + i)) {
                rings[i] = tag.getDouble("ring" + i);
            }
        }
    }
}
