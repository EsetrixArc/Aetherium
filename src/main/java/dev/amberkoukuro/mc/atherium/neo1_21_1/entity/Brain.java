package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** One creature's own behaviour. Each instance belongs to one mob, so fields are its memory. */
public interface Brain {
    default void init(Creature self) {}

    default void tick(Creature self, ServerLevel level) {}

    default boolean melee() {
        return true;
    }

    default double chaseSpeed() {
        return 1;
    }

    /** Returns the damage actually taken; zero or less ignores the hit. */
    default float incoming(Creature self, DamageSource source, float amount) {
        return amount;
    }

    default void onMelee(Creature self, LivingEntity target) {}

    default boolean interact(Creature self, ServerPlayer player, InteractionHand hand) {
        return false;
    }

    default void death(Creature self, ServerLevel level) {}

    /** Memory that must survive the world being closed. */
    default void save(CompoundTag tag) {}

    default void load(CompoundTag tag) {}

    default void save(Creature self, CompoundTag tag) {
        save(tag);
    }

    default void load(Creature self, CompoundTag tag) {
        load(tag);
    }
}
