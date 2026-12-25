package dev.amberkoukuro.mc.atherium.neo1_21_1.item;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.ArcaneBolt;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.KingEncounter;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusParts;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellDamage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Atherium.MODID)
public final class Gear {
    private static final String ADAPTED = "atherium:adapted", STILL = "atherium:still",
            BULWARK = "atherium:bulwark";
    private static final int BAND_REST = 6000;

    private Gear() {
    }

    private static boolean is(ItemStack stack, String id) {
        return stack.is(ModItems.stack(id).getItem());
    }

    private static boolean wears(LivingEntity entity, EquipmentSlot slot, String id) {
        return is(entity.getItemBySlot(slot), id);
    }

    public static boolean stormcallerHorn(ServerPlayer player, ItemStack stack) {
        ServerLevel level = player.serverLevel();
        HitResult hit = player.pick(48, 1, false);
        if (hit.getType() == HitResult.Type.MISS || !Mana.tryConsume(player, 15)) {
            return false;
        }
        Vec3 at = hit.getLocation();
        LightningBolt strike = EntityType.LIGHTNING_BOLT.create(level);
        strike.moveTo(at);
        strike.setVisualOnly(true);
        level.addFreshEntity(strike);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(at, at).inflate(3.5),
                e -> e != player && !Servants.serves(e, player.getUUID()) && player.canAttack(e))) {
            target.hurt(player.damageSources().indirectMagic(player, player), 12);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.GOAT_HORN_SOUND_VARIANTS.getFirst().value(),
                SoundSource.PLAYERS, 2, 1);
        player.getCooldowns().addCooldown(stack.getItem(), 400);
        return true;
    }

    public static boolean graveBell(ServerPlayer player, ItemStack stack) {
        if (!Mana.tryConsume(player, 20)) {
            return false;
        }
        for (int i = 0; i < 2; i++) {
            Mob mob = Servants.raise(player, EntityType.SKELETON, 600);
            if (mob != null) {
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                mob.setDropChance(EquipmentSlot.MAINHAND, 0);
            }
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.5F, 0.6F);
        player.getCooldowns().addCooldown(stack.getItem(), 1200);
        return true;
    }

    public static boolean gauntlet(ServerPlayer player, ItemStack stack) {
        Spell spell = Spell.byId(Magic.get(player).selected);
        if (spell == null || Casting.waiting(player)
                || Casting.cast(player, spell, FocusParts.WAND) != CastResult.SUCCESS) {
            return false;
        }
        Casting.startWait(player, spell.cooldownTicks());
        return true;
    }

    public static boolean suture(ServerPlayer player, ItemStack stack) {
        var scars = Magic.get(player).scars;
        if (scars.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.atherium.no_scar"), true);
            return false;
        }
        scars.remove(0);
        stack.consume(1, player);
        Magic.sync(player);
        player.displayClientMessage(Component.translatable("message.atherium.sutured"), true);
        return true;
    }

    @SubscribeEvent
    static void punch(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (source.is(DamageTypes.PLAYER_ATTACK) && source.getEntity() instanceof ServerPlayer player
                && is(player.getMainHandItem(), "spell_gauntlet")
                && !player.getCooldowns().isOnCooldown(player.getMainHandItem().getItem())) {
            gauntlet(player, player.getMainHandItem());
        }
    }

    @SubscribeEvent
    static void blocked(LivingShieldBlockEvent event) {
        if (!event.getBlocked() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack shield = player.getUseItem();
        if (is(shield, "mirror_ward") && event.getDamageSource().getDirectEntity() instanceof Projectile shot) {
            Vec3 back = player.getLookAngle().scale(Math.max(1, shot.getDeltaMovement().length()));
            player.server.tell(new TickTask(player.server.getTickCount(), () -> {
                if (shot.isAlive()) {
                    shot.setOwner(player);
                    shot.setPos(player.getEyePosition().add(player.getLookAngle()));
                    shot.setDeltaMovement(back);
                    shot.hurtMarked = true;
                }
            }));
        } else if (is(shield, "rune_bulwark")) {
            Spell spell = Spell.byId(Magic.get(player).selected);
            long now = player.level().getGameTime();
            if (spell != null && now >= player.getPersistentData().getLong(BULWARK) && !Casting.waiting(player)
                    && Casting.cast(player, spell, FocusParts.WAND) == CastResult.SUCCESS) {
                player.getPersistentData().putLong(BULWARK, now + 100);
                Casting.startWait(player, spell.cooldownTicks());
            }
        }
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) {
            return;
        }
        if (player.tickCount % 50 == 0 && is(player.getOffhandItem(), "floating_tome")) {
            tome(player);
        }
        if (player.tickCount % 100 == 0) {
            for (ItemStack stack : new ItemStack[]{player.getMainHandItem(), player.getOffhandItem()}) {
                if (is(stack, "living_bark_shield") && stack.isDamaged()) {
                    stack.setDamageValue(stack.getDamageValue() - 1);
                }
            }
        }
        if (player.tickCount % 5 == 0 && ModItems.has(player, "dreamcatcher")) {
            dream(player);
        }
    }

    private static void tome(ServerPlayer player) {
        LivingEntity quarry = player.getLastHurtMob();
        if (quarry == null || !quarry.isAlive() || player.tickCount - player.getLastHurtMobTimestamp() > 120
                || quarry.distanceToSqr(player) > 576) {
            quarry = player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(10),
                            m -> m instanceof Enemy && m.getTarget() == player).stream()
                    .findFirst().orElse(null);
        }
        if (quarry == null || Servants.serves(quarry, player.getUUID()) || !player.hasLineOfSight(quarry)
                || !Mana.tryConsume(player, 4)) {
            return;
        }
        ArcaneBolt bolt = new ArcaneBolt(player.level(), player);
        bolt.configure(null, 0.8F, true);
        Vec3 from = player.getEyePosition().add(0, 0.3, 0);
        bolt.setPos(from);
        Vec3 aim = quarry.getBoundingBox().getCenter().subtract(from).normalize();
        bolt.shoot(aim.x, aim.y, aim.z, 1.2F, 1);
        player.level().addFreshEntity(bolt);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.7F,
                1.4F);
    }

    private static void dream(ServerPlayer player) {
        var data = player.getPersistentData();
        long here = player.blockPosition().asLong();
        if (!player.isShiftKeyDown() || data.getLong(STILL + "At") != here) {
            data.putLong(STILL + "At", here);
            data.putInt(STILL, 0);
            return;
        }
        int still = data.getInt(STILL) + 5;
        data.putInt(STILL, still);
        if (still >= 30) {
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 12, 0, true, false, true));
            for (Mob mob : player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(16),
                    m -> m.getTarget() == player)) {
                mob.setTarget(null);
            }
        }
    }

    @SubscribeEvent
    static void crowned(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player
                && wears(player, EquipmentSlot.HEAD, "hollow_crown")
                && event.getEntity().getType().is(EntityTypeTags.UNDEAD)
                && event.getEntity().getLastHurtByMob() != player) {
            event.setCanceled(true);
        }
    }

    private static String sort(DamageSource source) {
        if (source.is(DamageTypeTags.IS_FIRE)) {
            return "fire";
        }
        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            return "arrows";
        }
        if (source.is(SpellDamage.SPELL)) {
            return "magic";
        }
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            return "blasts";
        }
        return source.getDirectEntity() instanceof LivingEntity ? "blades" : null;
    }

    @SubscribeEvent
    static void mantle(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !wears(player, EquipmentSlot.CHEST, "symbiote_mantle")) {
            return;
        }
        String kind = sort(event.getSource());
        if (kind == null) {
            return;
        }
        var data = player.getPersistentData();
        if (kind.equals(data.getString(ADAPTED))) {
            event.setNewDamage(event.getNewDamage() * 0.55F);
        } else {
            data.putString(ADAPTED, kind);
            player.displayClientMessage(Component.translatable("message.atherium.mantle." + kind)
                    .withStyle(ChatFormatting.DARK_RED), true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void band(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || player.getPersistentData().getBoolean(KingEncounter.DOOMED)
                || !ModItems.has(player, "causal_band")
                || player.getCooldowns().isOnCooldown(ModItems.stack("causal_band").getItem())) {
            return;
        }
        var past = Lasting.past(player);
        if (past == null) {
            return;
        }
        event.setCanceled(true);
        player.setHealth(1);
        Lasting.rewind(player, new Lasting.Moment(past.at(), past.yaw(), past.pitch(), Math.max(8, past.health())));
        player.invulnerableTime = 40;
        player.getCooldowns().addCooldown(ModItems.stack("causal_band").getItem(), BAND_REST);
        ((ServerLevel) player.level()).sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1,
                player.getZ(), 60, 0.4, 0.8, 0.4, 0.15);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1,
                1.4F);
        player.displayClientMessage(Component.translatable("message.atherium.rewound"), true);
    }
}
