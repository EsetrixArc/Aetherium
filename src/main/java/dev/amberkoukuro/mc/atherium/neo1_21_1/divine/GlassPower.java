package dev.amberkoukuro.mc.atherium.neo1_21_1.divine;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellDamage;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Targeting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

final class GlassPower extends Power {
    static final double MIRROR = 3.5, REACH = 48;

    private static Vec3 middle(Entity e) {
        return e.position().add(0, e.getBbHeight() / 2, 0);
    }

    @Override
    void aura(ServerPlayer player) {
        for (Projectile shot : player.level().getEntitiesOfClass(Projectile.class,
                player.getBoundingBox().inflate(MIRROR), s -> NinefoldPower.incoming(player, s))) {
            Entity home = shot.getOwner();
            Vec3 way = home != null && home.isAlive()
                    ? middle(home).subtract(shot.position()).normalize()
                    : shot.getDeltaMovement().normalize().reverse();
            double speed = Math.max(1.4, shot.getDeltaMovement().length());
            shot.setOwner(player);
            shot.setDeltaMovement(way.scale(speed));
            shot.hasImpulse = true;
            shot.hurtMarked = true;
            show(player, Cue.of(Divinity.GLINT).at(shot.position()));
            sound(player, shot.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.5F, 1.4F);
        }
    }

    @Override
    void struck(ServerPlayer player, LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (!(source.getDirectEntity() instanceof LivingEntity attacker) || attacker != source.getEntity()
                || attacker == player || source.is(Divinity.DAMAGE) || source.is(SpellDamage.SPELL)) {
            return;
        }
        Divinity.KIT.hurt(player, attacker, event.getAmount(), true);
        event.setAmount(event.getAmount() * 0.5F);
        show(player, Cue.of(Divinity.GLINT).at(Power.middle(attacker)));
        sound(player, player.position(), SoundEvents.GLASS_HIT, 1, 1.5F);
    }

    @Override
    boolean miracle(ServerPlayer player) {
        LivingEntity other = Targeting.aim(player, REACH).target();
        if (other == null) {
            player.displayClientMessage(Component.translatable("divine.atherium.hall_of_glass.miracle.none"), true);
            return false;
        }
        Vec3 mine = player.position(), theirs = other.position();
        float missing = player.getMaxHealth() - player.getHealth();
        boolean great = Divinity.great(other);
        show(player, Cue.of(Divinity.EXCHANGE).at(Power.middle(player)).points(Power.middle(other)));
        if (!great && other.level().noCollision(other, other.getBoundingBox().move(mine.subtract(theirs)))
                && player.level().noCollision(player, player.getBoundingBox().move(theirs.subtract(mine)))) {
            player.teleportTo(theirs.x, theirs.y, theirs.z);
            other.teleportTo(mine.x, mine.y, mine.z);
            player.lookAt(EntityAnchorArgument.Anchor.EYES, mine.add(0, other.getEyeHeight(), 0));
        }
        if (missing >= 1 && Divinity.KIT.hurt(player, other,
                great ? Math.min(missing, other.getMaxHealth() * 0.25F) : missing, false)) {
            player.setHealth(player.getMaxHealth());
        }
        sound(player, mine, SoundEvents.ILLUSIONER_MIRROR_MOVE, 2, 1.3F);
        sound(player, theirs, SoundEvents.GLASS_BREAK, 1, 1.2F);
        return true;
    }

    @Override
    boolean defy(ServerPlayer player, DamageSource source) {
        Vec3 from = player.position();
        show(player, Cue.of(Divinity.SHARDS).at(Power.middle(player)));
        if (source.getEntity() instanceof LivingEntity attacker && attacker != player && attacker.isAlive()) {
            Vec3 back = Vec3.directionFromRotation(0, attacker.getYRot()).scale(-(attacker.getBbWidth() + 1.5));
            Vec3 to = attacker.position().add(back);
            if (player.level().noCollision(player, player.getBoundingBox().move(to.subtract(from)))
                    && player.distanceTo(attacker) < 32) {
                player.teleportTo(to.x, to.y, to.z);
            }
        }
        player.setHealth(player.getMaxHealth());
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80, 0, false, false, true));
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32),
                m -> m.getTarget() == player)) {
            mob.setTarget(null);
        }
        sound(player, from, SoundEvents.GLASS_BREAK, 2, 0.8F);
        sound(player, player.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.5F, 1);
        return true;
    }
}
