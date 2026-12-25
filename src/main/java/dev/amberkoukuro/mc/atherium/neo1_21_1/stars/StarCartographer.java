package dev.amberkoukuro.mc.atherium.neo1_21_1.stars;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residues;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.Optional;

public final class StarCartographer extends FormKit<StarCartographer.State> {
    public static final StarCartographer KIT = new StarCartographer();

    public static final String STARS_CUE = "stars", DRAW_CUE = "draw", SHOOT_CUE = "shoot", ERASE_CUE = "erase",
            ORBIT_CUE = "orbit", CHART_CUE = "chart", STEP_CUE = "travel", REDRAW_CUE = "redraw", FLARE_CUE = "flare",
            CONSTELLATION_CUE = "constellation", STRIKE_CUE = "strike";
    public static final ResourceKey<DamageType> DAMAGE = SpellDamage.type("stars");
    public static final String STARSIGHT = "atherium:starsightUntil";
    public static final int MOST = 7, LIFE = 300, FIXED_LIFE = 400, CHART_TIME = 200, REDRAW_TIME = 240,
            AEGIS_TIME = 120, CORONA_TIME = 120, CUTSCENE = 80;
    public static final double RANGE = 16, CHART_RADIUS = 20;

    private StarCartographer() {
        super("stars");
    }

    private static Step step(StarMove move, int next) {
        return new Step(move, next);
    }

    public static boolean nightCharted(ServerPlayer player) {
        State s = KIT.form(player);
        return s != null && now(player) < s.chartUntil;
    }

    public static int count(ServerPlayer player) {
        State s = KIT.form(player);
        return s == null ? 0 : s.stars.size();
    }

    private static int most(ServerPlayer player) {
        return player.getPersistentData().getLong(STARSIGHT) > now(player) ? MOST + 1 : MOST;
    }

