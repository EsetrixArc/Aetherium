package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModBlocks;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

public final class SleeperFight extends GreatFight {
    private static final String OF = "atherium:fight", FALSE = "atherium:false";
    private static final int WAKING = 240;
    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("bossbar.atherium.stirring"),
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
    private float stirring;
    private int awake;
    private int anchorCount = -1;

    public static boolean reveal(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        var bosses = level.getEntitiesOfClass(Creature.class, player.getBoundingBox().inflate(40),
                c -> c.brain() instanceof SleeperFight fight && fight.centre() != null);
        if (bosses.isEmpty()) {
            return false;
        }
        if (!Mana.tryConsume(player, 10)) {
            player.displayClientMessage(Component.translatable("message.atherium.cast.no_mana"), true);
            return true;
        }
        for (Creature boss : bosses) {
            SleeperFight fight = (SleeperFight) boss.brain();
            fight.nightmares(boss, level).stream().filter(d -> !d.getPersistentData().getBoolean(FALSE))
                    .forEach(d -> d.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160)));
        }
        return true;
    }

    @Override
    BossKit.Style style() {
        return BossKit.Style.SLEEPER;
    }

    @Override
    boolean holdsStill() {
        return true;
    }

    @Override
    public void init(Creature self) {
        self.setAction(Creature.Action.HIDDEN);
    }

    @Override
    float weigh(Creature self, DamageSource source, float amount) {
        return awake > 0 ? amount * 1.5F : amount;
    }

    @Override
    void felt(Creature self, float amount) {
        if (awake == 0) {
            stirring += amount * 0.4F;
        }
    }

    @Override
    void act(Creature self, ServerLevel level) {
        drift(self, level);
        if (awake > 0) {
            rage(self, level);
        } else {
            self.setAction(Creature.Action.HIDDEN);
            dream(self, level);
            settle(self, level);
        }
        bar.setProgress(Math.clamp((awake > 0 ? awake * 100F / WAKING : stirring) / 100, 0, 1));
        bar.setColor(awake > 0 || stirring > 70 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.BLUE);
        bar.setName(Component.translatable(awake > 0 ? "bossbar.atherium.awake" : "bossbar.atherium.stirring"));
        if (age % 10 == 1) {
            List<ServerPlayer> here = fighters(level);
            here.forEach(bar::addPlayer);
            List.copyOf(bar.getPlayers()).stream().filter(p -> !here.contains(p)).forEach(bar::removePlayer);
        }
    }

    private void settle(Creature self, ServerLevel level) {
        for (ServerPlayer player : fighters(level)) {
            if (player.isSprinting() && !player.isCreative()) {
                stirring += 0.22F;
            }
        }
        stirring -= 0.12F + 0.07F * anchors(level);
        stirring = Math.clamp(stirring, 0, 100);
        if (stirring >= 100) {
            awake = WAKING;
            self.setAction(Creature.Action.IDLE);
            sound(self, SoundEvents.WARDEN_EMERGE, 0.5F);
            BossKit.KIT.burst(level, style(), self.position().add(0, 1, 0), 10);
            announce(level, "message.atherium.boss.wakes");
        }
    }

    private int anchors(ServerLevel level) {
        if (age % 20 != 0 && anchorCount >= 0) {
            return anchorCount;
        }
        int found = 0;
        var anchor = ModBlocks.get("lucid_anchor");
        BlockPos middle = centre();
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-18, -3, -18), middle.offset(18, 4, 18))) {
            if (level.getBlockState(pos).is(anchor)) {
                found++;
            }
        }
        return anchorCount = Math.min(3, found);
    }

    private void dream(Creature self, ServerLevel level) {
        int every = phase == 1 ? 90 : phase == 2 ? 74 : 60;
        if (age % every == every / 2) {
            if (age / every % 2 == 0) {
                sound(self, SoundEvents.ELDER_GUARDIAN_CURSE, 0.6F);
                wave(self, level, middle(), 0.42, 9);
                if (phase == 3) {
                    later(22, () -> wave(self, level, middle(), 0.42, 9));
                }
            } else {
                for (ServerPlayer player : fighters(level)) {
                    Vec3 at = player.position();
                    circle(self, level, at, 3.2, 30, 8, () -> slow(level, at, 3.2));
                }
            }
        }
        int often = phase == 1 ? 220 : phase == 2 ? 180 : 150;
        if (age % often == 40) {
            for (int i = 0; i <= phase; i++) {
                nightmare(self, level, self.getRandom().nextInt(3) == 0);
            }
            sound(self, SoundEvents.WARDEN_NEARBY_CLOSEST, 0.7F);
        }
    }

    private void slow(ServerLevel level, Vec3 at, double radius) {
        for (ServerPlayer player : fighters(level)) {
            if (!player.isCreative() && player.position().distanceTo(at) <= radius) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 2));
            }
        }
    }

    private void rage(Creature self, ServerLevel level) {
        awake--;
        if (awake % 36 == 30) {
            circle(self, level, self.position(), 7.5, 22, 14, null);
        }
        if (awake % 48 == 10) {
            for (ServerPlayer player : fighters(level)) {
                circle(self, level, player.position(), 3, 24, 10, null);
            }
        }
        if (awake % 60 == 0) {
            fighters(level).forEach(p -> p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 70)));
        }
        if (awake == 0) {
            stirring = 30;
            sound(self, SoundEvents.WARDEN_DIG, 0.6F);
            announce(level, "message.atherium.boss.sleeps");
        }
    }

    Creature nightmare(Creature self, ServerLevel level, boolean false_) {
        Vec3 at = spot(level, self.getRandom().nextDouble() * Math.PI * 2, 15).add(0, 1.2, 0);
        Creature dream = ModEntities.creature(CreatureType.NIGHTMARE).spawn(level, BlockPos.containing(at),
                MobSpawnType.MOB_SUMMONED);
        if (dream != null) {
            dream.setNoAi(true);
            dream.setNoGravity(true);
            dream.moveTo(at.x, at.y, at.z, 0, 0);
            dream.getPersistentData().putUUID(OF, self.getUUID());
            dream.getPersistentData().putBoolean(FALSE, false_);
            BossKit.KIT.burst(level, style(), at, 1.5);
        }
        return dream;
    }

    private List<Creature> nightmares(Creature self, ServerLevel level) {
        UUID id = self.getUUID();
        return level.getEntitiesOfClass(Creature.class, new AABB(centre()).inflate(24, 12, 24),
                c -> c.creature() == CreatureType.NIGHTMARE && c.getPersistentData().hasUUID(OF)
                        && c.getPersistentData().getUUID(OF).equals(id));
    }

    private void drift(Creature self, ServerLevel level) {
        for (Creature dream : nightmares(self, level)) {
            Vec3 to = self.position().add(0, 1, 0).subtract(dream.position());
            if (to.length() < 2.6) {
                if (!dream.getPersistentData().getBoolean(FALSE)) {
                    stirring += 22;
                }
                BossKit.KIT.burst(level, style(), dream.position(), 2);
                dream.discard();
                continue;
            }
            Vec3 step = dream.position().add(to.normalize().scale(0.065));
            float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
            dream.moveTo(step.x, step.y, step.z, yaw, 0);
            dream.setYBodyRot(yaw);
            dream.setYHeadRot(yaw);
        }
    }

    @Override
    public void unseen(Creature self, ServerPlayer player) {
        bar.removePlayer(player);
    }

    @Override
    void cleanup(Creature self, ServerLevel level) {
        nightmares(self, level).forEach(Creature::discard);
        bar.removeAllPlayers();
    }

    @Override
    void describe(Creature self, List<Vec3> points, List<Integer> numbers) {
        numbers.add((int) stirring);
        numbers.add(awake > 0 ? 1 : 0);
    }

    static final class Nightmare implements Brain {
        private static Creature sleeper(Creature self) {
            return self.level() instanceof ServerLevel level && self.getPersistentData().hasUUID(OF)
                    && level.getEntity(self.getPersistentData().getUUID(OF)) instanceof Creature boss
                    && boss.brain() instanceof SleeperFight ? boss : null;
        }

        @Override
        public float incoming(Creature self, DamageSource source, float amount) {
            if (source.getEntity() == null && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return 0;
            }
            if (!self.getPersistentData().getBoolean(FALSE)) {
                return amount;
            }
            Creature boss = sleeper(self);
            if (boss != null) {
                ((SleeperFight) boss.brain()).stirring += 8;
                BossKit.KIT.burst((ServerLevel) self.level(), BossKit.Style.SLEEPER, self.position(), 1.5);
            }
            self.discard();
            return 0;
        }

        @Override
        public void death(Creature self, ServerLevel level) {
            Creature boss = sleeper(self);
            if (boss != null) {
                SleeperFight fight = (SleeperFight) boss.brain();
                fight.stirring = Math.max(0, fight.stirring - 6);
            }
        }
    }
}
