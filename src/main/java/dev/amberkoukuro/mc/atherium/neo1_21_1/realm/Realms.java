package dev.amberkoukuro.mc.atherium.neo1_21_1.realm;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModSounds;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Flight;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellDamage;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Targeting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Realm Collapse on the server: who has taken the form, and everything it does. */
public final class Realms extends SpellKit {
    public static final Realms KIT = new Realms();

    /** In the order {@link SpellKit} sends them: attack first, then the ability keys. */
    public enum Button { TAP, HOLD, INVERSION, HEAVENS_GATE, DUAL_ASCENSION, REALM_COLLAPSE, ZERO_HOUR }

    public static final String FORM_CUE = "form", MOVE_CUE = "move", INVERSION_CUE = "inversion", GATE_CUE = "gate",
            BEAM_CUE = "beam", ASCEND_CUE = "ascend", COLLAPSE_CUE = "collapse", ZERO_CUE = "zero",
            END_CUE = "end";
    /** The value of a form cue. */
    public static final int NONE = 0, FORM = 1, ASCENDED = 2;
    public static final ResourceKey<DamageType> DAMAGE = SpellDamage.type("realm");

    public static final float TAKE_COST = 10;
    public static final int ASCENSION_TICKS = 400, ASCENSION_CAST = 50, ASCENSION_BURST = 22, ECHO_DELAY = 9;
    public static final float ECHO = 0.6F;
    public static final int INVERSION_HANG = 46, INVERSION_SLAM = 54, INVERSION_END = 70;
    public static final double INVERSION_RADIUS = 12, INVERSION_HEIGHT = 7;
    public static final float INVERSION_DAMAGE = 45;
    public static final int GATE_TICKS = 140, GATE_OPENS = 20, GATE_EVERY = 4;
    public static final double GATE_RADIUS = 11, GATE_HEIGHT = 15;
    public static final float GATE_DAMAGE = 10;
    /** Realm Collapse: the globe of the two skies starts to shrink at CRUSH and bursts at IMPACT. */
    public static final int COLLAPSE_LENGTH = 270, COLLAPSE_IMPACT = 172, COLLAPSE_RISE = 56,
            COLLAPSE_CRUSH = 150;
    public static final double COLLAPSE_RADIUS = 30;
    public static final float COLLAPSE_DAMAGE = 180, COLLAPSE_SHARE = 0.25F;
    /** Zero Hour: the clock shows itself at OPENS, the hand sweeps, and every mark goes off at CUT. */
    public static final int ZERO_LENGTH = 200, ZERO_OPENS = 46, ZERO_CUT = 128;
    public static final double ZERO_REACH = 44;
    public static final float ZERO_DAMAGE = 160, ZERO_SHARE = 0.35F;
    private static final double RANGE = 28, AUDIENCE = 64;
    private static final ResourceLocation FLIGHT = Atherium.id("realm_flight");

    private static final class Seam {
        boolean taken;
        ResourceKey<Level> dimension;
        long since, busyUntil, ascendedUntil, moveAt = -1000;
        int combo;
        RealmMove move = RealmMove.LANCE;
        RealmCombo.Press buffered;
        Inversion inversion;
        Gate gate;
    }

    private static final class Inversion {
        final Vec3 centre;
        final long start;
        /** Who was caught, and how high each is to be held. */
        final Map<UUID, Double> lifted = new HashMap<>();

        Inversion(Vec3 centre, long start) {
            this.centre = centre;
            this.start = start;
        }
    }

    private record Gate(Vec3 centre, long start) {}

    private final Map<UUID, Seam> seams = new HashMap<>();

    private Realms() {
        super("realm");
    }

    // --- what the kit is --------------------------------------------------------

    @Override
    public List<RealmAbility> abilities() {
        return List.of(RealmAbility.values());
    }

    @Override
    protected ResourceKey<DamageType> damageType() {
        return DAMAGE;
    }

