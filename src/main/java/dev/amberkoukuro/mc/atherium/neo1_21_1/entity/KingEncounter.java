package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModBlocks;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModSounds;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The set piece around the Hollow King's seat: he waits on his throne, rises when someone walks into
 * the tree, leads them down to the graves, raises the ward and fights. If the last challenger falls
 * he finishes them himself.
 */
public final class KingEncounter {
    /** NONE is a King from a spawn egg, who behaves like any other creature. */
    public enum Stage { NONE, DORMANT, RISING, WALKING, FIGHT, EXECUTION }

    public static final int RISE_TICKS = 80;
    public static final int STRIKE_TICK = 55, KILL_TICK = 80;
    /** Set on a player whose death is being played out, so that quitting does not save them. */
    public static final String DOOMED = "atherium:doomed";

    private static final double WALK_SPEED = 0.11;
    /** The height of his route at this distance back from the middle of the graves. */
    public static double pathHeight(double z) {
        for (int i = 1; i < PATH.length; i++) {
            if (z >= PATH[i][0]) {
                double t = Math.min(1, (z - PATH[i][0]) / (PATH[i - 1][0] - PATH[i][0]));
                return PATH[i][1] + (PATH[i - 1][1] - PATH[i][1]) * t;
            }
        }
        return 0;
    }

    /** The way from the throne to the graves as (z, y), straight down the middle. */
    private static final double[][] PATH = {
            {Arena.THRONE_Z, 5.5}, {32, 5}, {31.4, 4}, {18.5, 4}, {14.5, 0}, {0, 0}};

    private final Set<UUID> fighters = new HashSet<>();
    private UUID focus;
    private int time;
    private double walked;
    private int calm;
    private Vec3 executionFrom;
    private boolean restoring;

    /** Seats the King on the throne of a freshly built arena. */
    public void begin(Creature king, Arena arena) {
        king.setArena(arena);
        king.setPersistenceRequired();
        reset(king, (ServerLevel) king.level());
    }

    /**
     * As {@link #begin} for a King being written into a chunk that is still generating: nothing in the
     * world is touched until he first ticks.
     */
    public void seat(Creature king, Arena arena) {
        king.setArena(arena);
        king.setPersistenceRequired();
        king.setStage(Stage.DORMANT);
        king.setScripted(true);
        Vec3 throne = arena.at(0, Arena.THRONE_Y + 0.5, Arena.THRONE_Z);
        king.moveTo(throne.x, throne.y, throne.z, yaw(arena.back().getOpposite()), 0);
        restoring = true;
    }

    public boolean involves(ServerPlayer player) {
        return fighters.contains(player.getUUID()) || player.getUUID().equals(focus);
    }

    /** A challenger left by ender pearl, which is the one way out. */
    public void fled(ServerPlayer player) {
        fighters.remove(player.getUUID());
    }

    private void enter(Creature king, Stage stage) {
        time = 0;
        king.setStage(stage);
        king.setScripted(stage != Stage.NONE && stage != Stage.FIGHT);
    }

    void tick(Creature king, ServerLevel level) {
        if (restoring) {
            restoring = false;
            reset(king, level);
        }
        time++;
        Arena arena = king.arena();
        switch (king.stage()) {
            case DORMANT -> dormant(king, level, arena);
            case RISING -> rising(king, level, arena);
            case WALKING -> walking(king, level, arena);
            case FIGHT -> fight(king, level, arena);
            case EXECUTION -> execution(king, level, arena);
            default -> {
            }
        }
    }

