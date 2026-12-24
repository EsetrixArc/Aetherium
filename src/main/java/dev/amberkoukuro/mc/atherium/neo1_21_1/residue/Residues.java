package dev.amberkoukuro.mc.atherium.neo1_21_1.residue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.Tags;

/** Applies Residues, their one-off effects and their reactions. */
public final class Residues {
    static final String CURRENT_DAMAGE = "atherium:currentDamage";
    private static final String REACTED_AT = "atherium:reactedAt";
    private static final String ENTROPY_UNTIL = "atherium:entropyBlockedUntil";

    public static int stacks(LivingEntity target, Residue residue) {
        MobEffectInstance instance = target.getEffect(residue.effect());
        if (instance == null && residue == Residue.ENTROPY) {
            instance = target.getEffect(ResidueEffects.WEAK_ENTROPY);
        }
        return instance == null ? 0 : instance.getAmplifier() + 1;
    }

    /** @param damage the damage of the hit that carried the Residue */
    public static void apply(LivingEntity target, Residue residue, ServerPlayer attacker, float damage) {
        if (!target.isAlive() || target == attacker || (target instanceof Player p && !attacker.canHarmPlayer(p))) {
            return;
        }
        long now = target.level().getGameTime();
        for (Residue other : Residue.values()) {
            Reaction reaction = other == residue ? null : Reaction.of(residue, other);
            if (reaction != null && stacks(target, other) > 0
                    && (!target.getPersistentData().contains(REACTED_AT)
                            || now - target.getPersistentData().getLong(REACTED_AT) >= 60)) {
                target.getPersistentData().putLong(REACTED_AT, now);
                react(target, reaction, stacks(target, other) + 1, attacker);
                remove(target, other);
                remove(target, residue);
                return;
            }
        }
        switch (residue) {
            case CURRENT -> chain(target, attacker, damage);
            case DEREFERENCE -> dereference(target);
            case ENTROPY -> applyEntropy(target);
            default -> stack(target, residue);
        }
    }

    private static void stack(LivingEntity target, Residue residue) {
        int stacks = Math.min(stacks(target, residue) + 1, residue.maxStacks);
        target.addEffect(new MobEffectInstance(residue.effect(), residue.durationTicks, stacks - 1));
    }

    private static void remove(LivingEntity target, Residue residue) {
        target.removeEffect(residue.effect());
        if (residue == Residue.ENTROPY) {
            target.removeEffect(ResidueEffects.WEAK_ENTROPY);
        }
    }

    /** Lasts 5 seconds; once it has worn off the target is immune for 10. */
    private static void applyEntropy(LivingEntity target) {
        long now = target.level().getGameTime();
        int current = stacks(target, Residue.ENTROPY);
        if (current == 0 && now < target.getPersistentData().getLong(ENTROPY_UNTIL)) {
            return;
        }
        if (current == 0) {
            target.getPersistentData().putLong(ENTROPY_UNTIL, now + Residue.ENTROPY.durationTicks + 200);
        }
        var effect = target instanceof Player || target.getType().is(Tags.EntityTypes.BOSSES)
                ? ResidueEffects.WEAK_ENTROPY : Residue.ENTROPY.effect();
        target.addEffect(new MobEffectInstance(effect, Residue.ENTROPY.durationTicks,
                Math.min(current + 1, Residue.ENTROPY.maxStacks) - 1));
        target.setHealth(Math.min(target.getHealth(), target.getMaxHealth()));
    }

