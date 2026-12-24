package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModSounds;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Everything the creatures share: movement, the common goals, telegraphed attacks, the state the
 * model animates from, familiars' ownership and boss bars. What makes each one itself is its Brain.
 */
public class Creature extends PathfinderMob {
    /** Hostile creatures are Enemies, so chaining spells and sensor runes recognise them. */
    public static final class Hostile extends Creature implements Enemy {
        public Hostile(EntityType<? extends Creature> type, Level level, CreatureType creature) {
            super(type, level, creature);
        }
    }

    /** What the model is doing. HIDDEN: shell, closed book, sleep. EXPOSED: guard dropped. */
    public enum Action { IDLE, WINDUP, HIDDEN, EXPOSED }

    private static final EntityDataAccessor<Byte> ACTION =
            SynchedEntityData.defineId(Creature.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> SCALE =
            SynchedEntityData.defineId(Creature.class, EntityDataSerializers.FLOAT);

    private static final EntityDataAccessor<Byte> STAGE =
            SynchedEntityData.defineId(Creature.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<BlockPos> ARENA =
            SynchedEntityData.defineId(Creature.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<net.minecraft.core.Direction> ARENA_BACK =
            SynchedEntityData.defineId(Creature.class, EntityDataSerializers.DIRECTION);
    private static final EntityDataAccessor<Integer> FOCUS =
            SynchedEntityData.defineId(Creature.class, EntityDataSerializers.INT);
    /** How long the Hollow King takes to die, and when his sword is left standing. */
    public static final int KING_DEATH_TICKS = 120, KING_SWORD_TICK = 60;

    /** Client side: how long the current encounter stage has run, and how far into his seat he is. */
    public int stageAge;
    public float seated, seatedO;
    private KingEncounter.Stage lastStage;
    private boolean scripted;

    private final CreatureType creature;
    private final Brain brain;
    private final ServerBossEvent bossBar;
    private UUID owner;
    private boolean sitting;
    private int windup;
    private Runnable release;

    public Creature(EntityType<? extends Creature> type, Level level, CreatureType creature) {
        super(type, level);
        this.creature = creature;
        this.brain = Brains.create(creature);
        this.bossBar = creature.showsBossBar()
                ? new ServerBossEvent(type.getDescription(), BossEvent.BossBarColor.PURPLE,
                        BossEvent.BossBarOverlay.PROGRESS)
                : null;
        // Mob's constructor runs before the creature type is known, so swap movement and add goals here.
        if (creature.flies()) {
            moveControl = new FlyingMoveControl(this, 20, true);
            navigation = new FlyingPathNavigation(this, level);
            setNoGravity(true);
        }
        if (!level.isClientSide) {
            addGoals();
            brain.init(this);
        }
    }

    public static AttributeSupplier.Builder attributes(CreatureType creature) {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, creature.health)
                .add(Attributes.ATTACK_DAMAGE, creature.damage)
                .add(Attributes.ARMOR, creature.showsBossBar() ? 8 : 0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FLYING_SPEED, 0.4)
                .add(Attributes.KNOCKBACK_RESISTANCE, creature.showsBossBar() ? 0.8 : 0)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION, (byte) 0);
        builder.define(SCALE, 1F);
        builder.define(STAGE, (byte) 0);
        builder.define(ARENA, BlockPos.ZERO);
        builder.define(ARENA_BACK, net.minecraft.core.Direction.SOUTH);
        builder.define(FOCUS, -1);
    }

    private void addGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        if (creature.damage > 0 && brain.melee()) {
            goalSelector.addGoal(2, new MeleeAttackGoal(this, brain.chaseSpeed(), true));
        }
        if (creature.damage > 0) {
            targetSelector.addGoal(1, new HurtByTargetGoal(this));
        }
        if (creature.hostile()) {
            targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        }
        if (creature.kind == CreatureType.Kind.FAMILIAR || creature == CreatureType.FAMILIAR_STRAY) {
            goalSelector.addGoal(1, new Sit());
            goalSelector.addGoal(3, new FollowOwner());
            targetSelector.addGoal(0, new DefendOwner());
        }
        goalSelector.addGoal(5, creature.flies()
                ? new WaterAvoidingRandomFlyingGoal(this, 0.7)
                : new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    // --- state the brains and the renderer use --------------------------------

    public CreatureType creature() {
        return creature;
    }

    public Brain brain() {
        return brain;
    }

    public Action action() {
        return Action.values()[entityData.get(ACTION)];
    }

    public void setAction(Action action) {
        entityData.set(ACTION, (byte) action.ordinal());
    }

    public float modelScale() {
        return entityData.get(SCALE);
    }

    void setModelScale(float scale) {
        entityData.set(SCALE, scale);
    }

    // --- the Hollow King's encounter ------------------------------------------

    /** Null for everything but the Hollow King. */
    public KingEncounter encounter() {
        return brain instanceof Bosses.HollowKing king ? king.encounter : null;
    }

    public KingEncounter.Stage stage() {
        return KingEncounter.Stage.values()[entityData.get(STAGE)];
    }

    void setStage(KingEncounter.Stage stage) {
        entityData.set(STAGE, (byte) stage.ordinal());
    }

    public Arena arena() {
        return new Arena(entityData.get(ARENA), entityData.get(ARENA_BACK));
    }

    void setArena(Arena arena) {
        entityData.set(ARENA, arena.centre());
        entityData.set(ARENA_BACK, arena.back());
    }

    /** The entity id of the player a cutscene is about, or -1. */
    public int focus() {
        return entityData.get(FOCUS);
    }

    void setFocus(int id) {
        entityData.set(FOCUS, id);
    }

    /** A scripted creature is moved by its encounter: no goals, no gravity, no shoving. */
    void setScripted(boolean scripted) {
        this.scripted = scripted;
        setNoGravity(scripted);
        updateControlFlags();
    }

    @Override
    protected void updateControlFlags() {
        super.updateControlFlags();
        for (Goal.Flag flag : Goal.Flag.values()) {
            if (scripted) {
                goalSelector.setControlFlag(flag, false);
                targetSelector.setControlFlag(flag, false);
            } else {
                targetSelector.setControlFlag(flag, true);
                if (flag == Goal.Flag.TARGET) {
                    goalSelector.setControlFlag(flag, true);
                }
            }
        }
    }

    @Override
    public boolean isPushable() {
        return !scripted && super.isPushable();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && creature == CreatureType.HOLLOW_KING) {
            KingEncounter.Stage stage = stage();
            stageAge = stage == lastStage ? stageAge + 1 : 0;
            seatedO = seated;
            boolean sit = stage == KingEncounter.Stage.DORMANT || stage == KingEncounter.Stage.RISING && stageAge < 25;
            // Someone who walks up to a seated King finds him already sitting, not settling.
            if (lastStage == null && sit) {
                seated = seatedO = 1;
            }
            seated = net.minecraft.util.Mth.clamp(seated + (sit ? 0.04F : -0.04F), 0, 1);
            lastStage = stage;
        }
    }

    @Override
    protected void tickDeath() {
        if (creature != CreatureType.HOLLOW_KING) {
            super.tickDeath();
            return;
        }
        deathTime++;
        if (level() instanceof ServerLevel level) {
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.SOUL, getX(), getY() + 1.5, getZ(), 1,
                    0.4, 0.8, 0.4, 0.04);
            if (deathTime == KING_SWORD_TICK) {
                RelicSword.plant(level, getX() - 0.5, getY(), getZ(), yBodyRot);
                playSound(net.minecraft.sounds.SoundEvents.ANVIL_LAND, 0.8F, 0.6F);
            }
            if (deathTime >= KING_DEATH_TICKS && !isRemoved()) {
                level.broadcastEntityEvent(this, (byte) 60);
                remove(RemovalReason.KILLED);
            }
        }
    }

