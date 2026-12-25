package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModEntities;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Stasis;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public final class LeviathanFight extends GreatFight {
    public static final double TRUE_HEALTH = 12800, ARENA = 36;
    public static final double DOME = 6;
    public static final double LASH_LENGTH = 26, LASH_SWEEP = 3.4;
    public static final int LASH_WARN = 30, LASH_TICKS = 70;
    public static final double STAR_ORBIT = 15, STAR_SPEED = 0.035;
    public static final int STAR_FREEZE = 70;
    static final float CAP = 120;
    private static final float ARMOURED = 0.75F, DRINKING = 0.35F;
    private static final int ARRIVE = 150, OPEN = 120, LAST_SCENE = 240;
    private static final String ORB_OF = "atherium:orb_of";
    final LeviathanDevouring devouring = new LeviathanDevouring(this);
    final LeviathanHorizon horizon = new LeviathanHorizon(this);
    private final Deque<Move> queue = new ArrayDeque<>();
    private final Set<UUID> swept = new HashSet<>();
    private final List<Field> fields = new ArrayList<>();
    private final List<Orb> orbs = new ArrayList<>();
    Move move = Move.CIRCLE;
    int t, clock;
    float openWorth = 2;
    private int rest = 50, sinceCore, sinceHunt, step, openFor = OPEN;
    private Vec3 velocity = Vec3.ZERO, from = Vec3.ZERO, via = Vec3.ZERO, to = Vec3.ZERO;
    private double angle;

    public static Vec3 star(Vec3 centre, int i, int count, double base, double age) {
        double a = base + i * Math.PI * 2 / count + Math.min(age, STAR_FREEZE) * STAR_SPEED;
        return centre.add(Math.cos(a) * STAR_ORBIT, 0, Math.sin(a) * STAR_ORBIT);
    }

    public static double lashAngle(double from, double age) {
        return from + LASH_SWEEP * Mth.clamp((age - LASH_WARN) / LASH_TICKS, 0, 1);
    }

    static Vec3 heart(Creature self) {
        return ((Leviathan) self).heart();
    }

    private static Vec3 bezier(Vec3 a, Vec3 control, Vec3 b, double s) {
        return a.lerp(control, s).lerp(control.lerp(b, s), s);
    }

    public static Vec3 descent(double p) {
        double eased = p * p * (3 - 2 * p), out = Mth.lerp(eased, 6, 23);
        return new Vec3(Math.cos(p * 7.5) * out, Mth.lerp(eased, 55, 9), Math.sin(p * 7.5) * out);
    }

    private static boolean near(Vec3 body, Vec3 player, double reach) {
        return Math.hypot(body.x - player.x, body.z - player.z) <= reach && Math.abs(body.y - player.y) <= reach;
    }

    @Override
    BossKit.Style style() {
        return BossKit.Style.LEVIATHAN;
    }

    @Override
    boolean holdsStill() {
        return true;
    }

    @Override
    public double radius() {
        return ARENA;
    }

    @Override
    double baseHealth(Creature self) {
        return TRUE_HEALTH;
    }

    @Override
    float cap() {
        return CAP;
    }

    @Override
    float fiercer() {
        return 0.15F;
    }

    @Override
    boolean feedsOnTheWastes() {
        return false;
    }

    @Override
    int arrivalTicks() {
        return ARRIVE;
    }

    @Override
    boolean strayed(Creature self) {
        double high = self.getY() - centre().getY();
        return flat(self.position()) > ARENA + 6 || high > 75 || high < -8;
    }

    @Override
    int deathTicks() {
        return LAST_SCENE;
    }

    @Override
    float lowest(Creature self) {
        return horizon.left() > 0 ? self.getMaxHealth() * 0.12F : 0;
    }

    @Override
    void dying(Creature self, ServerLevel level, int time) {
        horizon.dying(self, level, time);
    }

    public Move move() {
        return move;
    }

    public int anchorsLit(ServerLevel level) {
        return devouring.lit(level);
    }

    public double ringHealth(int ring) {
        return horizon.health(ring);
    }

    public int eclipses() {
        return horizon.eclipses();
    }

    public boolean eclipsing() {
        return horizon.eclipsing();
    }

    public void hastenEclipse(int ticks) {
        horizon.hastenEclipse(ticks);
    }

    public void breakRing(Creature self, int ring) {
        horizon.breakRing(self, (ServerLevel) self.level(), ring);
    }

    public void force(Creature self, Move next) {
        self.setAction(Creature.Action.IDLE);
        exposed = 0;
        openFor = OPEN;
        openWorth = 2;
        start(next);
    }

    @Override
    float weigh(Creature self, DamageSource source, float amount) {
        if (centre() == null) {
            if (source.getEntity() instanceof Player player) {
                self.setTarget(player);
            }
            return 0;
        }
        if (move == Move.ASCEND && t < 90 || move == Move.BREAK) {
            return 0;
        }
        Leviathan body = (Leviathan) self;
        if (body.form() == Leviathan.CELESTIAL) {
            return horizon.weigh(self, source, amount);
        }
        if (self.action() == Creature.Action.EXPOSED) {
            return body.struckPart() == Leviathan.CORE ? amount * openWorth : amount;
        }
        return amount * (move == Move.CONSUME ? DRINKING : ARMOURED);
    }

    void place(Creature self, Vec3 heart, Vec3 heading) {
        velocity = heading;
        self.setPos(heart.x, heart.y - self.getBbHeight() / 2, heart.z);
        self.setDeltaMovement(Vec3.ZERO);
        if (heading.lengthSqr() > 1e-3) {
            face(self, heading);
        }
    }

    void face(Creature self, Vec3 way) {
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z)));
        self.setYRot(Mth.approachDegrees(self.getYRot(), yaw, 10));
        self.setXRot(Mth.approachDegrees(self.getXRot(), pitch, 7));
        self.yBodyRot = self.getYRot();
        self.yHeadRot = self.getYRot();
    }

    void fly(Creature self, Vec3 toward, double speed, double agility) {
        Vec3 at = heart(self), want = toward.subtract(at);
        double far = want.length();
        if (far > 1e-4) {
            want = want.scale(Math.min(speed, far) / far);
        }
        Vec3 next = velocity.add(want.subtract(velocity).scale(agility));
        place(self, at.add(next), next);
    }

    private void hang(Creature self, Vec3 look) {
        velocity = velocity.scale(0.7);
        Vec3 at = heart(self).add(velocity);
        self.setPos(at.x, at.y - self.getBbHeight() / 2, at.z);
        self.setDeltaMovement(Vec3.ZERO);
        face(self, look.subtract(at));
    }

    private Vec3 at(ServerLevel level, double angle, double distance, double height) {
        return spot(level, angle, distance).add(0, height, 0);
    }

    Vec3 within(Vec3 at, double margin) {
        double far = flat(at), most = ARENA - margin;
        if (far <= most) {
            return at;
        }
        Vec3 out = at.subtract(middle()).multiply(1, 0, 1).scale(most / far);
        return new Vec3(middle().x + out.x, at.y, middle().z + out.z);
    }

    Vec3 mouth(Creature self) {
        return heart(self).add(Vec3.directionFromRotation(self.getXRot(), self.getYRot()).scale(3.8));
    }

    @Override
    void arriving(Creature self, ServerLevel level, int left) {
        double p = 1 - left / (double) ARRIVE, turn = p * 7.5;
        Vec3 at = middle().add(descent(p));
        if (left == ARRIVE) {
            ((Leviathan) self).forget();
            Vec3 ahead = new Vec3(-Math.sin(turn), -0.4, Math.cos(turn)).normalize();
            place(self, at, ahead);
            self.setYRot((float) Math.toDegrees(Math.atan2(-ahead.x, ahead.z)));
            self.setXRot(20);
        } else {
            place(self, at, at.subtract(heart(self)));
        }
        angle = turn;
    }

    @Override
    void movement(Creature self, ServerLevel level) {
        announce(level, phase == 2 ? "message.atherium.boss.leviathan.devouring"
                : "message.atherium.boss.leviathan.horizon");
        fields.clear();
        queue.clear();
        exposed = 0;
        if (phase == 2) {
            start(Move.ASCEND);
        } else {
            clearOrbs(level);
            devouring.clear(level, true);
            start(Move.BREAK);
        }
    }

    private void start(Move next) {
        move = next;
        t = 0;
        step = 0;
        swept.clear();
    }

    void done(Creature self) {
        self.setAction(Creature.Action.IDLE);
        openFor = OPEN;
        openWorth = 2;
        if (phase == 3 && move != Move.BREAK) {
            horizon.after(self, (ServerLevel) self.level());
        }
        rest = phase == 1 ? 50 : phase == 2 ? 46 : horizon.rest();
        angle = Math.atan2(heart(self).z - middle().z, heart(self).x - middle().x);
        start(Move.CIRCLE);
    }

    void open(int ticks, float worth) {
        start(Move.CORE);
        openFor = ticks;
        openWorth = worth;
    }

    void anchorsAll(Creature self, ServerLevel level) {
        if (phase == 2 && move != Move.ASCEND) {
            self.setAction(Creature.Action.IDLE);
            open(220, 3);
        } else if (phase == 3 && move != Move.BREAK) {
            done(self);
            exposed = 220;
            openWorth = 2;
            self.setAction(Creature.Action.EXPOSED);
        }
    }

    private Move choose(Creature self, ServerLevel level) {
        if (phase == 3) {
            return horizon.choose(self);
        }
        if (phase == 2 && devouring.threatened(level) && ++sinceHunt > 2) {
            sinceHunt = 0;
            return Move.DEVOUR;
        }
        if (sinceCore >= (phase == 1 ? 3 : 4)) {
            sinceCore = 0;
            return Move.CORE;
        }
        sinceCore++;
        if (queue.isEmpty()) {
            List<Move> round = new ArrayList<>(phase == 1
                    ? List.of(Move.SWEEP, Move.STARFALL, Move.BREATH, Move.PULL, Move.ORBS)
                    : List.of(Move.SWEEP, Move.COLLAPSE, Move.BARRAGE, Move.REND, Move.TENDRILS, Move.CONSUME));
            Collections.shuffle(round, new Random(self.getRandom().nextLong()));
            queue.addAll(round);
        }
        return queue.poll();
    }

    @Override
    void act(Creature self, ServerLevel level) {
        clock++;
        burn(self, level);
        drift(self, level);
        if (phase >= 2) {
            devouring.tick(self, level);
        }
        if (phase == 3) {
            horizon.tick(self, level);
        }
        if (clock % 5 == 1) {
            title(self);
        }
        ServerPlayer target = nearest(self, level);
        t++;
        boolean alone = move == Move.ASCEND || move == Move.BREAK;
        if (move == Move.CIRCLE || target == null && !alone) {
            if (phase == 3) {
                horizon.resting(self, level);
            } else {
                circling(self, level);
            }
            if (target != null && t >= rest) {
                start(choose(self, level));
            }
            return;
        }
        switch (move) {
            case SWEEP -> sweep(self, level, target);
            case STARFALL -> starfall(self, level);
            case BREATH -> breath(self, level, target);
            case PULL -> pull(self, level, target);
            case ORBS -> orbs(self, level);
            case CORE -> core(self, level, target);
            case ASCEND -> ascend(self, level);
            case COLLAPSE -> devouring.collapse(self, level, target);
            case BARRAGE -> devouring.barrage(self, level);
            case REND -> devouring.rend(self, level);
            case TENDRILS -> devouring.tendrils(self, level, target);
            case CONSUME -> devouring.consume(self, level);
            case DEVOUR -> devouring.devour(self, level);
            case BREAK -> horizon.breaking(self, level);
            case HORIZON -> horizon.horizon(self, level);
            case STARS -> horizon.stars(self, level);
            case FRACTURE -> horizon.fracture(self, level);
            case JUDGMENT -> horizon.judgment(self, level);
            case IMPLOSION -> horizon.implosion(self, level);
            default -> done(self);
        }
    }

    private void title(Creature self) {
        int health = (int) Math.ceil(trueHealth(self));
        long most = Math.round(trueMaxHealth(self));
        Component title;
        if (horizon.eclipsing()) {
            title = Component.translatable("bossbar.atherium.leviathan.eclipse", health, most,
                    horizon.eclipseSeconds());
        } else if (phase == 3) {
            title = Component.translatable("bossbar.atherium.leviathan.rings", health, most, ring(0), ring(1),
                    ring(2));
        } else {
            title = Component.translatable("bossbar.atherium.leviathan", health, most);
        }
        ((Leviathan) self).barTitle(title);
    }

    private Component ring(int i) {
        String left = horizon.whole(i)
                ? (int) Math.ceil(horizon.health(i) * 100 / LeviathanHorizon.RING_HEALTH) + "%" : "-";
        return Component.literal(left).withStyle(i == 0 ? ChatFormatting.LIGHT_PURPLE
                : i == 1 ? ChatFormatting.AQUA : ChatFormatting.GOLD);
    }

    void circling(Creature self, ServerLevel level) {
        angle += 0.032;
        double high = phase == 1 ? 9 + 3 * Math.sin(angle * 2.3) : 4.6 + 1.2 * Math.sin(angle * 2.3);
        double out = phase == 1 ? 23 : 17;
        fly(self, middle().add(Math.cos(angle + 0.45) * out, high, Math.sin(angle + 0.45) * out), 0.8, 0.09);
    }

    private void sweep(Creature self, ServerLevel level, ServerPlayer target) {
        final int ready = 45, pass = 36;
        if (t == 1) {
            double a = Math.atan2(heart(self).z - middle().z, heart(self).x - middle().x);
            from = within(at(level, a, 26, 9), 6);
            Vec3 mark = new Vec3(target.getX(), floor(level, target.getX(), target.getZ()) + 1.8, target.getZ());
            Vec3 onward = mark.subtract(from).multiply(1, 0, 1);
            onward = onward.lengthSqr() < 1e-3 ? new Vec3(1, 0, 0) : onward.normalize();
            to = within(mark.add(onward.scale(22)), 5).add(0, 7, 0);
            via = mark.scale(2).subtract(from.add(to).scale(0.5));
            self.setAction(Creature.Action.WINDUP);
            sound(self, SoundEvents.ENDER_DRAGON_GROWL, 0.7F);
            for (int i = 0; i < 4; i++) {
                Vec3 a0 = bezier(from, via, to, i / 4.0), a1 = bezier(from, via, to, (i + 1) / 4.0);
                double y = mark.y - 1.8;
                BossKit.KIT.line(level, style(), new Vec3(a0.x, y, a0.z), new Vec3(a1.x, y, a1.z), 3,
                        ready + pass * (i + 1) / 4);
            }
        }
        if (t < ready) {
            fly(self, from, 1.4, 0.2);
            return;
        }
        if (t == ready) {
            from = heart(self);
            sound(self, SoundEvents.ENDER_DRAGON_FLAP, 0.5F);
        }
        double s = (t - ready) / (double) pass;
        Vec3 next = bezier(from, via, to, Math.min(1, s));
        place(self, next, next.subtract(heart(self)));
        caught(self, level);
        if (t == ready + pass / 2) {
            wave(self, level, new Vec3(next.x, floor(level, next.x, next.z), next.z), 0.7, 10);
        }
        if (t >= ready + pass) {
            done(self);
        }
    }

    private void caught(Creature self, ServerLevel level) {
        Leviathan body = (Leviathan) self;
        for (ServerPlayer player : fighters(level)) {
            if (player.isCreative() || swept.contains(player.getUUID())) {
                continue;
            }
            Vec3 middle = player.position().add(0, 1, 0);
            boolean hit = near(body.heart(), middle, 4.0);
            for (int i = 0; i < 12 && !hit; i++) {
                hit = near(body.segment(i, 1), middle, 3.0);
            }
            if (hit && harm(self, player, 16)) {
                swept.add(player.getUUID());
                Vec3 way = velocity.multiply(1, 0, 1);
                way = way.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : way.normalize();
                Vec3 aside = new Vec3(-way.z, 0, way.x);
                if (aside.dot(player.position().subtract(body.heart())) < 0) {
                    aside = aside.scale(-1);
                }
                player.push(aside.x * 1.1 + way.x * 0.6, 0.6, aside.z * 1.1 + way.z * 0.6);
                player.hurtMarked = true;
            }
        }
    }

    private void starfall(Creature self, ServerLevel level) {
        if (t == 1) {
            from = within(heart(self), 10);
            from = new Vec3(from.x, centre().getY() + 15, from.z);
            self.setAction(Creature.Action.WINDUP);
            sound(self, SoundEvents.BEACON_POWER_SELECT, 0.5F);
        }
        fly(self, from, 0.7, 0.12);
        face(self, new Vec3(middle().x - heart(self).x, 9, middle().z - heart(self).z));
        int every = phase == 1 ? 7 : phase == 2 ? 5 : 4;
        if (t >= 20 && t < 90 && t % every == 0) {
            List<ServerPlayer> here = fighters(level).stream().filter(p -> !p.isCreative()).toList();
            Vec3 at;
            if (!here.isEmpty() && t / every % 2 == 0) {
                Vec3 player = here.get(self.getRandom().nextInt(here.size())).position();
                at = new Vec3(player.x, floor(level, player.x, player.z), player.z);
            } else {
                at = spot(level, self.getRandom().nextDouble() * Math.PI * 2,
                        Math.sqrt(self.getRandom().nextDouble()) * (ARENA - 6));
            }
            BossKit.KIT.meteor(level, at, 34);
            circle(self, level, at, 3, 34, 12, null);
        }
        if (t >= 100) {
            done(self);
        }
    }

    private void breath(Creature self, ServerLevel level, ServerPlayer target) {
        final int ready = 40, charge = 36, pour = 30;
        if (t == 1) {
            Vec3 back = heart(self).subtract(target.position()).multiply(1, 0, 1);
            back = back.lengthSqr() < 1e-3 ? new Vec3(1, 0, 0) : back.normalize();
            from = within(target.position().add(back.scale(17)), 8);
            from = new Vec3(from.x, centre().getY() + 5, from.z);
        }
        if (t < ready) {
            fly(self, from, 1.3, 0.18);
            face(self, target.position().subtract(heart(self)));
            return;
        }
        if (t == ready) {
            Vec3 aim = target.position().subtract(heart(self)).multiply(1, 0, 1);
            aim = aim.lengthSqr() < 1e-3 ? new Vec3(1, 0, 0) : aim.normalize();
            Vec3 start = heart(self).add(aim.scale(6));
            via = new Vec3(start.x, floor(level, start.x, start.z), start.z);
            Vec3 end = within(via.add(aim.scale(44)), 0);
            to = new Vec3(end.x, floor(level, end.x, end.z), end.z);
            self.setAction(Creature.Action.WINDUP);
            sound(self, SoundEvents.WARDEN_SONIC_CHARGE, 0.6F);
            BossKit.KIT.line(level, style(), via, to, 2.6, charge);
            BossKit.KIT.gather(level, self, charge);
        }
        hang(self, via.lerp(to, 0.3).add(0, 1, 0));
        if (t == ready + charge) {
            sound(self, SoundEvents.WARDEN_SONIC_BOOM, 0.5F);
            BossKit.KIT.breath(level, mouth(self), via.add(0, 1.1, 0), to.add(0, 1.1, 0), pour);
        }
        if (t > ready + charge && t <= ready + charge + pour && t % 5 == 0) {
            Vec3 along = to.subtract(via).normalize();
            for (ServerPlayer player : fighters(level)) {
                if (distance(player.position(), via, to) <= 2.9 && Math.abs(player.getY() - via.y) < 5
                        && harm(self, player, 5)) {
                    player.push(along.x * 0.45, 0.12, along.z * 0.45);
                    player.hurtMarked = true;
                }
            }
        }
        if (t == ready + charge + pour) {
            foul(level, via, to, 2.4, 140);
        }
        if (t >= ready + charge + pour + 10) {
            done(self);
        }
    }

    void foul(ServerLevel level, Vec3 from, Vec3 to, double half, int ticks) {
        fields.add(new Field(from, to, half, clock + ticks));
        BossKit.KIT.field(level, from, to, half, ticks);
    }

    private void burn(Creature self, ServerLevel level) {
        fields.removeIf(f -> clock >= f.until);
        if (clock % 10 != 0) {
            return;
        }
        for (ServerPlayer player : fighters(level)) {
            if (fields.stream().anyMatch(f -> distance(player.position(), f.from, f.to) <= f.half
                    && player.getY() - f.from.y < 1.5)) {
                harm(self, player, 3);
            }
        }
    }

    private void pull(Creature self, ServerLevel level, ServerPlayer target) {
        final int ready = 30, drag = 100;
        if (t == 1) {
            Vec3 at = spot(level, self.getRandom().nextDouble() * Math.PI * 2, 3 + self.getRandom().nextDouble() * 6);
            from = at.add(0, 4.5, 0);
        }
        if (t < ready) {
            fly(self, from, 1.2, 0.16);
            face(self, target.position().subtract(heart(self)));
            return;
        }
        hang(self, target.position().add(0, 1, 0));
        Vec3 under = new Vec3(heart(self).x, floor(level, heart(self).x, heart(self).z), heart(self).z);
        if (t == ready) {
            self.setAction(Creature.Action.WINDUP);
            sound(self, SoundEvents.PORTAL_TRIGGER, 0.6F);
            to = under;
            BossKit.KIT.circle(level, style(), to, 11, drag);
            BossKit.KIT.pull(level, to, self, drag);
            announce(level, "message.atherium.boss.leviathan.pull");
        }
        if (t == ready + drag) {
            BossKit.KIT.burst(level, style(), to.add(0, 2, 0), 11);
            strike(self, level, to, 11, 18);
            sound(self, SoundEvents.GENERIC_EXPLODE.value(), 0.6F);
            wave(self, level, to, 0.8, 8);
        }
        if (t >= ready + drag + 20) {
            done(self);
        }
    }

    private void orbs(Creature self, ServerLevel level) {
        if (t == 1) {
            self.setAction(Creature.Action.WINDUP);
            sound(self, SoundEvents.ALLAY_AMBIENT_WITH_ITEM, 0.5F);
        }
        circling(self, level);
        if (t == 24) {
            for (int i = -1; i <= 1; i++) {
                loose(self, level, mouth(self).add(0, i * 0.4, 0)
                        .add(Vec3.directionFromRotation(0, self.getYRot() + 90).scale(i * 2.6)), null);
            }
        }
        if (t >= 40) {
            done(self);
        }
    }

    Creature loose(Creature self, ServerLevel level, Vec3 at, UUID anchor) {
        Creature orb = ModEntities.creature(CreatureType.ASTRAL_ORB).spawn(level, BlockPos.containing(at),
                MobSpawnType.MOB_SUMMONED);
        if (orb != null) {
            orb.setNoAi(true);
            orb.setNoGravity(true);
            orb.moveTo(at.x, at.y - orb.getBbHeight() / 2, at.z, 0, 0);
            orb.getPersistentData().putUUID(ORB_OF, self.getUUID());
            orbs.add(new Orb(orb.getUUID(), clock + 400, anchor));
            BossKit.KIT.burst(level, style(), at, 1.5);
        }
        return orb;
    }

    private void drift(Creature self, ServerLevel level) {
        for (var each = orbs.iterator(); each.hasNext(); ) {
            Orb orb = each.next();
            if (!(level.getEntity(orb.id) instanceof Creature body) || !body.isAlive()) {
                each.remove();
                continue;
            }
            if (Stasis.holds(body)) {
                continue;
            }
            Vec3 at = body.position().add(0, body.getBbHeight() / 2, 0);
            ServerPlayer target = nearest(body, level);
            boolean spent = clock >= orb.until;
            Entity anchor = orb.anchor == null ? null : level.getEntity(orb.anchor);
            if (anchor != null) {
                Vec3 to = anchor.position().add(0, 2.2, 0).subtract(at);
                if (to.length() < 1.6) {
                    devouring.bite(level, orb.anchor);
                    spent = true;
                }
                spent |= target != null && target.position().add(0, 1.1, 0).distanceTo(at) < 1.5;
                if (!spent) {
                    Vec3 next = body.position().add(to.normalize().scale(0.22));
                    body.moveTo(next.x, next.y, next.z, body.getYRot() + 6, 0);
                }
            } else if (target != null) {
                Vec3 to = target.position().add(0, 1.1, 0).subtract(at);
                spent |= to.length() < 1.5;
                if (!spent) {
                    Vec3 next = body.position().add(to.normalize().scale(0.17));
                    body.moveTo(next.x, next.y, next.z, body.getYRot() + 6, 0);
                }
            }
            if (spent) {
                BossKit.KIT.burst(level, style(), at, 3);
                strike(self, level, at.add(0, -1, 0), 3, 10);
                body.discard();
                each.remove();
            }
        }
    }

    private void core(Creature self, ServerLevel level, ServerPlayer target) {
        if (step == 0) {
            if (t == 1) {
                double a = Math.atan2(heart(self).z - middle().z, heart(self).x - middle().x);
                from = at(level, a, 20, 2.8);
                to = at(level, a + Math.PI, 4, 2.8);
            }
            fly(self, from, 1.6, 0.22);
            if (heart(self).distanceTo(from) < 3 || t > 60) {
                step = 1;
                t = 0;
            }
        } else if (step == 1) {
            fly(self, to, 0.6, 0.25);
            if (heart(self).distanceTo(to) < 1.5 || t > 60) {
                step = 2;
                t = 0;
                exposed = openFor;
                self.setAction(Creature.Action.EXPOSED);
                sound(self, SoundEvents.BEACON_ACTIVATE, 0.6F);
                BossKit.KIT.heart(level, self, openFor);
                announce(level, "message.atherium.boss.leviathan.core");
            }
        } else {
            hang(self, target.position().add(0, 1.5, 0));
            if (t >= openFor) {
                sound(self, SoundEvents.BEACON_DEACTIVATE, 0.6F);
                done(self);
            }
        }
    }

    private void ascend(Creature self, ServerLevel level) {
        if (t == 1) {
            sound(self, SoundEvents.ENDER_DRAGON_GROWL, 0.4F);
            BossKit.KIT.sky(level, middle(), 130);
            from = heart(self);
        }
        if (t < 75) {
            angle += 0.05;
            fly(self, middle().add(Math.cos(angle) * 14, 48, Math.sin(angle) * 14), 1.3, 0.12);
            return;
        }
        final int dive = 45;
        if (t == 70) {
            devouring.raise(self, level);
            announce(level, "message.atherium.boss.leviathan.anchors_rise");
        }
        if (t == 75) {
            from = heart(self);
            double a = Math.atan2(from.z - middle().z, from.x - middle().x);
            to = at(level, a + Math.PI, 22, 9);
            via = middle().add(0, 2.6, 0).scale(2).subtract(from.add(to).scale(0.5));
            BossKit.KIT.circle(level, style(), middle(), 10, dive / 2);
        }
        Vec3 next = bezier(from, via, to, Math.min(1, (t - 75) / (double) dive));
        place(self, next, next.subtract(heart(self)));
        if (t == 75 + dive / 2) {
            BossKit.KIT.burst(level, style(), middle(), 12);
            strike(self, level, middle(), 10, 20);
            sound(self, SoundEvents.GENERIC_EXPLODE.value(), 0.4F);
            wave(self, level, middle(), 0.9, 12);
        }
        if (t >= 75 + dive) {
            done(self);
        }
    }

    private void clearOrbs(ServerLevel level) {
        for (Orb orb : orbs) {
            if (level.getEntity(orb.id) != null) {
                level.getEntity(orb.id).discard();
            }
        }
        orbs.clear();
    }

    @Override
    void cleanup(Creature self, ServerLevel level) {
        fields.clear();
        clearOrbs(level);
        devouring.clear(level, false);
        horizon.clear();
    }

    @Override
    void describe(Creature self, List<Vec3> points, List<Integer> numbers) {
        ServerLevel level = (ServerLevel) self.level();
        numbers.add(move.ordinal());
        numbers.add(devouring.lit(level));
        points.addAll(devouring.domes(level));
    }

    @Override
    public void save(Creature self, CompoundTag tag) {
        super.save(self, tag);
        horizon.save(tag);
        tag.putBoolean("anchored", devouring.locked);
    }

    @Override
    public void load(Creature self, CompoundTag tag) {
        super.load(self, tag);
        horizon.load(tag);
        devouring.locked = tag.getBoolean("anchored");
    }

    public enum Move {
        CIRCLE, SWEEP, STARFALL, BREATH, PULL, ORBS, CORE, ASCEND,
        COLLAPSE, BARRAGE, REND, TENDRILS, CONSUME, DEVOUR,
        BREAK, HORIZON, STARS, FRACTURE, JUDGMENT, IMPLOSION
    }

    private record Field(Vec3 from, Vec3 to, double half, int until) {
    }

    private record Orb(UUID id, int until, UUID anchor) {
    }

    static final class Mote implements Brain {
        @Override
        public float incoming(Creature self, DamageSource source, float amount) {
            return source.getEntity() == null && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? 0 : amount;
        }

        @Override
        public void death(Creature self, ServerLevel level) {
            BossKit.KIT.burst(level, BossKit.Style.LEVIATHAN, self.position().add(0, 0.5, 0), 1.5);
        }
    }
}