    private static Targeting.Aim pinAim(ServerPlayer player) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        var block = player.level().clip(new ClipContext(eye, eye.add(look.scale(RANGE)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        boolean open = block.getType() == HitResult.Type.MISS;
        Vec3 stop = open ? eye.add(look.scale(RANGE)) : block.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, stop, new AABB(eye, stop).inflate(1),
                e -> e instanceof LivingEntity && e.isPickable() && !e.isSpectator(), RANGE * RANGE);
        if (hit != null && hit.getEntity() instanceof LivingEntity target) {
            return new Targeting.Aim(target.getBoundingBox().getCenter(), target);
        }
        return new Targeting.Aim(open ? eye.add(look.scale(8))
                : stop.add(Vec3.atLowerCornerOf(block.getDirection().getNormal()).scale(0.25)), null);
    }

    private static Optional<LivingEntity> strongest(ServerPlayer player, Vec3 centre) {
        return Targeting.enemies(player, centre.add(0, 1, 0), 28).stream()
                .max(Comparator.comparingDouble(LivingEntity::getHealth));
    }

    @Override
    public List<StarAbility> abilities() {
        return List.of(StarAbility.values());
    }

    @Override
    protected ResourceKey<DamageType> damageType() {
        return DAMAGE;
    }

    @Override
    protected Config.Tuning tuning() {
        return Config.STARS;
    }

    @Override
    protected State newForm() {
        return new State();
    }

    @Override
    public boolean isItem(ItemStack stack) {
        return stack.is(ModItems.stack("star_cartographer").getItem());
    }

    @Override
    public Step next(int state, Press press) {
        boolean tap = press == Press.TAP;
        return switch (state) {
            case 1 -> tap ? step(StarMove.TWIN_STARS, 2) : step(StarMove.ERASE, 0);
            case 2 -> tap ? step(StarMove.SHOOTING_STAR, 0) : step(StarMove.DRAW_LINE, 3);
            case 3 -> tap ? step(StarMove.ORBIT, 0) : step(StarMove.DRAW_LINE, 3);
            default -> tap ? step(StarMove.PIN_STAR, 1) : step(StarMove.DRAW_LINE, 3);
        };
    }

    @Override
    protected int chainWindow() {
        return 5;
    }

    @Override
    protected boolean flies() {
        return true;
    }

    private float favour(ServerPlayer player) {
        var level = player.serverLevel();
        boolean bright = level.getMoonPhase() == 0 || level.getMoonPhase() == 1 || level.getMoonPhase() == 7;
        return ModItems.has(player, "star_compass") && level.isNight() && bright ? 1.15F : 1;
    }

    private long starLife(ServerPlayer player) {
        var level = player.serverLevel();
        return LIFE + (RegionData.of(level).fraction(level, player.blockPosition()) > 0.7F ? 100 : 0);
    }

    private Star pin(ServerPlayer player, State s, Vec3 at, LivingEntity in, boolean fixed) {
        while (s.stars.stream().filter(star -> !star.fixed).count() >= most(player)) {
            s.stars.remove(s.stars.stream().filter(star -> !star.fixed).findFirst().orElseThrow());
        }
        Star star = new Star(++s.nextId, at);
        star.in = in == null ? null : in.getUUID();
        star.until = now(player) + (fixed ? FIXED_LIFE : starLife(player));
        star.fixed = fixed;
        s.stars.add(star);
        tell(player, s);
        return star;
    }

    private void prick(ServerPlayer player, State s, Vec3 at, LivingEntity in, float damage) {
        pin(player, s, at, in, false);
        sound(player, at, SoundEvents.AMETHYST_BLOCK_PLACE, 1.5F);
        for (LivingEntity e : Targeting.victims(player, at, 1.2, in)) {
            hurt(player, e, damage * favour(player), false);
        }
    }

    private Cue.Builder stars(ServerPlayer player, State s) {
        List<Integer> ids = new ArrayList<>();
        List<Vec3> points = new ArrayList<>();
        for (Star star : s.stars) {
            var in = star.in == null ? null : player.serverLevel().getEntity(star.in);
            ids.add(star.id);
            ids.add(in == null ? -1 : in.getId());
            ids.add(star.fixed ? 1 : 0);
            points.add(star.at);
        }
        return Cue.of(STARS_CUE).at(player.position()).points(points)
                .entities(ids.stream().mapToInt(Integer::intValue).toArray()).value(s.stars.size());
    }

    private void tell(ServerPlayer player, State s) {
        broadcast(player, stars(player, s));
        hud(player, s);
    }

    @Override
    protected boolean pay(ServerPlayer player, State s, Move move) {
        if (move == StarMove.DRAW_LINE) {
            Figure figure = Figure.of(s.stars.size());
            if (figure == null) {
                player.displayClientMessage(Component.translatable("message.atherium.stars.too_few"), true);
                return false;
            }
            return spend(player, now(player) < s.chartUntil ? figure.mana / 2 : figure.mana);
        }
        return super.pay(player, s, move);
    }

    @Override
    protected void perform(ServerPlayer player, State s, Move move) {
        switch ((StarMove) move) {
            case PIN_STAR -> {
                Targeting.Aim aim = pinAim(player);
                prick(player, s, aim.point(), aim.target(), 10);
            }
            case TWIN_STARS -> {
                for (int i = s.stars.size() - 1; i >= 0; i--) {
                    if (!s.stars.get(i).fixed) {
                        s.stars.remove(i);
                        break;
                    }
                }
                Targeting.Aim aim = Targeting.aim(player, RANGE);
                Vec3 side = Vec3.directionFromRotation(0, player.getYRot() + 90).scale(2);
                prick(player, s, aim.point().add(side), null, 8);
                prick(player, s, aim.point().subtract(side), null, 8);
            }
            case SHOOTING_STAR -> shoot(player, s);
            case ERASE -> erase(player, s);
            case DRAW_LINE -> draw(player, s);
            case ORBIT -> {
                s.orbitUntil = now(player) + 100;
                s.orbited.clear();
                broadcast(player, Cue.of(ORBIT_CUE).at(player.position()).duration(100));
                sound(player, player.position(), SoundEvents.BEACON_AMBIENT, 2);
            }
        }
    }

    private void shoot(ServerPlayer player, State s) {
        Star star = s.stars.stream().filter(x -> !x.fixed).findFirst().orElse(null);
        Vec3 from = star == null ? player.getEyePosition() : star.at;
        if (star != null) {
            s.stars.remove(star);
            tell(player, s);
        }
        Targeting.Aim aim = Targeting.aim(player, 24);
        Vec3 to = aim.point();
        broadcast(player, Cue.of(SHOOT_CUE).at(from).points(to));
        sound(player, from, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.5F);
        later(player, 6, owner -> {
            sound(owner, to, SoundEvents.FIREWORK_ROCKET_BLAST, 2);
            for (LivingEntity e : Targeting.victims(owner, to, 2.5, aim.target())) {
                hurt(owner, e, 18 * favour(owner), false);
            }
        });
    }

    private void erase(ServerPlayer player, State s) {
        List<Vec3> points = new ArrayList<>();
        for (Star star : s.stars) {
            if (!star.fixed) {
                points.add(star.at);
            }
        }
        if (points.isEmpty()) {
            return;
        }
        s.stars.removeIf(star -> !star.fixed);
        tell(player, s);
        var mana = Mana.get(player);
        mana.set(mana.mana() + points.size());
        Mana.sync(player);
        broadcast(player, Cue.of(ERASE_CUE).at(player.position()).points(points));
        sound(player, player.position(), SoundEvents.AMETHYST_CLUSTER_BREAK, 2);
        for (Vec3 at : points) {
            for (LivingEntity e : Targeting.enemies(player, at, 2)) {
                hurt(player, e, 4 * favour(player), false);
            }
        }
    }

    private void draw(ServerPlayer player, State s) {
        List<Vec3> points = s.stars.stream().map(star -> star.at).toList();
        Figure figure = Figure.of(points.size());
        if (figure == null) {
            return;
        }
        List<Vec3> ring = Figure.ordered(points);
        boolean gold = Figure.even(points);
        float scale = (gold ? 1.3F : 1) * favour(player);
        s.stars.removeIf(star -> !star.fixed);
        tell(player, s);
        enact(player, s, figure, ring, scale, gold, false);
        if (now(player) < s.redrawUntil) {
            later(player, 20, owner -> enact(owner, s, figure,
                    ring.stream().map(p -> p.add(0, 3, 0)).toList(), scale * 0.6F, gold, true));
        }
    }

    private void enact(ServerPlayer player, State s, Figure figure, List<Vec3> ring, float scale, boolean gold,
                       boolean echo) {
        Vec3 middle = Figure.middle(ring);
        double spread = ring.stream().mapToDouble(p -> Targeting.flat(p, middle)).average().orElse(3);
        broadcast(player, Cue.of(DRAW_CUE).at(middle).points(ring).value(figure.ordinal() | (gold ? 8 : 0)
                | (echo ? 16 : 0)).yaw(player.getYRot()));
        sound(player, middle, SoundEvents.AMETHYST_BLOCK_RESONATE, 3);
        switch (figure) {
            case MERIDIAN -> later(player, 6, owner -> {
                sound(owner, middle, SoundEvents.BEACON_ACTIVATE, 2);
                Vec3 a = ring.get(0), b = ring.get(1), line = b.subtract(a);
                for (LivingEntity e : Targeting.enemies(owner, middle, a.distanceTo(b) / 2 + 2)) {
                    Vec3 at = e.getBoundingBox().getCenter();
                    double k = line.lengthSqr() < 1e-4 ? 0 : Math.clamp(at.subtract(a).dot(line) / line.lengthSqr(), 0, 1);
                    if (a.add(line.scale(k)).distanceTo(at) <= 1.2 + e.getBbWidth() / 2) {
                        hurt(owner, e, 20 * scale, false);
                        Residues.apply(e, Residue.BLAZE, owner, 20 * scale);
                    }
                }
            });
            case SNARE -> later(player, 6, owner -> {
                for (LivingEntity e : Targeting.enemies(owner, middle, spread + 4)) {
                    if (Figure.inside(ring, e.position())) {
                        hurt(owner, e, 15 * scale, false);
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 6, false, false));
                        e.setDeltaMovement(Vec3.ZERO);
                        e.hurtMarked = true;
                    }
                }
            });
            case AEGIS -> s.standing.add(new Standing(figure, ring, now(player) + AEGIS_TIME, scale));
            case CORONA -> s.standing.add(new Standing(figure, ring, now(player) + CORONA_TIME, scale));
            case NOVA -> later(player, 14, owner -> {
                sound(owner, middle, SoundEvents.GENERIC_EXPLODE.value(), 3);
                for (LivingEntity e : Targeting.enemies(owner, middle, Math.max(4, spread + 2))) {
                    hurt(owner, e, 50 * scale, false);
                }
            });
            case POUR -> {
                Vec3 way = Vec3.directionFromRotation(0, player.getYRot());
                later(player, 14, owner -> {
                    sound(owner, middle, SoundEvents.TRIDENT_RIPTIDE_3.value(), 3);
                    for (LivingEntity e : Targeting.enemies(owner, middle.add(way.scale(8)), 14)) {
                        Vec3 to = e.position().subtract(middle);
                        double ahead = to.x * way.x + to.z * way.z, side = Math.abs(to.x * way.z - to.z * way.x);
                        if (ahead > -spread && ahead < 16 && side < Math.max(4, spread) && Math.abs(to.y) < 6) {
                            hurt(owner, e, 70 * scale, false);
                            shove(e, way.x * 1.4, 0.5, way.z * 1.4);
                        }
                    }
                });
            }
        }
    }

    private void keep(ServerPlayer player, State s) {
        long now = now(player);
        s.standing.removeIf(standing -> now >= standing.until);
        for (Standing standing : s.standing) {
            Vec3 middle = Figure.middle(standing.ring);
            double spread = standing.ring.stream().mapToDouble(p -> Targeting.flat(p, middle)).max().orElse(3);
            if (standing.figure == Figure.AEGIS) {
                for (Projectile shot : player.level().getEntitiesOfClass(Projectile.class,
                        new AABB(middle, middle).inflate(spread + 2, 6, spread + 2), p -> p.getOwner() != player)) {
                    Vec3 motion = shot.getDeltaMovement();
                    if (motion.lengthSqr() > 0.04 && !Figure.inside(standing.ring, shot.position())
                            && Figure.inside(standing.ring, shot.position().add(motion.scale(1.5)))) {
                        shot.setDeltaMovement(motion.scale(-0.4));
                        shot.hurtMarked = true;
                        sound(player, shot.position(), SoundEvents.AMETHYST_CLUSTER_HIT, 1.5F);
                    }
                }
            } else if (now % 20 == 0) {
                double reach = Math.max(4, spread);
                for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class,
                        new AABB(middle, middle).inflate(reach, 4, reach),
                        e -> e.isAlive() && Targeting.flat(e.position(), middle) <= reach)) {
                    if (Targeting.isEnemy(player, e)) {
                        hurt(player, e, 10 * standing.scale, false);
                        Residues.apply(e, Residue.BLAZE, player, 10 * standing.scale);
                    } else if (e instanceof Player) {
                        e.heal(2);
                    }
                }
            }
        }
    }

    @Override
    protected void skill(ServerPlayer player, State s, Ability ability) {
        switch ((StarAbility) ability) {
            case NIGHT_CHART -> {
                if (tryCast(player, StarAbility.NIGHT_CHART)) {
                    s.chartUntil = now(player) + CHART_TIME;
                    broadcast(player, Cue.of(CHART_CUE).at(player.position()).duration(CHART_TIME));
                    sound(player, player.position(), SoundEvents.ENDER_EYE_DEATH, 2);
                }
            }
            case FIXED_POINT -> fixed(player, s);
            case REDRAW -> redraw(player, s);
            case CONSTELLATION -> constellation(player, s);
        }
    }

    private void fixed(ServerPlayer player, State s) {
        Star north = s.stars.stream().filter(star -> star.fixed).findFirst().orElse(null);
        if (north == null) {
            if (tryCast(player, StarAbility.FIXED_POINT)) {
                Targeting.Aim aim = pinAim(player);
                pin(player, s, aim.point(), aim.target(), true);
                sound(player, aim.point(), SoundEvents.BEACON_POWER_SELECT, 2);
            }
            return;
        }
        for (double up : new double[]{-0.9, 0.1, 1.1, 2.1}) {
            Vec3 there = north.at.add(0, up, 0);
            if (player.level().noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(there))) {
                Vec3 from = player.position();
                player.stopRiding();
                player.teleportTo(there.x, there.y, there.z);
                player.fallDistance = 0;
                s.stars.remove(north);
                tell(player, s);
                broadcast(player, Cue.of(STEP_CUE).at(from).points(there));
                sound(player, there, SoundEvents.ENDERMAN_TELEPORT, 1);
                return;
            }
        }
        player.displayClientMessage(Component.translatable("message.atherium.stars.no_room"), true);
    }

    private void redraw(ServerPlayer player, State s) {
        if (!tryCast(player, StarAbility.REDRAW)) {
            return;
        }
        long end = now(player) + REDRAW_TIME;
        s.redrawUntil = end;
        broadcast(player, Cue.of(REDRAW_CUE).at(player.position()).duration(REDRAW_TIME));
        sound(player, player.position(), SoundEvents.BEACON_ACTIVATE, 2);
        later(player, REDRAW_TIME, owner -> {
            if (s.redrawUntil == end) {
                broadcast(owner, Cue.of(FLARE_CUE).at(owner.position()));
                sound(owner, owner.position(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 3);
                for (LivingEntity e : Targeting.enemies(owner, owner.position().add(0, 1, 0), 16)) {
                    hurt(owner, e, 10, false);
                }
            }
        });
    }

    private void constellation(ServerPlayer player, State s) {
        int n = (int) s.stars.stream().filter(star -> !star.fixed).count();
        if (n < 3) {
            player.displayClientMessage(Component.translatable("message.atherium.stars.need_three"), true);
            return;
        }
        if (!tryCast(player, StarAbility.CONSTELLATION)) {
            return;
        }
        s.stars.removeIf(star -> !star.fixed);
        tell(player, s);
        int kind = n <= 4 ? 0 : n <= 6 ? 1 : 2;
        Vec3 centre = player.position();
        s.busyUntil = now(player) + CUTSCENE;
        film(player, 32, CUTSCENE, Cue.of(CONSTELLATION_CUE).at(centre).value(kind).yaw(player.getYRot()));
        sound(player, centre, SoundEvents.END_PORTAL_SPAWN, 1);
        float scale = favour(player);
        if (kind == 0) {
            later(player, CUTSCENE - 8, owner -> strongest(owner, centre).ifPresent(prey -> {
                broadcast(owner, Cue.of(STRIKE_CUE).at(prey.position()).value(0));
                later(owner, 8, o -> hurt(o, prey, 140 * scale, false));
            }));
        } else if (kind == 1) {
            for (int pan = 0; pan < 2; pan++) {
                int which = pan;
                later(player, CUTSCENE - 8 + pan * 16, owner -> {
                    var enemies = Targeting.enemies(owner, centre.add(0, 1, 0), 24);
                    Vec3 at = enemies.isEmpty() ? centre.add(Vec3.directionFromRotation(0, owner.getYRot()).scale(8))
                            : enemies.get(which == 0 ? 0 : enemies.size() - 1).position();
                    broadcast(owner, Cue.of(STRIKE_CUE).at(at).value(1));
                    later(owner, 8, o -> {
                        for (LivingEntity e : Targeting.enemies(o, at.add(0, 1, 0), 8)) {
                            hurt(o, e, 50 * scale, false);
                        }
                    });
                });
            }
        } else {
            later(player, CUTSCENE - 8, owner -> {
                broadcast(owner, Cue.of(STRIKE_CUE).at(centre).value(2));
                later(owner, 12, o -> {
                    for (LivingEntity e : Targeting.enemies(o, centre.add(0, 1, 0), 20)) {
                        hurt(o, e, 90 * scale, false);
                    }
                });
            });
        }
    }

    @Override
    protected void lingering(ServerPlayer player, State s) {
        long now = now(player);
        boolean charted = now < s.chartUntil;
        boolean changed = false;
        for (var it = s.stars.iterator(); it.hasNext(); ) {
            Star star = it.next();
            if (star.in != null) {
                var in = player.serverLevel().getEntity(star.in);
                if (in instanceof LivingEntity host && host.isAlive()) {
                    star.at = host.getBoundingBox().getCenter();
                } else {
                    star.in = null;
                    changed = true;
                }
            } else if (charted && !star.fixed) {
                var near = Targeting.enemies(player, star.at, 8);
                if (!near.isEmpty()) {
                    Vec3 to = near.getFirst().getBoundingBox().getCenter().subtract(star.at);
                    if (to.length() > 0.3) {
                        star.at = star.at.add(to.normalize().scale(0.15));
                        changed = true;
                    } else {
                        star.in = near.getFirst().getUUID();
                        changed = true;
                    }
                }
            }
            if (charted && !star.fixed) {
                star.until++;
            }
            if (now >= star.until) {
                it.remove();
                changed = true;
            }
        }
        if (now % 20 == 0) {
            link(player, s);
        }
        keep(player, s);
        if (now < s.orbitUntil) {
            orbit(player, s);
        }
        if (changed && now % 2 == 0 || now % 20 == 10 && !s.stars.isEmpty()) {
            tell(player, s);
        }
    }

    private void link(ServerPlayer player, State s) {
        List<LivingEntity> marked = new ArrayList<>();
        for (Star star : s.stars) {
            if (star.in != null && player.serverLevel().getEntity(star.in) instanceof LivingEntity e && e.isAlive()
                    && !marked.contains(e)) {
                marked.add(e);
            }
        }
        if (marked.size() >= 2) {
            marked.forEach(e -> hurt(player, e, 3, false));
        }
    }

    private void orbit(ServerPlayer player, State s) {
        long now = now(player);
        for (int i = 0; i < 5; i++) {
            double a = now * 0.3 + i * Math.PI * 2 / 5;
            Vec3 at = player.position().add(Math.cos(a) * 3.5, 1, Math.sin(a) * 3.5);
            for (LivingEntity e : Targeting.enemies(player, at, 1)) {
                Long last = s.orbited.get(e.getUUID());
                if (last == null || now - last >= 10) {
                    s.orbited.put(e.getUUID(), now);
                    hurt(player, e, 6 * favour(player), false);
                }
            }
        }
    }

    @Override
    protected int[] numbers(ServerPlayer player, State s) {
        long now = now(player);
        int loose = (int) s.stars.stream().filter(star -> !star.fixed).count();
        return new int[]{loose, most(player), (int) Math.max(0, s.chartUntil - now),
                (int) Math.max(0, s.redrawUntil - now), s.stars.size() > loose ? 1 : 0};
    }

    private void clearAway(ServerPlayer player, State s) {
        s.stars.clear();
        s.standing.clear();
        s.orbitUntil = s.chartUntil = s.redrawUntil = 0;
        broadcast(player, stars(player, s));
    }

    @Override
    protected void closing(ServerPlayer player, State s) {
        List<Vec3> points = s.stars.stream().map(star -> star.at).toList();
        clearAway(player, s);
        if (!points.isEmpty()) {
            broadcast(player, Cue.of(ERASE_CUE).at(player.position()).points(points).value(1));
            sound(player, player.position(), SoundEvents.AMETHYST_CLUSTER_BREAK, 2);
            for (Vec3 at : points) {
                for (LivingEntity e : Targeting.enemies(player, at, 2)) {
                    hurt(player, e, 5, false);
                }
            }
        }
    }

    @Override
    protected void lost(ServerPlayer player, State s) {
        clearAway(player, s);
    }

    @Override
    protected void showMore(ServerPlayer viewer, ServerPlayer owner, State s) {
        send(viewer, owner, stars(owner, s));
    }

    static final class Star {
        final int id;
        Vec3 at;
        UUID in;
        long until;
        boolean fixed;

        Star(int id, Vec3 at) {
            this.id = id;
            this.at = at;
        }
    }

    private record Standing(Figure figure, List<Vec3> ring, long until, float scale) {
    }

    public static final class State extends FormKit.Form {
        final List<Star> stars = new ArrayList<>();
        final List<Standing> standing = new ArrayList<>();
        final Map<UUID, Long> orbited = new HashMap<>();
        int nextId;
        long chartUntil, redrawUntil, orbitUntil;
    }
}
