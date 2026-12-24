package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModComponents;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModEntities;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residue;
import java.util.ArrayDeque;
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


/** Field bosses, mini bosses and the five true bosses. */
final class Bosses {
    private static boolean isMagic(DamageSource source) {
        return source.is(dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellDamage.SPELL);
    }

    // --- field bosses ----------------------------------------------------------

    /** Feeds on the nexus it sits on. Starve the land and it weakens. */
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
                self.windup(40, () -> {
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

    /** Charges, and calls lightning onto the spot where you are standing. */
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
                self.windup(20, () -> {
                    Vec3 dash = target.position().subtract(self.position()).normalize().scale(2.2);
                    self.setDeltaMovement(dash.x, 0.35, dash.z);
                    self.hurtMarked = true;
                });
            } else if (every(self, 130)) {
                Vec3 marked = target.position();
                for (int i = 0; i < 24; i++) {
                    double a = Math.PI * 2 * i / 24;
                    particles(level, ParticleTypes.ELECTRIC_SPARK,
                            marked.add(Math.cos(a) * 2, 0.2, Math.sin(a) * 2), 3, 0.05);
                }
                self.windup(30, () -> {
                    // Visual only, so the fight does not burn the forest down.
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

    /** A walking graveyard: sends out escorts and stamps on anyone underfoot. */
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
                self.windup(20, () -> slam(self, level, 6, 8));
            }
        }
    }

    // --- mini bosses -----------------------------------------------------------

    /** Casts at random and sometimes gets it wrong. */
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

    /** Hurls pages; torn in half, it lets the mimics out. */
    static final class Library implements Brain {
        private boolean opened;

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

    /** Its rune slabs turn most blows aside, until it has to lower them to recharge. */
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

    // --- true bosses -----------------------------------------------------------

    /**
     * Cannot be hurt while any of his court still stands. Once the last one falls he has to fight alone
     * for a minute and a half before he can raise another.
     */
    static final class HollowKing implements Brain {
        static final int COURT_COOLDOWN = 90 * 20;

        final KingEncounter encounter = new KingEncounter();
        private int cooldown;
        private boolean standing;
        /** Which half of the court answers next. */
        private int wave;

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
                // Alone, he has to use the sword himself.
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

        private static void announce(Creature self, String key) {
            near(self, Player.class, 48).forEach(p -> p.displayClientMessage(Component.translatable(key), true));
        }

        /** The court crumbles with its king. */
        @Override
        public void death(Creature self, ServerLevel level) {
            if (self.stage() != KingEncounter.Stage.NONE) {
                KingEncounter.lowerWard(level, self.arena());
                dev.amberkoukuro.mc.atherium.neo1_21_1.world.KingSeats.of(level).died(level, self.arena());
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

    /** His blows land before you see them, at the place you stood a moment ago. */
    static final class OneBeyond implements Brain {
        private final ArrayDeque<Vec3> trail = new ArrayDeque<>();
        private boolean rewound;

        @Override
        public boolean melee() {
            return false;
        }

        @Override
        public void tick(Creature self, ServerLevel level) {
            LivingEntity target = self.getTarget();
            if (target == null) {
                trail.clear();
                return;
            }
            self.getLookControl().setLookAt(target);
            trail.add(target.position());
            if (trail.size() > 40) {
                trail.removeFirst();
            }
            if (every(self, 60) && trail.size() >= 40) {
                Vec3 then = trail.getFirst();
                // Effect first...
                for (Player player : players(self, 40)) {
                    if (player.position().distanceToSqr(then) < 6) {
                        player.hurt(self.damageSources().indirectMagic(self, self), 8);
                    }
                }
                particles(level, ParticleTypes.EXPLOSION, then.add(0, 1, 0), 3, 0.6);
                // ...then the cause.
                self.windup(15, () -> beam(level, ParticleTypes.END_ROD, self.position().add(0, 1.4, 0), then));
            } else if (every(self, 140)) {
                teleport(self, 10);
            }
            if (!rewound && self.getHealth() < self.getMaxHealth() * 0.4F) {
                rewound = true;
                self.setHealth(self.getMaxHealth() * 0.65F);
                sound(self, SoundEvents.BEACON_DEACTIVATE, 0.5F);
                particles(level, ParticleTypes.REVERSE_PORTAL, self.position().add(0, 1.4, 0), 200, 1.5);
            }
        }
    }

    /** Folds the room around itself and throws geometry at you. */
    static final class PaleArchitect implements Brain {
        @Override
        public double chaseSpeed() {
            return 0.8;
        }

        @Override
        public void tick(Creature self, ServerLevel level) {
            LivingEntity target = self.getTarget();
            if (target == null) {
                return;
            }
            if (every(self, 120)) {
                sound(self, SoundEvents.PISTON_EXTEND, 0.5F);
                self.windup(30, () -> fold(self, level));
            } else if (every(self, 45) && self.distanceTo(target) > 4) {
                self.windup(12, () -> bolt(self, target, null, 1.2F, true));
            }
        }

        /** Turns everyone a quarter circle about the Architect, where there is room to put them. */
        private static void fold(Creature self, ServerLevel level) {
            for (Player player : players(self, 16)) {
                Vec3 from = player.position().subtract(self.position());
                Vec3 to = self.position().add(-from.z, from.y, from.x);
                Vec3 move = to.subtract(player.position());
                if (level.noCollision(player, player.getBoundingBox().move(move))) {
                    particles(level, ParticleTypes.END_ROD, player.position().add(0, 1, 0), 20, 0.4);
                    player.teleportTo(to.x, to.y, to.z);
                    particles(level, ParticleTypes.END_ROD, to.add(0, 1, 0), 20, 0.4);
                }
            }
        }
    }

    /**
     * It does not want to wake. Keep quiet (no sprinting, casting or hitting it) and it sinks back to
     * sleep, where the fight can be won slowly; wake it and the nightmares start.
     */
    static final class Sleeper implements Brain {
        private float stirring;

        @Override
        public void init(Creature self) {
            self.setAction(Creature.Action.HIDDEN);
        }

        private boolean asleep(Creature self) {
            return stirring < 100;
        }

        @Override
        public float incoming(Creature self, DamageSource source, float amount) {
            stirring += amount;
            return amount;
        }

        @Override
        public void tick(Creature self, ServerLevel level) {
            for (Player player : players(self, 16)) {
                if (player.isSprinting()) {
                    stirring += 0.6F;
                }
                Long cast = player.getMainHandItem().get(ModComponents.LAST_CAST);
                if (cast != null && level.getGameTime() - cast == 1) {
                    stirring += 20;
                }
            }
            stirring = Math.clamp(stirring - 0.15F, 0, 200);
            if (asleep(self)) {
                if (!self.busy()) {
                    self.setAction(Creature.Action.HIDDEN);
                }
                self.setTarget(null);
                self.getNavigation().stop();
                return;
            }
            if (self.action() == Creature.Action.HIDDEN) {
                self.setAction(Creature.Action.IDLE);
                sound(self, SoundEvents.WARDEN_EMERGE, 0.7F);
            }
            if (every(self, 100)) {
                players(self, 24).forEach(p -> p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80)));
            }
            if (every(self, 70) && !players(self, 7).isEmpty()) {
                self.windup(25, () -> slam(self, level, 7, 9));
            }
        }
    }

    /** Grows armour against whatever you lean on. Vary your attacks. */
    static final class StarlessMother implements Brain {
        private final float[] suffered = new float[4];

        private static int kind(DamageSource source) {
            return source.is(DamageTypeTags.IS_FIRE) ? 0 : isMagic(source) ? 1
                    : source.is(DamageTypeTags.IS_PROJECTILE) ? 2 : 3;
        }

        @Override
        public float incoming(Creature self, DamageSource source, float amount) {
            if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return amount;
            }
            int kind = kind(source);
            float total = suffered[0] + suffered[1] + suffered[2] + suffered[3];
            float share = total < 30 ? 0 : suffered[kind] / total;
            suffered[kind] += amount;
            return amount * (1 - share * 0.7F);
        }

        @Override
        public double chaseSpeed() {
            return 0.8;
        }

        @Override
        public void tick(Creature self, ServerLevel level) {
            if (self.getTarget() == null) {
                return;
            }
            // Old adaptations fade.
            if (every(self, 100)) {
                for (int i = 0; i < suffered.length; i++) {
                    suffered[i] *= 0.85F;
                }
            }
            if (every(self, 180) && minions(self, 32).size() < 3) {
                self.windup(30, () -> summon(self, level, ModEntities.creature(CreatureType.ENTROPY_HUSK)));
            } else if (every(self, 90) && !players(self, 6).isEmpty()) {
                self.windup(20, () -> {
                    slam(self, level, 6, 7);
                    players(self, 6).forEach(p -> p.addEffect(new MobEffectInstance(MobEffects.POISON, 80)));
                });
            }
        }
    }

    private Bosses() {}
}
