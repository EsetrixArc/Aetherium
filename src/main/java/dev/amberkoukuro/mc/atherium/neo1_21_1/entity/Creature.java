package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.UUID;

public class Creature extends PathfinderMob {
    public static final int KING_DEATH_TICKS = 120, KING_SWORD_TICK = 60;
    private static final EntityDataAccessor<Byte> ACTION =
            SynchedEntityData.defineId(Creature.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> SCALE =
            SynchedEntityData.defineId(Creature.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> STAGE =
            SynchedEntityData.defineId(Creature.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<BlockPos> ARENA =
            SynchedEntityData.defineId(Creature.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Direction> ARENA_BACK =
            SynchedEntityData.defineId(Creature.class, EntityDataSerializers.DIRECTION);
    private static final EntityDataAccessor<Integer> FOCUS =
            SynchedEntityData.defineId(Creature.class, EntityDataSerializers.INT);
    private final CreatureType creature;
    private final Brain brain;
    private final ServerBossEvent bossBar;
    public int stageAge;
    public float seated, seatedO;
    private KingEncounter.Stage lastStage;
    private boolean scripted;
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
                .add(Attributes.KNOCKBACK_RESISTANCE, creature == CreatureType.ASTRAL_LEVIATHAN
                        || creature == CreatureType.ASTRAL_ANCHOR || creature == CreatureType.METEORITE
                        || creature == CreatureType.COSMIC_TENDRIL || creature == CreatureType.CELESTIAL_MARKER ? 1
                        : creature.showsBossBar() ? 0.8 : 0)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION, (byte) 0);
        builder.define(SCALE, 1F);
        builder.define(STAGE, (byte) 0);
        builder.define(ARENA, BlockPos.ZERO);
        builder.define(ARENA_BACK, Direction.SOUTH);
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

    public void march(Vec3 to) {
        goalSelector.addGoal(1, new March(to));
    }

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

    void barName(Component name) {
        if (bossBar != null) {
            bossBar.setName(name);
        }
    }

    public boolean isImage() {
        return getPersistentData().getBoolean(ArchitectFight.IMAGE);
    }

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

    public int focus() {
        return entityData.get(FOCUS);
    }

    void setFocus(int id) {
        entityData.set(FOCUS, id);
    }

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
        return !scripted && !prop() && super.isPushable();
    }

    private boolean prop() {
        return creature == CreatureType.ASTRAL_ANCHOR || creature == CreatureType.METEORITE
                || creature == CreatureType.COSMIC_TENDRIL || creature == CreatureType.CELESTIAL_MARKER;
    }

    @Override
    public boolean canBeCollidedWith() {
        return prop() && isAlive();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && creature == CreatureType.HOLLOW_KING) {
            KingEncounter.Stage stage = stage();
            stageAge = stage == lastStage ? stageAge + 1 : 0;
            seatedO = seated;
            boolean sit = stage == KingEncounter.Stage.DORMANT || stage == KingEncounter.Stage.RISING && stageAge < 25;
            if (lastStage == null && sit) {
                seated = seatedO = 1;
            }
            seated = Mth.clamp(seated + (sit ? 0.04F : -0.04F), 0, 1);
            lastStage = stage;
        }
    }

    @Override
    protected void tickDeath() {
        if (brain instanceof GreatFight fight) {
            ++deathTime;
            if (level() instanceof ServerLevel level) {
                fight.dying(this, level, deathTime);
            }
            if (deathTime >= fight.deathTicks() && !level().isClientSide && !isRemoved()) {
                level().broadcastEntityEvent(this, (byte) 60);
                remove(RemovalReason.KILLED);
            }
            return;
        }
        if (creature != CreatureType.HOLLOW_KING) {
            super.tickDeath();
            return;
        }
        deathTime++;
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1.5, getZ(), 1,
                    0.4, 0.8, 0.4, 0.04);
            if (deathTime == KING_SWORD_TICK) {
                RelicSword.plant(level, getX() - 0.5, getY(), getZ(), yBodyRot);
                playSound(SoundEvents.ANVIL_LAND, 0.8F, 0.6F);
            }
            if (deathTime >= KING_DEATH_TICKS && !isRemoved()) {
                level.broadcastEntityEvent(this, (byte) 60);
                remove(RemovalReason.KILLED);
            }
        }
    }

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

    boolean owned() {
        return owner != null;
    }

    public UUID ownerId() {
        return owner;
    }

    ServerPlayer ownerPlayer() {
        return owner != null && level().getPlayerByUUID(owner) instanceof ServerPlayer player ? player : null;
    }

    boolean sitting() {
        return sitting;
    }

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
        if (isImage()) {
            return;
        }
        String reward = switch (creature) {
            case HOLLOW_KING -> "hollow_crown_core";
            case ONE_BEYOND -> "rewind_core";
            case PALE_ARCHITECT -> "folding_staff_part";
            case SLEEPER_BELOW -> "dreamstone";
            case STARLESS_MOTHER -> "symbiote_gear";
            case STORM_STAG -> "storm_antler";
            case BONE_CARAVAN -> "caravan_bell";
            case LEY_DEVOURER -> "ley_heart";
            case FAILED_APPRENTICE -> "quiet_bell";
            case LIVING_LIBRARY -> "floating_tome";
            case RUNE_COLOSSUS -> "spell_gauntlet";
            default -> null;
        };
        if (reward != null) {
            var dropped = spawnAtLocation(ModItems.stack(reward));
            if (dropped != null && creature.kind != CreatureType.Kind.MINI_BOSS) {
                dropped.setUnlimitedLifetime();
                dropped.setGlowingTag(true);
            }
        }
        if (creature.showsBossBar() && creature.kind != CreatureType.Kind.BOSS) {
            spawnAtLocation(ModItems.stack("manuscript_page"));
        }
    }

    @Override
    public void die(DamageSource source) {
        boolean already = dead;
        super.die(source);
        if (!already && dead && level() instanceof ServerLevel level) {
            brain.death(this, level);
        }
    }

    @Override
    public boolean shouldBeSaved() {
        return super.shouldBeSaved() && creature != CreatureType.NIGHTMARE && creature != CreatureType.ASTRAL_ORB
                && !prop()
                && !getPersistentData().getBoolean(ArchitectFight.IMAGE);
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

    @Override
    public boolean onClimbable() {
        return creature == CreatureType.RUNE_CRAWLER && horizontalCollision || super.onClimbable();
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(2);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (bossBar != null && !getPersistentData().getBoolean(ArchitectFight.IMAGE)) {
            bossBar.addPlayer(player);
            boolean arriving = brain instanceof GreatFight fight && (fight.centre() == null || fight.arriving());
            if (creature.kind == CreatureType.Kind.BOSS && stage() == KingEncounter.Stage.NONE && !arriving) {
                player.playNotifySound(ModSounds.BOSS_THEME.get(), SoundSource.MUSIC, 0.6F, 1);
            }
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        if (bossBar != null) {
            bossBar.removePlayer(player);
        }
        brain.unseen(this, player);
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

    public enum Action {IDLE, WINDUP, HIDDEN, EXPOSED}

    public static final class Hostile extends Creature implements Enemy {
        public Hostile(EntityType<? extends Creature> type, Level level, CreatureType creature) {
            super(type, level, creature);
        }
    }

    private final class March extends Goal {
        private final Vec3 to;

        private March(Vec3 to) {
            this.to = to;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return distanceToSqr(to) > 2.25 && (getTarget() == null || distanceTo(getTarget()) > 4);
        }

        @Override
        public void tick() {
            if (tickCount % 10 == 0 || getNavigation().isDone()) {
                getNavigation().moveTo(to.x, to.y, to.z, 1);
            }
        }
    }

    private class Sit extends Goal {
        Sit() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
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
            setFlags(EnumSet.of(Flag.MOVE));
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
