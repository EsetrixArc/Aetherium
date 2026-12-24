package dev.amberkoukuro.mc.atherium.neo1_21_1.sword;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModSounds;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Flight;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellDamage;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Targeting;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** The Ninefold Blade on the server: who has their swords out, what they are doing and what that hits. */
public final class Swords extends SpellKit {
    public static final Swords KIT = new Swords();

    /** In the order {@link SpellKit} sends them: attack first, then the ability keys. */
    public enum Button { TAP, HOLD, SWORD_DANCE, HEAVENLY_ARRAY, HEAVENFALL, MYRIAD_RETURN }

    /** The cues this kit sends. */
    public static final String POSE_CUE = "pose", STRIKE_CUE = "strike", ARRAY_CUE = "array", DOMAIN_CUE = "domain",
            HEAVENFALL_SCENE = "heavenfall", DOMAIN_SCENE = "domain_scene";
    /** The value of an array or domain cue. */
    public static final int BEGIN = 0, RECALL = 1;
    public static final ResourceKey<DamageType> DAMAGE = SpellDamage.type("flying_blade");

    public static final byte NONE = 0, HOVER = 1, WINGS = 2;
    public static final float SUMMON_COST = 10;
    public static final int DANCE_TICKS = 300;

    public static final int ARRAY_CAST = 30, ARRAY_SPIN = 200, ARRAY_SHOT_EVERY = 4;
    public static final int ARRAY_SHOTS = ARRAY_SPIN / ARRAY_SHOT_EVERY;
    public static final double ARRAY_RADIUS = 8;

    public static final int FALL_SWORDS = 6, FALL_LENGTH = 180, FALL_IMPACT = 108, FALL_STAGGER = 3;
    public static final double FALL_RADIUS = 6;
    public static final float FALL_DAMAGE = 40;
    /** How far the blade can be aimed. */
    private static final double RANGE = 24;

    public static final int DOMAIN_INTRO = 48, DOMAIN_LANDS = 30, DOMAIN_CUTS_END = 236, DOMAIN_STRIKE = 248,
            DOMAIN_END = 296;
    public static final double DOMAIN_RADIUS = 14;

    /** How close a player must be to be drawn into someone else's cutscene. */
    private static final double AUDIENCE = 48;
    private static final ResourceLocation FLIGHT = Atherium.id("sword_flight");

    private static final class Wield {
        byte pose;
        long poseSince;
        ResourceKey<Level> dimension;
        int combo;
        long moveAt = -1000;
        SwordStrike move = SwordStrike.SLASH;
        Combo.Press buffered;
        long danceUntil;
        /** While casting or in a cutscene: no other moves. */
        long busyUntil;
        ArrayField array;
        DomainField domain;
    }

    private static final class ArrayField {
        final Vec3 centre;
        final long start;
        int shots;
        boolean grounded, settled;
        final Map<UUID, Integer> aimed = new HashMap<>();

        ArrayField(Vec3 centre, long start) {
            this.centre = centre;
            this.start = start;
        }
    }

    private static final class DomainField {
        final Vec3 centre;
        final long start;
        boolean landed, struck;
        /** Whoever has been inside: they stay inside. */
        final Set<UUID> held = new HashSet<>();

        DomainField(Vec3 centre, long start) {
            this.centre = centre;
            this.start = start;
        }
    }

    private final Map<UUID, Wield> wields = new HashMap<>();

    private Swords() {
        super("sword");
    }

    // --- what the kit is --------------------------------------------------------

    @Override
    public List<SwordAbility> abilities() {
        return List.of(SwordAbility.values());
    }

    @Override
    protected ResourceKey<DamageType> damageType() {
        return DAMAGE;
    }

    @Override
    protected double damageMultiplier() {
        return Config.BLADE_DAMAGE.get();
    }

    @Override
    protected double costMultiplier() {
        return Config.BLADE_COST.get();
    }

    @Override
    protected double cooldownMultiplier() {
        return Config.BLADE_COOLDOWN.get();
    }