    private void dormant(Creature king, ServerLevel level, Arena arena) {
        place(king, arena.at(0, Arena.THRONE_Y + 0.5, Arena.THRONE_Z), yaw(arena.back().getOpposite()));
        if (time < 60) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && arena.inTrunk(player.position())) {
                focus = player.getUUID();
                player.stopRiding();
                king.setFocus(player.getId());
                // Feet on the floor before the camera takes over.
                Vec3 at = arena.local(player.position());
                face(player, arena.at(at.x, at.z >= 32.5 ? 5 : 4, at.z), arena.back().toYRot());
                enter(king, Stage.RISING);
                Moves.sound(king, SoundEvents.BELL_RESONATE, 0.4F);
                return;
            }
        }
    }

    private void rising(Creature king, ServerLevel level, Arena arena) {
        if (focused(level) == null) {
            reset(king, level);
        } else if (time == 25) {
            Moves.sound(king, SoundEvents.WARDEN_EMERGE, 0.8F);
        } else if (time >= RISE_TICKS) {
            walked = 0;
            enter(king, Stage.WALKING);
        }
    }

    private void walking(Creature king, ServerLevel level, Arena arena) {
        ServerPlayer player = focused(level);
        if (player == null) {
            reset(king, level);
            return;
        }
        walked += WALK_SPEED;
        double left = walked;
        for (int i = 1; i < PATH.length; i++) {
            double length = PATH[i - 1][0] - PATH[i][0];
            if (left <= length) {
                double t = left / length;
                place(king, arena.at(0, PATH[i - 1][1] + (PATH[i][1] - PATH[i - 1][1]) * t, PATH[i - 1][0] - length * t),
                        yaw(arena.back().getOpposite()));
                // One per footfall.
                if (time % 20 == 0) {
                    Moves.sound(king, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 0.5F);
                    Moves.sound(king, SoundEvents.IRON_GOLEM_STEP, 0.6F);
                }
                calm = 0;
                return;
            }
            left -= length;
        }
        // Arrived. Turn to face the challenger and give them a moment to catch up.
        place(king, arena.at(0, 0, 0), yaw(arena.back()));
        calm++;
        boolean here = arena.radius(player.position()) <= 7 && arena.local(player.position()).z > 1.5;
        if (calm >= 30 && here || calm >= 100) {
            if (!here) {
                face(player, arena.at(0, 0, 4.5), yaw(arena.back().getOpposite()));
            }
            start(king, level, arena);
        }
    }

    private void start(Creature king, ServerLevel level, Arena arena) {
        fighters.clear();
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && arena.radius(player.position()) <= Arena.WARD_INNER + 0.5
                    && Math.abs(arena.local(player.position()).y) < 4) {
                fighters.add(player.getUUID());
                player.playNotifySound(ModSounds.BOSS_THEME.get(), SoundSource.MUSIC, 0.6F, 1);
            }
        }
        calm = 0;
        enter(king, Stage.FIGHT);
        raiseWard(level, arena);
        king.setTarget(focused(level));
        Moves.sound(king, SoundEvents.END_PORTAL_SPAWN, 0.6F);
    }

    private void fight(Creature king, ServerLevel level, Arena arena) {
        ServerPlayer target = null;
        for (UUID id : Set.copyOf(fighters)) {
            if (!(level.getPlayerByUUID(id) instanceof ServerPlayer player) || !player.isAlive()) {
                continue;
            }
            // Blink, chorus fruit and the like do not get you out.
            if (arena.radius(player.position()) > Arena.WARD_INNER + 1.1) {
                face(player, arena.at(0, 0, 2), player.getYRot());
            }
            target = player;
        }
        if (target == null) {
            if (++calm > 40) {
                reset(king, level);
            }
            return;
        }
        calm = 0;
        if (king.getTarget() == null || !king.getTarget().isAlive()) {
            king.setTarget(target);
        }
        ward(king, level, arena);
        if (arena.radius(king.position()) > Arena.WARD_INNER - 0.4 || arena.local(king.position()).y < -2) {
            king.teleportTo(arena.at(0, 0, 0).x, arena.at(0, 0, 0).y, arena.at(0, 0, 0).z);
        }
    }

    /** Holds everyone on their side of the ward. Players push themselves, on their own client. */
    private void ward(Creature king, ServerLevel level, Arena arena) {
        AABB around = new AABB(arena.centre()).inflate(15, 20, 15);
        for (Entity entity : level.getEntities(king, around)) {
            if (entity instanceof ThrownEnderpearl) {
                continue;
            }
            if (entity instanceof Projectile projectile) {
                // No help from outside.
                Entity owner = projectile.getOwner();
                if (owner != null && arena.radius(owner.position()) > Arena.WARD_INNER + 0.7
                        && arena.radius(projectile.position()) < Arena.WARD_INNER + 2) {
                    projectile.discard();
                }
            } else if (entity instanceof LivingEntity && !(entity instanceof ServerPlayer)) {
                arena.push(entity);
            }
        }
        if (time % 4 == 0) {
            double a = level.random.nextDouble() * Math.PI * 2;
            Vec3 at = arena.at(Math.cos(a) * 10.5, level.random.nextDouble() * 6,
                    Math.sin(a) * 10.5);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 1, 0, 0.1, 0, 0.01);
        }
    }

    /** The last challenger's death is taken over and played out. Returns false to let it happen as usual. */
    boolean execute(Creature king, ServerPlayer player) {
        if (king.stage() != Stage.FIGHT || !fighters.contains(player.getUUID())) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        boolean alone = fighters.stream().noneMatch(id -> !id.equals(player.getUUID())
                && level.getPlayerByUUID(id) instanceof ServerPlayer other && other.isAlive());
        if (!alone) {
            fighters.remove(player.getUUID());
            return false;
        }
        player.setHealth(1);
        player.stopRiding();
        player.clearFire();
        player.setDeltaMovement(Vec3.ZERO);
        BlockPos feet = player.blockPosition();
        for (int down = 0; down < 6 && level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty();
                down++) {
            feet = feet.below();
        }
        face(player, new Vec3(player.getX(), feet.getY(), player.getZ()), player.getYRot());
        player.getPersistentData().putBoolean(DOOMED, true);
        focus = player.getUUID();
        king.setFocus(player.getId());
        king.setTarget(null);
        // The court withdraws: this one is his alone, and nothing should stand in front of the camera.
        Moves.minions(king, 32).forEach(m -> {
            level.sendParticles(ParticleTypes.SOUL, m.getX(), m.getY() + 1, m.getZ(), 15, 0.3, 0.5, 0.3, 0.02);
            m.discard();
        });
        executionFrom = king.position();
        enter(king, Stage.EXECUTION);
        Moves.sound(king, SoundEvents.BELL_BLOCK, 0.3F);
        return true;
    }

    private void execution(Creature king, ServerLevel level, Arena arena) {
        ServerPlayer player = focused(level);
        if (player == null) {
            reset(king, level);
            return;
        }
        Vec3 away = executionFrom.subtract(player.position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : away.normalize();
        Vec3 stand = player.position().add(away.scale(1.7));
        double t = Math.min(1, time / 30.0);
        float towards = (float) Math.toDegrees(Math.atan2(away.x, -away.z));
        place(king, executionFrom.lerp(stand, t), towards);
        if (time == 2) {
            // Kneel before him, whether you like it or not.
            face(player, player.position(), towards + 180);
        }
        if (time == 32) {
            king.setAction(Creature.Action.WINDUP);
        } else if (time == STRIKE_TICK) {
            king.setAction(Creature.Action.IDLE);
            king.swing(InteractionHand.MAIN_HAND);
            Moves.sound(king, SoundEvents.PLAYER_ATTACK_CRIT, 0.5F);
            Moves.sound(king, SoundEvents.TRIDENT_HIT, 0.6F);
            level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, player.getX(), player.getY() + 1.2, player.getZ(), 20,
                    0.2, 0.3, 0.2, 0.1);
        } else if (time >= KILL_TICK) {
            player.getPersistentData().remove(DOOMED);
            focus = null;
            fighters.clear();
            // Die outright. A huge hit would be worn off the armour, which with Unbreaking is rolled one
            // point at a time: billions of rolls a piece, and the server stops for a minute.
            var blow = king.damageSources().mobAttack(king);
            player.getCombatTracker().recordDamage(blow, player.getHealth());
            player.setHealth(0);
            player.die(blow);
            reset(king, level);
        }
    }

    /** Back to the throne, as if nobody had come. */
    public void reset(Creature king, ServerLevel level) {
        fighters.clear();
        focus = null;
        calm = 0;
        king.setFocus(-1);
        king.setTarget(null);
        king.setLastHurtByMob(null);
        king.setAction(Creature.Action.IDLE);
        king.setHealth(king.getMaxHealth());
        Moves.minions(king, 64).forEach(Entity::discard);
        ((Bosses.HollowKing) king.brain()).newFight();
        lowerWard(level, king.arena());
        enter(king, Stage.DORMANT);
        place(king, king.arena().at(0, Arena.THRONE_Y + 0.5, Arena.THRONE_Z), yaw(king.arena().back().getOpposite()));
    }

    private ServerPlayer focused(ServerLevel level) {
        return focus != null && level.getPlayerByUUID(focus) instanceof ServerPlayer player && player.isAlive()
                ? player : null;
    }

    private static float yaw(Direction direction) {
        return direction.toYRot();
    }

    private static void place(Creature king, Vec3 at, float yaw) {
        king.getNavigation().stop();
        king.setDeltaMovement(Vec3.ZERO);
        king.setPos(at.x, at.y, at.z);
        king.setYRot(yaw);
        king.setXRot(0);
        king.yBodyRot = yaw;
        king.yHeadRot = yaw;
    }

    private static void face(ServerPlayer player, Vec3 at, float yaw) {
        player.connection.teleport(at.x, at.y, at.z, yaw, -10);
    }

    public static void raiseWard(ServerLevel level, Arena arena) {
        forRing(arena, pos -> {
            if (level.getBlockState(pos).isAir()) {
                level.setBlock(pos, ModBlocks.WARD.get().defaultBlockState(), 2);
            }
        });
    }

    public static void lowerWard(ServerLevel level, Arena arena) {
        forRing(arena, pos -> {
            if (level.getBlockState(pos).is(ModBlocks.WARD.get())) {
                level.removeBlock(pos, false);
            }
        });
    }

    private static void forRing(Arena arena, java.util.function.Consumer<BlockPos> action) {
        for (int x = -12; x <= 12; x++) {
            for (int z = -12; z <= 12; z++) {
                double r = Math.hypot(x, z);
                if (r > Arena.WARD_INNER && r <= Arena.WARD_OUTER) {
                    for (int y = 0; y < Arena.WARD_HEIGHT; y++) {
                        action.accept(arena.centre().offset(x, y, z));
                    }
                }
            }
        }
    }

    void save(Creature king, CompoundTag tag) {
        if (king.stage() != Stage.NONE) {
            tag.put("arena_centre", NbtUtils.writeBlockPos(king.arena().centre()));
            tag.putInt("arena_back", king.arena().back().get2DDataValue());
        }
    }

    void load(Creature king, CompoundTag tag) {
        NbtUtils.readBlockPos(tag, "arena_centre").ifPresent(centre -> {
            king.setArena(new Arena(centre, Direction.from2DDataValue(tag.getInt("arena_back"))));
            // Whatever was happening when the world closed starts over.
            king.setStage(Stage.DORMANT);
            king.setScripted(true);
            restoring = true;
        });
    }
}
