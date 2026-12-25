package dev.amberkoukuro.mc.atherium.neo1_21_1.hour;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModBlocks;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residues;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Lasting;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public final class ThirteenthHour extends FormKit<ThirteenthHour.State> {
    public static final ThirteenthHour KIT = new ThirteenthHour();

    public static final String MOVE_CUE = "move", CLOCKS_CUE = "clocks", TOLL_CUE = "toll", REWIND_CUE = "rewind",
            STOP_CUE = "stop", RESUME_CUE = "resume", MIDNIGHT_CUE = "midnight", BELL_CUE = "bell",
            LAND_CUE = "land", THIRTEENTH_CUE = "thirteenth";
    public static final ResourceKey<DamageType> DAMAGE = SpellDamage.type("hour");
    public static final int CUTSCENE = 60, STOPS_AT = 20, RESUMES_AT = 160, BELL_WINDOW = 120, STORAGE = 240,
            POCKET = 40;
    public static final double RANGE = 24, MIDNIGHT_RADIUS = 24, POCKET_RADIUS = 4, SPRING_RADIUS = 6,
            SWING = 14, TOLL_RANGE = 48;

    private ThirteenthHour() {
        super("hour");
    }

    private static Step step(HourMove move, int next) {
        return new Step(move, next);
    }

    private static List<LivingEntity> along(ServerPlayer owner, Vec3 a, Vec3 b, double width) {
        Vec3 line = b.subtract(a);
        double length = line.lengthSqr();
        List<LivingEntity> found = new ArrayList<>();
        for (LivingEntity e : Targeting.enemies(owner, a.lerp(b, 0.5), Math.sqrt(length) / 2 + width + 1)) {
            double k = length < 1e-4 ? 0 : Math.max(0, Math.min(1, e.position().subtract(a).dot(line) / length));
            Vec3 near = a.add(line.scale(k));
            if (Targeting.flat(e.position(), near) <= width + e.getBbWidth() / 2 && Math.abs(e.getY() - near.y) < 4) {
                found.add(e);
            }
        }
        return found;
    }

    private static boolean near(LivingEntity target, String id) {
        Block block = ModBlocks.get(id);
        BlockPos at = target.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-5, -6, -5), at.offset(5, 0, 5))) {
            if (target.level().getBlockState(pos).is(block)) {
                return true;
            }
        }
        return false;
    }

    private static LivingEntity owed(ServerPlayer player, UUID id) {
        return player.serverLevel().getEntity(id) instanceof LivingEntity target && target.isAlive()
                && target.distanceTo(player) <= TOLL_RANGE ? target : null;
    }

    private static Vec3 room(ServerPlayer player, Vec3 at) {
        double[][] offsets = {{0, 0, 0}, {0, 0.6, 0}, {0, 1.2, 0}, {0.6, 0, 0}, {-0.6, 0, 0}, {0, 0, 0.6},
                {0, 0, -0.6}, {0, 2, 0}, {1, 1, 0}, {-1, 1, 0}, {0, 1, 1}, {0, 1, -1}};
        for (double[] o : offsets) {
            Vec3 there = at.add(o[0], o[1], o[2]);
            if (player.level().noCollision(player,
                    player.getDimensions(player.getPose()).makeBoundingBox(there))) {
                return there;
            }
        }
        return null;
    }

    @Override
    public List<HourAbility> abilities() {
        return List.of(HourAbility.values());
    }

    @Override
    protected ResourceKey<DamageType> damageType() {
        return DAMAGE;
    }

    @Override
    protected Config.Tuning tuning() {
        return Config.HOUR;
    }

    @Override
    protected State newForm() {
        return new State();
    }

    @Override
    public boolean isItem(ItemStack stack) {
        return stack.is(ModItems.stack("thirteenth_hour").getItem());
    }

    @Override
    public Step next(int state, Press press) {
        boolean tap = press == Press.TAP;
        return switch (state) {
            case 1 -> tap ? step(HourMove.BORROWED_MOMENT, 2) : step(HourMove.PENDULUM, 5);
            case 2 -> tap ? step(HourMove.TOLL, 0) : step(HourMove.PENDULUM, 5);
            case 3 -> tap ? step(HourMove.MAINSPRING, 4) : step(HourMove.STOPPED_WATCH, 3);
            case 4 -> tap ? step(HourMove.SECOND_HAND, 1) : step(HourMove.PENDULUM, 2);
            case 5 -> tap ? step(HourMove.BORROWED_MOMENT, 2) : step(HourMove.STOPPED_WATCH, 3);
            default -> tap ? step(HourMove.SECOND_HAND, 1) : step(HourMove.STOPPED_WATCH, 3);
        };
    }

    @Override
    protected boolean pay(ServerPlayer player, State s, Move move) {
        if (move == HourMove.TOLL && ringing(player, s).isEmpty()) {
            player.displayClientMessage(Component.translatable("message.atherium.hour.nothing"), true);
            return false;
        }
        return super.pay(player, s, move);
    }

    @Override
    protected void perform(ServerPlayer player, State s, Move move) {
        switch ((HourMove) move) {
            case SECOND_HAND -> {
                s.last = HourMove.SECOND_HAND;
                secondHand(player, s, 1, 1, false);
            }
            case BORROWED_MOMENT -> {
                switch (s.last == null ? HourMove.SECOND_HAND : s.last) {
                    case PENDULUM -> pendulum(player, s, 0.6F, 1, true);
                    case MAINSPRING -> mainspring(player, s, 0.6F, 1, true);
                    default -> secondHand(player, s, 0.6F, 1, true);
                }
            }
            case TOLL -> toll(player, s);
            case PENDULUM -> {
                s.last = HourMove.PENDULUM;
                pendulum(player, s, 1, 2, false);
            }
            case STOPPED_WATCH -> stopWatch(player, s);
            case MAINSPRING -> {
                s.last = HourMove.MAINSPRING;
                mainspring(player, s, 1, 3, false);
            }
        }
    }

    private Cue.Builder move(HourMove move, boolean echo) {
        return Cue.of(MOVE_CUE).value(move.ordinal()).duration(echo ? 1 : 0);
    }

    private void secondHand(ServerPlayer player, State s, float scale, int hours, boolean echo) {
        Targeting.Aim aim = Targeting.aim(player, RANGE);
        Vec3 at = aim.point();
        broadcast(player, move(HourMove.SECOND_HAND, echo).at(player.getEyePosition()).points(at));
        sound(player, at, SoundEvents.TRIDENT_THROW.value(), 0.8F);
        later(player, echo ? 7 : 4, owner -> {
            for (LivingEntity target : Targeting.victims(owner, at, 1.8, aim.target())) {
                strike(owner, s, target, 10 * scale, hours);
            }
        });
    }

    private void pendulum(ServerPlayer player, State s, float scale, int hours, boolean echo) {
        Vec3 from = player.position();
        Vec3 way = Vec3.directionFromRotation(0, player.getYRot());
        broadcast(player, move(HourMove.PENDULUM, echo).at(from).yaw(player.getYRot()));
        sound(player, from, SoundEvents.BELL_RESONATE, 1);
        for (int swing = 0; swing < 2; swing++) {
            later(player, 7 + swing * 10, owner -> {
                sound(owner, from, SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F);
                for (LivingEntity target : along(owner, from, from.add(way.scale(SWING)), 2.5)) {
                    strike(owner, s, target, 16 * scale, hours);
                }
            });
        }
    }

    private void mainspring(ServerPlayer player, State s, float scale, int hours, boolean echo) {
        broadcast(player, move(HourMove.MAINSPRING, echo).at(player.position()));
        sound(player, player.position(), SoundEvents.CHAIN_BREAK, 1.5F);
        later(player, 5, owner -> {
            sound(owner, owner.position(), SoundEvents.CROSSBOW_SHOOT, 1.5F);
            Vec3 middle = owner.position().add(0, 1, 0);
            for (LivingEntity target : Targeting.enemies(owner, middle, SPRING_RADIUS)) {
                strike(owner, s, target, 20 * scale, hours);
                Vec3 out = target.position().subtract(owner.position()).multiply(1, 0, 1);
                out = out.lengthSqr() < 0.01 ? Vec3.ZERO : out.normalize();
                shove(target, out.x * 1.3 * scale, 0.45 * scale, out.z * 1.3 * scale);
            }
        });
    }

    private void stopWatch(ServerPlayer player, State s) {
        Vec3 at = Targeting.aim(player, RANGE).point();
        releasePocket(player, s);
        s.pocket = new Stasis.Field(at, POCKET_RADIUS);
        s.pocketUntil = now(player) + POCKET;
        broadcast(player, move(HourMove.STOPPED_WATCH, false).at(at).duration(POCKET));
        sound(player, at, SoundEvents.NOTE_BLOCK_HAT.value(), 2);
    }

    private boolean stopped(ServerPlayer player, State s) {
        return s.midnightAt >= 0 && now(player) - s.midnightAt >= STOPS_AT;
    }

    private void strike(ServerPlayer player, State s, LivingEntity target, float amount, int hours) {
        if (!s.taken) {
            return;
        }
        if (stopped(player, s)) {
            store(player, s, target, amount, hours);
            return;
        }
        hurt(player, target, amount * 0.3F, false);
        if (target.isAlive()) {
            store(player, s, target, amount * 0.7F, hours);
        }
    }

    private void store(ServerPlayer player, State s, LivingEntity target, float amount, int hours) {
        Clock clock = s.clocks.computeIfAbsent(target.getUUID(), id -> new Clock());
        long now = now(player);
        if (now < s.overtimeUntil) {
            hours *= 2;
        }
        if (hours > 0 && near(target, "racing_hourglass")) {
            hours += (hours + 1) / 2;
        }
        clock.amount += amount;
        if (Stasis.Field.tooGreat(target)) {
            clock.amount = Math.min(clock.amount,
                    target.getMaxHealth() * 0.4F / (float) Math.max(0.01, damageMultiplier()));
        }
        boolean was = clock.hours >= 12;
        clock.hours = Math.min(12, clock.hours + hours);
        clock.expires = now + (Residues.stacks(target, Residue.FREEZE) > 0 ? STORAGE * 2 : STORAGE);
        if (!was && clock.hours >= 12) {
            sound(player, target.position(), SoundEvents.BELL_BLOCK, 1);
        }
        s.dirty = true;
    }

    private List<LivingEntity> ringing(ServerPlayer player, State s) {
        List<LivingEntity> found = new ArrayList<>();
        s.clocks.forEach((id, clock) -> {
            LivingEntity target = owed(player, id);
            if (target != null && clock.amount > 0) {
                found.add(target);
            }
        });
        return found;
    }

    private void toll(ServerPlayer player, State s) {
        List<LivingEntity> due = ringing(player, s);
        List<Float> amounts = new ArrayList<>();
        for (LivingEntity target : due) {
            Clock clock = s.clocks.remove(target.getUUID());
            amounts.add(clock.amount * (clock.hours >= 12 ? 1.5F : 1));
        }
        s.dirty = true;
        broadcast(player, Cue.of(TOLL_CUE).at(player.position())
                .entities(due.stream().mapToInt(LivingEntity::getId).toArray()));
        sound(player, player.position(), SoundEvents.BELL_BLOCK, 3);
        later(player, 8, owner -> {
            for (int i = 0; i < due.size(); i++) {
                LivingEntity target = due.get(i);
                if (!target.isAlive() || target.level() != owner.level()) {
                    continue;
                }
                boolean charged = Residues.stacks(target, Residue.CURRENT) > 0;
                hurt(owner, target, amounts.get(i), false);
                sound(owner, target.position(), SoundEvents.BELL_BLOCK, 1.5F);
                if (charged) {
                    for (LivingEntity other : Targeting.enemies(owner, target.position(), 6)) {
                        if (other != target) {
                            hurt(owner, other, amounts.get(i) * 0.2F, false);
                            break;
                        }
                    }
                }
            }
        });
    }

    private void expire(ServerPlayer player, State s) {
        long now = now(player);
        List<Map.Entry<LivingEntity, Float>> ran = new ArrayList<>();
        for (var it = s.clocks.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            Clock clock = entry.getValue();
            var entity = player.serverLevel().getEntity(entry.getKey());
            if (entity instanceof LivingEntity target && !target.isAlive()) {
                it.remove();
                s.dirty = true;
            } else if (now >= clock.expires && !stopped(player, s)) {
                if (entity instanceof LivingEntity target) {
                    if (near(target, "stilled_hourglass")) {
                        clock.expires = now + STORAGE;
                        continue;
                    }
                    ran.add(Map.entry(target, clock.amount * 0.25F));
                }
                it.remove();
                s.dirty = true;
            }
        }
        ran.forEach(e -> hurt(player, e.getKey(), e.getValue(), false));
    }

    @Override
    protected void skill(ServerPlayer player, State s, Ability ability) {
        switch ((HourAbility) ability) {
            case REWIND -> rewind(player, s);
            case OVERTIME -> {
                if (tryCast(player, HourAbility.OVERTIME)) {
                    s.overtimeUntil = now(player) + 200;
                    s.overtime = true;
                    sound(player, player.position(), SoundEvents.NOTE_BLOCK_CHIME.value(), 2);
                }
            }
            case MIDNIGHT -> midnight(player, s);
            case THIRTEENTH_BELL -> thirteenth(player, s);
        }
    }

    private void rewind(ServerPlayer player, State s) {
        Lasting.Moment past = Lasting.past(player);
        Vec3 to = past == null ? null : room(player, past.at());
        if (to == null) {
            player.displayClientMessage(Component.translatable("message.atherium.hour.no_past"), true);
            return;
        }
        if (!tryCast(player, HourAbility.REWIND)) {
            return;
        }
        Vec3 from = player.position();
        for (LivingEntity target : along(player, from, to, 2.5)) {
            store(player, s, target, 0, 2);
        }
        Lasting.rewind(player, new Lasting.Moment(to, past.yaw(), past.pitch(), past.health()));
        broadcast(player, Cue.of(REWIND_CUE).at(from).points(to));
        sound(player, to, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.5F);
    }

    private void midnight(ServerPlayer player, State s) {
        if (s.midnightAt >= 0 || !tryCast(player, HourAbility.MIDNIGHT)) {
            return;
        }
        long start = now(player);
        s.midnightAt = start;
        s.busyUntil = start + CUTSCENE;
        s.midnight = new Stasis.Field(player.position(), MIDNIGHT_RADIUS);
        s.echo.clear();
        s.bellUntil = 0;
        film(player, 32, CUTSCENE, Cue.of(MIDNIGHT_CUE).at(player.position()).yaw(player.getYRot()));
        sound(player, player.position(), SoundEvents.BEACON_POWER_SELECT, 2);
        for (int i = 0; i < 12; i++) {
            int stroke = i + 1;
            int at = CUTSCENE + (int) Math.round((RESUMES_AT - CUTSCENE - 1) * (1 - Math.pow(1 - i / 11.0, 1.6)));
            later(player, at, owner -> {
                if (s.midnightAt == start) {
                    broadcast(owner, Cue.of(BELL_CUE).at(owner.position()).value(stroke));
                    sound(owner, owner.position(), SoundEvents.BELL_BLOCK, 3);
                }
            });
        }
    }

    private void land(ServerPlayer player, State s) {
        List<LivingEntity> due = ringing(player, s);
        for (LivingEntity target : due) {
            Clock clock = s.clocks.remove(target.getUUID());
            float amount = clock.amount * 1.5F;
            s.echo.put(target.getUUID(), amount);
        }
        releaseMidnight(player, s);
        s.bellUntil = now(player) + BELL_WINDOW;
        s.dirty = true;
        broadcast(player, Cue.of(LAND_CUE).at(player.position())
                .entities(due.stream().mapToInt(LivingEntity::getId).toArray()));
        sound(player, player.position(), SoundEvents.BELL_BLOCK, 4);
        sound(player, player.position(), SoundEvents.GENERIC_EXPLODE.value(), 2);
        later(player, 1, owner -> due.forEach(target -> {
            if (target.isAlive() && target.level() == owner.level()) {
                hurt(owner, target, s.echo.getOrDefault(target.getUUID(), 0F), false);
            }
        }));
    }

    private void thirteenth(ServerPlayer player, State s) {
        if (now(player) > s.bellUntil || s.echo.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.atherium.hour.no_bell"), true);
            return;
        }
        if (!tryCast(player, HourAbility.THIRTEENTH_BELL)) {
            return;
        }
        s.bellUntil = 0;
        Map<UUID, Float> again = new LinkedHashMap<>(s.echo);
        s.echo.clear();
        broadcast(player, Cue.of(THIRTEENTH_CUE).at(player.position()).yaw(player.getYRot())
                .entities(again.keySet().stream().map(id -> player.serverLevel().getEntity(id))
                        .filter(e -> e instanceof LivingEntity l && l.isAlive()).mapToInt(e -> e.getId()).toArray()));
        later(player, 30, owner -> {
            sound(owner, owner.position(), SoundEvents.BELL_BLOCK, 4);
            sound(owner, owner.position(), SoundEvents.WITHER_SPAWN, 0.5F);
            again.forEach((id, amount) -> {
                LivingEntity target = owed(owner, id);
                if (target != null) {
                    hurt(owner, target, amount * 0.4F, false);
                }
            });
        });
    }

    @Override
    protected void formTick(ServerPlayer player, State s) {
        if (now(player) % 10 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 0, false, false, true));
        }
        if (player.onGround()) {
            s.glide = 0;
        } else if ((s.glide > 0 || player.fallDistance > 1.5F) && s.glide < 30) {
            s.glide++;
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 3, 0, false, false, false));
        }
    }

    @Override
    protected void lingering(ServerPlayer player, State s) {
        long now = now(player);
        if (s.pocket != null) {
            if (now >= s.pocketUntil) {
                releasePocket(player, s);
            } else {
                caught(player, s.pocket);
            }
        }
        if (s.midnightAt >= 0) {
            long age = now - s.midnightAt;
            if (age >= RESUMES_AT) {
                land(player, s);
            } else if (age >= STOPS_AT) {
                caught(player, s.midnight);
            }
        }
        if (s.overtime && now >= s.overtimeUntil) {
            s.overtime = false;
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1, false, false, true));
        }
        if (now % 10 == 0) {
            expire(player, s);
        }
        if (s.dirty || !s.clocks.isEmpty() && now % 20 == 0) {
            s.dirty = false;
            broadcast(player, clocks(player, s));
        }
    }

    private void caught(ServerPlayer player, Stasis.Field field) {
        List<Integer> ids = field.tick(player);
        if (!ids.isEmpty()) {
            broadcast(player, Cue.of(STOP_CUE).at(field.centre)
                    .entities(ids.stream().mapToInt(Integer::intValue).toArray()));
        }
    }

    private void release(ServerPlayer player, Stasis.Field field) {
        int[] held = field.held().stream().mapToInt(Integer::intValue).toArray();
        var level = player.serverLevel();
        field.release(level);
        broadcast(player, Cue.of(RESUME_CUE).at(field.centre).entities(held));
    }

    private void releasePocket(ServerPlayer player, State s) {
        if (s.pocket != null) {
            release(player, s.pocket);
            s.pocket = null;
        }
    }

    private void releaseMidnight(ServerPlayer player, State s) {
        s.midnightAt = -1;
        if (s.midnight != null) {
            release(player, s.midnight);
            s.midnight = null;
        }
    }

    private Cue.Builder clocks(ServerPlayer player, State s) {
        List<Integer> out = new ArrayList<>();
        s.clocks.forEach((id, clock) -> {
            var entity = player.serverLevel().getEntity(id);
            if (entity != null) {
                out.add(entity.getId());
                out.add(clock.hours);
            }
        });
        return Cue.of(CLOCKS_CUE).at(player.position()).entities(out.stream().mapToInt(Integer::intValue).toArray());
    }

    @Override
    protected int[] numbers(ServerPlayer player, State s) {
        long now = now(player);
        Lasting.Moment past = Lasting.past(player);
        return new int[]{(int) Math.max(0, s.overtimeUntil - now), (int) Math.max(0, s.bellUntil - now),
                stopped(player, s) ? (int) (s.midnightAt + RESUMES_AT - now) : 0, past == null ? 0 : 1,
                past == null ? 0 : (int) Math.round(past.at().x * 16), past == null ? 0
                : (int) Math.round(past.at().y * 16), past == null ? 0 : (int) Math.round(past.at().z * 16)};
    }

    @Override
    protected void closing(ServerPlayer player, State s) {
        releasePocket(player, s);
        releaseMidnight(player, s);
        List<LivingEntity> due = ringing(player, s);
        List<Float> amounts = due.stream().map(t -> s.clocks.get(t.getUUID()).amount * 0.5F).toList();
        s.clocks.clear();
        s.echo.clear();
        s.bellUntil = 0;
        broadcast(player, clocks(player, s));
        if (!due.isEmpty()) {
            broadcast(player, Cue.of(TOLL_CUE).at(player.position())
                    .entities(due.stream().mapToInt(LivingEntity::getId).toArray()));
            sound(player, player.position(), SoundEvents.BELL_BLOCK, 2);
            for (int i = 0; i < due.size(); i++) {
                hurt(player, due.get(i), amounts.get(i), false);
            }
        }
    }

    @Override
    protected void lost(ServerPlayer player, State s) {
        releasePocket(player, s);
        releaseMidnight(player, s);
        s.clocks.clear();
    }

    @Override
    protected void showMore(ServerPlayer viewer, ServerPlayer owner, State s) {
        send(viewer, owner, clocks(owner, s));
        for (Stasis.Field field : new Stasis.Field[]{s.midnight, s.pocket}) {
            if (field != null) {
                send(viewer, owner, Cue.of(STOP_CUE).at(field.centre)
                        .entities(field.held().stream().mapToInt(Integer::intValue).toArray()));
            }
        }
    }

    static final class Clock {
        float amount;
        int hours;
        long expires;
    }

    public static final class State extends FormKit.Form {
        final Map<UUID, Clock> clocks = new LinkedHashMap<>();
        final Map<UUID, Float> echo = new LinkedHashMap<>();
        HourMove last;
        long overtimeUntil, midnightAt = -1, bellUntil, pocketUntil;
        int glide;
        boolean overtime, dirty;
        Stasis.Field midnight, pocket;
    }
}
