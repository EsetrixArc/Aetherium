package dev.amberkoukuro.mc.atherium.neo1_21_1.residue;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The mod's own crits. Crit damage is the bonus: 1.5 means a crit deals 2.5x. */
public final class Crits {
    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(Registries.ATTRIBUTE, Atherium.MODID);
    public static final DeferredHolder<Attribute, Attribute> CHANCE = register("crit_chance", 0.05, 10);
    public static final DeferredHolder<Attribute, Attribute> DAMAGE = register("crit_damage", 1.5, 100);

    private static DeferredHolder<Attribute, Attribute> register(String name, double base, double max) {
        return ATTRIBUTES.register(name, () -> new RangedAttribute("attribute.atherium." + name, base, 0, max)
                .setSyncable(true));
    }

    public static void addToPlayers(EntityAttributeModificationEvent event) {
        event.add(EntityType.PLAYER, CHANCE);
        event.add(EntityType.PLAYER, DAMAGE);
    }

    /** Each Freeze stack on the target adds 10% chance. */
    public static float chance(ServerPlayer attacker, LivingEntity target) {
        return (float) attacker.getAttributeValue(CHANCE) + 0.1F * Residues.stacks(target, Residue.FREEZE);
    }

    /** Chance past 100% is added to the crit damage bonus. */
    public static float bonus(ServerPlayer attacker, float chance) {
        return (float) attacker.getAttributeValue(DAMAGE) + Math.max(0, chance - 1);
    }

    static void roll(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker) || attacker == event.getEntity()) {
            return;
        }
        LivingEntity target = event.getEntity();
        float chance = chance(attacker, target);
        if (attacker.getRandom().nextFloat() < chance) {
            event.setAmount(event.getAmount() * (1 + bonus(attacker, chance)));
            attacker.serverLevel().sendParticles(ParticleTypes.CRIT, target.getX(),
                    target.getY() + target.getBbHeight() * 0.7, target.getZ(), 12, 0.3, 0.3, 0.3, 0.2);
        }
    }

    private Crits() {}
}
