package dev.amberkoukuro.mc.atherium.neo1_21_1.glass;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModEntities;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Crits;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residues;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Servants;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@EventBusSubscriber(modid = Atherium.MODID)
public final class HallOfGlass extends FormKit<HallOfGlass.State> {
    public static final HallOfGlass KIT = new HallOfGlass();

    public static final String SHARD_CUE = "shard", FAN_CUE = "fan", PANE_CUE = "pane", UNPANE_CUE = "unpane",
            BURST_CUE = "burst", GUARD_CUE = "guard", PARRY_CUE = "parry", SWAP_CUE = "swap", COUNT_CUE = "count",
            HIDE_CUE = "hide", SHOW_CUE = "shown", SHATTERPOINT_CUE = "shatterpoint", CRACK_CUE = "crack",
            BREAK_CUE = "break", LOOKS_CUE = "looks", JUMP_CUE = "jump", SHATTER_CUE = "shatter";
    public static final ResourceKey<DamageType> DAMAGE = SpellDamage.type("glass"),
            RETURNED = SpellDamage.type("glass_return");
    public static final int JUMP = OWN;
    public static final int REFLECTIONS = 7, PERFECT = 4, WARD_PERFECT = 6, NORMAL = 12, FUMBLE = 30, REGUARD = 10,
            HIDDEN = 60, COPY_LIFE = 160, PANE_LIFE = 400, PANES = 3, CUTSCENE = 60, SHATTER_TIME = 120,
            LOOKS_LIFE = 300;
    public static final double RANGE = 24, SWAP_RANGE = 16, SHATTER_RADIUS = 18;
    public static final String HEAVY = "atherium:heavyAt";
    private static final String LOOKS = "atherium:looksBack", WEAKER = "atherium:reflection";

    private HallOfGlass() {
        super("glass");
    }

    private static Step step(GlassMove move, int next) {
        return new Step(move, next);
    }

    public static int reflections(ServerPlayer player) {
        State s = KIT.form(player);
        return s == null ? 0 : s.reflections;
    }

    public static void countered(ServerPlayer player) {
        State s = KIT.form(player);
        if (s != null && s.taken) {
            KIT.gain(player, s, 1);
        }
    }

    private static boolean parryable(ServerPlayer player, DamageSource source) {
        return source.getDirectEntity() != null && source.getEntity() != player && source.getDirectEntity() != player
                && !source.is(DamageTypeTags.IS_EXPLOSION) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && !source.is(RETURNED);
    }

    private static boolean tooHeavy(ServerPlayer player, DamageSource source) {
        return source.getEntity() != null && Stasis.Field.tooGreat(source.getEntity())
                && player.getPersistentData().getLong(HEAVY) == now(player);
    }

    private static Vec3 middle(Entity e) {
        return e.getBoundingBox().getCenter();
    }

    private static void face(MirrorImage copy, Vec3 at) {
        Vec3 to = at.subtract(copy.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        copy.setYRot(yaw);
        copy.setYHeadRot(yaw);
        copy.setYBodyRot(yaw);
        copy.setXRot((float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())));
        copy.swing(InteractionHand.MAIN_HAND);
    }

    private static Pane crossed(State s, Vec3 a, Vec3 b) {
        Vec3 line = b.subtract(a);
        double length = line.lengthSqr();
        Pane best = null;
        double first = 2;
        for (Pane pane : s.panes) {
            double k = length < 1e-4 ? 0 : Math.clamp(pane.centre().subtract(a).dot(line) / length, 0, 1);
            if (k < first && a.add(line.scale(k)).distanceTo(pane.centre()) < 1.3) {
                first = k;
                best = pane;
            }
        }
        return best;
    }

