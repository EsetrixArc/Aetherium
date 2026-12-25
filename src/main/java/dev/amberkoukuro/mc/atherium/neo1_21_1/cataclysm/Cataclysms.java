package dev.amberkoukuro.mc.atherium.neo1_21_1.cataclysm;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Creature;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModSounds;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Servants;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.*;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public final class Cataclysms extends SpellKit {
    public static final Cataclysms KIT = new Cataclysms();

    public static final String CAST_CUE = "cast", END_CUE = "end";
    public static final ResourceKey<DamageType> DAMAGE = SpellDamage.type("cataclysm");

    public static final int METEOR_APPEARS = 46, IMPACT = 190, WAVE_TICKS = 40, LENGTH = 262, EMBERS = 640;
    public static final int FRAGMENTS = 8, FRAGMENT_GAP = 4;
    public static final double RANGE = 96, BLAST = 30, WAVE_REACH = 48, FRAGMENT_BLAST = 5;
    public static final float CORE_DAMAGE = 200, EDGE_DAMAGE = 40, WAVE_DAMAGE = 10, FRAGMENT_DAMAGE = 30;
    private static final double AUDIENCE = 64;
    private final Map<UUID, Star> stars = new HashMap<>();

    private Cataclysms() {
        super("cataclysm");
    }

    public static int falling(ServerPlayer player) {
        Star star = KIT.stars.get(player.getUUID());
        return star == null ? -1 : (int) (now(player) - star.start);
    }

    public static boolean cast(ServerPlayer player) {
        return KIT.call(player, Targeting.lookGround(player, RANGE));
    }

    public static boolean cast(ServerPlayer player, Vec3 target) {
        return KIT.call(player, target);
    }

    public static boolean fall(ServerPlayer player, Vec3 target) {
        if (!KIT.call(player, target, false)) {
            return false;
        }
        KIT.later(player, IMPACT + 30, owner -> meteorite(owner, target));
        return true;
    }

    public static int landing(int i) {
        return IMPACT + 16 + i * FRAGMENT_GAP;
    }

    private static List<LivingEntity> caught(ServerPlayer owner, Vec3 centre, double radius) {
        return owner.serverLevel().getEntitiesOfClass(LivingEntity.class,
                new AABB(centre, centre).inflate(radius), e -> {
                    if (e == owner || !e.isAlive() || !e.isAttackable()
                            || e.position().distanceTo(centre) > radius) {
                        return false;
                    }
                    if (e instanceof Player other) {
                        return !other.isSpectator() && !other.isCreative() && owner.canHarmPlayer(other);
                    }
                    return !(e instanceof OwnableEntity pet && owner.getUUID().equals(pet.getOwnerUUID())
                            || e instanceof Creature creature && creature.isOwnedBy(owner)
                            || Servants.serves(e, owner.getUUID()));
                });
    }

    private static void scorch(ServerPlayer owner, Vec3 target, double radius, long seed) {
        var level = owner.serverLevel();
        var random = RandomSource.create(seed);
        double[] cracks = new double[9];
        for (int i = 0; i < cracks.length; i++) {
            cracks[i] = (i + random.nextDouble() * 0.7) * Math.PI * 2 / cracks.length;
        }
        int reach = (int) Math.ceil(radius * 1.25);
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double far = Math.sqrt(x * x + z * z);
                if (far > reach || far > radius && random.nextDouble() < (far - radius) / (radius * 0.25)) {
                    continue;
                }
                BlockPos ground = Terrain.surface(owner, target.x + x, target.z + z, target.y + radius);
                if (ground == null || !Terrain.mayBreak(owner, ground)) {
                    continue;
                }
                double angle = Math.atan2(z, x);
                boolean crack = far < 2.5;
                for (double c : cracks) {
                    double off = Mth.wrapDegrees(Math.toDegrees(angle - c) + Math.sin(far * 0.7 + c * 5) * 7);
                    crack |= Math.abs(Math.toRadians(off)) * far < 0.75 && far < radius * 1.2;
                }
                double pick = random.nextDouble();
                BlockState state = crack ? Blocks.MAGMA_BLOCK.defaultBlockState()
                        : (pick < 0.34 ? Blocks.BLACKSTONE : pick < 0.55 ? Blocks.BASALT
                        : pick < 0.72 ? Blocks.SMOOTH_BASALT : pick < 0.86 ? Blocks.TUFF
                        : pick < 0.95 ? Blocks.COBBLED_DEEPSLATE : Blocks.CRYING_OBSIDIAN)
                        .defaultBlockState();
                Terrain.set(owner, ground, state);
                BlockPos above = ground.above();
                if (Config.CATACLYSM_FIRE.get() && random.nextDouble() < 0.07 && level.getBlockState(above).isAir()
                        && level.mayInteract(owner, above)) {
                    Terrain.set(owner, above, BaseFireBlock.getState(level, above));
                }
            }
        }
    }

    private static void meteorite(ServerPlayer owner, Vec3 target) {
        var level = owner.serverLevel();
        var random = level.getRandom();
        BlockPos ground = Terrain.surface(owner, target.x, target.z, target.y + 4);
        BlockPos centre = ground == null ? BlockPos.containing(target) : ground;
        if (Config.CATACLYSM_TERRAIN.get()) {
            for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-3, -2, -3), centre.offset(3, 3, 3))) {
                double far = Math.sqrt(pos.distSqr(centre.above())) + random.nextDouble() * 0.7;
                if (far > 3.2 || !level.mayInteract(owner, pos)
                        || !Terrain.mayBreak(owner, pos) && !level.getBlockState(pos).canBeReplaced()) {
                    continue;
                }
                double pick = random.nextDouble();
                var block = far < 1.9
                        ? (pick < 0.16 ? Blocks.DIAMOND_ORE : pick < 0.36 ? Blocks.RAW_GOLD_BLOCK
                        : pick < 0.6 ? Blocks.RAW_IRON_BLOCK : pick < 0.66 ? Blocks.ANCIENT_DEBRIS
                        : Blocks.MAGMA_BLOCK)
                        : (pick < 0.5 ? Blocks.BLACKSTONE : pick < 0.8 ? Blocks.OBSIDIAN
                        : pick < 0.92 ? Blocks.CRYING_OBSIDIAN : Blocks.MAGMA_BLOCK);
                Terrain.set(owner, pos.immutable(), block.defaultBlockState());
            }
        }
        var stone = new ItemEntity(level, centre.getX() + 0.5, centre.getY() + 5,
                centre.getZ() + 0.5, ModItems.stack("dreamstone").copy(), 0, 0, 0);
        stone.setUnlimitedLifetime();
        level.addFreshEntity(stone);
    }

    @Override
    public List<CataclysmAbility> abilities() {
        return List.of(CataclysmAbility.values());
    }

    @Override
    protected ResourceKey<DamageType> damageType() {
        return DAMAGE;
    }

    @Override
    protected double damageMultiplier() {
        return Config.CATACLYSM_DAMAGE.get();
    }

    @Override
    protected double costMultiplier() {
        return Config.CATACLYSM_COST.get();
    }

    @Override
    protected double cooldownMultiplier() {
        return Config.CATACLYSM_COOLDOWN.get();
    }

    @Override
    public void press(ServerPlayer player, int button) {
    }

    private boolean call(ServerPlayer player, Vec3 target) {
        return call(player, target, true);
    }

    private boolean call(ServerPlayer player, Vec3 target, boolean paid) {
        if (!player.isAlive() || player.isSpectator() || stars.containsKey(player.getUUID())
                || paid && !tryCast(player, CataclysmAbility.FALLING_STAR)) {
            return false;
        }
        List<Vec3> fragments = new ArrayList<>();
        for (int i = 0; i < FRAGMENTS; i++) {
            double angle = i * Math.PI * 2 / FRAGMENTS + player.getRandom().nextDouble() * 0.6;
            double reach = 20 + player.getRandom().nextDouble() * 16;
            Vec3 at = target.add(Math.cos(angle) * reach, 0, Math.sin(angle) * reach);
            BlockPos ground = Terrain.surface(player, at.x, at.z, target.y + 20);
            fragments.add(ground == null ? at : new Vec3(at.x, ground.getY() + 1, at.z));
        }
        stars.put(player.getUUID(), new Star(target, now(player), player.level().dimension()));
        List<Vec3> points = new ArrayList<>();
        points.add(player.position());
        points.addAll(fragments);
        film(player, AUDIENCE, LENGTH, Cue.of(CAST_CUE).at(target).points(points).yaw(player.getYRot()));
        sound(player, player.position(), ModSounds.STAR_CALL.get(), 4);
        later(player, METEOR_APPEARS, owner -> {
            sound(owner, target, ModSounds.STAR_FALL.get(), 8);
            sound(owner, owner.position(), ModSounds.STAR_FALL.get(), 2);
        });
        later(player, IMPACT - 80, owner -> {
            for (LivingEntity e : caught(owner, target, BLAST)) {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 3, false, false));
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0, false, false));
            }
        });
        later(player, IMPACT, owner -> impact(owner, target));
        for (int i = 0; i < FRAGMENTS; i++) {
            Vec3 at = fragments.get(i);
            later(player, landing(i), owner -> fragment(owner, at));
        }
        return true;
    }

    private void impact(ServerPlayer owner, Vec3 target) {
        sound(owner, target, ModSounds.STAR_IMPACT.get(), 12);
        sound(owner, owner.position(), ModSounds.STAR_IMPACT.get(), 2);
        for (LivingEntity e : caught(owner, target, BLAST)) {
            double near = e.position().distanceTo(target) / BLAST;
            if (hurt(owner, e, (float) Mth.lerp(near, CORE_DAMAGE, EDGE_DAMAGE), false)) {
                e.igniteForSeconds(6);
                Vec3 out = Targeting.heading(owner, e.position().subtract(target));
                shove(e, out.x * (2 - near), 0.9 - near * 0.4, out.z * (2 - near));
            }
        }
        if (Config.CATACLYSM_TERRAIN.get()) {
            crater(owner, target, Config.CATACLYSM_RADIUS.get());
        }
        repeat(owner, 20, 28, 10, player -> {
            for (LivingEntity e : caught(player, target, Config.CATACLYSM_RADIUS.get() * 0.9)) {
                hurt(player, e, 4, false);
                e.igniteForSeconds(2);
            }
        });
    }

    private void crater(ServerPlayer owner, Vec3 target, double radius) {
        List<BlockPos> blocks = Terrain.bowl(owner, target, radius, radius * 0.55, radius * 0.75);
        int parts = 8;
        for (int i = 0; i < parts; i++) {
            int from = blocks.size() * i / parts, to = blocks.size() * (i + 1) / parts;
            later(owner, 1 + i, player -> Terrain.clear(player, blocks, from, to));
        }
        long seed = owner.getRandom().nextLong();
        later(owner, parts + 2, player -> scorch(player, target, radius, seed));
    }

    private void fragment(ServerPlayer owner, Vec3 at) {
        sound(owner, at, ModSounds.STAR_FRAGMENT.get(), 4);
        for (LivingEntity e : caught(owner, at, FRAGMENT_BLAST)) {
            if (hurt(owner, e, FRAGMENT_DAMAGE, false)) {
                e.igniteForSeconds(4);
                shove(e, 0, 0.6, 0);
            }
        }
        if (Config.CATACLYSM_TERRAIN.get()) {
            List<BlockPos> blocks = Terrain.bowl(owner, at, 3.4, 2.2, 3);
            Terrain.clear(owner, blocks, 0, blocks.size());
            BlockPos middle = Terrain.surface(owner, at.x, at.z, at.y + 3);
            if (middle != null && Terrain.mayBreak(owner, middle)) {
                Terrain.set(owner, middle, Blocks.MAGMA_BLOCK.defaultBlockState());
            }
        }
    }

    @Override
    public void tick(ServerPlayer player) {
        Star star = stars.get(player.getUUID());
        if (star == null) {
            return;
        }
        if (star.dimension != player.level().dimension()) {
            cancel(player);
            end(player);
            return;
        }
        long age = now(player) - star.start;
        if (age > IMPACT && age <= IMPACT + WAVE_TICKS) {
            double front = WAVE_REACH * (age - IMPACT) / WAVE_TICKS;
            for (LivingEntity e : caught(player, star.target, front)) {
                if (star.swept.add(e.getUUID()) && hurt(player, e, WAVE_DAMAGE, false)) {
                    Vec3 out = Targeting.heading(player, e.position().subtract(star.target));
                    shove(e, out.x * 1.3, 0.5, out.z * 1.3);
                }
            }
        }
        if (age >= LENGTH + 40) {
            stars.remove(player.getUUID());
        }
    }

    @Override
    public void end(ServerPlayer player) {
        if (stars.remove(player.getUUID()) != null) {
            broadcast(player, Cue.of(END_CUE));
        }
    }

    @Override
    public void reset() {
        stars.clear();
    }

    @Override
    public void refresh(ServerPlayer player) {
        status(player);
    }

    private static final class Star {
        final Vec3 target;
        final long start;
        final ResourceKey<Level> dimension;
        final Set<UUID> swept = new HashSet<>();

        Star(Vec3 target, long start, ResourceKey<Level> dimension) {
            this.target = target;
            this.start = start;
            this.dimension = dimension;
        }
    }
}
