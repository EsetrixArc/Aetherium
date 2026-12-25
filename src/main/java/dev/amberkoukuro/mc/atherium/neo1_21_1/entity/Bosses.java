package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModEntities;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.world.KingSeats;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import static dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Moves.*;

final class Bosses {
    private Bosses() {
    }

    static final class LeyDevourer implements Brain {
        @Override
        public float incoming(Creature self, DamageSource source, float amount) {
            ServerLevel level = (ServerLevel) self.level();
            return RegionData.of(level).fraction(level, self.blockPosition()) < 0.25F ? amount * 1.5F : amount;
        }

        @Override
        public void tick(Creature self, ServerLevel level) {
            if (every(self, 20) && RegionData.of(level).drain(level, self.blockPosition(), 15, "ley devourer") > 1) {
                self.heal(2);
                particles(level, ParticleTypes.ENCHANT, self.position().add(0, 1.2, 0), 25, 1.5);
            }
            if (self.getTarget() != null && every(self, 140)) {
                sound(self, SoundEvents.WARDEN_SONIC_CHARGE, 0.8F);
                BossKit.KIT.circle(level, BossKit.Style.DEVOURER, self.position(), 16, 40);
                self.windup(40, () -> {
                    BossKit.KIT.wave(level, BossKit.Style.DEVOURER, self.position(), 1.2, 16);
                    for (Player player : players(self, 16)) {
                        Vec3 pull = self.position().subtract(player.position()).normalize();
                        player.push(pull.x * 1.4, 0.35, pull.z * 1.4);
                        player.hurtMarked = true;
                        beam(level, ParticleTypes.SOUL_FIRE_FLAME, player.position().add(0, 1, 0),
                                self.position().add(0, 1.2, 0));
                    }
                });
            }
        }
    }

    static final class StormStag implements Brain {
        @Override
        public double chaseSpeed() {
            return 1.2;
        }

        @Override
        public void tick(Creature self, ServerLevel level) {
            LivingEntity target = self.getTarget();
            if (target == null || self.busy()) {
                return;
            }
            if (every(self, 90) && self.distanceTo(target) > 5) {
                sound(self, SoundEvents.RAVAGER_ROAR, 1.5F);
                Vec3 ahead = target.position().subtract(self.position()).multiply(1, 0, 1).normalize();
                BossKit.KIT.line(level, BossKit.Style.STAG, self.position(),
                        target.position().add(ahead.scale(3)), 1.4, 20);
                self.windup(20, () -> {
                    Vec3 dash = target.position().subtract(self.position()).normalize().scale(2.2);
                    self.setDeltaMovement(dash.x, 0.35, dash.z);
                    self.hurtMarked = true;
                });
            } else if (every(self, 130)) {
                Vec3 marked = target.position();
                BossKit.KIT.circle(level, BossKit.Style.STAG, marked, 2.25, 30);
                self.windup(30, () -> {
                    LightningBolt strike = EntityType.LIGHTNING_BOLT.create(level);
                    strike.moveTo(marked);
                    strike.setVisualOnly(true);
                    level.addFreshEntity(strike);
                    for (Player player : players(self, 40)) {
                        if (player.position().distanceToSqr(marked) < 5) {
                            player.hurt(self.damageSources().lightningBolt(), 9);
                        }
                    }
                });
            }
        }
    }

    static final class BoneCaravan implements Brain {
        @Override
        public double chaseSpeed() {
            return 0.7;
        }

        @Override
        public void tick(Creature self, ServerLevel level) {
            if (self.getTarget() == null) {
                return;
            }
            if (every(self, 160) && minions(self, 32).size() < 4) {
                self.windup(30, () -> summon(self, level, EntityType.SKELETON));
            } else if (every(self, 80) && !players(self, 5).isEmpty()) {
                BossKit.KIT.circle(level, BossKit.Style.CARAVAN, self.position(), 6, 20);
                self.windup(20, () -> {
                    slam(self, level, 6, 8);
                    BossKit.KIT.wave(level, BossKit.Style.CARAVAN, self.position(), 0.8, 6);
                });
            }
        }
    }

    static final class Apprentice implements Brain {
        @Override
        public boolean melee() {
            return false;
        }

