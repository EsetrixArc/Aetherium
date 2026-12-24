package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import static dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Moves.*;

import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.Entropy;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.RuneBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.item.FocusItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.MagicData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.School;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.ManaData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residues;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** The creatures that are not bosses. See Entities/ in the notes. */
final class Brains {
    static Brain create(CreatureType creature) {
        return switch (creature) {
            case AETHER_WISP -> new Wisp();
            case MANA_MOTH -> new Moth();
            case MOSS_TORTOISE -> new Tortoise();
            case STAR_JELLY -> new Jelly();
            case WANDERING_SCHOLAR -> new Scholar();
            case GOLEM_GUARDIAN -> new Guardian();
            case CRYSTAL_STAG -> new CrystalStag();
            case FAMILIAR_STRAY -> new Stray();
            case ENTROPY_HUSK -> new Husk();
            case SPELL_EATER -> new SpellEater();
            case MIMIC_GRIMOIRE -> new Mimic();
            case HOLLOW_CHOIR -> new Choir();
            case RUNE_CRAWLER -> new Crawler();
            case MAGE_ECHO -> new Echo();
            case LEY_DEVOURER -> new Bosses.LeyDevourer();
            case STORM_STAG -> new Bosses.StormStag();
            case BONE_CARAVAN -> new Bosses.BoneCaravan();
            case FAILED_APPRENTICE -> new Bosses.Apprentice();
            case LIVING_LIBRARY -> new Bosses.Library();
            case RUNE_COLOSSUS -> new Bosses.Colossus();
            case HOLLOW_KING -> new Bosses.HollowKing();
            case ONE_BEYOND -> new Bosses.OneBeyond();
            case PALE_ARCHITECT -> new Bosses.PaleArchitect();
            case SLEEPER_BELOW -> new Bosses.Sleeper();
            case STARLESS_MOTHER -> new Bosses.StarlessMother();
            case CAT -> new Cat();
            case RAVEN -> new Raven();
            case IMP -> new Imp();
            case SPORE_SPRITE -> new Sprite();
            case CLOCKWORK_OWL -> new Owl();
            case VOID_THING -> new VoidThing();
        };
    }

    // --- passive -------------------------------------------------------------

    /** A living gauge: swells where Aether is rich and drifts towards richer ground. */
    static final class Wisp implements Brain {
        @Override
        public void init(Creature self) {
            self.goalSelector.addGoal(1, new AvoidEntityGoal<>(self, Player.class, 6, 1, 1.4, LivingEntity::isSprinting));
        }

        @Override
        public void tick(Creature self, ServerLevel level) {
            if (every(self, 20)) {
                self.setModelScale(0.5F + RegionData.of(level).fraction(level, self.blockPosition()) * 0.8F);
            }
            if (every(self, 100)) {
                var regions = RegionData.of(level);
                BlockPos best = null;
                float richest = regions.aether(level, self.blockPosition()) + 1;
                for (int i = 0; i < 8; i++) {
                    BlockPos there = self.blockPosition().offset(self.getRandom().nextInt(129) - 64, 0,
                            self.getRandom().nextInt(129) - 64);
                    float aether = regions.aether(level, there);
                    if (aether > richest) {
                        richest = aether;
                        best = there;
                    }
                }
                if (best != null) {
                    self.getNavigation().moveTo(best.getX(), best.getY() + 2, best.getZ(), 0.8);
                }
            }
        }
    }

    /** Circles anyone who is brimming with mana or holding a focus. */
    static final class Moth implements Brain {
        @Override
        public void init(Creature self) {
            self.goalSelector.addGoal(1, new PanicGoal(self, 1.6));
        }

        @Override
        public void tick(Creature self, ServerLevel level) {
            if (!every(self, 5) || self.getLastHurtByMob() != null) {
                return;
            }
            for (Player player : near(self, Player.class, 16)) {
                boolean bright = player.getMainHandItem().getItem() instanceof FocusItem
                        || player instanceof ServerPlayer p && Mana.get(p).mana() > ManaData.max() * 0.9F;
                if (bright) {
                    double a = self.tickCount * 0.09 + self.getId();
                    self.getNavigation().stop();
                    self.getMoveControl().setWantedPosition(player.getX() + Math.cos(a) * 1.8,
                            player.getEyeY() + Math.sin(a * 1.7) * 0.5, player.getZ() + Math.sin(a) * 1.8, 1);
                    return;
                }
            }
        }
    }

