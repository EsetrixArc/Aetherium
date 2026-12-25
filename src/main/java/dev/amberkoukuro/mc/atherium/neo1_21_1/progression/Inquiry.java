package dev.amberkoukuro.mc.atherium.neo1_21_1.progression;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.CreatureType;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.MagicData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModBlocks;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;

import java.util.List;

@EventBusSubscriber(modid = Atherium.MODID)
public final class Inquiry {
    public static final List<CreatureType> POWERS = List.of(CreatureType.SLEEPER_BELOW, CreatureType.ONE_BEYOND,
            CreatureType.PALE_ARCHITECT, CreatureType.STARLESS_MOTHER);
    public static final int SIGNS = 0, RESEARCH = 1, DISRUPT = 2, CONFRONT = 3, ENDED = 4;
    private static final int NESTS = 3;

    private Inquiry() {
    }

    public static int step(MagicData data, CreatureType power) {
        return data.count("boss." + power.id());
    }

    public static boolean ready(ServerPlayer player, CreatureType power) {
        return player.isCreative() || !Config.GATING.get()
                || player.getPersistentData().getBoolean(Progress.EXEMPT)
                || step(Magic.get(player), power) >= CONFRONT;
    }

    public static void advance(ServerPlayer player, CreatureType power, int done) {
        MagicData data = Magic.get(player);
        if (player.getPersistentData().getBoolean(Progress.EXEMPT) || step(data, power) != done) {
            return;
        }
        data.counters.put("boss." + power.id(), done + 1);
        player.sendSystemMessage(Component.translatable("power.atherium." + power.id() + ".found." + done)
                .withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
        player.sendSystemMessage(Component.translatable("message.atherium.inquiry.next",
                Component.translatable("entity.atherium." + power.id())).withStyle(ChatFormatting.GRAY));
        player.level().playSound(null, player.blockPosition(), ModSounds.STAGE_UP.get(), SoundSource.PLAYERS, 0.5F,
                0.7F);
        Magic.sync(player);
    }

    public static void ended(ServerPlayer player, CreatureType power) {
        MagicData data = Magic.get(player);
        data.counters.put("boss." + power.id(), ENDED);
        Magic.sync(player);
    }

    public static void look(ServerPlayer player) {
        MagicData data = Magic.get(player);
        String[] research = {"drowned_diary", "backwards_answer", "surveyors_folio", "living_sample"};
        for (int i = 0; i < POWERS.size(); i++) {
            if (step(data, POWERS.get(i)) == RESEARCH && ModItems.has(player, research[i])) {
                advance(player, POWERS.get(i), RESEARCH);
            }
        }
        if (step(data, CreatureType.STARLESS_MOTHER) == DISRUPT && player.tickCount % 200 == 0
                && player.level().dimension() == Level.OVERWORLD) {
            sprout(player, NESTS - data.count("nests"));
        }
    }

    @SubscribeEvent
    static void slept(SleepFinishedTimeEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (player.isSleeping()) {
                slept(player);
            }
        }
    }

    public static void slept(ServerPlayer player) {
        int step = step(Magic.get(player), CreatureType.SLEEPER_BELOW);
        if (step == SIGNS) {
            advance(player, CreatureType.SLEEPER_BELOW, SIGNS);
        } else if (step == DISRUPT && near(player.serverLevel(), player.blockPosition(), "lucid_anchor", 8)) {
            advance(player, CreatureType.SLEEPER_BELOW, DISRUPT);
        }
    }

    public static void used(ServerPlayer player, String what) {
        MagicData data = Magic.get(player);
        boolean night = player.level().getDayTime() % 24000 >= 13000;
        switch (what) {
            case "talking_skull" -> advance(player, CreatureType.ONE_BEYOND, SIGNS);
            case "telescope" -> advance(player, CreatureType.PALE_ARCHITECT, SIGNS);
            case "aether_lens" -> {
                if (night) {
                    advance(player, CreatureType.STARLESS_MOTHER, SIGNS);
                }
            }
            case "standing_stone" -> {
                if (step(data, CreatureType.ONE_BEYOND) != DISRUPT) {
                    return;
                }
                data.counters.put(night ? "stone.night" : "stone.day", 1);
                if (data.count("stone.night") > 0 && data.count("stone.day") > 0) {
                    advance(player, CreatureType.ONE_BEYOND, DISRUPT);
                } else {
                    player.sendSystemMessage(Component.translatable(night ? "message.atherium.inquiry.stone_day"
                            : "message.atherium.inquiry.stone_night").withStyle(ChatFormatting.GRAY));
                }
            }
            default -> {
            }
        }
    }

