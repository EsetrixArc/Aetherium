package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.glass.HallOfGlass;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModSounds;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.world.AstralWastes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public abstract class GreatFight implements Brain {
    public static final double RADIUS = 18;
    public static final int ARRIVAL = 110, DEATH = 100;
    public static final String EMPOWERED = "atherium:empowered";
    public static final double WASTES_HEALTH = 3, WASTES_MIGHT = 1.5;
    private static final int BEAT = 50, ABANDON = 160;
    private static final float HIT_CAP = 40;
    private static final double MOST_HEALTH = 1024;
    protected final Set<UUID> fighters = new HashSet<>();
    private final List<Pending> pending = new ArrayList<>();
    private final List<ItemStack> offerings = new ArrayList<>();
    protected int phase = 1;
    protected int age, exposed;
    private BlockPos centre;
    private int skipTo;
    private int clock, arrival, beat, abandoned;
    private boolean spent;
    private double heft = 1;
    private boolean empowered;
    private float might = 1;

    static double distance(Vec3 p, Vec3 a, Vec3 b) {
        double dx = b.x - a.x, dz = b.z - a.z, length = dx * dx + dz * dz;
        double t = length < 1e-6 ? 0 : Math.clamp(((p.x - a.x) * dx + (p.z - a.z) * dz) / length, 0, 1);
        return Math.hypot(p.x - a.x - dx * t, p.z - a.z - dz * t);
    }

    abstract BossKit.Style style();

    abstract void act(Creature self, ServerLevel level);

    void movement(Creature self, ServerLevel level) {
    }

    void cleanup(Creature self, ServerLevel level) {
    }

    void felt(Creature self, float amount) {
    }

    int deathTicks() {
        return DEATH;
    }

    void dying(Creature self, ServerLevel level, int time) {
    }

    float lowest(Creature self) {
        return 0;
    }

    float weigh(Creature self, DamageSource source, float amount) {
        return amount;
    }

    void describe(Creature self, List<Vec3> points, List<Integer> numbers) {
    }

    public double radius() {
        return RADIUS;
    }

    double baseHealth(Creature self) {
        return self.creature().health;
    }

    float cap() {
        return HIT_CAP;
    }

    float fiercer() {
        return 0;
    }

    boolean feedsOnTheWastes() {
        return true;
    }

    int arrivalTicks() {
        return ARRIVAL;
    }

    void arriving(Creature self, ServerLevel level, int left) {
    }

    boolean strayed(Creature self) {
        return flat(self.position()) > radius() - 2 || Math.abs(self.getY() - centre.getY()) > 14;
    }

    public boolean empowered() {
        return empowered;
    }

    public float might() {
        return might;
    }

    public double trueHealth(Creature self) {
        return self.getHealth() * heft;
    }

    public double trueMaxHealth(Creature self) {
        return self.getMaxHealth() * heft;
    }

    @Override
    public boolean melee() {
        return false;
    }

    @Override
    public void init(Creature self) {
    }

    public void begin(Creature self, BlockPos at, List<ItemStack> given) {
        ServerLevel level = (ServerLevel) self.level();
        centre = at.immutable();
        offerings.clear();
        given.forEach(stack -> offerings.add(stack.copy()));
        self.setPersistenceRequired();
        self.moveTo(at.getX() + 0.5, floor(level, at.getX() + 0.5, at.getZ() + 0.5), at.getZ() + 0.5,
                self.getYRot(), 0);
        self.setScripted(true);
        arrival = arrivalTicks();
        phase = 1;
        age = 0;
        empowered = feedsOnTheWastes() && (level.dimension().equals(AstralWastes.LEVEL)
                || self.getPersistentData().getBoolean(EMPOWERED));
        gather(level);
        scale(self, level);
        level.playSound(null, at, ModSounds.BOSS_THEME.get(), SoundSource.HOSTILE, 1.2F, 0.9F);
        ServerPlayer eye = anyone(level);
        if (eye != null) {
            BossKit.KIT.film(eye, radius() * 2, arrival, Cue.of(BossKit.ARRIVE).at(Vec3.atBottomCenterOf(centre))
                    .value(style().ordinal()).entities(self.getId()).duration(arrival).yaw(eye.getYRot()));
        }
        if (empowered) {
            announce(level, "message.atherium.boss.empowered", self.getDisplayName());
        }
    }

    private void scale(Creature self, ServerLevel level) {
        long extra = Math.max(0, fighters(level).stream().filter(p -> !p.isCreative()).count() - 1);
        double wanted = baseHealth(self) * (1 + 0.5 * extra) * (empowered ? WASTES_HEALTH : 1);
        self.getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.min(wanted, MOST_HEALTH));
        self.setHealth(self.getMaxHealth());
        heft = Math.max(1, wanted / self.getMaxHealth());
        might = (float) ((1 + fiercer() * extra) * (empowered ? WASTES_MIGHT : 1));
    }

    public BlockPos centre() {
        return centre;
    }

    public void skip(int movement) {
        skipTo = Math.min(3, movement);
    }

    public int phase() {
        return phase;
    }

    public boolean arriving() {
        return arrival > 0;
    }

    protected Vec3 spot(ServerLevel level, double angle, double distance) {
        double x = centre.getX() + 0.5 + Math.cos(angle) * distance;
        double z = centre.getZ() + 0.5 + Math.sin(angle) * distance;
        return new Vec3(x, floor(level, x, z), z);
    }

    protected double floor(ServerLevel level, double x, double z) {
        var at = new BlockPos.MutableBlockPos();
        for (int away = 0; away <= 12; away++) {
            for (int dy : new int[]{-away, away}) {
                if (dy > 6) {
                    continue;
                }
                at.set((int) Math.floor(x), centre.getY() + dy, (int) Math.floor(z));
                var shape = level.getBlockState(at).getCollisionShape(level, at);
                if (shape.isEmpty() || shape.max(Direction.Axis.Y) > 1) {
                    continue;
                }
                double top = at.getY() + shape.max(Direction.Axis.Y);
                at.move(Direction.UP);
                if (level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
                    return top;
                }
            }
        }
        return centre.getY();
    }

    protected Vec3 middle() {
        return Vec3.atBottomCenterOf(centre);
    }

    @Override
    public final void tick(Creature self, ServerLevel level) {
        if (centre == null) {
            if (self.getTarget() != null) {
                begin(self, self.blockPosition(), List.of());
            }
            return;
        }
        clock++;
        gather(level);
        if (arrival > 0) {
            arriving(self, level, arrival);
            if (--arrival == 0) {
                self.setScripted(holdsStill());
                Moves.sound(self, SoundEvents.ENDER_DRAGON_GROWL, 0.6F);
            }
            return;
        }
        age++;
        hold(self, level);
        if (fighters.isEmpty()) {
            if (++abandoned > ABANDON) {
                depart(self, level);
            }
            return;
        }
        abandoned = 0;
        var target = nearest(self, level);
        self.setTarget(target);
        if (target != null) {
            self.getLookControl().setLookAt(target);
        }
        if (exposed > 0 && --exposed == 0) {
            self.setAction(Creature.Action.IDLE);
        }
        List<Pending> due = pending.stream().filter(p -> p.at <= clock).toList();
        pending.removeAll(due);
        due.forEach(p -> p.run.run());
        if (!self.isAlive()) {
            return;
        }
        if (beat > 0) {
            beat--;
        } else if (phase < 3 && (spent || phase < skipTo || self.getHealth() <= threshold(self) + 0.5F)) {
            if (phase < skipTo) {
                self.setHealth(threshold(self));
            }
            turn(self, level);
        } else {
            act(self, level);
            if (empowered && clock % 4 == 0 && self.isAlive()) {
                age++;
                act(self, level);
            }
        }
        if (clock % 8 == 0) {
            tell(self, level);
        }
    }

    boolean holdsStill() {
        return false;
    }

    private void turn(Creature self, ServerLevel level) {
        spent = false;
        phase++;
        beat = BEAT;
        exposed = 0;
        pending.clear();
        self.setAction(Creature.Action.WINDUP);
        later(BEAT, () -> self.setAction(Creature.Action.IDLE));
        BossKit.KIT.burst(level, style(), self.position().add(0, self.getBbHeight() / 2, 0), 7);
        Moves.sound(self, SoundEvents.ENDER_DRAGON_GROWL, 0.5F + phase * 0.15F);
        for (ServerPlayer player : fighters(level)) {
            Vec3 away = player.position().subtract(self.position()).multiply(1, 0, 1);
            if (away.lengthSqr() < 64) {
                away = away.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : away.normalize();
                player.push(away.x * 1.1, 0.5, away.z * 1.1);
                player.hurtMarked = true;
            }
        }
        movement(self, level);
    }

    private float threshold(Creature self) {
        return self.getMaxHealth() * (phase == 1 ? 0.66F : phase == 2 ? 0.33F : 0);
    }

    float limit(Creature self, float amount) {
        if (centre == null) {
            return amount;
        }
        amount = (float) (Math.min(amount, cap()) / heft);
        if (phase == 3) {
            float least = lowest(self);
            return least <= 0 ? amount : Math.min(amount, Math.max(0, self.getHealth() - least));
        }
        float room = Math.max(0, self.getHealth() - threshold(self));
        spent |= amount >= room;
        return Math.min(amount, room);
    }

    @Override
    public float incoming(Creature self, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return amount;
        }
        if (arrival > 0 || beat > 0) {
            return 0;
        }
        return weigh(self, source, amount);
    }

    private void tell(Creature self, ServerLevel level) {
        List<Vec3> points = new ArrayList<>();
        List<Integer> numbers = new ArrayList<>(List.of(self.getId(), phase));
        describe(self, points, numbers);
        BossKit.KIT.near(level, middle(), Cue.of(BossKit.STATE).at(middle()).value(style().ordinal())
                .points(points).entities(numbers.stream().mapToInt(Integer::intValue).toArray()));
    }

    public void depart(Creature self, ServerLevel level) {
        cleanup(self, level);
        for (ItemStack stack : offerings) {
            ItemEntity item = new ItemEntity(level, centre.getX() + 0.5, centre.getY() + 1, centre.getZ() + 0.5,
                    stack.copy(), 0, 0.2, 0);
            item.setUnlimitedLifetime();
            level.addFreshEntity(item);
        }
        offerings.clear();
        BossKit.KIT.burst(level, style(), self.position().add(0, 1, 0), 5);
        announce(level, "message.atherium.boss.left", self.getDisplayName());
        end(self, level);
        self.discard();
    }

    private void end(Creature self, ServerLevel level) {
        BossKit.KIT.near(level, middle(), Cue.of(BossKit.END).at(middle()).entities(self.getId()));
    }

    @Override
    public void death(Creature self, ServerLevel level) {
        if (centre == null) {
            return;
        }
        cleanup(self, level);
        pending.clear();
        offerings.clear();
        end(self, level);
        ServerPlayer eye = anyone(level);
        if (eye != null) {
            BossKit.KIT.film(eye, radius() * 2, deathTicks(), Cue.of(BossKit.DEATH).at(self.position())
                    .value(style().ordinal()).entities(self.getId()).duration(deathTicks()).yaw(eye.getYRot()));
        }
        Moves.sound(self, SoundEvents.ENDER_DRAGON_DEATH, 0.9F);
    }

    private void gather(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && flat(player.position()) <= radius()
                    && Math.abs(player.getY() - centre.getY()) < 24) {
                fighters.add(player.getUUID());
            }
        }
        fighters.removeIf(id -> !(level.getPlayerByUUID(id) instanceof ServerPlayer player) || !player.isAlive()
                || player.isSpectator() || flat(player.position()) > radius() + 8);
    }

    private void hold(Creature self, ServerLevel level) {
        for (ServerPlayer player : fighters(level)) {
            double distance = flat(player.position());
            if (!player.isCreative() && distance > radius() + 0.6) {
                Vec3 from = player.position().subtract(middle());
                Vec3 back = middle().add(from.multiply(1, 0, 1).normalize().scale(radius() - 1));
                double y = Math.max(player.getY(), floor(level, back.x, back.z));
                player.connection.teleport(back.x, y, back.z, player.getYRot(), player.getXRot());
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, back.x, y + 1, back.z, 20, 0.3, 0.5, 0.3, 0.05);
            }
        }
        if (strayed(self)) {
            self.teleportTo(middle().x, centre.getY() + 1, middle().z);
        }
    }

    void lost(ServerPlayer player) {
        fighters.remove(player.getUUID());
    }

    public boolean involves(ServerPlayer player) {
        return fighters.contains(player.getUUID());
    }

    public double flat(Vec3 at) {
        return Math.hypot(at.x - centre.getX() - 0.5, at.z - centre.getZ() - 0.5);
    }

    protected List<ServerPlayer> fighters(ServerLevel level) {
        List<ServerPlayer> list = new ArrayList<>();
        for (UUID id : fighters) {
            if (level.getPlayerByUUID(id) instanceof ServerPlayer player && player.isAlive()) {
                list.add(player);
            }
        }
        return list;
    }

    private ServerPlayer anyone(ServerLevel level) {
        var list = fighters(level);
        return list.isEmpty() ? null : list.get(0);
    }

    protected ServerPlayer nearest(Creature self, ServerLevel level) {
        ServerPlayer best = null;
        for (ServerPlayer player : fighters(level)) {
            if (!player.isCreative() && (best == null || player.distanceToSqr(self) < best.distanceToSqr(self))) {
                best = player;
            }
        }
        return best;
    }

    protected void announce(ServerLevel level, String key, Object... args) {
        Component message = Component.translatable(key, args);
        for (ServerPlayer player : level.players()) {
            if (flat(player.position()) <= radius() * 2) {
                player.displayClientMessage(message, true);
            }
        }
    }

    protected void sound(Creature self, SoundEvent sound, float pitch) {
        Moves.sound(self, sound, pitch);
    }

    protected void later(int ticks, Runnable run) {
        pending.add(new Pending(clock + ticks, run));
    }

    protected void strike(Creature self, ServerLevel level, Vec3 at, double radius, float damage) {
        for (ServerPlayer player : fighters(level)) {
            double dx = player.getX() - at.x, dz = player.getZ() - at.z;
            if (dx * dx + dz * dz <= radius * radius && Math.abs(player.getY() - at.y) < 4) {
                harm(self, player, damage);
            }
        }
    }

    protected void strikeLine(Creature self, ServerLevel level, Vec3 a, Vec3 b, double half, float damage) {
        for (ServerPlayer player : fighters(level)) {
            if (distance(player.position(), a, b) <= half + 0.3 && Math.abs(player.getY() - a.y) < 5) {
                harm(self, player, damage);
            }
        }
    }

    protected boolean harm(Creature self, ServerPlayer player, float damage) {
        player.getPersistentData().putLong(HallOfGlass.HEAVY, player.level().getGameTime());
        boolean hurt = !player.isCreative() && player.hurt(self.damageSources().mobAttack(self), damage);
        player.getPersistentData().remove(HallOfGlass.HEAVY);
        return hurt;
    }

    protected void circle(Creature self, ServerLevel level, Vec3 at, double radius, int ticks, float damage,
                          Runnable then) {
        BossKit.KIT.circle(level, style(), at, radius, ticks);
        later(ticks, () -> {
            BossKit.KIT.burst(level, style(), at, radius);
            strike(self, level, at, radius, damage);
            if (then != null) {
                then.run();
            }
        });
    }

    protected void line(Creature self, ServerLevel level, Vec3 a, Vec3 b, double half, int ticks, float damage) {
        BossKit.KIT.line(level, style(), a, b, half, ticks);
        later(ticks, () -> {
            BossKit.KIT.beam(level, style(), a.add(0, 0.6, 0), b.add(0, 0.6, 0), 10);
            strikeLine(self, level, a, b, half, damage);
        });
    }

    protected void wave(Creature self, ServerLevel level, Vec3 from, double speed, float damage) {
        BossKit.KIT.wave(level, style(), from, speed, radius());
        Set<UUID> struck = new HashSet<>();
        int steps = (int) (radius() / speed);
        for (int i = 1; i <= steps; i++) {
            double radius = i * speed;
            later(i, () -> {
                for (ServerPlayer player : fighters(level)) {
                    double away = Math.hypot(player.getX() - from.x, player.getZ() - from.z);
                    if (Math.abs(away - radius) <= 0.6 && player.onGround() && !struck.contains(player.getUUID())
                            && harm(self, player, damage)) {
                        struck.add(player.getUUID());
                    }
                }
            });
        }
    }

    @Override
    public void save(Creature self, CompoundTag tag) {
        if (centre == null) {
            return;
        }
        tag.putLong("arena", centre.asLong());
        tag.putInt("phase", phase);
        tag.putDouble("heft", heft);
        tag.putFloat("might", might);
        tag.putBoolean("empowered", empowered);
        ListTag list = new ListTag();
        HolderLookup.Provider registries = self.registryAccess();
        offerings.forEach(stack -> list.add(stack.save(registries)));
        tag.put("offerings", list);
    }

    @Override
    public void load(Creature self, CompoundTag tag) {
        if (!tag.contains("arena")) {
            return;
        }
        centre = BlockPos.of(tag.getLong("arena"));
        phase = Math.max(1, tag.getInt("phase"));
        heft = Math.max(1, tag.getDouble("heft"));
        might = tag.contains("might") ? tag.getFloat("might") : 1;
        empowered = tag.getBoolean("empowered");
        offerings.clear();
        for (Tag stack : tag.getList("offerings", Tag.TAG_COMPOUND)) {
            ItemStack.parse(self.registryAccess(), stack).ifPresent(offerings::add);
        }
        self.setScripted(holdsStill());
    }

    private record Pending(int at, Runnable run) {
    }
}
