package dev.amberkoukuro.mc.atherium.neo1_21_1.magic;

import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.Entropy;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.Scar;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.CrystalColor;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusFrame;
import dev.amberkoukuro.mc.atherium.neo1_21_1.item.FocusItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModComponents;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residues;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.BonemealEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.minecraft.server.level.ServerLevel;

/** Everything the world does to, or notices about, a magic user. */
public final class WorldEvents {
    @SubscribeEvent
    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0 || !player.isAlive()) {
            return;
        }
        MagicData data = Magic.get(player);
        var level = player.serverLevel();
        if (data.entropy > 0) {
            float fade = ModItems.has(player, "grounding_charm") ? 1.5F : 0.5F;
            data.entropy = Math.max(0, data.entropy - fade);
        }
        debt(player);
        overflow(player);
        scars(player, data);
        if (data.forbidden >= 10 && player.getRandom().nextInt(120) == 0) {
            // TODO hidden doors, writing on walls, a fifth rune type. Config-gated scares.
            player.playNotifySound(SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, 0.4F, 1.6F);
        }
        // Experience-based affinity.
        long day = level.getDayTime() / 24000;
        if (level.isNight() && level.getMoonPhase() == 0 && player.getXRot() < -45 && level.canSeeSky(player.blockPosition())
                && data.count("moonDay") != day + 1) {
            data.counters.put("moonDay", (int) day + 1);
            Magic.experience(player, School.ASTRAL);
        }
        int awake = player.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST)) / 72000;
        if (awake > data.count("awake")) {
            Magic.experience(player, School.ILLUSION);
        }
        data.counters.put("awake", awake);
    }

    private static void debt(ServerPlayer player) {
        float debt = player.getPersistentData().getFloat("atherium:debt");
        if (debt <= 0) {
            return;
        }
        float due = Math.min(debt, Math.max(1, debt / 20));
        if (!Mana.tryConsume(player, due)) {
            Entropy.add(player, due, School.CHRONOMANCY);
        }
        player.getPersistentData().putFloat("atherium:debt", debt - due);
    }

    /** Cracked mana cells fill from a full bar. */
    private static void overflow(ServerPlayer player) {
        if (Mana.get(player).mana() < dev.amberkoukuro.mc.atherium.neo1_21_1.mana.ManaData.max()) {
            return;
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(ModItems.stack("cracked_mana_cell").getItem())) {
                stack.set(ModComponents.CHARGE, Math.min(50, stack.getOrDefault(ModComponents.CHARGE, 0F) + 1));
                return;
            }
        }
    }

    /** Boons and flaws. TODO: Static pulse, Grave sight and the visible marks on the player model. */
    private static void scars(ServerPlayer player, MagicData data) {
        if (data.scars.contains(Scar.EMBER_VEINS.id())) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 40, 0, true, false));
            if (player.isInWater()) {
                player.hurt(player.damageSources().magic(), 1);
            }
        }
        if (data.scars.contains(Scar.RIME_SKIN.id())) {
            player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            player.setTicksFrozen(0);
        }
        if (data.scars.contains(Scar.BARK_HAND.id()) && player.getBlockStateOn().is(Blocks.GRASS_BLOCK)) {
            player.heal(0.5F);
        }
        if (data.scars.contains(Scar.HOLLOW_EYE.id())) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false));
        }
    }

    @SubscribeEvent
    static void lightning(EntityStruckByLightningEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Magic.experience(player, School.ELEMENTALISM);
        }
    }

    @SubscribeEvent
    static void fall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getDistance() > 12
                && player.getHealth() > event.getDistance() - 3) {
            Magic.experience(player, School.ELEMENTALISM);
        }
    }

    @SubscribeEvent
    static void bonemeal(BonemealEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && Magic.get(player).increment("plants") % 100 == 0) {
            Magic.experience(player, School.VERDANCY);
        }
    }

    @SubscribeEvent
    static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (ModItems.has(player, "soul_locket")) {
                player.getInventory().clearOrCountMatchingItems(
                        s -> s.is(ModItems.stack("soul_locket").getItem()), 1, player.inventoryMenu.getCraftSlots());
                player.setHealth(6);
                event.setCanceled(true);
                return;
            }
            if (player.getBlockStateOn().is(Blocks.SOUL_SAND) || player.getBlockStateOn().is(Blocks.SOUL_SOIL)) {
                Magic.experience(player, School.NECROMANCY);
            }
        }
        if (event.getSource().getEntity() instanceof ServerPlayer killer) {
            ItemStack held = killer.getMainHandItem();
            if (held.getItem() instanceof FocusItem focus) {
                var parts = focus.parts(held);
                if (parts.frame().kind == FocusFrame.Kind.SCEPTRE) {
                    int souls = parts.frame() == FocusFrame.REAPER ? 2 : 1;
                    held.set(ModComponents.SOULS, held.getOrDefault(ModComponents.SOULS, 0) + souls);
                }
                if (parts.color() == CrystalColor.VERDANT
                        || Residues.stacks(event.getEntity(), Residue.BLOOM) > 0) {
                    RegionData.of(killer.serverLevel()).drain(killer.serverLevel(),
                            event.getEntity().blockPosition(), -5, null);
                }
            }
        }
    }

    @SubscribeEvent
    static void wake(PlayerWakeUpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !event.updateLevel()) {
            Magic.get(player).entropy = Math.max(0, Magic.get(player).entropy - 40);
        }
    }

    /** Drained land cannot feed crops. */
    @SubscribeEvent
    static void crops(CropGrowEvent.Pre event) {
        if (event.getLevel() instanceof ServerLevel level
                && RegionData.of(level).fraction(level, event.getPos()) < 0.2F) {
            event.setResult(CropGrowEvent.Pre.Result.DO_NOT_GROW);
        }
    }

    /** Mirror ward sends projectiles back. TODO: the rune bulwark's stored spell. */
    @SubscribeEvent
    static void block(LivingShieldBlockEvent event) {
        if (event.getBlocked() && event.getEntity() instanceof ServerPlayer player
                && player.getUseItem().is(ModItems.stack("mirror_ward").getItem())
                && event.getDamageSource().getDirectEntity() instanceof Projectile projectile) {
            projectile.setDeltaMovement(player.getLookAngle().scale(1.5));
            projectile.setOwner(player);
            projectile.hurtMarked = true;
        }
    }

    private WorldEvents() {}
}