    /** Hides in its shell when struck; its garden seeds whatever grows nearby. */
    static final class Tortoise implements Brain {
        private int hidden;

        @Override
        public void init(Creature self) {
            self.goalSelector.addGoal(3, new TemptGoal(self, 0.9, Ingredient.of(Items.MOSS_BLOCK), false));
        }

        @Override
        public float incoming(Creature self, DamageSource source, float amount) {
            boolean alreadyIn = hidden > 0;
            hidden = 100;
            self.setAction(Creature.Action.HIDDEN);
            return alreadyIn ? amount * 0.1F : amount;
        }

        @Override
        public void tick(Creature self, ServerLevel level) {
            if (hidden > 0) {
                self.getNavigation().stop();
                if (--hidden == 0) {
                    self.setAction(Creature.Action.IDLE);
                }
            } else if (every(self, 200)) {
                for (BlockPos pos : BlockPos.betweenClosed(self.blockPosition().offset(-3, -1, -3),
                        self.blockPosition().offset(3, 1, 3))) {
                    BlockState state = level.getBlockState(pos);
                    // Only crops and saplings: it should not bury a lawn in tall grass.
                    boolean plant = state.getBlock() instanceof net.minecraft.world.level.block.CropBlock
                            || state.is(net.minecraft.tags.BlockTags.SAPLINGS);
                    if (plant && state.getBlock() instanceof BonemealableBlock grow
                            && grow.isValidBonemealTarget(level, pos, state)) {
                        grow.performBonemeal(level, level.random, pos.immutable(), state);
                        particles(level, ParticleTypes.HAPPY_VILLAGER, pos.getCenter(), 8, 0.3);
                        break;
                    }
                }
            }
        }
    }