        @Override
        public void tick(Creature self, ServerLevel level) {
            LivingEntity target = self.getTarget();
            if (target == null) {
                return;
            }
            self.getLookControl().setLookAt(target);
            if (every(self, 10) && self.distanceTo(target) > 12) {
                self.getNavigation().moveTo(target, 1);
            }
            if (!every(self, 35)) {
                return;
            }
            self.windup(18, () -> {
                var random = self.getRandom();
                if (random.nextInt(5) == 0) {
                    switch (random.nextInt(3)) {
                        case 0 -> self.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40));
                        case 1 -> teleport(self, 14);
                        default -> self.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200));
                    }
                    sound(self, SoundEvents.FIRE_EXTINGUISH, 1.4F);
                    particles(level, ParticleTypes.LARGE_SMOKE, self.getEyePosition(), 20, 0.3);
                    return;
                }
                switch (random.nextInt(4)) {
                    case 0 -> bolt(self, target, Residue.BLAZE, 1, false);
                    case 1 -> bolt(self, target, Residue.FREEZE, 0.8F, false);
                    case 2 -> {
                        for (int i = 0; i < 3; i++) {
                            bolt(self, target, null, 0.5F, true);
                        }
                    }
                    default -> teleport(self, 8);
                }
            });
        }
    }

    static final class Library implements Brain {
        private boolean opened;

        @Override
        public void save(CompoundTag tag) {
            tag.putBoolean("opened", opened);
        }

        @Override
        public void load(CompoundTag tag) {
            opened = tag.getBoolean("opened");
        }

        @Override
        public void tick(Creature self, ServerLevel level) {
            LivingEntity target = self.getTarget();
            if (target == null) {
                return;
            }
            if (!opened && self.getHealth() < self.getMaxHealth() / 2) {
                opened = true;
                for (int i = 0; i < 3; i++) {
                    summon(self, level, ModEntities.creature(CreatureType.MIMIC_GRIMOIRE));
                }
                sound(self, SoundEvents.BOOK_PAGE_TURN, 0.5F);
            }
            if (every(self, 45) && self.distanceTo(target) > 4) {
                self.windup(15, () -> {
                    Residue[] ink = {Residue.BLAZE, Residue.FREEZE, Residue.CURRENT, Residue.ENTROPY};
                    bolt(self, target, ink[self.getRandom().nextInt(ink.length)], 0.8F, false);
                });
            }
        }
    }

    static final class Colossus implements Brain {
        private int clock;

        @Override
        public float incoming(Creature self, DamageSource source, float amount) {
            if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || self.action() == Creature.Action.EXPOSED) {
                return amount;
            }
            sound(self, SoundEvents.ANVIL_LAND, 1.8F);
            return amount * 0.25F;
        }

        @Override
        public double chaseSpeed() {
            return 0.8;
        }

        @Override
        public void tick(Creature self, ServerLevel level) {
            if (self.getTarget() == null || self.busy()) {
                return;
            }
            clock = (clock + 1) % 300;
            if (clock >= 220) {
                self.setAction(Creature.Action.EXPOSED);
                self.getNavigation().stop();
            } else {
                if (self.action() == Creature.Action.EXPOSED) {
                    self.setAction(Creature.Action.IDLE);
                }
                if (clock % 90 == 60) {
                    self.windup(25, () -> slam(self, level, 7, 10));
                }
            }
        }
    }

    static final class HollowKing implements Brain {
        static final int COURT_COOLDOWN = 90 * 20;

        final KingEncounter encounter = new KingEncounter();
        private int cooldown;
        private boolean standing;
        private int wave;

        private static void announce(Creature self, String key) {
            near(self, Player.class, 48).forEach(p -> p.displayClientMessage(Component.translatable(key), true));
        }

        void newFight() {
            cooldown = 0;
            standing = false;
            wave = 0;
        }

        @Override
        public float incoming(Creature self, DamageSource source, float amount) {
            KingEncounter.Stage stage = self.stage();
            if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && stage != KingEncounter.Stage.NONE
                    && stage != KingEncounter.Stage.FIGHT) {
                return 0;
            }
            if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || minions(self, 64).isEmpty()) {
                return amount;
            }
            if (source.getEntity() instanceof Player player) {
                player.displayClientMessage(Component.translatable("message.atherium.court"), true);
            }
            return 0;
        }

        @Override
        public double chaseSpeed() {
            return 0.7;
        }

        @Override
        public void tick(Creature self, ServerLevel level) {
            if (self.stage() != KingEncounter.Stage.NONE) {
                encounter.tick(self, level);
                if (self.stage() != KingEncounter.Stage.FIGHT) {
                    return;
                }
            }
            var court = minions(self, 64);
            if (!court.isEmpty()) {
                standing = true;
                if (every(self, 20)) {
                    court.forEach(m -> beam(level, ParticleTypes.SOUL, m.position().add(0, 1, 0),
                            self.position().add(0, 2, 0)));
                }
                return;
            }
            if (standing) {
                standing = false;
                cooldown = COURT_COOLDOWN;
                announce(self, "message.atherium.court_fallen");
                sound(self, SoundEvents.BELL_BLOCK, 0.4F);
            }
            if (cooldown > 0) {
                cooldown--;
                if (self.getTarget() != null && every(self, 100) && !players(self, 5).isEmpty()) {
                    self.windup(25, () -> slam(self, level, 5, 10));
                }
            } else if (self.getTarget() != null && self.windup(40, () -> {
                Court.summon(self, level, wave++);
                sound(self, SoundEvents.BELL_BLOCK, 0.5F);
            })) {
                announce(self, "message.atherium.court_returns");
            }
        }

        @Override
        public void death(Creature self, ServerLevel level) {
            if (self.stage() != KingEncounter.Stage.NONE) {
                KingEncounter.lowerWard(level, self.arena());
                KingSeats.of(level).died(level, self.arena());
            }
            minions(self, 64).forEach(m -> {
                particles(level, ParticleTypes.SOUL, m.position().add(0, 1, 0), 20, 0.4);
                m.discard();
            });
        }

        @Override
        public void save(CompoundTag tag) {
            tag.putInt("court_cooldown", cooldown);
            tag.putBoolean("court_standing", standing);
            tag.putInt("court_wave", wave);
        }

        @Override
        public void save(Creature self, CompoundTag tag) {
            save(tag);
            encounter.save(self, tag);
        }

        @Override
        public void load(Creature self, CompoundTag tag) {
            load(tag);
            encounter.load(self, tag);
        }

        @Override
        public void load(CompoundTag tag) {
            cooldown = tag.getInt("court_cooldown");
            standing = tag.getBoolean("court_standing");
            wave = tag.getInt("court_wave");
        }
    }
}
