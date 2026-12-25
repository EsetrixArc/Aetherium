package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;

import java.util.UUID;

final class LeviathanProps {
    static final String OF = "atherium:of_leviathan";

    private LeviathanProps() {
    }

    static final class Anchor implements Brain {
        @Override
        public float incoming(Creature self, DamageSource source, float amount) {
            return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? amount : 0;
        }

        @Override
        public boolean melee() {
            return false;
        }

        @Override
        public boolean interact(Creature self, ServerPlayer player, InteractionHand hand) {
            if (self.getPersistentData().hasUUID(OF)) {
                UUID id = self.getPersistentData().getUUID(OF);
                if (player.serverLevel().getEntity(id) instanceof Creature boss
                        && boss.brain() instanceof LeviathanFight fight) {
                    fight.devouring.light(boss, player.serverLevel(), self, player);
                }
            }
            return true;
        }
    }

    static final class Thing implements Brain {
        @Override
        public float incoming(Creature self, DamageSource source, float amount) {
            return source.getEntity() == null && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? 0 : amount;
        }

        @Override
        public boolean melee() {
            return false;
        }

        @Override
        public void death(Creature self, ServerLevel level) {
            BossKit.KIT.burst(level, BossKit.Style.LEVIATHAN, self.position().add(0, self.getBbHeight() / 2, 0), 2);
        }
    }
}