    @SubscribeEvent
    static void broke(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        if (event.getState().is(ModBlocks.get("standing_stone"))) {
            advance(player, CreatureType.PALE_ARCHITECT, DISRUPT);
        } else if (event.getState().is(ModBlocks.get("brood_nest"))) {
            nestGone(player);
        }
    }

    public static void nestGone(ServerPlayer player) {
        MagicData data = Magic.get(player);
        if (step(data, CreatureType.STARLESS_MOTHER) == DISRUPT && data.increment("nests") >= NESTS) {
            advance(player, CreatureType.STARLESS_MOTHER, DISRUPT);
        }
    }

    public static int sprout(ServerPlayer player, int wanted) {
        ServerLevel level = player.serverLevel();
        if (wanted <= 0 || near(level, player.blockPosition(), "brood_nest", 20)) {
            return 0;
        }
        int laid = 0;
        for (int tries = 0; tries < 60 && laid < wanted; tries++) {
            double angle = player.getRandom().nextDouble() * Math.PI * 2, far = 5 + player.getRandom().nextInt(9);
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * far);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * far);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(y - player.getY()) > 6) {
                y = player.getBlockY();
            }
            BlockPos pos = new BlockPos(x, y, z);
            if (level.getBlockState(pos).canBeReplaced() && level.getFluidState(pos).isEmpty()
                    && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                level.setBlock(pos, ModBlocks.get("brood_nest").defaultBlockState(), Block.UPDATE_ALL);
                laid++;
            }
        }
        if (laid > 0) {
            player.sendSystemMessage(Component.translatable("message.atherium.inquiry.sprouted")
                    .withStyle(ChatFormatting.DARK_RED));
        }
        return laid;
    }

    private static boolean near(ServerLevel level, BlockPos pos, String block, int reach) {
        var wanted = ModBlocks.get(block);
        for (BlockPos each : BlockPos.betweenClosed(pos.offset(-reach, -4, -reach), pos.offset(reach, 4, reach))) {
            if (level.getBlockState(each).is(wanted)) {
                return true;
            }
        }
        return false;
    }

    public static String sought(MagicData data) {
        if (!Progress.done(data, Milestone.HOLLOW_KING) && Progress.stage(data) == Stage.MASTERY) {
            return "kings_seat";
        }
        String[][] places = {{null, "sunken_library", null}, {"catacomb", "frozen_clocktower", "standing_stones"},
                {"ruined_observatory", "mirage_palace", "standing_stones"}, {null, "failed_laboratory", null}};
        for (int i = 0; i < POWERS.size(); i++) {
            int step = step(data, POWERS.get(i));
            if (step < CONFRONT && places[i][step] != null) {
                return places[i][step];
            }
        }
        return null;
    }

    public static boolean compass(ServerPlayer player) {
        String wanted = sought(Magic.get(player));
        if (wanted == null) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var holder = structures.getHolder(ResourceKey.create(Registries.STRUCTURE, Atherium.id(wanted)));
        if (holder.isEmpty()) {
            return false;
        }
        var found = level.getChunkSource().getGenerator().findNearestMapStructure(level,
                HolderSet.direct(holder.get()), player.blockPosition(), 120, false);
        Component name = Component.translatable("structure.atherium." + wanted);
        if (found == null) {
            player.displayClientMessage(Component.translatable("message.atherium.compass.nowhere", name), false);
            return true;
        }
        BlockPos at = found.getFirst();
        double dx = at.getX() - player.getX(), dz = at.getZ() - player.getZ();
        String[] ways = {"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"};
        int way = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(-dx, dz)) / 45), 8);
        player.displayClientMessage(Component.translatable("message.atherium.compass.found", name,
                (int) Math.hypot(dx, dz), ways[way], at.getX(), at.getZ()).withStyle(ChatFormatting.AQUA), false);
        return true;
    }
}
