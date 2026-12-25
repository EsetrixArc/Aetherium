package dev.amberkoukuro.mc.atherium.neo1_21_1.spell;

import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Creature;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModBlocks;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModComponents;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.Tags;

import java.util.*;

final class GrantedEffects {
    private static final int SOULS = 10;

    private GrantedEffects() {
    }

    static CastResult iceBridge(CastContext c) {
        Vec3 along = Vec3.directionFromRotation(0, c.player().getYRot());
        return bridge(c, "conjured_ice", along, 14, SoundEvents.GLASS_PLACE);
    }

    static CastResult phantomBridge(CastContext c) {
        float pitch = Math.clamp(c.player().getXRot(), -40, 40);
        Vec3 along = Vec3.directionFromRotation(pitch, c.player().getYRot());
        return bridge(c, "phantom_plank", along, 16, SoundEvents.AMETHYST_BLOCK_PLACE);
    }

    private static CastResult bridge(CastContext c, String block, Vec3 along, int length, SoundEvent sound) {
        ServerPlayer player = c.player();
        ServerLevel level = player.serverLevel();
        Vec3 from = player.position().add(0, -0.6, 0);
        Vec3 aside = new Vec3(-along.z, 0, along.x).normalize();
        Set<BlockPos> laid = new HashSet<>();
        for (double d = 0; d <= length; d += 0.5) {
            for (int s = -1; s <= 1; s++) {
                BlockPos pos = BlockPos.containing(from.add(along.scale(d)).add(aside.scale(s * 0.9)));
                if (level.getBlockState(pos).canBeReplaced() && level.mayInteract(player, pos)
                        && level.setBlock(pos, ModBlocks.get(block).defaultBlockState(), Block.UPDATE_ALL)) {
                    laid.add(pos);
                }
            }
        }
        if (laid.isEmpty()) {
            return CastResult.BLOCKED;
        }
        sound(c, sound);
        return CastResult.SUCCESS;
    }

    static CastResult stonePillar(CastContext c) {
        ServerPlayer player = c.player();
        ServerLevel level = player.serverLevel();
        HitResult hit = player.pick(16, 1, false);
        if (!(hit instanceof BlockHitResult block) || hit.getType() == HitResult.Type.MISS) {
            return CastResult.BLOCKED;
        }
        BlockPos base = block.getBlockPos().above();
        int height = 0;
        while (height < 4 && level.getBlockState(base.above(height)).canBeReplaced()
                && level.mayInteract(player, base.above(height))) {
            height++;
        }
        if (height == 0) {
            return CastResult.BLOCKED;
        }
        int up = height;
        level.getEntitiesOfClass(LivingEntity.class, new AABB(base).expandTowards(0, up - 1, 0)).forEach(e -> {
            Vec3 at = new Vec3(e.getX(), base.getY() + up, e.getZ());
            if (level.noCollision(e, e.getBoundingBox().move(at.subtract(e.position())))) {
                e.teleportTo(at.x, at.y, at.z);
            }
        });
        for (int y = 0; y < up; y++) {
            level.setBlock(base.above(y), ModBlocks.get("conjured_stone").defaultBlockState(), Block.UPDATE_ALL);
        }
        level.playSound(null, base, SoundEvents.DEEPSLATE_PLACE, SoundSource.BLOCKS, 1.4F, 0.6F);
        return CastResult.SUCCESS;
    }

    static CastResult chainLightning(CastContext c) {
        LivingEntity first = aim(c, 20);
        if (first == null) {
            return CastResult.BLOCKED;
        }
        ServerPlayer player = c.player();
        ServerLevel level = player.serverLevel();
        Vec3 from = player.getEyePosition().add(0, -0.3, 0);
        Set<LivingEntity> struck = new HashSet<>();
        LivingEntity next = first;
        float damage = 8 * c.power();
        for (int jump = 0; jump < 5 && next != null; jump++) {
            struck.add(next);
            Vec3 to = next.getBoundingBox().getCenter();
            jagged(level, from, to);
            next.hurt(player.damageSources().indirectMagic(player, player), damage);
            damage *= 0.75F;
            from = to;
            LivingEntity last = next;
            next = level.getEntitiesOfClass(LivingEntity.class, last.getBoundingBox().inflate(6),
                            e -> e.isAlive() && !struck.contains(e) && e != player
                                    && !Servants.serves(e, player.getUUID()) && (e instanceof Enemy
                                    || e instanceof Mob mob && mob.getTarget() == player)).stream()
                    .min(Comparator.comparingDouble(last::distanceToSqr)).orElse(null);
        }
        sound(c, SoundEvents.LIGHTNING_BOLT_IMPACT);
        return CastResult.SUCCESS;
    }

