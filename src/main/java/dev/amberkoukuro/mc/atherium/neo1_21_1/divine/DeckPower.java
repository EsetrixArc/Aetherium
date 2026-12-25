package dev.amberkoukuro.mc.atherium.neo1_21_1.divine;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Targeting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.List;

final class DeckPower extends Power {
    static final double REACH = 48;
    private static final List<Holder<MobEffect>> BOONS = List.of(MobEffects.DAMAGE_BOOST, MobEffects.MOVEMENT_SPEED,
            MobEffects.DAMAGE_RESISTANCE, MobEffects.INVISIBILITY, MobEffects.REGENERATION, MobEffects.JUMP);

    @Override
    void aura(ServerPlayer player) {
        if (player.tickCount % 40 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.LUCK, 100, 4, false, false, true));
        }
    }

    @Override
    void struck(ServerPlayer player, LivingIncomingDamageEvent event) {
        if (event.getSource().getDirectEntity() == null || player.getRandom().nextInt(3) != 0) {
            return;
        }
        event.setCanceled(true);
        player.invulnerableTime = 10;
        show(player, Cue.of(Divinity.ASIDE).at(middle(player)));
        sound(player, player.position(), SoundEvents.BOOK_PAGE_TURN, 2, 1.4F);
    }

    @Override
    void drops(ServerPlayer player, LivingDropsEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead instanceof Player || !(dead.level() instanceof ServerLevel level)) {
            return;
        }
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.THIS_ENTITY, dead)
                .withParameter(LootContextParams.ORIGIN, dead.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, event.getSource())
                .withOptionalParameter(LootContextParams.ATTACKING_ENTITY, player)
                .withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, event.getSource().getDirectEntity())
                .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player)
                .withLuck(player.getLuck())
                .create(LootContextParamSets.ENTITY);
        level.getServer().reloadableRegistries().getLootTable(dead.getLootTable()).getRandomItems(params,
                stack -> event.getDrops().add(new ItemEntity(level, dead.getX(), dead.getY(), dead.getZ(), stack)));
    }

    @Override
    boolean miracle(ServerPlayer player) {
        if (!(Targeting.aim(player, REACH).target() instanceof Mob mob)) {
            player.displayClientMessage(Component.translatable("divine.atherium.fools_deck.miracle.none"), true);
            return false;
        }
        show(player, Cue.of(Divinity.MORPH).at(middle(mob)));
        if (Divinity.great(mob) || Morph.changed(mob) || !Morph.change(player.serverLevel(), mob)) {
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 2));
            mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 2));
        }
        sound(player, mob.position(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, 2, 1.3F);
        sound(player, mob.position(), SoundEvents.CHICKEN_EGG, 2, 0.8F);
        return true;
    }

    @Override
    boolean defy(ServerPlayer player, DamageSource source) {
        player.setHealth(player.getMaxHealth());
        int first = player.getRandom().nextInt(BOONS.size());
        int second = (first + 1 + player.getRandom().nextInt(BOONS.size() - 1)) % BOONS.size();
        for (int boon : new int[]{first, second}) {
            player.addEffect(new MobEffectInstance(BOONS.get(boon), 400, 2, false, false, true));
        }
        show(player, Cue.of(Divinity.DEATH_CARD).at(middle(player)));
        sound(player, player.position(), SoundEvents.TOTEM_USE, 1, 1.3F);
        sound(player, player.position(), SoundEvents.BOOK_PAGE_TURN, 2, 0.5F);
        return true;
    }
}