    /** Jumps to up to five nearby enemies, stunning them and dealing 10% of the hit per second. */
    private static void chain(LivingEntity first, ServerPlayer attacker, float damage) {
        List<LivingEntity> targets = new ArrayList<>();
        targets.add(first);
        first.level().getEntitiesOfClass(LivingEntity.class, first.getBoundingBox().inflate(8),
                        e -> e != first && e != attacker && e.isAlive()
                                && (e instanceof Enemy || (e instanceof Player p && attacker.canHarmPlayer(p)
                                        && p.getLastHurtByMob() == attacker)))
                .stream()
                .sorted(java.util.Comparator.comparingDouble(first::distanceToSqr))
                .limit(4)
                .forEach(targets::add);
        for (LivingEntity target : targets) {
            target.getPersistentData().putFloat(CURRENT_DAMAGE, damage * 0.1F);
            target.addEffect(new MobEffectInstance(Residue.CURRENT.effect(), Residue.CURRENT.durationTicks));
            particles(target, ParticleTypes.ELECTRIC_SPARK);
        }
    }

    /** Strips buffs and swaps each one for a random debuff. */
    private static void dereference(LivingEntity target) {
        var buffs = target.getActiveEffects().stream()
                .map(MobEffectInstance::getEffect)
                .filter(e -> e.value().getCategory() == MobEffectCategory.BENEFICIAL)
                .toList();
        var debuffs = List.of(MobEffects.WEAKNESS, MobEffects.MOVEMENT_SLOWDOWN, MobEffects.GLOWING,
                Residue.BLAZE.effect(), Residue.FREEZE.effect());
        for (var buff : buffs) {
            target.removeEffect(buff);
            target.addEffect(new MobEffectInstance(debuffs.get(target.getRandom().nextInt(debuffs.size())), 100));
        }
        target.addEffect(new MobEffectInstance(Residue.DEREFERENCE.effect(), Residue.DEREFERENCE.durationTicks));
    }

    private static void react(LivingEntity target, Reaction reaction, int stacks, ServerPlayer attacker) {
        ServerLevel level = attacker.serverLevel();
        float half = target instanceof Player || target.getType().is(Tags.EntityTypes.BOSSES) ? 0.5F : 1;
        particles(target, ParticleTypes.FLASH);
        attacker.displayClientMessage(Component.translatable("reaction.atherium." + reaction.name().toLowerCase()), true);
        var burst = attacker.damageSources().indirectMagic(attacker, attacker);
        target.invulnerableTime = 0;
        switch (reaction) {
            case FRACTURE -> {
                target.hurt(burst, 3 * stacks * half);
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, (int) (40 * half)));
            }
            case OVERLOAD -> level.explode(attacker, target.getX(), target.getY(), target.getZ(), 2 * half,
                    Level.ExplosionInteraction.NONE);
            case STILLNESS -> target.getPersistentData().putLong("atherium:noHealUntil",
                    level.getGameTime() + (long) (120 * half));
            case SUSPEND -> {
                if (target instanceof Mob mob) {
                    mob.setNoAi(true);
                    mob.getPersistentData().putLong("atherium:suspendedUntil", level.getGameTime() + (long) (100 * half));
                }
            }
            case SHORT -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, (int) (80 * half), 3));
            case BURNOUT, BROADCAST -> {
                var buffs = target.getActiveEffects().stream()
                        .filter(e -> e.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL)
                        .map(MobEffectInstance::new)
                        .toList();
                buffs.forEach(buff -> {
                    target.removeEffect(buff.getEffect());
                    if (reaction == Reaction.BROADCAST) {
                        attacker.addEffect(buff);
                    } else {
                        target.invulnerableTime = 0;
                        target.hurt(burst, 4 * half);
                    }
                });
            }
            // TODO Cinder rot (permanent max health loss), Superconduct (frozen-only chain) and
            // Null (remove a mob ability) need their own mechanics; for now they only deal damage.
            case CINDER_ROT, SUPERCONDUCT, NULL -> target.hurt(burst, 2 * stacks * half);
        }
    }

    private static void particles(LivingEntity target, net.minecraft.core.particles.ParticleOptions type) {
        if (target.level() instanceof ServerLevel level) {
            level.sendParticles(type, target.getX(), target.getY() + target.getBbHeight() / 2, target.getZ(),
                    type == ParticleTypes.FLASH ? 1 : 12, 0.3, 0.3, 0.3, 0.05);
        }
    }

    private Residues() {}
}