    private static boolean room(ServerPlayer player, Vec3 at) {
        return player.level().noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(at));
    }

    private static double ahead(ServerPlayer player, Vec3 at) {
        return at.subtract(player.getEyePosition()).normalize().dot(player.getLookAngle());
    }

    @SubscribeEvent
    static void choose(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player) {
            State s = KIT.form(player);
            if (s != null && s.hidden) {
                event.setCanceled(true);
            } else if (s != null && !s.copies.isEmpty()) {
                event.setNewAboutToBeSetTarget(KIT.pick(player, s));
            }
        }
    }

    private static EntityType<? extends Mob> likeness(LivingEntity original) {
        EntityType<?> type = original.getType();
        boolean plain = original instanceof Mob && !Stasis.Field.tooGreat(original)
                && BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals("minecraft")
                && type != EntityType.WARDEN && type != EntityType.WITHER && type != EntityType.ENDER_DRAGON
                && type != EntityType.ELDER_GUARDIAN && type != EntityType.RAVAGER && type != EntityType.CREEPER
                && type != EntityType.ENDERMAN && type != EntityType.SLIME && type != EntityType.MAGMA_CUBE
                && original.getBbWidth() < 1.5F;
        @SuppressWarnings("unchecked")
        EntityType<? extends Mob> like = plain ? (EntityType<? extends Mob>) type : EntityType.WITHER_SKELETON;
        return like;
    }

    @SubscribeEvent
    static void faint(LivingIncomingDamageEvent event) {
        Entity by = event.getSource().getEntity();
        if (by != null && by.getPersistentData().getBoolean(WEAKER)) {
            event.setAmount(event.getAmount() * 0.5F);
        }
    }

    @SubscribeEvent
    static void felt(LivingDamageEvent.Post event) {
        LivingEntity hurt = event.getEntity();
        if (event.getNewDamage() <= 0 || !(hurt.level() instanceof ServerLevel level)) {
            return;
        }
        if (hurt instanceof ServerPlayer player) {
            State s = KIT.form(player);
            if (s != null && s.taken && s.blockedAt != now(player) && event.getSource().getEntity() != null) {
                KIT.gain(player, s, -1);
            }
        } else if (hurt.getPersistentData().hasUUID(LOOKS)
                && level.getEntity(hurt.getPersistentData().getUUID(LOOKS)) instanceof LivingEntity original
                && original.isAlive()) {
            float share = event.getNewDamage() * 0.3F;
            level.getServer().tell(new TickTask(level.getServer().getTickCount(),
                    () -> original.hurt(level.damageSources().magic(), share)));
        }
    }

    @Override
    public List<GlassAbility> abilities() {
        return List.of(GlassAbility.values());
    }

    @Override
    protected ResourceKey<DamageType> damageType() {
        return DAMAGE;
    }

    @Override
    protected Config.Tuning tuning() {
        return Config.GLASS;
    }

    @Override
    protected State newForm() {
        return new State();
    }

    @Override
    public boolean isItem(ItemStack stack) {
        return stack.is(ModItems.stack("hall_of_glass").getItem());
    }

    @Override
    public Step next(int state, Press press) {
        boolean tap = press == Press.TAP;
        return switch (state) {
            case 1 -> tap ? step(GlassMove.SWAP, 2) : step(GlassMove.FALSE_PANE, 0);
            case 2 -> tap ? step(GlassMove.SPLINTER_FAN, 0) : step(GlassMove.REFLECT, 3);
            case 3 -> tap ? step(GlassMove.BROKEN_IMAGE, 0) : step(GlassMove.REFLECT, 3);
            default -> tap ? step(GlassMove.SHARD, 1) : step(GlassMove.REFLECT, 3);
        };
    }

    private void gain(ServerPlayer player, State s, int amount) {
        int before = s.reflections;
        s.reflections = Math.max(0, Math.min(REFLECTIONS, s.reflections + amount));
        if (s.reflections != before) {
            broadcast(player, Cue.of(COUNT_CUE).value(s.reflections));
            hud(player, s);
        }
    }

    @Override
    protected void buttonDown(ServerPlayer player, State s) {
        long now = now(player);
        if (s.hidden || now < s.guardLocked) {
            return;
        }
        s.guarding = true;
        s.paidGuard = false;
        s.guardSince = now;
        s.weakGuard = now - s.guardEnded < REGUARD;
        broadcast(player, Cue.of(GUARD_CUE).value(1));
    }

    @Override
    protected void buttonUp(ServerPlayer player, State s) {
        if (s.guarding) {
            s.guarding = false;
            s.guardEnded = now(player);
            broadcast(player, Cue.of(GUARD_CUE).value(0));
        }
    }

    @Override
    public void incomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        State s = form(player);
        if (s == null || !s.taken) {
            return;
        }
        if (s.hidden) {
            if (!event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                event.setCanceled(true);
            }
            return;
        }
        if (!s.guarding || !parryable(player, event.getSource())) {
            return;
        }
        long now = now(player), age = now - s.guardSince;
        boolean glass = now < s.shatterUntil;
        int window = player.getOffhandItem().is(ModItems.stack("mirror_ward").getItem()) ? WARD_PERFECT : PERFECT;
        boolean perfect = glass || age <= window && !s.weakGuard;
        if (!perfect && age > NORMAL) {
            s.guarding = false;
            s.guardEnded = now;
            s.guardLocked = now + FUMBLE;
            broadcast(player, Cue.of(GUARD_CUE).value(0));
            return;
        }
        if (!s.paidGuard) {
            if (!spend(player, 4)) {
                return;
            }
            s.paidGuard = true;
        }
        float amount = event.getAmount();
        boolean heavy = tooHeavy(player, event.getSource());
        if (heavy) {
            if (perfect) {
                event.setAmount(amount * 0.5F);
            } else {
                return;
            }
        } else if (perfect) {
            event.setCanceled(true);
        } else {
            event.setAmount(amount * 0.3F);
        }
        s.blockedAt = now;
        gain(player, s, perfect ? 3 : 1);
        broadcast(player, Cue.of(PARRY_CUE).value(perfect ? 1 : 0)
                .at(player.getEyePosition().add(player.getLookAngle())));
        sound(player, player.position(), perfect ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.GLASS_HIT,
                perfect ? 2 : 1);
        if (heavy) {
            return;
        }
        Entity shot = event.getSource().getDirectEntity();
        if (shot instanceof Projectile) {
            shot.discard();
        }
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != player) {
            float back = amount * (perfect ? 2 : 0.75F);
            if (Stasis.Field.tooGreat(attacker)) {
                back = Math.min(back, attacker.getMaxHealth() * 0.15F);
            }
            float sent = back;
            later(player, 2, owner -> {
                if (attacker.isAlive() && attacker.level() == owner.level()) {
                    SpellDamage.hurt(owner, attacker, RETURNED, sent, false);
                    broadcast(owner, Cue.of(SHARD_CUE).at(owner.getEyePosition())
                            .points(owner.getEyePosition(), middle(attacker)).value(perfect ? 2 : 1));
                }
            });
        }
    }

    @Override
    protected boolean pressed(ServerPlayer player, State s, Press press) {
        if (s.hidden) {
            if (press == Press.TAP) {
                emerge(player, s);
            }
            return true;
        }
        return false;
    }

    @Override
    protected boolean pay(ServerPlayer player, State s, Move move) {
        int need = move == GlassMove.FALSE_PANE ? 1 : move == GlassMove.BROKEN_IMAGE ? 2 : 0;
        if (s.reflections < need && !player.isCreative()) {
            player.displayClientMessage(Component.translatable("message.atherium.glass.need", need), true);
            return false;
        }
        return super.pay(player, s, move);
    }

    @Override
    protected void perform(ServerPlayer player, State s, Move move) {
        if (move == GlassMove.REFLECT) {
            return;
        }
        s.edge = s.ambush ? 1 + (float) player.getAttributeValue(Crits.DAMAGE) : 1;
        s.ambush = false;
        Targeting.Aim aim = Targeting.aim(player, RANGE);
        switch ((GlassMove) move) {
            case SHARD -> {
                shard(player, s, player.getEyePosition(), aim, s.edge, true);
                for (MirrorImage copy : copies(player, s)) {
                    face(copy, aim.point());
                    shard(player, s, copy.getEyePosition(), aim, 0.25F * s.edge, false);
                }
            }
            case SPLINTER_FAN -> {
                fan(player, player.getEyePosition(), player.getYRot(), s.edge);
                for (MirrorImage copy : copies(player, s)) {
                    face(copy, aim.point());
                    fan(player, copy.getEyePosition(), copy.getYRot(), 0.25F * s.edge);
                }
            }
            case SWAP -> swap(player, s);
            case FALSE_PANE -> pane(player, s);
            case BROKEN_IMAGE -> {
                gain(player, s, -2);
                Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(3));
                burst(player, at, s.edge, true);
                for (MirrorImage copy : copies(player, s)) {
                    face(copy, at);
                    burst(player, copy.getEyePosition().add(copy.getLookAngle().scale(3)), 0.25F * s.edge, false);
                }
            }
            case REFLECT -> {
            }
        }
    }

    private LivingEntity nearest(ServerPlayer player, Vec3 from, double radius, List<LivingEntity> not) {
        for (LivingEntity e : Targeting.enemies(player, from, radius)) {
            if (!not.contains(e)) {
                return e;
            }
        }
        return null;
    }

    private void shard(ServerPlayer player, State s, Vec3 from, Targeting.Aim aim, float scale, boolean counts) {
        boolean endless = now(player) < s.shatterUntil;
        int most = endless ? 12 : 3;
        List<Vec3> path = new ArrayList<>();
        path.add(from);
        List<LivingEntity> struck = new ArrayList<>();
        List<Integer> bounce = new ArrayList<>();
        int bounces = 0;
        LivingEntity next = aim.target();
        Pane pane = crossed(s, from, aim.point());
        if (pane != null) {
            path.add(pane.centre());
            bounces++;
            next = nearest(player, pane.centre(), 14, List.of());
        } else if (next == null) {
            next = nearest(player, aim.point(), 3, List.of());
        }
        while (next != null && struck.size() < most) {
            path.add(middle(next));
            struck.add(next);
            bounce.add(bounces++);
            LivingEntity last = next;
            next = nearest(player, middle(last), 8, struck);
            if (next == null && endless) {
                next = nearest(player, middle(last), 8, List.of(last));
            }
            if (next == null && struck.size() < most) {
                for (Pane other : s.panes) {
                    if (other.centre().distanceTo(middle(last)) < 8 && !path.get(path.size() - 2).equals(other.centre())) {
                        path.add(other.centre());
                        bounces++;
                        next = nearest(player, other.centre(), 14, struck);
                        break;
                    }
                }
            }
        }
        if (struck.isEmpty()) {
            path.add(aim.point());
        }
        broadcast(player, Cue.of(SHARD_CUE).at(from).points(path));
        sound(player, from, SoundEvents.AMETHYST_CLUSTER_HIT, 1.5F);
        for (int i = 0; i < struck.size(); i++) {
            LivingEntity target = struck.get(i);
            int far = bounce.get(i);
            later(player, 1 + i * 2, owner -> {
                if (!target.isAlive() || target.level() != owner.level()) {
                    return;
                }
                float more = Residues.stacks(target, Residue.CURRENT) > 0 ? 1 + 0.1F * far : 1;
                if (hurt(owner, target, 10 * scale * more, false) && counts && ++s.shardHits % 3 == 0) {
                    gain(owner, s, 1);
                }
            });
        }
    }

    private void fan(ServerPlayer player, Vec3 from, float yaw, float scale) {
        List<Vec3> ends = new ArrayList<>();
        for (int i = -2; i <= 2; i++) {
            ends.add(from.add(Vec3.directionFromRotation(0, yaw + i * 15).scale(10)));
        }
        broadcast(player, Cue.of(FAN_CUE).at(from).points(ends));
        sound(player, from, SoundEvents.GLASS_BREAK, 0.8F);
        later(player, 6, owner -> {
            for (Vec3 end : ends) {
                for (LivingEntity e : Targeting.enemies(owner, from.lerp(end, 0.5), 7)) {
                    if (e.getBoundingBox().inflate(0.5).clip(from.add(0, -0.4, 0), end.add(0, -0.4, 0)).isPresent()
                            || e.getBoundingBox().inflate(0.5).clip(from, end).isPresent()) {
                        hurt(owner, e, 5 * scale, false);
                    }
                }
            }
        });
    }

    private void burst(ServerPlayer player, Vec3 at, float scale, boolean bleeds) {
        broadcast(player, Cue.of(BURST_CUE).at(at));
        sound(player, at, SoundEvents.GLASS_BREAK, 2);
        later(player, 4, owner -> {
            for (LivingEntity e : Targeting.enemies(owner, at, 4)) {
                float chilled = Residues.stacks(e, Residue.FREEZE) > 0 ? 1.5F : 1;
                hurt(owner, e, 25 * scale * chilled, false);
                if (bleeds) {
                    for (int i = 1; i <= 5; i++) {
                        later(owner, i * 10, o -> {
                            if (e.isAlive() && e.level() == o.level()) {
                                hurt(o, e, 1.5F * scale, false);
                            }
                        });
                    }
                }
            }
        });
    }

    private void swap(ServerPlayer player, State s) {
        MirrorImage copy = null;
        Pane pane = null;
        double best = Math.cos(Math.toRadians(30));
        for (MirrorImage image : copies(player, s)) {
            double dot = ahead(player, middle(image));
            if (dot > best && image.distanceTo(player) <= SWAP_RANGE) {
                best = dot;
                copy = image;
            }
        }
        for (Pane p : s.panes) {
            double dot = ahead(player, p.centre());
            if (dot > best && p.at().distanceTo(player.position()) <= SWAP_RANGE) {
                best = dot;
                pane = p;
                copy = null;
            }
        }
        Vec3 from = player.position(), to = copy != null ? copy.position() : pane != null ? pane.at() : null;
        if (to == null) {
            Vec3 aim = Targeting.lookGround(player, 8);
            to = from.distanceTo(aim) > 8 ? from.add(aim.subtract(from).normalize().scale(8)) : aim;
        }
        if (!room(player, to)) {
            to = to.add(0, 1, 0);
        }
        if (!room(player, to)) {
            player.displayClientMessage(Component.translatable("message.atherium.glass.no_room"), true);
            return;
        }
        player.stopRiding();
        player.teleportTo(to.x, to.y, to.z);
        player.fallDistance = 0;
        if (copy != null) {
            copy.teleportTo(from.x, from.y, from.z);
        } else if (pane != null) {
            removePane(player, s, pane);
            addPane(player, s, from, pane.yaw(), (int) (pane.until() - now(player)));
        }
        broadcast(player, Cue.of(SWAP_CUE).at(from).points(to));
        sound(player, to, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.5F);
        float edge = s.edge;
        Vec3 there = to;
        later(player, 2, owner -> {
            for (Vec3 end : new Vec3[]{from, there}) {
                for (LivingEntity e : Targeting.enemies(owner, end.add(0, 1, 0), 2.5)) {
                    hurt(owner, e, 8 * edge, false);
                }
            }
        });
    }

    private void addPane(ServerPlayer player, State s, Vec3 at, float yaw, int ticks) {
        while (s.panes.size() >= PANES) {
            removePane(player, s, s.panes.getFirst());
        }
        Pane pane = new Pane(at, yaw, now(player) + ticks, ++s.paneNumber);
        s.panes.add(pane);
        broadcast(player, Cue.of(PANE_CUE).at(at).yaw(yaw).value(pane.number()).duration(ticks));
    }

    private void removePane(ServerPlayer player, State s, Pane pane) {
        s.panes.remove(pane);
        broadcast(player, Cue.of(UNPANE_CUE).at(pane.at()).value(pane.number()));
    }

    private void pane(ServerPlayer player, State s) {
        gain(player, s, -1);
        Vec3 at = Targeting.lookGround(player, 16);
        addPane(player, s, at, player.getYRot() + 180, PANE_LIFE);
        sound(player, at, SoundEvents.AMETHYST_BLOCK_PLACE, 2);
        float edge = s.edge;
        later(player, 3, owner -> {
            for (LivingEntity e : Targeting.enemies(owner, at.add(0, 1, 0), 2)) {
                hurt(owner, e, 15 * edge, false);
            }
        });
    }

    private void deflect(ServerPlayer player, State s) {
        for (Pane pane : s.panes) {
            for (Projectile shot : player.level().getEntitiesOfClass(Projectile.class,
                    new AABB(pane.centre(), pane.centre()).inflate(1.6), p -> p.getOwner() != player)) {
                if (shot.getDeltaMovement().lengthSqr() > 0.04
                        && shot.getDeltaMovement().dot(pane.centre().subtract(shot.position())) > 0) {
                    shot.setDeltaMovement(shot.getDeltaMovement().scale(-0.8));
                    shot.setOwner(player);
                    shot.hurtMarked = true;
                    sound(player, pane.centre(), SoundEvents.GLASS_HIT, 1.5F);
                }
            }
        }
    }

    private List<MirrorImage> copies(ServerPlayer player, State s) {
        List<MirrorImage> found = new ArrayList<>();
        for (UUID id : s.copies) {
            if (player.serverLevel().getEntity(id) instanceof MirrorImage image && image.isAlive()) {
                found.add(image);
            }
        }
        return found;
    }

    void shattered(MirrorImage image) {
        if (image.owner() != null && image.level() instanceof ServerLevel level
                && level.getServer().getPlayerList().getPlayer(image.owner()) instanceof ServerPlayer owner
                && owner.level() == level) {
            Vec3 at = middle(image);
            image.breakApart();
            later(owner, 1, o -> {
                for (LivingEntity e : Targeting.enemies(o, at, 2.5)) {
                    hurt(o, e, 10, false);
                }
            });
        } else {
            image.breakApart();
        }
    }

    private void seven(ServerPlayer player, State s) {
        if (s.reflections < 2) {
            player.displayClientMessage(Component.translatable("message.atherium.glass.need", 2), true);
            return;
        }
        if (!tryCast(player, GlassAbility.SEVEN_OF_ME)) {
            return;
        }
        int count = s.reflections;
        gain(player, s, -count);
        ServerLevel level = player.serverLevel();
        for (int i = 0; i < count; i++) {
            double a = Math.toRadians(player.getYRot()) + Math.PI * 2 * (i + 0.5) / count;
            Vec3 at = player.position().add(Math.cos(a) * 2.5, 0, Math.sin(a) * 2.5);
            if (!room(player, at)) {
                at = room(player, at.add(0, 1, 0)) ? at.add(0, 1, 0) : player.position();
            }
            MirrorImage image = ModEntities.MIRROR_IMAGE.get().create(level);
            image.moveTo(at.x, at.y, at.z, player.getYRot(), 0);
            image.dress(player, COPY_LIFE);
            level.addFreshEntity(image);
            s.copies.add(image.getUUID());
        }
        sound(player, player.position(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, 2);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(20),
                m -> m.getTarget() == player)) {
            mob.setTarget(pick(player, s));
        }
    }

    private LivingEntity pick(ServerPlayer player, State s) {
        List<MirrorImage> images = copies(player, s);
        int i = player.getRandom().nextInt(images.size() + 1);
        return i < images.size() ? images.get(i) : player;
    }

    @Override
    protected void skill(ServerPlayer player, State s, Ability ability) {
        if (s.hidden) {
            if (ability == GlassAbility.WRONG_SIDE) {
                emerge(player, s);
            }
            return;
        }
        switch ((GlassAbility) ability) {
            case SEVEN_OF_ME -> seven(player, s);
            case WRONG_SIDE -> step(player, s);
            case LOOKS_BACK -> looks(player, s);
            case SHATTERPOINT -> shatterpoint(player, s);
        }
    }

    private void step(ServerPlayer player, State s) {
        if (!tryCast(player, GlassAbility.WRONG_SIDE)) {
            return;
        }
        s.hidden = true;
        s.guarding = false;
        s.hiddenUntil = now(player) + HIDDEN;
        s.entry = player.position();
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, HIDDEN, 0, false, false, true));
        for (Mob mob : player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32),
                m -> m.getTarget() == player)) {
            mob.setTarget(null);
        }
        broadcast(player, Cue.of(HIDE_CUE).at(player.position()).duration(HIDDEN));
        sound(player, player.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 2);
    }

    private void emerge(ServerPlayer player, State s) {
        if (!s.hidden) {
            return;
        }
        s.hidden = false;
        s.ambush = true;
        Vec3 out = s.entry;
        double best = Math.cos(Math.toRadians(35));
        for (Pane pane : s.panes) {
            double dot = ahead(player, pane.centre());
            if (dot > best && room(player, pane.at())) {
                best = dot;
                out = pane.at();
            }
        }
        if (out != null && player.position().distanceTo(out) > 0.5) {
            player.teleportTo(out.x, out.y, out.z);
        }
        player.fallDistance = 0;
        player.removeEffect(MobEffects.INVISIBILITY);
        broadcast(player, Cue.of(SHOW_CUE).at(player.position()));
        sound(player, player.position(), SoundEvents.GLASS_BREAK, 1.5F);
    }

    private void shatterpoint(ServerPlayer player, State s) {
        if (!tryCast(player, GlassAbility.SHATTERPOINT)) {
            return;
        }
        long now = now(player);
        s.shatterCentre = player.position();
        s.shatterUntil = now + CUTSCENE + SHATTER_TIME;
        s.busyUntil = now + CUTSCENE;
        film(player, 32, CUTSCENE, Cue.of(SHATTERPOINT_CUE).at(player.position()).yaw(player.getYRot()));
        sound(player, player.position(), SoundEvents.BEACON_POWER_SELECT, 2);
        long end = s.shatterUntil;
        later(player, CUTSCENE + SHATTER_TIME - 20, owner -> {
            if (s.shatterUntil == end) {
                broadcast(owner, Cue.of(CRACK_CUE).at(s.shatterCentre));
                sound(owner, owner.position(), SoundEvents.GLASS_HIT, 3);
            }
        });
        later(player, CUTSCENE + SHATTER_TIME, owner -> {
            if (s.shatterUntil != end) {
                return;
            }
            broadcast(owner, Cue.of(BREAK_CUE).at(s.shatterCentre));
            sound(owner, owner.position(), SoundEvents.GLASS_BREAK, 4);
            sound(owner, owner.position(), SoundEvents.GENERIC_EXPLODE.value(), 2);
            float damage = 80 + 10 * s.reflections;
            for (LivingEntity e : Targeting.enemies(owner, s.shatterCentre.add(0, 1, 0), SHATTER_RADIUS)) {
                hurt(owner, e, damage, false);
            }
        });
    }

    private void looks(ServerPlayer player, State s) {
        if (s.reflections < 5 && !player.isCreative()) {
            player.displayClientMessage(Component.translatable("message.atherium.glass.need", 5), true);
            return;
        }
        LivingEntity original = Targeting.enemies(player, player.position().add(0, 1, 0), RANGE).stream()
                .filter(e -> !(e instanceof Player)).max(Comparator.comparingDouble(LivingEntity::getMaxHealth))
                .orElse(null);
        if (original == null) {
            player.displayClientMessage(Component.translatable("message.atherium.glass.no_face"), true);
            return;
        }
        if (!tryCast(player, GlassAbility.LOOKS_BACK)) {
            return;
        }
        Mob image = Servants.raise(player, likeness(original), LOOKS_LIFE);
        if (image == null) {
            return;
        }
        gain(player, s, -5);
        Vec3 at = original.position().add(player.position().subtract(original.position()).normalize().scale(1.5));
        image.moveTo(at.x, original.getY(), at.z, original.getYRot() + 180, 0);
        image.getPersistentData().putUUID(LOOKS, original.getUUID());
        image.getPersistentData().putBoolean(WEAKER, true);
        image.setTarget(original);
        image.addEffect(new MobEffectInstance(MobEffects.GLOWING, LOOKS_LIFE, 0, false, false));
        s.looking = image.getUUID();
        s.looksUntil = now(player) + LOOKS_LIFE;
        broadcast(player, Cue.of(LOOKS_CUE).at(image.position()).entities(image.getId(), original.getId())
                .duration(LOOKS_LIFE));
        sound(player, at, SoundEvents.ILLUSIONER_CAST_SPELL, 2);
    }

    @Override
    protected void other(ServerPlayer player, State s, int button) {
        if (button == JUMP && !player.onGround()) {
            player.fallDistance = 0;
            broadcast(player, Cue.of(JUMP_CUE).at(player.position()));
            sound(player, player.position(), SoundEvents.AMETHYST_CLUSTER_STEP, 2);
        }
    }

    @Override
    protected void lingering(ServerPlayer player, State s) {
        long now = now(player);
        if (s.hidden && now >= s.hiddenUntil) {
            emerge(player, s);
        }
        if (!s.panes.isEmpty()) {
            for (Pane pane : List.copyOf(s.panes)) {
                if (now >= pane.until()) {
                    removePane(player, s, pane);
                }
            }
            deflect(player, s);
        }
        if (!s.copies.isEmpty() && now % 10 == 0) {
            s.copies.removeIf(id -> !(player.serverLevel().getEntity(id) instanceof MirrorImage image
                    && image.isAlive()));
        }
    }

    @Override
    protected int[] numbers(ServerPlayer player, State s) {
        long now = now(player);
        return new int[]{s.reflections, (int) Math.max(0, s.hiddenUntil - now) * (s.hidden ? 1 : 0),
                (int) Math.max(0, s.shatterUntil - now), (int) Math.max(0, s.guardLocked - now)};
    }

    private void clearAway(ServerPlayer player, State s) {
        for (Pane pane : List.copyOf(s.panes)) {
            removePane(player, s, pane);
        }
        copies(player, s).forEach(MirrorImage::breakApart);
        s.copies.clear();
        if (s.hidden) {
            s.hidden = false;
            player.removeEffect(MobEffects.INVISIBILITY);
            broadcast(player, Cue.of(SHOW_CUE).at(player.position()));
        }
        s.guarding = false;
        s.shatterUntil = 0;
        s.ambush = false;
    }

    @Override
    protected void closing(ServerPlayer player, State s) {
        int panes = s.reflections + s.panes.size();
        clearAway(player, s);
        if (panes > 0) {
            broadcast(player, Cue.of(SHATTER_CUE).at(player.position()).value(panes));
            sound(player, player.position(), SoundEvents.GLASS_BREAK, 2);
            for (LivingEntity e : Targeting.enemies(player, player.position().add(0, 1, 0), 6)) {
                hurt(player, e, 5 * panes, false);
            }
        }
        s.reflections = 0;
        broadcast(player, Cue.of(COUNT_CUE).value(0));
    }

    @Override
    protected void lost(ServerPlayer player, State s) {
        clearAway(player, s);
        s.reflections = 0;
    }

    @Override
    protected void showMore(ServerPlayer viewer, ServerPlayer owner, State s) {
        send(viewer, owner, Cue.of(COUNT_CUE).value(s.reflections));
        for (Pane pane : s.panes) {
            send(viewer, owner, Cue.of(PANE_CUE).at(pane.at()).yaw(pane.yaw()).value(pane.number())
                    .duration((int) (pane.until() - now(owner))));
        }
        if (s.hidden) {
            send(viewer, owner, Cue.of(HIDE_CUE).at(owner.position()).duration((int) (s.hiddenUntil - now(owner))));
        }
    }

    public record Pane(Vec3 at, float yaw, long until, int number) {
        public Vec3 centre() {
            return at.add(0, 1.2, 0);
        }
    }

    public static final class State extends FormKit.Form {
        final List<Pane> panes = new ArrayList<>();
        final List<UUID> copies = new ArrayList<>();
        int reflections, shardHits, paneNumber;
        long guardSince = -1, guardEnded = -100, guardLocked, blockedAt = -1, hiddenUntil, shatterUntil, looksUntil;
        boolean guarding, weakGuard, paidGuard, ambush, hidden;
        float edge = 1;
        Vec3 entry, shatterCentre;
        UUID looking;
    }
}
