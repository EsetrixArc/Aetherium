package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Progress;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Stage;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Atherium.MODID)
public final class FieldRoamers {
    private static final String NEXT = "atherium:fieldNext", UNTIL = "atherium:roaming";
    private static final int COOLDOWN = 48_000, STAYS = 12_000, CHECK = 600;

    private FieldRoamers() {
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % CHECK != 0
                || !Config.FIELD_BOSSES.get()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        var data = player.getPersistentData();
        if (level.dimension() != Level.OVERWORLD || level.getDifficulty() == Difficulty.PEACEFUL
                || player.isCreative() || player.isSpectator() || data.getBoolean(Progress.EXEMPT)
                || Progress.stage(Magic.get(player)).ordinal() < Stage.PRACTICE.ordinal()) {
            return;
        }
        long now = level.getGameTime();
        if (!data.contains(NEXT)) {
            data.putLong(NEXT, now + COOLDOWN / 4);
            return;
        }
        if (now < data.getLong(NEXT) || !level.canSeeSky(player.blockPosition())) {
            return;
        }
        CreatureType type = weather(player);
        if (type != null && come(player, type) != null) {
            data.putLong(NEXT, now + COOLDOWN);
        }
    }

    private static CreatureType weather(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        var random = player.getRandom();
        if (level.isThundering()) {
            return random.nextFloat() < 0.2F ? CreatureType.STORM_STAG : null;
        }
        if (level.isNight() && random.nextFloat() < 0.04F) {
            return CreatureType.BONE_CARAVAN;
        }
        return RegionData.of(level).fraction(level, player.blockPosition()) > 0.9F && random.nextFloat() < 0.02F
                ? CreatureType.LEY_DEVOURER : null;
    }

    public static Creature come(ServerPlayer player, CreatureType type) {
        ServerLevel level = player.serverLevel();
        if (!level.getEntitiesOfClass(Creature.class, player.getBoundingBox().inflate(128),
                c -> c.creature().kind == CreatureType.Kind.FIELD_BOSS).isEmpty()) {
            return null;
        }
        for (int tries = 0; tries < 24; tries++) {
            double angle = player.getRandom().nextDouble() * Math.PI * 2, far = 28 + player.getRandom().nextInt(13);
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * far);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * far);
            if (!level.isLoaded(new BlockPos(x, player.getBlockY(), z))) {
                continue;
            }
            BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            var entity = ModEntities.creature(type);
            if (!level.getFluidState(pos.below()).isEmpty()
                    || !level.noCollision(entity.getSpawnAABB(x + 0.5, pos.getY(), z + 0.5))) {
                continue;
            }
            Creature boss = entity.spawn(level, pos, MobSpawnType.EVENT);
            if (boss == null) {
                continue;
            }
            boss.setPersistenceRequired();
            boss.getPersistentData().putLong(UNTIL, level.getGameTime() + STAYS);
            player.sendSystemMessage(Component.translatable("message.atherium.roamer",
                    boss.getDisplayName()).withStyle(ChatFormatting.GOLD));
            level.playSound(null, player.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 8, 0.7F);
            return boss;
        }
        return null;
    }

    @SubscribeEvent
    static void leave(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof Creature creature && creature.level() instanceof ServerLevel level
                && creature.tickCount % 100 == 0 && creature.getPersistentData().contains(UNTIL)
                && level.getGameTime() > creature.getPersistentData().getLong(UNTIL) && creature.getTarget() == null) {
            level.sendParticles(ParticleTypes.CLOUD, creature.getX(), creature.getY() + 1, creature.getZ(), 80, 1, 1,
                    1, 0.05);
            creature.discard();
        }
    }
}