    /** Telegraphs an attack: the model winds up for a while, then the effect lands. */
    boolean windup(int ticks, Runnable effect) {
        if (windup > 0) {
            return false;
        }
        windup = ticks;
        release = effect;
        setAction(Action.WINDUP);
        return true;
    }

    boolean busy() {
        return windup > 0;
    }

    public boolean isOwnedBy(Player player) {
        return player.getUUID().equals(owner);
    }

    public void setOwner(Player player) {
        owner = player.getUUID();
        setPersistenceRequired();
        player.sendSystemMessage(Component.translatable("message.atherium.familiar", getDisplayName()));
    }

    ServerPlayer ownerPlayer() {
        return owner != null && level().getPlayerByUUID(owner) instanceof ServerPlayer player ? player : null;
    }

    boolean sitting() {
        return sitting;
    }

    // --- hooks ---------------------------------------------------------------

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (windup > 0 && --windup == 0) {
            setAction(Action.IDLE);
            Runnable effect = release;
            release = null;
            effect.run();
        }
        brain.tick(this, (ServerLevel) level());
        if (bossBar != null) {
            // A King on his throne should not announce himself from across the forest.
            KingEncounter.Stage stage = stage();
            bossBar.setVisible(stage == KingEncounter.Stage.NONE || stage == KingEncounter.Stage.FIGHT);
            bossBar.setProgress(getHealth() / getMaxHealth());
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide) {
            if (owner != null && source.getEntity() != null && owner.equals(source.getEntity().getUUID())) {
                return false;
            }
            // True bosses are barely scratched until the player has worked through the investigation.
            if (creature.kind == CreatureType.Kind.BOSS && stage() == KingEncounter.Stage.NONE
                    && source.getEntity() instanceof ServerPlayer player
                    && !player.isCreative()
                    && Magic.get(player).count("boss." + creature.id()) < Investigation.CONFRONT.ordinal()) {
                amount *= 0.1F;
            }
            amount = brain.incoming(this, source, amount);
            if (amount <= 0) {
                return false;
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        swing(InteractionHand.MAIN_HAND);
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living) {
            brain.onMelee(this, living);
        }
        return hit;
    }

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide && player instanceof ServerPlayer server) {
            if (brain.interact(this, server, hand)) {
                return InteractionResult.SUCCESS;
            }
            if (creature.kind == CreatureType.Kind.FAMILIAR && owner == null) {
                setOwner(player);
                return InteractionResult.SUCCESS;
            }
            if (isOwnedBy(player) && hand == InteractionHand.MAIN_HAND) {
                sitting = !sitting;
                navigation.stop();
                return InteractionResult.SUCCESS;
            }
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        String reward = switch (creature) {
            case HOLLOW_KING -> "hollow_crown_core";
            case ONE_BEYOND -> "rewind_core";
            case PALE_ARCHITECT -> "folding_staff_part";
            case SLEEPER_BELOW -> "dreamstone";
            case STARLESS_MOTHER -> "symbiote_gear";
            default -> creature.showsBossBar() ? "manuscript_page" : null;
        };
        if (reward != null) {
            spawnAtLocation(ModItems.stack(reward));
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            brain.death(this, level);
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return creature.kind == CreatureType.Kind.HOSTILE && owner == null;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return !creature.flies() && !creature.showsBossBar() && super.causeFallDamage(distance, multiplier, source);
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        if (!creature.flies()) {
            super.checkFallDamage(y, onGround, state, pos);
        }
    }

    /** The crawler walks up whatever it bumps into. */
    @Override
    public boolean onClimbable() {
        return creature == CreatureType.RUNE_CRAWLER && horizontalCollision || super.onClimbable();
    }

    /** Wings, tails and tentacles reach well outside the hitbox. */
    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(2);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (bossBar != null) {
            bossBar.addPlayer(player);
            if (creature.kind == CreatureType.Kind.BOSS && stage() == KingEncounter.Stage.NONE) {
                player.playNotifySound(ModSounds.BOSS_THEME.get(), net.minecraft.sounds.SoundSource.MUSIC, 0.6F, 1);
            }
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        if (bossBar != null) {
            bossBar.removePlayer(player);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        brain.save(this, tag);
        if (owner != null) {
            tag.putUUID("owner", owner);
            tag.putBoolean("sitting", sitting);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        brain.load(this, tag);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        sitting = tag.getBoolean("sitting");
    }

    private class Sit extends Goal {
        Sit() {
            setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return sitting;
        }

        @Override
        public void start() {
            navigation.stop();
        }
    }

    private class FollowOwner extends Goal {
        FollowOwner() {
            setFlags(java.util.EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            Player player = ownerPlayer();
            return player != null && !sitting && distanceToSqr(player) > 16;
        }

        @Override
        public void tick() {
            Player player = ownerPlayer();
            if (player == null) {
                return;
            }
            if (distanceToSqr(player) > 400) {
                teleportTo(player.getX(), player.getY() + (creature.flies() ? 1.5 : 0), player.getZ());
            } else {
                getNavigation().moveTo(player, 1.2);
            }
        }
    }

    /** Familiars with teeth go for whatever their owner is fighting. */
    private class DefendOwner extends Goal {
        private LivingEntity enemy;

        @Override
        public boolean canUse() {
            ServerPlayer player = ownerPlayer();
            enemy = player == null || sitting ? null : player.getLastHurtMob() != null ? player.getLastHurtMob()
                    : player.getLastHurtByMob();
            return enemy != null && enemy.isAlive() && enemy != Creature.this && enemy != getTarget();
        }

        @Override
        public void start() {
            setTarget(enemy);
        }
    }
}
