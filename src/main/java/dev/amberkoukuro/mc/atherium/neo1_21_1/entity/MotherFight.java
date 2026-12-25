package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModBlocks;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModEntities;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellDamage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class MotherFight extends GreatFight {
    private static final String[] KINDS = {"fire", "magic", "arrows", "blades"};

    private final float[] suffered = new float[4];
    private final List<BlockPos> nests = new ArrayList<>();
    private int hide = -1;

    private static int kind(DamageSource source) {
        return source.is(DamageTypeTags.IS_FIRE) ? 0
                : source.is(SpellDamage.SPELL) ? 1
                : source.is(DamageTypeTags.IS_PROJECTILE) ? 2 : 3;
    }

    public static boolean cured(ServerPlayer player, BlockPos nest) {
        ServerLevel level = player.serverLevel();
        for (Creature boss : level.getEntitiesOfClass(Creature.class, player.getBoundingBox().inflate(48),
                c -> c.brain() instanceof MotherFight)) {
            MotherFight fight = (MotherFight) boss.brain();
            if (fight.nests.remove(nest)) {
                boss.hurt(level.damageSources().indirectMagic(player, player), 30);
                fight.exposed = 90;
                boss.setAction(Creature.Action.EXPOSED);
                BossKit.KIT.beam(level, BossKit.Style.MOTHER, Vec3.atCenterOf(nest), boss.position().add(0, 2, 0), 16);
                fight.announce(level, "message.atherium.boss.cured");
                return true;
            }
        }
        return false;
    }

    @Override
    public void save(Creature self, CompoundTag tag) {
        super.save(self, tag);
        tag.putLongArray("nests", nests.stream().mapToLong(BlockPos::asLong).toArray());
    }

    @Override
    public void load(Creature self, CompoundTag tag) {
        super.load(self, tag);
        nests.clear();
        for (long pos : tag.getLongArray("nests")) {
            nests.add(BlockPos.of(pos));
        }
    }

    @Override
    BossKit.Style style() {
        return BossKit.Style.MOTHER;
    }

    @Override
    public double chaseSpeed() {
        return 0.8;
    }

    @Override
    float weigh(Creature self, DamageSource source, float amount) {
        int kind = kind(source);
        float total = suffered[0] + suffered[1] + suffered[2] + suffered[3];
        float share = total < 30 ? 0 : suffered[kind] / total;
        suffered[kind] += amount;
        return amount * (1 - share * 0.7F) * (exposed > 0 ? 1.5F : phase == 3 ? 1.2F : 1);
    }

    public List<BlockPos> nests() {
        return nests;
    }

    @Override
    void movement(Creature self, ServerLevel level) {
        announce(level, phase == 2 ? "message.atherium.boss.spores" : "message.atherium.boss.opens");
    }

    @Override
    void act(Creature self, ServerLevel level) {
        adapt(self, level);
        tend(self, level);
        ServerPlayer target = nearest(self, level);
        if (target == null) {
            self.getNavigation().stop();
            return;
        }
        if (age % 10 == 0 && !self.busy() && exposed == 0 && self.distanceTo(target) > 4) {
            self.getNavigation().moveTo(target, 0.85);
        }
        if (exposed > 0) {
            self.getNavigation().stop();
            return;
        }
        float haste = phase == 3 ? 0.75F : 1;
        int lay = (int) ((phase == 1 ? 200 : 170) * haste);
        if (age % lay == 60 && nests.size() < 3) {
            lay(self, level);
        }
        if (age % (int) (90 * haste) == 45 && self.distanceTo(target) < 6.5) {
            self.getNavigation().stop();
            self.windup(22, () -> {
                BossKit.KIT.burst(level, style(), self.position(), 6);
                for (ServerPlayer player : fighters(level)) {
                    if (player.distanceTo(self) <= 6 && harm(self, player, 11)) {
                        player.addEffect(new MobEffectInstance(MobEffects.POISON, 70));
                    }
                }
                sound(self, SoundEvents.HOGLIN_ATTACK, 0.5F);
            });
            BossKit.KIT.circle(level, style(), self.position(), 6, 22);
        }
        if (age % (int) (110 * haste) == 80) {
            roots(self, level);
        }
        if (phase >= 2 && age % (int) (150 * haste) == 100) {
            spores(self, level);
        }
    }

    private void adapt(Creature self, ServerLevel level) {
        if (age % 100 == 0) {
            for (int i = 0; i < suffered.length; i++) {
                suffered[i] *= 0.85F;
            }
        }
        if (age % 20 != 0) {
            return;
        }
        float total = suffered[0] + suffered[1] + suffered[2] + suffered[3];
        int leading = -1;
        for (int i = 0; i < 4; i++) {
            if (total >= 30 && suffered[i] / total > 0.45F) {
                leading = i;
            }
        }
        if (leading != hide) {
            hide = leading;
            if (hide >= 0) {
                announce(level, "message.atherium.boss.hide." + KINDS[hide]);
                sound(self, SoundEvents.TURTLE_EGG_CRACK, 0.5F);
            }
        }
    }

    boolean lay(Creature self, ServerLevel level) {
        for (int tries = 0; tries < 12; tries++) {
            Vec3 at = spot(level, self.getRandom().nextDouble() * Math.PI * 2, 8 + self.getRandom().nextDouble() * 6);
            BlockPos pos = BlockPos.containing(at.x, at.y + 0.1, at.z);
            if (level.getBlockState(pos).canBeReplaced() && level.getFluidState(pos).isEmpty()
                    && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                level.setBlock(pos, ModBlocks.get("brood_nest").defaultBlockState(), Block.UPDATE_ALL);
                nests.add(pos);
                BossKit.KIT.beam(level, style(), self.position().add(0, 2, 0), at.add(0, 0.5, 0), 20);
                BossKit.KIT.burst(level, style(), at, 2);
                sound(self, SoundEvents.SNIFFER_EGG_PLOP, 0.5F);
                return true;
            }
        }
        return false;
    }

    private void tend(Creature self, ServerLevel level) {
        if (age % 10 != 0) {
            return;
        }
        nests.removeIf(pos -> !level.getBlockState(pos).is(ModBlocks.get("brood_nest")));
        if (age % 20 == 0 && !nests.isEmpty()) {
            self.heal(1.5F * nests.size());
        }
        if (age % 180 == 0 && !nests.isEmpty() && Moves.minions(self, 40).stream().filter(m -> m instanceof Creature c
                && c.creature() == CreatureType.ENTROPY_HUSK).count() < 4) {
            BlockPos from = nests.get(self.getRandom().nextInt(nests.size()));
            var husk = ModEntities.creature(CreatureType.ENTROPY_HUSK).spawn(level, from.above(),
                    MobSpawnType.MOB_SUMMONED);
            if (husk != null) {
                husk.getPersistentData().putUUID("atherium:summoner", self.getUUID());
                husk.setTarget(self.getTarget());
            }
        }
    }

    private void roots(Creature self, ServerLevel level) {
        sound(self, SoundEvents.ROOTED_DIRT_BREAK, 0.5F);
        for (ServerPlayer player : fighters(level)) {
            if (player.isCreative()) {
                continue;
            }
            Vec3 from = self.position();
            Vec3 along = player.position().subtract(from).multiply(1, 0, 1);
            if (along.lengthSqr() < 1) {
                continue;
            }
            Vec3 to = player.position().add(along.normalize().scale(4));
            BossKit.KIT.line(level, style(), from, to, 0.9, 28);
            later(28, () -> {
                BossKit.KIT.beam(level, style(), from.add(0, 0.4, 0), to.add(0, 0.4, 0), 14);
                for (ServerPlayer caught : fighters(level)) {
                    if (distance(caught.position(), from, to) <= 1.2 && harm(self, caught, 8)) {
                        caught.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3));
                    }
                }
            });
        }
    }

    private void spores(Creature self, ServerLevel level) {
        sound(self, SoundEvents.PUFFER_FISH_BLOW_UP, 0.5F);
        for (int i = 0; i < 5 + phase; i++) {
            Vec3 at = i < 2 && !fighters(level).isEmpty()
                    ? fighters(level).get(self.getRandom().nextInt(fighters(level).size())).position()
                    : spot(level, self.getRandom().nextDouble() * Math.PI * 2, 3 + self.getRandom().nextDouble() * 12);
            circle(self, level, at, 2.4, 34 + i * 3, 9, () -> fighters(level).forEach(p -> {
                if (!p.isCreative() && p.position().distanceTo(at) <= 2.4) {
                    p.addEffect(new MobEffectInstance(MobEffects.POISON, 60));
                }
            }));
        }
    }

    @Override
    void cleanup(Creature self, ServerLevel level) {
        for (BlockPos pos : nests) {
            if (level.getBlockState(pos).is(ModBlocks.get("brood_nest"))) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        nests.clear();
        Moves.minions(self, 48).forEach(Mob::discard);
    }

    @Override
    void describe(Creature self, List<Vec3> points, List<Integer> numbers) {
        nests.forEach(n -> points.add(Vec3.atBottomCenterOf(n)));
        numbers.add(hide);
        numbers.add(exposed > 0 ? 1 : 0);
    }
}