    /** Sinks to the ground by day, rises at night, and softens the fall of anyone who touches it. */
    static final class Jelly implements Brain {
        @Override
        public void tick(Creature self, ServerLevel level) {
            if (every(self, 40)) {
                int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, self.getBlockX(), self.getBlockZ());
                double height = ground + (level.isNight() ? 7 : 1.5);
                self.getNavigation().moveTo(self.getX() + self.getRandom().nextInt(9) - 4, height,
                        self.getZ() + self.getRandom().nextInt(9) - 4, 0.6);
            }
            for (Player player : near(self, Player.class, 0.4)) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100));
            }
        }

        @Override
        public float incoming(Creature self, DamageSource source, float amount) {
            self.push(0, 0.6, 0);
            return amount;
        }
    }

    // --- neutral -------------------------------------------------------------

    /** Trades pages for emeralds, keeps clear of monsters, and vanishes if you turn on them. */
    static final class Scholar implements Brain {
        private long sold;

        @Override
        public void init(Creature self) {
            self.goalSelector.addGoal(1, new AvoidEntityGoal<>(self, Monster.class, 10, 1, 1.3));
        }

        @Override
        public boolean melee() {
            return false;
        }

        @Override
        public boolean interact(Creature self, ServerPlayer player, InteractionHand hand) {
            var held = player.getItemInHand(hand);
            if (!held.is(Items.EMERALD) || self.level().getGameTime() - sold < 100) {
                return false;
            }
            sold = self.level().getGameTime();
            held.consume(1, player);
            self.spawnAtLocation(ModItems.stack("manuscript_page"));
            sound(self, SoundEvents.VILLAGER_YES, 1);
            return true;
        }

        @Override
        public void tick(Creature self, ServerLevel level) {
            LivingEntity threat = self.getTarget();
            if (threat != null && threat.isAlive() && every(self, 30) && !self.busy()) {
                self.windup(12, () -> {
                    bolt(self, threat, null, 0.8F, false);
                    teleport(self, 10);
                    if (self.distanceToSqr(threat) > 144) {
                        self.setTarget(null);
                        self.setLastHurtByMob(null);
                    }
                });
            }
        }
    }

    /** Stands watch over one spot and breaks up crowds of monsters. */
    static final class Guardian implements Brain {
        private int cooldown;

        @Override
        public void init(Creature self) {
            self.goalSelector.addGoal(4, new net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal(self, 0.9));
            self.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(self, Monster.class, true));
        }

        @Override
        public void tick(Creature self, ServerLevel level) {
            if (!self.hasRestriction()) {
                self.restrictTo(self.blockPosition(), 16);
            }
            if (cooldown > 0) {
                cooldown--;
            } else if (every(self, 10) && near(self, Monster.class, 4).size() >= 2
                    && self.windup(20, () -> slam(self, level, 5, 8))) {
                cooldown = 100;
            }
        }
    }

    /** Shy unless you approach quietly; charges if hurt; slowly gives Aether back to the land. */
    static final class CrystalStag implements Brain {
        @Override
        public void init(Creature self) {
            self.goalSelector.addGoal(3, new AvoidEntityGoal<>(self, Player.class, 10, 1, 1.5,
                    p -> !p.isCrouching() && self.getTarget() == null));
        }

        @Override
        public double chaseSpeed() {
            return 1.5;
        }

        @Override
        public void tick(Creature self, ServerLevel level) {
            if (every(self, 100)) {
                RegionData.of(level).drain(level, self.blockPosition(), -10, null);
                particles(level, ParticleTypes.END_ROD, self.position().add(0, self.getBbHeight(), 0), 4, 0.4);
            }
        }
    }

    /** A stray that joins whoever feeds it fish. */
    static final class Stray implements Brain {
        @Override
        public void init(Creature self) {
            self.goalSelector.addGoal(4, new TemptGoal(self, 1, Ingredient.of(Items.COD, Items.SALMON), true));
        }

        @Override
        public boolean interact(Creature self, ServerPlayer player, InteractionHand hand) {
            var held = player.getItemInHand(hand);
            if (self.ownerPlayer() != null || !(held.is(Items.COD) || held.is(Items.SALMON))) {
                return false;
            }
            held.consume(1, player);
            self.setOwner(player);
            particles(player.serverLevel(), ParticleTypes.HEART, self.position().add(0, 1, 0), 7, 0.3);
            return true;
        }
    }

    // --- hostile -------------------------------------------------------------

    /** Stronger on poisoned land, and leaves more poison behind. */
    static final class Husk implements Brain {
        @Override
        public void tick(Creature self, ServerLevel level) {
            if (every(self, 20) && RegionData.of(level).entropy(level, self.blockPosition()) > 25) {
                self.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 0, false, false));
                self.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 0, false, false));
            }
        }

        @Override
        public void onMelee(Creature self, LivingEntity target) {
            if (target instanceof ServerPlayer player) {
                Entropy.add(player, 6, School.OCCULT);
            }
        }

        @Override
        public void death(Creature self, ServerLevel level) {
            RegionData.of(level).addEntropy(level, self.blockPosition(), 8);
            particles(level, ParticleTypes.WITCH, self.position().add(0, 1, 0), 30, 0.6);
        }
    }

    /** Magic only feeds it: kill it with steel. */
    static final class SpellEater implements Brain {
        private int meals;

        private void eat(Creature self) {
            meals = Math.min(8, meals + 1);
            self.setModelScale(1 + meals * 0.12F);
            self.heal(6);
            self.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(self.creature().damage + meals);
            sound(self, SoundEvents.PLAYER_BURP, 0.6F);
            if (self.level() instanceof ServerLevel level) {
                particles(level, ParticleTypes.ENCHANT, self.position().add(0, 1, 0), 30, 0.6);
            }
        }

        @Override
        public float incoming(Creature self, DamageSource source, float amount) {
            if (source.is(dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellDamage.SPELL)) {
                eat(self);
                return 0;
            }
            return amount;
        }

        @Override
        public void tick(Creature self, ServerLevel level) {
            if (every(self, 2)) {
                for (ArcaneBolt bolt : near(self, ArcaneBolt.class, 2.5)) {
                    bolt.discard();
                    eat(self);
                }
            }
        }
    }

    /** Plays dead until someone comes close, then bites. */
    static final class Mimic implements Brain {
        private int bored;

        @Override
        public void init(Creature self) {
            sleep(self);
        }

        private void sleep(Creature self) {
            self.setAction(Creature.Action.HIDDEN);
            self.setTarget(null);
        }

        @Override
        public float incoming(Creature self, DamageSource source, float amount) {
            self.setAction(Creature.Action.IDLE);
            bored = 0;
            return amount;
        }

        @Override
        public double chaseSpeed() {
            return 1.3;
        }

        @Override
        public void tick(Creature self, ServerLevel level) {
            if (self.action() == Creature.Action.HIDDEN) {
                self.setTarget(null);
                self.getNavigation().stop();
                if (!players(self, 2).isEmpty()) {
                    self.setAction(Creature.Action.IDLE);
                    self.setTarget(players(self, 2).getFirst());
                    sound(self, SoundEvents.BOOK_PAGE_TURN, 0.6F);
                    self.push(0, 0.5, 0);
                }
                return;
            }
            LivingEntity target = self.getTarget();
            if (target == null) {
                if (++bored > 200) {
                    bored = 0;
                    sleep(self);
                }
            } else if (self.onGround() && every(self, 30) && self.distanceToSqr(target) < 36) {
                Vec3 leap = target.position().subtract(self.position()).normalize();
                self.setDeltaMovement(leap.x * 0.6, 0.45, leap.z * 0.6);
            }
        }
    }

    /** Hangs back and sings, which saps strength, speed and mana. */
    static final class Choir implements Brain {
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
            if (every(self, 10) && !self.busy()) {
                double distance = self.distanceTo(target);
                Vec3 to = target.position().subtract(self.position()).normalize();
                Vec3 goal = distance < 6 ? self.position().subtract(to.scale(5))
                        : distance > 11 ? target.position() : null;
                if (goal != null) {
                    self.getNavigation().moveTo(goal.x, target.getY() + 1.5, goal.z, 1);
                }
            }
            if (every(self, 100) && self.distanceTo(target) < 14) {
                self.windup(30, () -> {
                    sound(self, SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 0.5F);
                    for (Player player : players(self, 12)) {
                        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
                        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80));
                        if (player instanceof ServerPlayer server) {
                            Mana.tryConsume(server, Math.min(15, Mana.get(server).mana()));
                        }
                        beam(level, ParticleTypes.NOTE, self.getEyePosition(), player.getEyePosition());
                    }
                });
            }
        }
    }

    /** Seeks out rune arrays and eats them, if mob griefing is allowed. */
    static final class Crawler implements Brain {
        private BlockPos rune;

        @Override
        public void tick(Creature self, ServerLevel level) {
            if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) || self.getTarget() != null) {
                return;
            }
            if (every(self, 40)) {
                rune = BlockPos.findClosestMatch(self.blockPosition(), 10, 4,
                        p -> level.getBlockState(p).getBlock() instanceof RuneBlock).orElse(null);
                if (rune != null) {
                    self.getNavigation().moveTo(rune.getX() + 0.5, rune.getY(), rune.getZ() + 0.5, 1);
                }
            }
            if (rune != null && self.blockPosition().distManhattan(rune) <= 2 && every(self, 10)) {
                BlockPos eating = rune;
                self.windup(30, () -> {
                    if (level.getBlockState(eating).getBlock() instanceof RuneBlock) {
                        level.destroyBlock(eating, true, self);
                    }
                });
            }
        }
    }

    /** A dead mage who fights with whatever you cast most. */
    static final class Echo implements Brain {
        @Override
        public boolean melee() {
            return false;
        }

        private static String favourite(ServerPlayer player) {
            MagicData data = Magic.get(player);
            return data.known.stream()
                    .max(java.util.Comparator.comparingInt(s -> data.count("mastery." + s)))
                    .orElse("arcane_bolt");
        }

        @Override
        public void tick(Creature self, ServerLevel level) {
            if (!(self.getTarget() instanceof LivingEntity target)) {
                return;
            }
            self.getLookControl().setLookAt(target);
            double distance = self.distanceTo(target);
            if (distance < 4 && every(self, 40)) {
                teleport(self, 9);
            } else if (distance > 12 && every(self, 10)) {
                self.getNavigation().moveTo(target, 1);
            }
            if (every(self, 50) && distance < 18 && self.hasLineOfSight(target)) {
                String spell = target instanceof ServerPlayer player ? favourite(player) : "arcane_bolt";
                self.windup(20, () -> cast(self, level, target, spell));
            }
        }

        private static void cast(Creature self, ServerLevel level, LivingEntity target, String spell) {
            var magic = self.damageSources().indirectMagic(self, self);
            switch (spell) {
                case "fire_lash" -> {
                    beam(level, ParticleTypes.FLAME, self.getEyePosition(), target.getEyePosition());
                    target.hurt(magic, 5);
                    target.igniteForSeconds(3);
                }
                case "frost_burst", "root_snare" -> {
                    particles(level, ParticleTypes.SNOWFLAKE, target.position().add(0, 1, 0), 30, 0.5);
                    target.hurt(magic, 4);
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                }
                case "lifedrain" -> {
                    beam(level, ParticleTypes.DAMAGE_INDICATOR, target.getEyePosition(), self.getEyePosition());
                    target.hurt(magic, 5);
                    self.heal(5);
                }
                case "gravity_well", "telekinesis", "tentacle_grasp" -> {
                    Vec3 pull = self.position().subtract(target.position()).normalize();
                    target.push(pull.x, 0.4, pull.z);
                    target.hurtMarked = true;
                }
                case "blink" -> teleport(self, 8);
                default -> bolt(self, target, null, 1, false);
            }
        }
    }

    // --- familiars -----------------------------------------------------------

    /** Yowls when something hostile gets behind you. */
    static final class Cat implements Brain {
        @Override
        public void tick(Creature self, ServerLevel level) {
            ServerPlayer owner = self.ownerPlayer();
            if (owner == null || !every(self, 40)) {
                return;
            }
            for (Monster monster : near(self, Monster.class, 12)) {
                Vec3 to = monster.position().subtract(owner.position()).normalize();
                if (to.dot(owner.getLookAngle()) < -0.3) {
                    sound(self, SoundEvents.CAT_HISS, 1);
                    monster.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60));
                    break;
                }
            }
        }
    }

    /** Fetches loose items. */
    static final class Raven implements Brain {
        @Override
        public void tick(Creature self, ServerLevel level) {
            ServerPlayer owner = self.ownerPlayer();
            if (owner == null || self.sitting() || !every(self, 10)) {
                return;
            }
            for (ItemEntity item : near(self, ItemEntity.class, 10)) {
                // Leave fresh drops and things already at the owner's feet.
                if (item.hasPickUpDelay() || item.distanceToSqr(owner) < 9) {
                    continue;
                }
                if (self.distanceToSqr(item) < 2.5) {
                    item.teleportTo(owner.getX(), owner.getY(), owner.getZ());
                    sound(self, SoundEvents.PARROT_IMITATE_PHANTOM, 1.6F);
                } else {
                    self.getNavigation().moveTo(item, 1.3);
                }
                break;
            }
        }
    }

    /** Throws fire at your enemies. */
    static final class Imp implements Brain {
        @Override
        public void tick(Creature self, ServerLevel level) {
            ServerPlayer owner = self.ownerPlayer();
            LivingEntity target = self.getTarget();
            if (owner != null && target != null && every(self, 40) && self.distanceTo(target) < 12
                    && self.hasLineOfSight(target)) {
                self.windup(10, () -> {
                    beam(level, ParticleTypes.FLAME, self.getEyePosition(), target.getEyePosition());
                    if (target.hurt(self.damageSources().mobAttack(self), 3)) {
                        Residues.apply(target, Residue.BLAZE, owner, 3);
                    }
                });
            }
        }
    }

    /** Mends its owner a little at a time. */
    static final class Sprite implements Brain {
        @Override
        public boolean melee() {
            return false;
        }

        @Override
        public void tick(Creature self, ServerLevel level) {
            ServerPlayer owner = self.ownerPlayer();
            if (owner != null && every(self, 60) && owner.getHealth() < owner.getMaxHealth()
                    && self.distanceTo(owner) < 8) {
                owner.heal(1);
                beam(level, ParticleTypes.HAPPY_VILLAGER, self.getEyePosition(), owner.position().add(0, 1, 0));
            }
        }
    }

    /** Scouts: lights up every monster nearby. */
    static final class Owl implements Brain {
        @Override
        public void tick(Creature self, ServerLevel level) {
            if (self.ownerPlayer() != null && every(self, 100)) {
                var monsters = near(self, Monster.class, 24);
                monsters.forEach(m -> m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false)));
                if (!monsters.isEmpty()) {
                    sound(self, SoundEvents.NOTE_BLOCK_BELL.value(), 1.6F);
                }
            }
        }
    }

    /** Swallows projectiles aimed at its owner. */
    static final class VoidThing implements Brain {
        @Override
        public void tick(Creature self, ServerLevel level) {
            ServerPlayer owner = self.ownerPlayer();
            if (owner == null) {
                return;
            }
            var incoming = level.getEntitiesOfClass(Projectile.class, owner.getBoundingBox().inflate(4),
                    p -> p.getOwner() != owner && p.getOwner() != self && p.getDeltaMovement().lengthSqr() > 0.04);
            for (Projectile projectile : incoming) {
                particles(level, ParticleTypes.PORTAL, projectile.position(), 20, 0.2);
                sound(self, SoundEvents.ENDERMAN_TELEPORT, 1.8F);
                projectile.discard();
            }
        }
    }

    private Brains() {}
}