    private static void jagged(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 last = from;
        int pieces = 2 + (int) (from.distanceTo(to) / 2);
        for (int i = 1; i <= pieces; i++) {
            Vec3 at = from.lerp(to, i / (double) pieces);
            if (i < pieces) {
                at = at.add(level.random.nextGaussian() * 0.3, level.random.nextGaussian() * 0.3,
                        level.random.nextGaussian() * 0.3);
            }
            trail(level, ParticleTypes.ELECTRIC_SPARK, last, at, 5);
            last = at;
        }
    }

    static CastResult sporeCloud(CastContext c) {
        ServerPlayer player = c.player();
        Vec3 at = player.pick(14, 1, false).getLocation();
        AreaEffectCloud cloud = new AreaEffectCloud(player.level(), at.x, at.y, at.z);
        cloud.setOwner(player);
        cloud.setRadius(3.5F);
        cloud.setDuration(160);
        cloud.setWaitTime(8);
        cloud.setRadiusPerTick(-0.008F);
        cloud.setParticle(ParticleTypes.SPORE_BLOSSOM_AIR);
        cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1));
        cloud.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
        cloud.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60));
        player.level().addFreshEntity(cloud);
        sound(c, SoundEvents.PUFFER_FISH_BLOW_UP);
        return CastResult.SUCCESS;
    }

    static CastResult meteor(CastContext c) {
        ServerPlayer player = c.player();
        ServerLevel level = player.serverLevel();
        HitResult hit = player.pick(48, 1, false);
        if (hit.getType() == HitResult.Type.MISS) {
            return CastResult.BLOCKED;
        }
        Vec3 at = hit.getLocation();
        Vec3 from = at.add(-8, 26, -5);
        float power = c.power();
        Lasting.during(level, 30, t -> {
            Vec3 rock = from.lerp(at, t / 29.0);
            level.sendParticles(ParticleTypes.FLAME, rock.x, rock.y, rock.z, 30, 0.5, 0.5, 0.5, 0.02);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, rock.x, rock.y, rock.z, 8, 0.4, 0.4, 0.4, 0.01);
            if (t % 4 == 0) {
                ring(level, ParticleTypes.FLAME, at.add(0, 0.2, 0), 4, 30);
            }
            if (t == 29) {
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 1, at.z, 1, 0, 0, 0, 0);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 3, 0.7F);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(4.5),
                        e -> e != player && !Servants.serves(e, player.getUUID()))) {
                    if (e.hurt(player.damageSources().indirectMagic(player, player), 18 * power)) {
                        e.igniteForSeconds(4);
                    }
                }
            }
        });
        return CastResult.SUCCESS;
    }

    static CastResult vineSwing(CastContext c) {
        ServerPlayer player = c.player();
        HitResult hit = player.pick(32, 1, false);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return CastResult.BLOCKED;
        }
        Vec3 to = hit.getLocation().subtract(player.position());
        double pull = Math.min(2.4, 0.5 + to.length() * 0.085);
        Vec3 velocity = to.normalize().scale(pull).add(0, 0.35, 0);
        player.setDeltaMovement(velocity);
        player.hurtMarked = true;
        player.getPersistentData().putLong(Lasting.NO_FALL, player.level().getGameTime() + 160);
        trail(player.serverLevel(), ParticleTypes.HAPPY_VILLAGER, player.getEyePosition().add(0, -0.4, 0),
                hit.getLocation(), 24);
        sound(c, SoundEvents.VINE_STEP);
        return CastResult.SUCCESS;
    }

    static CastResult voidDoor(CastContext c) {
        return foldStep(c.player(), 14) ? CastResult.SUCCESS : CastResult.BLOCKED;
    }

    static CastResult rewind(CastContext c) {
        var past = Lasting.past(c.player());
        if (past == null) {
            return CastResult.BLOCKED;
        }
        Lasting.rewind(c.player(), past);
        sound(c, SoundEvents.BEACON_DEACTIVATE);
        return CastResult.SUCCESS;
    }

    static CastResult stasisBubble(CastContext c) {
        ServerPlayer player = c.player();
        ServerLevel level = player.serverLevel();
        Vec3 at = player.pick(16, 1, false).getLocation();
        var caught = level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(5),
                e -> e != player && e.distanceToSqr(at) < 30);
        ring(level, ParticleTypes.END_ROD, at.add(0, 0.2, 0), 5, 60);
        ring(level, ParticleTypes.END_ROD, at.add(0, 2.5, 0), 4, 48);
        long until = level.getGameTime() + 100;
        for (LivingEntity target : caught) {
            boolean great = target instanceof Creature creature
                    && creature.creature().showsBossBar();
            if (target instanceof Mob mob && !great && !mob.isNoAi()) {
                mob.setNoAi(true);
                mob.setDeltaMovement(Vec3.ZERO);
                mob.getPersistentData().putLong(Lasting.STASIS, until);
                mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100));
            } else {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, great ? 1 : 3));
            }
        }
        level.getEntitiesOfClass(Projectile.class, new AABB(at, at).inflate(5), p -> p.getOwner() != player)
                .forEach(p -> p.setDeltaMovement(Vec3.ZERO));
        sound(c, SoundEvents.BEACON_AMBIENT);
        return CastResult.SUCCESS;
    }

    static CastResult wardArea(CastContext c) {
        ServerPlayer player = c.player();
        ServerLevel level = player.serverLevel();
        Vec3 centre = player.position();
        Lasting.during(level, 300, t -> {
            if (t % 5 != 0) {
                return;
            }
            ring(level, ParticleTypes.ENCHANT, centre.add(0, 0.3, 0), 6, 48);
            ring(level, ParticleTypes.END_ROD, centre.add(0, 0.1 + t % 40 * 0.07, 0), 6, 10);
            for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(centre, centre).inflate(6, 4, 6),
                    m -> m instanceof Enemy && !Servants.servant(m))) {
                Vec3 away = mob.position().subtract(centre).multiply(1, 0, 1);
                if (away.length() < 6) {
                    away = away.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : away.normalize();
                    mob.push(away.x * 0.55, 0.12, away.z * 0.55);
                    mob.hurtMarked = true;
                }
            }
            level.getEntitiesOfClass(Projectile.class, new AABB(centre, centre).inflate(6),
                    p -> p.getOwner() != player && p.getOwner() instanceof Enemy
                            && p.position().distanceTo(centre) < 6).forEach(Projectile::discard);
        });
        sound(c, SoundEvents.BEACON_ACTIVATE);
        return CastResult.SUCCESS;
    }

    static CastResult raiseDead(CastContext c) {
        ServerPlayer player = c.player();
        int count = player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.stack("hollow_crown").getItem()) ? 4 : 2;
        boolean fed = spendSouls(player);
        int raised = 0;
        for (int i = 0; i < count; i++) {
            EntityType<? extends Mob> type = fed ? EntityType.WITHER_SKELETON
                    : i % 2 == 0 ? EntityType.SKELETON : EntityType.ZOMBIE;
            Mob mob = Servants.raise(player, type, 600);
            if (mob != null) {
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(fed ? Items.STONE_SWORD
                        : type == EntityType.SKELETON ? Items.BOW : Items.IRON_SWORD));
                mob.setDropChance(EquipmentSlot.MAINHAND, 0);
                raised++;
            }
        }
        if (raised == 0) {
            return CastResult.BLOCKED;
        }
        sound(c, SoundEvents.BELL_RESONATE);
        return CastResult.SUCCESS;
    }

    private static boolean spendSouls(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(ModItems.stack("soul_jar").getItem())) {
                int souls = stack.getOrDefault(ModComponents.SOULS, 0);
                if (souls >= SOULS) {
                    stack.set(ModComponents.SOULS, souls - SOULS);
                    return true;
                }
            }
        }
        return false;
    }

    static CastResult decoy(CastContext c) {
        ServerPlayer player = c.player();
        ServerLevel level = player.serverLevel();
        ArmorStand stand = new ArmorStand(level, player.getX(), player.getY(), player.getZ());
        stand.setYRot(player.getYRot());
        stand.setYBodyRot(player.getYRot());
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("ShowArms", true);
        tag.putBoolean("NoBasePlate", true);
        tag.putInt("DisabledSlots", 0x3F3F3F);
        stand.readAdditionalSaveData(tag);
        ItemStack head = new ItemStack(Items.PLAYER_HEAD);
        head.set(DataComponents.PROFILE, new ResolvableProfile(player.getGameProfile()));
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        stand.setItemSlot(EquipmentSlot.HEAD, helmet.isEmpty() ? head : helmet.copy());
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
                EquipmentSlot.MAINHAND}) {
            stand.setItemSlot(slot, player.getItemBySlot(slot).copy());
        }
        stand.setInvulnerable(true);
        long until = level.getGameTime() + 160;
        stand.getPersistentData().putLong(Lasting.DECOY, until);
        stand.getPersistentData().putUUID("atherium:of", player.getUUID());
        level.addFreshEntity(stand);
        player.getPersistentData().putLong("atherium:hidden", until);
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 160));
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1, player.getZ(), 30, 0.3, 0.6, 0.3, 0.02);
        sound(c, SoundEvents.ILLUSIONER_MIRROR_MOVE);
        return CastResult.SUCCESS;
    }

    static CastResult oreWhisper(CastContext c) {
        ServerPlayer player = c.player();
        BlockPos from = player.blockPosition(), best = null;
        for (BlockPos pos : BlockPos.betweenClosed(from.offset(-16, -16, -16), from.offset(16, 16, 16))) {
            if (player.level().getBlockState(pos).is(Tags.Blocks.ORES)
                    && (best == null || pos.distSqr(from) < best.distSqr(from))) {
                best = pos.immutable();
            }
        }
        if (best == null) {
            return CastResult.BLOCKED;
        }
        Vec3 at = Vec3.atCenterOf(best);
        trail(player.serverLevel(), ParticleTypes.END_ROD, player.getEyePosition().add(0, -0.4, 0), at, 30);
        player.level().playSound(null, best, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 2, 1.2F);
        player.displayClientMessage(Component.translatable("message.atherium.ore",
                player.level().getBlockState(best).getBlock().getName(), (int) Math.sqrt(best.distSqr(from))), true);
        return CastResult.SUCCESS;
    }

    static CastResult pocketCrafting(CastContext c) {
        ServerPlayer player = c.player();
        player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> new CraftingMenu(id, inventory,
                ContainerLevelAccess.create(opener.level(), opener.blockPosition())) {
            @Override
            public boolean stillValid(Player user) {
                return true;
            }
        }, Component.translatable("container.crafting")));
        return CastResult.SUCCESS;
    }

    static CastResult sortChest(CastContext c) {
        ServerPlayer player = c.player();
        ServerLevel level = player.serverLevel();
        HitResult hit = player.pick(6, 1, false);
        if (!(hit instanceof BlockHitResult block) || !level.mayInteract(player, block.getBlockPos())) {
            return CastResult.BLOCKED;
        }
        var state = level.getBlockState(block.getBlockPos());
        Container chest = state.getBlock() instanceof ChestBlock chestBlock
                ? ChestBlock.getContainer(chestBlock, state, level, block.getBlockPos(), false)
                : level.getBlockEntity(block.getBlockPos()) instanceof Container container
                && container instanceof BaseContainerBlockEntity locked
                && locked.canOpen(player) && container.getContainerSize() >= 9 ? container : null;
        if (chest == null) {
            return CastResult.BLOCKED;
        }
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack stack = chest.getItem(i).copy();
            for (ItemStack other : all) {
                if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(other, stack)) {
                    int moved = Math.min(stack.getCount(), other.getMaxStackSize() - other.getCount());
                    other.grow(moved);
                    stack.shrink(moved);
                }
            }
            if (!stack.isEmpty()) {
                all.add(stack);
            }
        }
        all.sort(Comparator.<ItemStack, String>comparing(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString())
                .thenComparing(s -> -s.getCount()));
        for (int i = 0; i < chest.getContainerSize(); i++) {
            chest.setItem(i, i < all.size() ? all.get(i) : ItemStack.EMPTY);
        }
        chest.setChanged();
        sound(c, SoundEvents.BOOK_PAGE_TURN);
        return CastResult.SUCCESS;
    }

    static boolean foldStep(ServerPlayer player, int reach) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        for (double d = reach; d >= 2; d -= 0.5) {
            Vec3 to = player.position().add(look.scale(d));
            AABB box = player.getBoundingBox().move(to.subtract(player.position()));
            if (level.getWorldBorder().isWithinBounds(box) && !level.isOutsideBuildHeight(BlockPos.containing(to))
                    && level.noCollision(player, box) && !level.containsAnyLiquid(box)) {
                trail(level, ParticleTypes.REVERSE_PORTAL, player.getEyePosition().add(0, -0.4, 0),
                        to.add(0, 1.2, 0), 30);
                player.connection.teleport(to.x, to.y, to.z, player.getYRot(), player.getXRot());
                player.fallDistance = 0;
                level.playSound(null, to.x, to.y, to.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1, 0.8F);
                return true;
            }
        }
        return false;
    }

    private static void trail(ServerLevel level, ParticleOptions particle, Vec3 from, Vec3 to, int steps) {
        for (int i = 0; i <= steps; i++) {
            Vec3 at = from.lerp(to, i / (double) steps);
            level.sendParticles(particle, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
    }

    private static void ring(ServerLevel level, ParticleOptions particle, Vec3 centre, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            level.sendParticles(particle, centre.x + Math.cos(a) * radius, centre.y,
                    centre.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
        }
    }

    private static LivingEntity aim(CastContext c, double range) {
        ServerPlayer player = c.player();
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(range));
        var block = player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                player));
        AABB box = player.getBoundingBox().expandTowards(to.subtract(from)).inflate(1);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player.level(), player, from, block.getLocation(), box,
                e -> e instanceof LivingEntity && e.isAlive() && e != player
                        && !Servants.serves(e, player.getUUID()));
        return hit == null ? null : (LivingEntity) hit.getEntity();
    }

    private static void sound(CastContext c, SoundEvent sound) {
        c.player().level().playSound(null, c.player().getX(), c.player().getY(), c.player().getZ(), sound,
                SoundSource.PLAYERS, 1, 1);
    }
}
