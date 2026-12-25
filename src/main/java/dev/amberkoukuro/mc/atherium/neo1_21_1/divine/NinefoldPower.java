package dev.amberkoukuro.mc.atherium.neo1_21_1.divine;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.*;

final class NinefoldPower extends Power {
    static final int SWORDS = 8, REFORGE = 1200;
    static final double WARD = 4.5, CUT_LENGTH = 40, CUT_HALF = 2.5;
    static final int PARTED = 300;
    private final Map<UUID, Lives> lives = new HashMap<>();

    static boolean incoming(ServerPlayer player, Projectile shot) {
        Vec3 way = shot.getDeltaMovement();
        return shot.getOwner() != player && way.lengthSqr() > 0.004
                && way.dot(middle(player).subtract(shot.position())) > 0;
    }

    private static boolean pickedUp(Mob mob) {
        var chances = mob.saveWithoutId(new CompoundTag()).getList("HandDropChances", Tag.TAG_FLOAT);
        return !chances.isEmpty() && chances.getFloat(0) > 1;
    }

    @Override
    void aura(ServerPlayer player) {
        for (Projectile shot : player.level().getEntitiesOfClass(Projectile.class,
                player.getBoundingBox().inflate(WARD), s -> incoming(player, s))) {
            show(player, Cue.of(Divinity.CUT).at(shot.position()));
            sound(player, shot.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F, 1.7F);
            shot.discard();
        }
    }

    @Override
    void struck(ServerPlayer player, LivingIncomingDamageEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof Mob mob) || mob != event.getSource().getEntity()
                || Divinity.great(mob)) {
            return;
        }
        ItemStack weapon = mob.getMainHandItem();
        if (!weapon.isEmpty()) {
            ItemStack dropped = weapon.copy();
            if (!pickedUp(mob) && dropped.isDamageableItem()) {
                dropped.setDamageValue(dropped.getMaxDamage() - 1);
            }
            mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            mob.spawnAtLocation(dropped, 1);
            show(player, Cue.of(Divinity.CUT).at(middle(mob)));
            sound(player, mob.position(), SoundEvents.SHIELD_BREAK, 1, 1.3F);
        }
        Vec3 away = Targeting.heading(player, mob.position().subtract(player.position()));
        SpellKit.shove(mob, away.x * 0.9, 0.35, away.z * 0.9);
    }

    @Override
    boolean defy(ServerPlayer player, DamageSource source) {
        Lives l = lives.computeIfAbsent(player.getUUID(), id -> new Lives());
        if (l.broken >= SWORDS) {
            return false;
        }
        if (l.broken == 0) {
            l.reforgeAt = SpellKit.now(player) + REFORGE;
        }
        show(player, Cue.of(Divinity.BROKEN).at(middle(player)).value(l.broken));
        l.broken++;
        sound(player, player.position(), SoundEvents.ANVIL_LAND, 0.7F, 1.6F);
        sound(player, player.position(), SoundEvents.TOTEM_USE, 0.6F, 1.5F);
        return true;
    }

    @Override
    void linger(ServerPlayer player) {
        Lives l = lives.get(player.getUUID());
        if (l == null || l.broken == 0 || SpellKit.now(player) < l.reforgeAt) {
            return;
        }
        l.broken--;
        l.reforgeAt = SpellKit.now(player) + REFORGE;
        show(player, Cue.of(Divinity.REFORGED).at(middle(player)));
        sound(player, player.position(), SoundEvents.ANVIL_USE, 0.4F, 1.8F);
    }

    int swords(ServerPlayer player) {
        Lives l = lives.get(player.getUUID());
        return SWORDS - (l == null ? 0 : l.broken);
    }

    @Override
    int[] numbers(ServerPlayer player) {
        Lives l = lives.get(player.getUUID());
        return new int[]{swords(player),
                l == null || l.broken == 0 ? 0 : (int) Math.max(0, l.reforgeAt - SpellKit.now(player))};
    }

    @Override
    boolean miracle(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 from = player.position();
        Vec3 way = Targeting.heading(player, player.getLookAngle());
        Vec3 side = new Vec3(-way.z, 0, way.x);
        AABB along = new AABB(from, from.add(way.scale(CUT_LENGTH))).inflate(CUT_HALF + 2, 6, CUT_HALF + 2);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, along,
                e -> Targeting.isEnemy(player, e))) {
            Vec3 to = e.position().subtract(from);
            double forward = to.dot(way), across = to.dot(side);
            if (forward < 0 || forward > CUT_LENGTH || Math.abs(across) > CUT_HALF + e.getBbWidth() / 2
                    || Math.abs(to.y) > 6) {
                continue;
            }
            double out = across < 0 ? -1 : 1;
            SpellKit.shove(e, side.x * out * 1.5, 0.5, side.z * out * 1.5);
            if (!Divinity.great(e)) {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 6));
            }
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 3));
            if (e instanceof Mob mob) {
                mob.getNavigation().stop();
            }
        }
        level.getEntitiesOfClass(Projectile.class, along, s -> s.getOwner() != player)
                .forEach(Projectile::discard);
        Set<BlockPos> parted = new HashSet<>();
        for (double d = 0; d <= CUT_LENGTH; d += 0.5) {
            for (double w = -CUT_HALF + 0.5; w <= CUT_HALF - 0.5; w += 0.5) {
                Vec3 at = from.add(way.scale(d)).add(side.scale(w));
                for (int y = -14; y <= 4; y++) {
                    BlockPos pos = BlockPos.containing(at.x, from.y + y, at.z);
                    if (level.getBlockState(pos).getBlock() instanceof LiquidBlock && level.mayInteract(player, pos)) {
                        parted.add(pos);
                    }
                }
            }
        }
        parted.forEach(pos -> TempBlocks.set(level, pos, Blocks.AIR.defaultBlockState(), PARTED));
        show(player, Cue.of(Divinity.PART).at(from).points(way));
        sound(player, from, SoundEvents.TRIDENT_THUNDER.value(), 1.2F, 1.4F);
        sound(player, from, SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.5F);
        return true;
    }

    @Override
    void reset() {
        lives.clear();
    }

    private static final class Lives {
        int broken;
        long reforgeAt;
    }
}