    @Override
    protected double damageMultiplier() {
        return Config.REALM_DAMAGE.get();
    }

    @Override
    protected double costMultiplier() {
        return Config.REALM_COST.get();
    }

    @Override
    protected double cooldownMultiplier() {
        return Config.REALM_COOLDOWN.get();
    }

    // --- what other code and the tests may ask ------------------------------

    /** {@link #NONE}, {@link #FORM} or {@link #ASCENDED}. */
    public static int form(ServerPlayer player) {
        Seam s = KIT.seams.get(player.getUUID());
        return s == null || !s.taken ? NONE : s.ascendedUntil > now(player) ? ASCENDED : FORM;
    }

    // --- input ----------------------------------------------------------------

    /** Right click with the astrolabe: take the form, or set it down. */
    public static void use(ServerPlayer player) {
        KIT.toggle(player);
    }

    public static void press(ServerPlayer player, Button button) {
        KIT.press(player, button.ordinal());
    }

    private void toggle(ServerPlayer player) {
        Seam s = seams.computeIfAbsent(player.getUUID(), id -> new Seam());
        if (s.busyUntil > now(player) || player.isSpectator()) {
            return;
        }
        if (s.taken) {
            drop(player, s);
            return;
        }
        if (!spend(player, TAKE_COST)) {
            return;
        }
        s.taken = true;
        s.since = now(player);
        s.dimension = player.level().dimension();
        Flight.grant(player, FLIGHT);
        shelter(player);
        broadcast(player, Cue.of(FORM_CUE).value(FORM));
        sound(player, player.position(), ModSounds.REALM_FORM.get(), 1);
        sendHud(player, s);
    }

    private void drop(ServerPlayer player, Seam s) {
        if (!s.taken) {
            return;
        }
        s.taken = false;
        s.ascendedUntil = 0;
        s.buffered = null;
        s.combo = RealmCombo.START;
        player.removeEffect(RealmEffects.ASCENSION);
        player.removeEffect(MobEffects.DAMAGE_RESISTANCE);
        Flight.revoke(player, FLIGHT);
        broadcast(player, Cue.of(FORM_CUE).value(NONE));
        sound(player, player.position(), ModSounds.REALM_FORM.get(), 0.5F);
        sendHud(player, s);
    }

