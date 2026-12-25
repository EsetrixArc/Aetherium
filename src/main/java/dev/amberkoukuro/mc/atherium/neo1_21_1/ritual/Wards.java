package dev.amberkoukuro.mc.atherium.neo1_21_1.ritual;

import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Creature;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModBlocks;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

import java.util.ArrayList;
import java.util.List;

public final class Wards extends SavedData {
    public static final int RADIUS = 32;
    public static final long LASTS = 72_000;
    private final List<Ward> wards = new ArrayList<>();

    static Wards of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Wards::new, Wards::load, null),
                "atherium_wards");
    }

    private static Wards load(CompoundTag tag, HolderLookup.Provider registries) {
        Wards data = new Wards();
        for (Tag entry : tag.getList("wards", Tag.TAG_COMPOUND)) {
            CompoundTag ward = (CompoundTag) entry;
            data.wards.add(new Ward(BlockPos.of(ward.getLong("focus")), ward.getLong("until")));
        }
        return data;
    }

    private static void expel(ServerLevel level, Vec3 centre, Mob mob) {
        Vec3 out = mob.position().subtract(centre).multiply(1, 0, 1);
        out = out.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : out.normalize();
        for (int turn = 0; turn < 9; turn++) {
            Vec3 way = out.yRot((turn + 1) / 2 * 0.4F * (turn % 2 == 0 ? 1 : -1));
            double x = centre.x + way.x * (RADIUS + 4), z = centre.z + way.z * (RADIUS + 4);
            for (int i = 0; i <= 24; i++) {
                BlockPos feet = BlockPos.containing(x, mob.getY() + (i + 1) / 2 * (i % 2 == 0 ? -1 : 1), z);
                AABB room = mob.getDimensions(mob.getPose()).makeBoundingBox(Vec3.atBottomCenterOf(feet));
                if (level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)
                        && level.noCollision(mob, room) && !level.containsAnyLiquid(room)) {
                    puff(level, mob);
                    mob.stopRiding();
                    mob.getNavigation().stop();
                    mob.setTarget(null);
                    mob.teleportTo(x, feet.getY(), z);
                    puff(level, mob);
                    return;
                }
            }
        }
    }

    private static void puff(ServerLevel level, Mob mob) {
        level.sendParticles(ParticleTypes.END_ROD, mob.getX(), mob.getY() + 1, mob.getZ(), 14, 0.3, 0.6, 0.3, 0.05);
        level.playSound(null, mob.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1, 0.6F);
    }

    private static boolean within(Ward ward, double x, double z) {
        double dx = x - (ward.focus.getX() + 0.5), dz = z - (ward.focus.getZ() + 0.5);
        return dx * dx + dz * dz <= RADIUS * RADIUS;
    }

    public static boolean warded(ServerLevel level, double x, double z) {
        return of(level).wards.stream().anyMatch(ward -> ward.until > level.getGameTime() && within(ward, x, z));
    }

    static void raise(ServerLevel level, BlockPos focus) {
        Wards data = of(level);
        data.wards.removeIf(ward -> ward.focus.equals(focus));
        data.wards.add(new Ward(focus.immutable(), level.getGameTime() + LASTS));
        data.setDirty();
        Vec3 centre = Vec3.atBottomCenterOf(focus);
        Ward fresh = new Ward(focus, 0);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(focus).inflate(RADIUS, 12, RADIUS),
                mob -> mob instanceof Enemy && mob.isAlive() && within(fresh, mob.getX(), mob.getZ())
                        && !(mob instanceof Creature power && power.creature().showsBossBar())
                        && !mob.getType().is(Tags.EntityTypes.BOSSES) && !(mob instanceof Warden))) {
            expel(level, centre, mob);
        }
    }

    static void tick(ServerLevel level) {
        if (level.getGameTime() % 30 != 0) {
            return;
        }
        Wards data = of(level);
        if (data.wards.isEmpty()) {
            return;
        }
        if (data.wards.removeIf(ward -> ward.until <= level.getGameTime() || level.isLoaded(ward.focus)
                && !level.getBlockState(ward.focus).is(ModBlocks.get("ritual_focus")))) {
            data.setDirty();
        }
        for (Ward ward : data.wards) {
            Vec3 centre = Vec3.atBottomCenterOf(ward.focus);
            for (ServerPlayer player : level.players()) {
                if (player.position().distanceToSqr(centre) < 64 * 64) {
                    RiteKit.KIT.send(player, player, Cue.of(RiteKit.WARD).at(centre).value(RADIUS).duration(40));
                }
            }
        }
    }

    static void spawning(FinalizeSpawnEvent event) {
        MobSpawnType type = event.getSpawnType();
        if (type != MobSpawnType.NATURAL && type != MobSpawnType.PATROL && type != MobSpawnType.REINFORCEMENT) {
            return;
        }
        if (event.getEntity() instanceof Enemy && event.getLevel().getLevel() instanceof ServerLevel level
                && warded(level, event.getX(), event.getZ())) {
            event.setSpawnCancelled(true);
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Ward ward : wards) {
            CompoundTag entry = new CompoundTag();
            entry.putLong("focus", ward.focus.asLong());
            entry.putLong("until", ward.until);
            list.add(entry);
        }
        tag.put("wards", list);
        return tag;
    }

    private record Ward(BlockPos focus, long until) {
    }
}
