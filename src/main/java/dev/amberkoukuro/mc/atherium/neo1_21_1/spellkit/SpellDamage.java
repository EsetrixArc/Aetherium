package dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class SpellDamage {
    /** Everything that counts as spell damage: vanilla magic and every kit. */
    public static final TagKey<DamageType> SPELL = TagKey.create(Registries.DAMAGE_TYPE, Atherium.id("spell"));
    /** For kits that have no death message of their own. */
    public static final ResourceKey<DamageType> ARCANE = type("arcane_spell");

    /**
     * A damage type under {@code data/atherium/damage_type}. Make new ones with {@code spell_damage} in
     * assets-src/generate.py, which also tags them as spells.
     */
    public static ResourceKey<DamageType> type(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, Atherium.id(name));
    }

    public static boolean hurt(ServerPlayer owner, LivingEntity target, ResourceKey<DamageType> type, float amount,
            boolean knockback) {
        Vec3 motion = target.getDeltaMovement();
        boolean hurt = target.hurt(new DamageSource(owner.level().registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), owner), amount);
        if (hurt && target instanceof Player) {
            // Now it is a fight, and seeking attacks may follow it up.
            owner.setLastHurtMob(target);
        }
        if (hurt && !knockback && target.isAlive()) {
            // A dozen hits would otherwise bat their target out of reach.
            target.setDeltaMovement(motion);
            target.hurtMarked = true;
        }
        return hurt;
    }

    private SpellDamage() {}
}