    private static void shelter(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 1, false, false, true));
    }

    private static boolean holding(ServerPlayer player) {
        return player.getMainHandItem().getItem() instanceof TwinAstrolabeItem;
    }

    @Override
    public void press(ServerPlayer player, int pressed) {
        Seam s = seams.get(player.getUUID());
        if (pressed >= Button.values().length || s == null || !s.taken || !player.isAlive() || player.isSpectator()
                || !holding(player) || s.busyUntil > now(player)) {
            return;
        }
        Button button = Button.values()[pressed];
        if (button == Button.TAP || button == Button.HOLD) {
            RealmCombo.Press press = button == Button.TAP ? RealmCombo.Press.TAP : RealmCombo.Press.HOLD;
            if (now(player) < s.moveAt + s.move.lockout) {
                s.buffered = press;
            } else {
                attack(player, s, press);
            }
            return;
        }
        cast(player, s, RealmAbility.values()[pressed - ABILITY]);
    }

    // --- the moves --------------------------------------------------------------

    private void attack(ServerPlayer player, Seam s, RealmCombo.Press press) {
        long now = now(player);
        s.buffered = null;
        if (now > s.moveAt + s.move.lockout + RealmCombo.WINDOW) {
            s.combo = RealmCombo.START;
        }
        RealmCombo.Step step = RealmCombo.next(s.combo, press);
        boolean ascended = s.ascendedUntil > now;
        if (!ascended && !spend(player, step.move().mana)) {
            return;
        }
        s.combo = step.next();
        s.moveAt = now;
        s.move = step.move();
        strike(player, step.move(), ascended);
        sendHud(player, s);
    }

    private void strike(ServerPlayer player, RealmMove move, boolean echoed) {
        Targeting.Aim aim = Targeting.aim(player, RANGE);
        Vec3 from = player.position().add(0, 1.2, 0);
        Vec3 way = Targeting.heading(player, aim.point().subtract(from));
        LivingEntity marked = aim.target();
        Vec3 point = switch (move) {
            case BURST -> from;
            case SLASH, TIDE -> player.position();
            default -> aim.point();
        };
        List<Vec3> spots = new ArrayList<>();
        spots.add(point);
        spots.add(way);
        if (move == RealmMove.RAIN) {
            for (int i = 0; i < RealmMove.RAIN_SHARDS; i++) {
                double angle = i * 2.399963, reach = i == 0 ? 0 : 1.5 + 4.5 * Math.sqrt(i / 8.0);
                spots.add(Targeting.ground(player,
                        point.add(Math.cos(angle) * reach, 0, Math.sin(angle) * reach)));
            }
        } else if (move == RealmMove.TIDE) {
            for (int i = 0; i < RealmMove.TIDE_COUNT; i++) {
                spots.add(Targeting.ground(player, player.position().add(way.scale(2.5 + i * 2.1))));
            }
        }
        int target = marked == null ? -1 : marked.getId();
        play(player, move, from, spots, target, false, 1);
        if (echoed) {
            // The other realm answers a moment later.
            later(player, ECHO_DELAY, owner -> play(owner, move, from, spots, target, true, ECHO));
        }
        player.swing(InteractionHand.MAIN_HAND, true);
    }

    /** Shows a move and schedules its blows. The first two spots are what it aims at and the way there. */
    private void play(ServerPlayer player, RealmMove move, Vec3 from, List<Vec3> spots, int target, boolean echo,
            float strength) {
        broadcast(player, Cue.of(MOVE_CUE).value(move.ordinal()).at(from).points(spots).entities(target)
                .duration(echo ? 1 : 0));
        boolean great = move == RealmMove.CONVERGENCE || move == RealmMove.PINCER || move == RealmMove.BURST;
        sound(player, spots.getFirst(), (great ? ModSounds.REALM_GREAT : ModSounds.REALM_STRIKE).get(),
                echo ? 0.5F : 1);
        Vec3 point = spots.getFirst(), way = spots.get(1);
        float damage = move.damage * strength;
        switch (move) {
            case RAIN, TIDE -> {
                for (int i = 2; i < spots.size(); i++) {
                    Vec3 spot = spots.get(i);
                    boolean tide = move == RealmMove.TIDE;
                    later(player, move.hit + (i - 2) * RealmMove.GAP,
                            owner -> blow(owner, spot, tide ? 2.0 : 2.6, damage, tide ? 0.75 : 0.1, null));
                }
            }
            case SLASH -> later(player, move.hit, owner -> {
                for (LivingEntity e : wedge(owner, point, way, 15, 1.2, 4)) {
                    if (hurt(owner, e, damage, true)) {
                        shove(e, way.x * 0.8, 0.3, way.z * 0.8);
                    }
                }
            });
            default -> later(player, move.hit, owner -> {
                LivingEntity living = owner.level().getEntity(target) instanceof LivingEntity e ? e : null;
                Vec3 at = move == RealmMove.BURST ? owner.position().add(0, 1, 0)
                        : living != null && living.isAlive() ? living.getBoundingBox().getCenter() : point;
                double radius = switch (move) {
                    case LANCE -> 3.2;
                    case CRESCENT -> 3.8;
                    case CONVERGENCE -> 6.5;
                    case PINCER -> 8.5;
                    default -> 10;
                };
                double lift = move == RealmMove.CRESCENT ? 0.9 : move == RealmMove.PINCER ? 0.45 : 0.25;
                blow(owner, at, radius, damage, lift, living);
                if (move == RealmMove.BURST) {
                    for (LivingEntity e : Targeting.enemies(owner, at, radius)) {
                        Vec3 out = Targeting.heading(owner, e.position().subtract(owner.position()));
                        shove(e, out.x * 1.4, 0.2, out.z * 1.4);
                    }
                }
            });
        }
    }

    /** Hurts every enemy round a point (and whoever was aimed at), tossing them up by {@code lift}. */
    private void blow(ServerPlayer owner, Vec3 at, double radius, float damage, double lift, LivingEntity marked) {
        for (LivingEntity e : Targeting.victims(owner, at, radius, marked)) {
            if (hurt(owner, e, damage, false) && lift > 0.2) {
                shove(e, 0, lift, 0);
            }
        }
    }

    /** Enemies ahead of a point: within {@code reach} along {@code way}, spreading by {@code spread}. */
    private static List<LivingEntity> wedge(ServerPlayer owner, Vec3 from, Vec3 way, double reach, double spread,
            double height) {
        Vec3 side = new Vec3(-way.z, 0, way.x);
        List<LivingEntity> found = Targeting.enemies(owner, from, reach * (1 + spread));
        found.removeIf(e -> {
            Vec3 to = e.position().subtract(from);
            double along = to.dot(way), across = Math.abs(to.dot(side));
            return along < -0.5 || along > reach || across > 3 + along * spread * 0.5 + e.getBbWidth() / 2
                    || Math.abs(to.y) > height;
        });
        return found;
    }

    // --- skills and ultimates -------------------------------------------------

    private void cast(ServerPlayer player, Seam s, RealmAbility ability) {
        if (ability == RealmAbility.INVERSION && s.inversion != null || ability == RealmAbility.HEAVENS_GATE
                && s.gate != null || !tryCast(player, ability)) {
            return;
        }
        s.combo = RealmCombo.START;
        s.buffered = null;
        switch (ability) {
            case INVERSION -> inversion(player, s);
            case HEAVENS_GATE -> gate(player, s);
            case DUAL_ASCENSION -> ascend(player, s);
            case REALM_COLLAPSE -> collapse(player, s);
            case ZERO_HOUR -> zeroHour(player, s);
        }
        sendHud(player, s);
    }

    private void inversion(ServerPlayer player, Seam s) {
        Vec3 centre = Targeting.ground(player, Targeting.aim(player, RANGE).point());
        s.inversion = new Inversion(centre, now(player));
        List<LivingEntity> caught = Targeting.enemies(player, centre, INVERSION_RADIUS);
        int[] ids = new int[caught.size()];
        for (int i = 0; i < ids.length; i++) {
            LivingEntity e = caught.get(i);
            ids[i] = e.getId();
            // Staggered heights, so that a crowd hangs as a cloud of bodies.
            s.inversion.lifted.put(e.getUUID(), e.getY() + INVERSION_HEIGHT * (0.7 + 0.3 * ((i * 0.618) % 1)));
        }
        broadcast(player, Cue.of(INVERSION_CUE).at(centre).entities(ids));
        sound(player, centre, ModSounds.REALM_INVERT.get(), 1.5F);
    }

    private void tickInversion(ServerPlayer player, Seam s) {
        Inversion field = s.inversion;
        long age = now(player) - field.start;
        for (var entry : field.lifted.entrySet()) {
            if (!(player.serverLevel().getEntity(entry.getKey()) instanceof LivingEntity e) || !e.isAlive()) {
                continue;
            }
            if (give(e) <= 0.5) {
                // Too heavy to turn over; the slam still finds it.
                continue;
            }
            if (age < INVERSION_SLAM) {
                double rise = Math.clamp((entry.getValue() - e.getY()) * 0.16, -0.2, 0.75);
                e.setDeltaMovement(e.getDeltaMovement().x * 0.5, rise, e.getDeltaMovement().z * 0.5);
                e.hurtMarked = true;
                e.fallDistance = 0;
            } else if (age == INVERSION_SLAM) {
                e.setDeltaMovement(0, -2.6, 0);
                e.hurtMarked = true;
                e.fallDistance = 0;
            }
        }
        if (age == INVERSION_SLAM + 6) {
            for (var id : field.lifted.keySet()) {
                if (player.serverLevel().getEntity(id) instanceof LivingEntity e && e.isAlive()) {
                    hurt(player, e, INVERSION_DAMAGE, false);
                    e.fallDistance = 0;
                }
            }
            sound(player, field.centre, ModSounds.REALM_GREAT.get(), 2);
        }
        if (age >= INVERSION_END) {
            s.inversion = null;
        }
    }

    private void gate(ServerPlayer player, Seam s) {
        Vec3 centre = Targeting.lookGround(player, 48);
        s.gate = new Gate(centre, now(player));
        broadcast(player, Cue.of(GATE_CUE).at(centre));
        sound(player, centre, ModSounds.REALM_GATE.get(), 2);
    }

    private void tickGate(ServerPlayer player, Seam s) {
        Gate gate = s.gate;
        long age = now(player) - gate.start;
        if (age >= GATE_OPENS && age < GATE_TICKS && age % GATE_EVERY == 0) {
            List<LivingEntity> below = Targeting.enemies(player, gate.centre, GATE_RADIUS + 8);
            below.removeIf(e -> Targeting.flat(e.position(), gate.centre) > GATE_RADIUS
                    || Math.abs(e.getY() - gate.centre.y) > 10);
            var random = player.getRandom();
            Vec3 spot = below.isEmpty()
                    ? gate.centre.add((random.nextDouble() - 0.5) * GATE_RADIUS * 1.6, 0,
                            (random.nextDouble() - 0.5) * GATE_RADIUS * 1.6)
                    : below.get(random.nextInt(below.size())).position();
            broadcast(player, Cue.of(BEAM_CUE).at(gate.centre).points(spot));
            if (age % 8 == 0) {
                sound(player, spot, ModSounds.REALM_STRIKE.get(), 0.6F);
            }
            later(player, 4, owner -> blow(owner, spot, 2.8, GATE_DAMAGE, 0, null));
        }
        if (age >= GATE_TICKS) {
            s.gate = null;
        }
    }

    private void ascend(ServerPlayer player, Seam s) {
        long now = now(player);
        s.busyUntil = now + ASCENSION_CAST;
        s.ascendedUntil = now + ASCENSION_TICKS;
        player.addEffect(new MobEffectInstance(RealmEffects.ASCENSION, ASCENSION_TICKS, 0, false, false, true));
        broadcast(player, Cue.of(FORM_CUE).value(ASCENDED));
        film(player, AUDIENCE, ASCENSION_CAST, Cue.of(ASCEND_CUE).at(player.position()).yaw(player.getYRot()));
        sound(player, player.position(), ModSounds.REALM_ASCEND.get(), 2);
        later(player, ASCENSION_BURST, owner -> {
            for (LivingEntity e : Targeting.enemies(owner, owner.position(), 12)) {
                if (hurt(owner, e, 14, true)) {
                    Vec3 out = Targeting.heading(owner, e.position().subtract(owner.position()));
                    shove(e, out.x * 1.8, 0.45, out.z * 1.8);
                }
            }
        });
    }

    private void collapse(ServerPlayer player, Seam s) {
        List<LivingEntity> near = Targeting.enemies(player, player.position(), 36);
        Vec3 ahead = player.position().add(Targeting.heading(player, player.getLookAngle()).scale(14));
        Vec3 centre = Targeting.ground(player, Targeting
                .clusters(near.stream().map(LivingEntity::position).toList(), ahead, 1, 16).getFirst());
        s.busyUntil = now(player) + COLLAPSE_LENGTH - 30;
        film(player, AUDIENCE, COLLAPSE_LENGTH, Cue.of(COLLAPSE_CUE).at(centre).points(player.position())
                .yaw(player.getYRot()));
        sound(player, player.position(), ModSounds.REALM_COLLAPSE.get(), 4);
        for (LivingEntity e : Targeting.enemies(player, centre, COLLAPSE_RADIUS)) {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, COLLAPSE_IMPACT, 4, false, false));
        }
        // The caster rises about eleven blocks out of the world and hangs there until the two meet.
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        for (int t = 1; t < COLLAPSE_IMPACT; t++) {
            double climb = t < COLLAPSE_RISE ? 0.2 : 0;
            later(player, t, owner -> {
                owner.setDeltaMovement(0, climb, 0);
                owner.hurtMarked = true;
            });
        }
        // The two skies' pull drags everything towards the middle.
        for (int t = 96; t < COLLAPSE_CRUSH; t += 4) {
            later(player, t, owner -> {
                for (LivingEntity e : Targeting.enemies(owner, centre, COLLAPSE_RADIUS)) {
                    Vec3 in = centre.subtract(e.position()).multiply(1, 0, 1);
                    if (in.length() > 4 && give(e) > 0.5) {
                        Vec3 pull = in.normalize().scale(0.22);
                        e.setDeltaMovement(pull.x, e.getDeltaMovement().y, pull.z);
                        e.hurtMarked = true;
                    }
                    if (e instanceof Mob mob) {
                        mob.getNavigation().stop();
                    }
                }
            });
        }
        // Then the globe shrinks, and everything in it goes with it.
        for (int t = COLLAPSE_CRUSH; t < COLLAPSE_IMPACT; t += 2) {
            later(player, t, owner -> {
                for (LivingEntity e : Targeting.enemies(owner, centre, COLLAPSE_RADIUS)) {
                    if (give(e) > 0.5) {
                        Vec3 to = centre.add(0, 4, 0).subtract(e.position()).scale(0.2);
                        e.setDeltaMovement(to.length() > 0.9 ? to.normalize().scale(0.9) : to);
                        e.hurtMarked = true;
                        e.fallDistance = 0;
                    }
                }
            });
        }
        later(player, COLLAPSE_IMPACT, owner -> {
            for (LivingEntity e : Targeting.enemies(owner, centre, COLLAPSE_RADIUS)) {
                float share = Math.min(220, e.getMaxHealth() * COLLAPSE_SHARE);
                if (hurt(owner, e, COLLAPSE_DAMAGE + share, false)) {
                    Vec3 out = Targeting.heading(owner, e.position().subtract(centre));
                    shove(e, out.x * 1.4, 0.7, out.z * 1.4);
                }
            }
            sound(owner, centre, ModSounds.REALM_SHATTER.get(), 6);
        });
        repeat(player, COLLAPSE_IMPACT + 10, 3, 10, owner -> blow(owner, centre, COLLAPSE_RADIUS, 20, 0.3, null));
    }

    private void zeroHour(ServerPlayer player, Seam s) {
        Vec3 from = player.position();
        Vec3 way = Targeting.heading(player, player.getLookAngle());
        s.busyUntil = now(player) + ZERO_LENGTH - 30;
        // Who the hour has found: the clients mark each one as the hand passes over it.
        List<LivingEntity> found = wedge(player, from, way, ZERO_REACH, 1.4, 18);
        film(player, AUDIENCE, ZERO_LENGTH, Cue.of(ZERO_CUE).at(from).points(way)
                .entities(found.stream().mapToInt(LivingEntity::getId).toArray())
                .yaw((float) Math.toDegrees(Math.atan2(-way.x, way.z))));
        sound(player, from, ModSounds.REALM_ZERO.get(), 4);
        // Time stops: they hang where they are until the hour strikes.
        repeat(player, 1, ZERO_CUT - 1, 1, owner -> {
            for (LivingEntity e : found) {
                if (e.isAlive() && give(e) > 0.5) {
                    e.setDeltaMovement(Vec3.ZERO);
                    e.hurtMarked = true;
                    e.fallDistance = 0;
                    if (e instanceof Mob mob) {
                        mob.getNavigation().stop();
                    }
                }
            }
        });
        later(player, ZERO_CUT, owner -> {
            for (LivingEntity e : wedge(owner, from, way, ZERO_REACH, 1.4, 18)) {
                float share = Math.min(420, e.getMaxHealth() * ZERO_SHARE);
                hurt(owner, e, ZERO_DAMAGE + share, false);
                e.fallDistance = 0;
            }
        });
        repeat(player, ZERO_CUT + 8, 3, 6, owner -> {
            for (LivingEntity e : wedge(owner, from, way, ZERO_REACH, 1.4, 18)) {
                hurt(owner, e, 25, false);
                e.fallDistance = 0;
            }
        });
    }

    // --- upkeep and housekeeping ----------------------------------------------

    @Override
    public void tick(ServerPlayer player) {
        Seam s = seams.get(player.getUUID());
        if (s == null) {
            return;
        }
        long now = now(player);
        if (s.dimension != null && s.dimension != player.level().dimension()) {
            cancel(player);
            end(player);
            return;
        }
        if (s.taken) {
            boolean ascended = s.ascendedUntil > now;
            if (!carries(player)) {
                drop(player, s);
            } else if (!ascended && s.busyUntil <= now && !upkeep(player, Config.REALM_UPKEEP.get())) {
                player.displayClientMessage(
                        net.minecraft.network.chat.Component.translatable("message.atherium.realm.spent"), true);
                drop(player, s);
            } else {
                if (s.ascendedUntil != 0 && !ascended) {
                    s.ascendedUntil = 0;
                    broadcast(player, Cue.of(FORM_CUE).value(FORM));
                }
                if (now % 20 == 0) {
                    shelter(player);
                }
                if (s.buffered != null && now >= s.moveAt + s.move.lockout && s.busyUntil <= now) {
                    attack(player, s, s.buffered);
                }
            }
        }
        if (s.inversion != null) {
            tickInversion(player, s);
        }
        if (s.gate != null) {
            tickGate(player, s);
        }
        if (s.taken && now % 10 == 0) {
            sendHud(player, s);
        }
    }

    private static boolean carries(ServerPlayer player) {
        return player.getInventory().contains(i -> i.getItem() instanceof TwinAstrolabeItem)
                || player.containerMenu.getCarried().getItem() instanceof TwinAstrolabeItem;
    }

    @Override
    public void end(ServerPlayer player) {
        Seam s = seams.get(player.getUUID());
        if (s == null) {
            return;
        }
        broadcast(player, Cue.of(END_CUE));
        s.inversion = null;
        s.gate = null;
        s.busyUntil = 0;
        drop(player, s);
        s.dimension = null;
    }

    @Override
    public void show(ServerPlayer viewer, ServerPlayer owner) {
        Seam s = seams.get(owner.getUUID());
        if (s != null && s.taken) {
            send(viewer, owner, Cue.of(FORM_CUE).value(form(owner)).age(now(owner) - s.since));
        }
    }

    @Override
    public void reset() {
        seams.clear();
    }

    @Override
    public void refresh(ServerPlayer player) {
        Seam s = seams.get(player.getUUID());
        if (s != null) {
            sendHud(player, s);
        }
    }

    private void sendHud(ServerPlayer player, Seam s) {
        long now = now(player);
        int window = (int) Math.max(0, s.moveAt + s.move.lockout + RealmCombo.WINDOW - now);
        status(player, (int) Math.max(0, s.ascendedUntil - now), window > 0 ? s.combo : RealmCombo.START, window);
    }
}