    @Override
    public void incomingDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().is(SpellDamage.SPELL) && event.getSource().getEntity() instanceof ServerPlayer caster
                && caster.hasEffect(SwordEffects.DANCE)) {
            event.setAmount(event.getAmount() * SwordEffects.DANCE_BONUS);
        }
    }

    // --- what other code and the tests may ask ------------------------------

    public static byte pose(ServerPlayer player) {
        Wield w = KIT.wields.get(player.getUUID());
        return w == null ? NONE : w.pose;
    }

    public static boolean arraySpinning(ServerPlayer player) {
        Wield w = KIT.wields.get(player.getUUID());
        return w != null && w.array != null && !w.array.settled;
    }

    public static boolean arrayWaiting(ServerPlayer player) {
        Wield w = KIT.wields.get(player.getUUID());
        return w != null && w.array != null && w.array.settled;
    }

    // --- input ----------------------------------------------------------------

    /** Right click with the blade: draw the swords, or put them away. */
    public static void use(ServerPlayer player) {
        KIT.toggle(player);
    }

    private void toggle(ServerPlayer player) {
        Wield w = wields.computeIfAbsent(player.getUUID(), id -> new Wield());
        long now = now(player);
        if (w.busyUntil > now || player.isSpectator()) {
            return;
        }
        if (w.array != null && !w.array.settled) {
            player.displayClientMessage(Component.translatable("message.atherium.blade.turning"), true);
            return;
        }
        if (w.pose == NONE) {
            activate(player, w);
        } else {
            dismiss(player, w);
        }
    }

    public static void press(ServerPlayer player, Button button) {
        KIT.press(player, button.ordinal());
    }

    @Override
    public void press(ServerPlayer player, int pressed) {
        Wield w = wields.get(player.getUUID());
        if (pressed >= Button.values().length || w == null || w.pose == NONE || !player.isAlive()
                || player.isSpectator() || !(player.getMainHandItem().getItem() instanceof NinefoldBladeItem)
                || w.busyUntil > now(player)) {
            return;
        }
        Button button = Button.values()[pressed];
        switch (button) {
            case TAP, HOLD -> {
                Combo.Press press = button == Button.TAP ? Combo.Press.TAP : Combo.Press.HOLD;
                if (now(player) < w.moveAt + w.move.lockout) {
                    w.buffered = press;
                } else {
                    attack(player, w, press);
                }
            }
            case SWORD_DANCE -> cast(player, w, SwordAbility.SWORD_DANCE);
            case HEAVENLY_ARRAY -> cast(player, w, SwordAbility.HEAVENLY_ARRAY);
            case HEAVENFALL -> cast(player, w, SwordAbility.HEAVENFALL);
            case MYRIAD_RETURN -> cast(player, w, SwordAbility.MYRIAD_RETURN);
        }
    }

    // --- drawing and sheathing ------------------------------------------------

    private void activate(ServerPlayer player, Wield w) {
        if (!spend(player, SUMMON_COST)) {
            return;
        }
        if (w.array != null) {
            // The swords left hanging after the Heavenly Array come back.
            broadcast(player, Cue.of(ARRAY_CUE).value(RECALL).at(w.array.centre));
            w.array = null;
        }
        w.dimension = player.level().dimension();
        setPose(player, w, HOVER);
        Flight.grant(player, FLIGHT);
        sound(player, player.position(), ModSounds.SWORD_SUMMON.get(), 1);
        sendHud(player, w);
    }

    private void dismiss(ServerPlayer player, Wield w) {
        if (w.pose == NONE) {
            return;
        }
        if (w.pose == WINGS) {
            player.removeEffect(SwordEffects.DANCE);
            w.danceUntil = 0;
        }
        w.buffered = null;
        w.combo = Combo.START;
        setPose(player, w, NONE);
        Flight.revoke(player, FLIGHT);
        sound(player, player.position(), ModSounds.SWORD_SUMMON.get(), 0.6F);
        sendHud(player, w);
    }

    private void setPose(ServerPlayer player, Wield w, byte pose) {
        w.pose = pose;
        w.poseSince = now(player);
        broadcast(player, Cue.of(POSE_CUE).value(pose));
    }

    // --- the normal attack ----------------------------------------------------

    private void attack(ServerPlayer player, Wield w, Combo.Press press) {
        long now = now(player);
        w.buffered = null;
        if (now > w.moveAt + w.move.lockout + Combo.WINDOW) {
            w.combo = Combo.START;
        }
        Combo.Step step = Combo.next(w.combo, press);
        // Inside your own domain the blades need no coaxing.
        boolean free = w.domain != null && player.position().distanceTo(w.domain.centre) < DOMAIN_RADIUS;
        if (!free && !spend(player, step.move().mana)) {
            return;
        }
        w.combo = step.next();
        w.moveAt = now;
        w.move = step.move();
        strike(player, step.move());
        sendHud(player, w);
    }

    private void strike(ServerPlayer player, SwordStrike move) {
        Targeting.Aim aim = Targeting.aim(player, RANGE);
        Vec3 from = player.position().add(0, 1.2, 0);
        Vec3 point = move == SwordStrike.WHIRL ? from : aim.point();
        Vec3 way = Targeting.heading(player, aim.point().subtract(from));
        LivingEntity marked = aim.target();
        animate(player, move, from, point, way, move.length, marked == null ? -1 : marked.getId());
        boolean heavy = move == SwordStrike.FALL || move == SwordStrike.SCISSOR;
        sound(player, from, (heavy ? ModSounds.SWORD_HEAVY : ModSounds.SWORD_SWING).get(), 0.9F);
        player.swing(InteractionHand.MAIN_HAND, true);
        repeat(player, move.hit, move == SwordStrike.LANCE ? 8 : 1, SwordStrike.LANCE_GAP,
                owner -> land(owner, move, from, point, way, marked));
    }

    /** Has the clients play a strike. The points are what it is aimed at and the level way there. */
    private void animate(ServerPlayer player, SwordStrike move, Vec3 from, Vec3 point, Vec3 way, int travel,
            int... targets) {
        broadcast(player, Cue.of(STRIKE_CUE).value(move.ordinal()).at(from).points(point, way).entities(targets)
                .duration(travel));
    }

    private void land(ServerPlayer owner, SwordStrike move, Vec3 from, Vec3 point, Vec3 way,
            LivingEntity marked) {
        List<LivingEntity> hit = new ArrayList<>();
        switch (move) {
            case SLASH -> hit = Targeting.victims(owner, point, 3.2, marked);
            case CROSS -> hit = Targeting.victims(owner, point, 3.8, marked);
            case SCISSOR -> hit = Targeting.victims(owner, point, 4.8, marked);
            case WHIRL -> hit = Targeting.victims(owner, owner.position().add(0, 1, 0), 5.5, marked);
            case FALL -> {
                Vec3 side = new Vec3(-way.z, 0, way.x);
                double reach = Math.min(18, Targeting.flat(from, point) + 3);
                for (LivingEntity e : Targeting.victims(owner, from, reach + 4, marked)) {
                    Vec3 to = e.getBoundingBox().getCenter().subtract(from);
                    double along = to.dot(way), across = to.dot(side);
                    if (along > -0.5 && along <= reach && Math.abs(Math.abs(across) - 1.1) <= 1.2 + e.getBbWidth() / 2
                            && Math.abs(e.getY() - point.y) <= 4) {
                        hit.add(e);
                    }
                }
            }
            case LANCE -> {
                LivingEntity target = marked != null && marked.isAlive() ? marked
                        : Targeting.enemies(owner, point, 3).stream().findFirst().orElse(null);
                if (target != null) {
                    hit.add(target);
                }
            }
            default -> {}
        }
        boolean any = false;
        for (LivingEntity e : hit) {
            boolean shove = move == SwordStrike.WHIRL;
            if (hurt(owner, e, move.damage, shove)) {
                any = true;
                if (shove) {
                    Vec3 out = Targeting.heading(owner, e.position().subtract(owner.position()));
                    e.push(out.x * 0.9, 0.25, out.z * 0.9);
                    e.hurtMarked = true;
                }
            }
        }
        if (any) {
            sound(owner, hit.getFirst().position(), ModSounds.SWORD_HIT.get(), 0.7F);
        }
    }

    // --- skills and ultimates -------------------------------------------------

    private void cast(ServerPlayer player, Wield w, SwordAbility ability) {
        if (ability == SwordAbility.MYRIAD_RETURN && w.domain != null || !tryCast(player, ability)) {
            return;
        }
        w.combo = Combo.START;
        w.buffered = null;
        // Any skill ends a dance already under way, and the dancers fly out.
        release(player, w);
        switch (ability) {
            case SWORD_DANCE -> dance(player, w);
            case HEAVENLY_ARRAY -> heavenlyArray(player, w);
            case HEAVENFALL -> heavenfall(player, w);
            case MYRIAD_RETURN -> myriadReturn(player, w);
        }
        sendHud(player, w);
    }

    private void dance(ServerPlayer player, Wield w) {
        setPose(player, w, WINGS);
        w.danceUntil = now(player) + DANCE_TICKS;
        player.addEffect(new MobEffectInstance(SwordEffects.DANCE, DANCE_TICKS, 0, false, false, true));
        sound(player, player.position(), ModSounds.ARRAY_CAST.get(), 0.8F);
    }

    /** The six wing swords fly at whatever is near, carrying the dance's bonus with them. */
    private void release(ServerPlayer player, Wield w) {
        if (w.pose != WINGS) {
            return;
        }
        w.danceUntil = 0;
        setPose(player, w, HOVER);
        player.removeEffect(SwordEffects.DANCE);
        List<LivingEntity> targets = Targeting.enemies(player, player.position(), 24);
        int[] ids = new int[6];
        for (int i = 0; i < ids.length; i++) {
            LivingEntity target = targets.isEmpty() ? null : targets.get(i % targets.size());
            ids[i] = target == null ? -1 : target.getId();
            if (target != null) {
                later(player, SwordStrike.RELEASE.hit + i, owner -> {
                    if (target.isAlive() && hurt(owner, target,
                            SwordStrike.RELEASE.damage * SwordEffects.DANCE_BONUS, false)) {
                        sound(owner, target.position(), ModSounds.SWORD_HIT.get(), 0.7F);
                    }
                });
            }
        }
        Vec3 from = player.position().add(0, 1.2, 0);
        animate(player, SwordStrike.RELEASE, from, from.add(player.getLookAngle().scale(10)),
                Targeting.heading(player, player.getLookAngle()), SwordStrike.RELEASE.length, ids);
        sound(player, from, ModSounds.SWORD_SHOT.get(), 1);
    }

    private void heavenlyArray(ServerPlayer player, Wield w) {
        Vec3 eye = player.getEyePosition();
        var ceiling = player.level().clip(new ClipContext(eye, eye.add(0, 7, 0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        double height = ceiling.getType() == HitResult.Type.MISS ? 6
                : Math.max(2.2, ceiling.getLocation().y - player.getY() - 0.6);
        long now = now(player);
        w.array = new ArrayField(player.position().add(0, Math.min(6, height), 0), now);
        w.busyUntil = now + ARRAY_CAST;
        broadcast(player, Cue.of(ARRAY_CUE).value(BEGIN).at(w.array.centre));
        setPose(player, w, NONE);
        sound(player, player.position(), ModSounds.ARRAY_CAST.get(), 1);
    }

    private void tickArray(ServerPlayer player, Wield w) {
        ArrayField field = w.array;
        long age = now(player) - field.start;
        if (age >= ARRAY_CAST && !field.grounded) {
            field.grounded = true;
            // Out of the sky and back to whatever they normally fight with.
            Flight.revoke(player, FLIGHT);
            Flight.ground(player);
        }
        while (field.shots < ARRAY_SHOTS && age >= ARRAY_CAST + (long) field.shots * ARRAY_SHOT_EVERY) {
            shoot(player, field);
        }
        if (age >= ARRAY_CAST + ARRAY_SPIN && !field.settled) {
            field.settled = true;
        }
    }

    private void shoot(ServerPlayer player, ArrayField field) {
        double angle = field.shots++ * 2.399963;
        Vec3 rim = field.centre.add(Math.cos(angle) * ARRAY_RADIUS * 0.85, 0, Math.sin(angle) * ARRAY_RADIUS * 0.85);
        LivingEntity target = Targeting.enemies(player, field.centre.subtract(0, 4, 0), 32).stream()
                .min(Comparator.<LivingEntity>comparingInt(e -> field.aimed.getOrDefault(e.getUUID(), 0))
                        .thenComparingDouble(e -> e.distanceToSqr(rim)))
                .orElse(null);
        Vec3 point = target == null ? rim : target.getBoundingBox().getCenter();
        int travel = target == null ? SwordStrike.SHOT.length
                : (int) Math.clamp(6 + point.distanceTo(rim) / 1.6, 8, 20);
        animate(player, SwordStrike.SHOT, rim, point, Targeting.heading(player, point.subtract(field.centre)), travel,
                target == null ? -1 : target.getId());
        sound(player, rim, ModSounds.SWORD_SHOT.get(), 0.35F);
        if (target != null) {
            field.aimed.merge(target.getUUID(), 1, Integer::sum);
            later(player, travel, owner -> {
                if (target.isAlive() && hurt(owner, target, SwordStrike.SHOT.damage, false)) {
                    sound(owner, target.position(), ModSounds.SWORD_HIT.get(), 0.4F);
                }
            });
        }
    }

    private void heavenfall(ServerPlayer player, Wield w) {
        List<LivingEntity> enemies = Targeting.enemies(player, player.position(), 40);
        Vec3 ahead = Targeting.ground(player,
                player.position().add(Targeting.heading(player, player.getLookAngle()).scale(11)));
        List<Vec3> points = Targeting
                .clusters(enemies.stream().map(LivingEntity::position).toList(), ahead, FALL_SWORDS, FALL_RADIUS)
                .stream().map(p -> Targeting.ground(player, p)).toList();
        w.busyUntil = now(player) + FALL_LENGTH;
        film(player, AUDIENCE, FALL_LENGTH,
                Cue.of(HEAVENFALL_SCENE).at(player.position()).points(points).yaw(player.getYRot()));
        sound(player, player.position(), ModSounds.HEAVENFALL_CHARGE.get(), 2);
        for (LivingEntity enemy : enemies) {
            // Held where they were counted, so the swords find them there.
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, FALL_IMPACT + 12, 6, false, false));
            if (enemy instanceof Mob mob) {
                mob.getNavigation().stop();
            }
        }
        for (int i = 0; i < points.size(); i++) {
            Vec3 point = points.get(i);
            later(player, FALL_IMPACT + i * FALL_STAGGER, owner -> impact(owner, point));
        }
    }

    private void impact(ServerPlayer owner, Vec3 point) {
        for (LivingEntity e : Targeting.enemies(owner, point, FALL_RADIUS + 6)) {
            if (Targeting.flat(e.position(), point) <= FALL_RADIUS + e.getBbWidth() / 2
                    && Math.abs(e.getY() - point.y) <= 8 && hurt(owner, e, FALL_DAMAGE, false)) {
                e.push(0, 0.45, 0);
                e.hurtMarked = true;
            }
        }
        sound(owner, point, ModSounds.HEAVENFALL_IMPACT.get(), 3);
    }

    private void myriadReturn(ServerPlayer player, Wield w) {
        long now = now(player);
        w.domain = new DomainField(Targeting.ground(player, player.position()), now);
        w.busyUntil = now + DOMAIN_INTRO;
        broadcast(player, Cue.of(DOMAIN_CUE).value(BEGIN).at(w.domain.centre));
        film(player, AUDIENCE, DOMAIN_INTRO, Cue.of(DOMAIN_SCENE).at(w.domain.centre).yaw(player.getYRot()));
        sound(player, w.domain.centre, ModSounds.MYRIAD_DOMAIN.get(), 2);
    }

    private List<LivingEntity> inside(ServerPlayer player, DomainField field) {
        List<LivingEntity> found = Targeting.enemies(player, field.centre, DOMAIN_RADIUS + 8);
        found.removeIf(e -> Targeting.flat(e.position(), field.centre) > DOMAIN_RADIUS
                || Math.abs(e.getY() - field.centre.y) > 10);
        return found;
    }

    private void tickDomain(ServerPlayer player, Wield w) {
        DomainField field = w.domain;
        long age = now(player) - field.start;
        List<LivingEntity> inside = inside(player, field);
        if (age >= DOMAIN_LANDS && !field.landed) {
            field.landed = true;
            inside.forEach(e -> hurt(player, e, 6, false));
        }
        if (age >= DOMAIN_LANDS && age < DOMAIN_STRIKE) {
            inside.forEach(e -> field.held.add(e.getUUID()));
            hold(player.serverLevel(), field);
            if (age % 10 == 0) {
                inside.forEach(e -> e.addEffect(
                        new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 15, 1, false, false)));
            }
        }
        if (age >= DOMAIN_INTRO && age <= DOMAIN_CUTS_END && (age - DOMAIN_INTRO) % 10 == 0) {
            List<LivingEntity> picked = new ArrayList<>(inside);
            Collections.shuffle(picked, new java.util.Random(player.getRandom().nextLong()));
            picked.stream().limit(3).forEach(target -> cut(player, field, target));
        }
        if (age >= DOMAIN_STRIKE && !field.struck) {
            field.struck = true;
            inside.stream().max(Comparator.comparingDouble(LivingEntity::getHealth))
                    .ifPresent(target -> execute(player, field, target));
        }
        if (age >= DOMAIN_END) {
            broadcast(player, Cue.of(DOMAIN_CUE).value(RECALL).at(field.centre));
            w.domain = null;
        }
    }

    /** The ring of blades cannot be walked out of. */
    private void hold(ServerLevel level, DomainField field) {
        for (UUID id : field.held) {
            if (level.getEntity(id) instanceof LivingEntity e && e.isAlive()
                    && Targeting.flat(e.position(), field.centre) > DOMAIN_RADIUS - 0.8) {
                Vec3 in = field.centre.subtract(e.position()).multiply(1, 0, 1).normalize().scale(0.35);
                e.setDeltaMovement(in.x, e.getDeltaMovement().y, in.z);
                e.hurtMarked = true;
            }
        }
    }

    private void cut(ServerPlayer player, DomainField field, LivingEntity target) {
        Vec3 point = target.getBoundingBox().getCenter();
        animate(player, SwordStrike.CUT, field.centre, point,
                Targeting.heading(player, point.subtract(field.centre)), SwordStrike.CUT.length, target.getId());
        later(player, SwordStrike.CUT.hit, owner -> {
            if (target.isAlive() && hurt(owner, target, SwordStrike.CUT.damage, false)) {
                sound(owner, target.position(), ModSounds.SWORD_HIT.get(), 0.4F);
            }
        });
    }

    private void execute(ServerPlayer player, DomainField field, LivingEntity target) {
        Vec3 point = target.getBoundingBox().getCenter();
        animate(player, SwordStrike.EXECUTE, field.centre.add(0, 12, 0), point,
                Targeting.heading(player, point.subtract(field.centre)), SwordStrike.EXECUTE.length, target.getId());
        sound(player, point, ModSounds.HEAVENFALL_CHARGE.get(), 1.5F);
        later(player, SwordStrike.EXECUTE.hit, owner -> {
            Vec3 at = target.getBoundingBox().getCenter();
            for (LivingEntity e : Targeting.enemies(owner, at, 4.5)) {
                if (e != target) {
                    hurt(owner, e, SwordStrike.EXECUTE.damage / 2, false);
                }
            }
            if (target.isAlive()) {
                // The greater the foe, the harder it falls, up to a point.
                hurt(owner, target,
                        SwordStrike.EXECUTE.damage + Math.min(150, target.getMaxHealth() * 0.25F), false);
            }
            sound(owner, at, ModSounds.HEAVENFALL_IMPACT.get(), 2);
        });
    }

    // --- upkeep and housekeeping ----------------------------------------------

    @Override
    public void tick(ServerPlayer player) {
        Wield w = wields.get(player.getUUID());
        if (w == null) {
            return;
        }
        long now = now(player);
        if (w.dimension != null && w.dimension != player.level().dimension()) {
            cancel(player);
            end(player);
            return;
        }
        if (w.pose != NONE) {
            if (!carriesBlade(player)) {
                dismiss(player, w);
            } else if (w.busyUntil <= now && !upkeep(player, Config.BLADE_UPKEEP.get())) {
                player.displayClientMessage(Component.translatable("message.atherium.blade.spent"), true);
                dismiss(player, w);
            } else {
                if (w.pose == WINGS && (now >= w.danceUntil || !player.hasEffect(SwordEffects.DANCE))) {
                    release(player, w);
                }
                if (w.buffered != null && now >= w.moveAt + w.move.lockout && w.busyUntil <= now) {
                    attack(player, w, w.buffered);
                }
            }
        }
        if (w.array != null) {
            tickArray(player, w);
        }
        if (w.domain != null) {
            tickDomain(player, w);
        }
        if (w.pose != NONE && now % 10 == 0) {
            sendHud(player, w);
        }
    }

    private static boolean carriesBlade(ServerPlayer player) {
        return player.getInventory().contains(s -> s.getItem() instanceof NinefoldBladeItem)
                || player.containerMenu.getCarried().getItem() instanceof NinefoldBladeItem;
    }

    /** Cooldowns are the kit's and outlast this; everything else goes. */
    @Override
    public void end(ServerPlayer player) {
        Wield w = wields.get(player.getUUID());
        if (w == null) {
            return;
        }
        if (w.array != null) {
            broadcast(player, Cue.of(ARRAY_CUE).value(RECALL).at(w.array.centre));
            w.array = null;
        }
        if (w.domain != null) {
            broadcast(player, Cue.of(DOMAIN_CUE).value(RECALL).at(w.domain.centre));
            w.domain = null;
        }
        w.busyUntil = 0;
        dismiss(player, w);
        w.dimension = null;
    }

    @Override
    public void show(ServerPlayer viewer, ServerPlayer owner) {
        Wield w = wields.get(owner.getUUID());
        if (w == null) {
            return;
        }
        long now = now(owner);
        if (w.array != null) {
            send(viewer, owner, Cue.of(ARRAY_CUE).value(BEGIN).at(w.array.centre).age(now - w.array.start));
        }
        if (w.domain != null) {
            send(viewer, owner, Cue.of(DOMAIN_CUE).value(BEGIN).at(w.domain.centre).age(now - w.domain.start));
        }
        if (w.pose != NONE) {
            send(viewer, owner, Cue.of(POSE_CUE).value(w.pose).age(now - w.poseSince));
        }
    }

    @Override
    public void reset() {
        wields.clear();
    }

    @Override
    public void refresh(ServerPlayer player) {
        Wield w = wields.get(player.getUUID());
        if (w != null) {
            sendHud(player, w);
        }
    }

    private void sendHud(ServerPlayer player, Wield w) {
        long now = now(player);
        int window = (int) Math.max(0, w.moveAt + w.move.lockout + Combo.WINDOW - now);
        status(player, (int) Math.max(0, w.danceUntil - now), window > 0 ? w.combo : Combo.START, window);
    }
}
