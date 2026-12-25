package dev.amberkoukuro.mc.atherium.neo1_21_1.divine;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = Atherium.MODID)
final class TempBlocks {
    private static final Map<GlobalPos, Change> CHANGES = new HashMap<>();

    private TempBlocks() {
    }

    static void set(ServerLevel level, BlockPos pos, BlockState state, int ticks) {
        GlobalPos at = GlobalPos.of(level.dimension(), pos.immutable());
        long until = level.getGameTime() + ticks;
        Change old = CHANGES.get(at);
        BlockState was = old != null && level.getBlockState(pos) == old.put ? old.was : level.getBlockState(pos);
        CHANGES.put(at, new Change(was, state, until));
        level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static void restore(MinecraftServer server, GlobalPos at, Change change) {
        ServerLevel level = server.getLevel(at.dimension());
        if (level != null && level.getBlockState(at.pos()) == change.put) {
            level.setBlock(at.pos(), change.was, Block.UPDATE_ALL);
        }
    }

    static boolean holds(ServerLevel level, BlockPos pos) {
        return CHANGES.containsKey(GlobalPos.of(level.dimension(), pos));
    }

    @SubscribeEvent
    static void tick(ServerTickEvent.Post event) {
        if (CHANGES.isEmpty()) {
            return;
        }
        CHANGES.entrySet().removeIf(entry -> {
            ServerLevel level = event.getServer().getLevel(entry.getKey().dimension());
            if (level != null && level.getGameTime() < entry.getValue().until) {
                return false;
            }
            restore(event.getServer(), entry.getKey(), entry.getValue());
            return true;
        });
    }

    @SubscribeEvent
    static void broken(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && holds(level, event.getPos())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void stopping(ServerStoppingEvent event) {
        CHANGES.forEach((at, change) -> restore(event.getServer(), at, change));
        CHANGES.clear();
    }

    private record Change(BlockState was, BlockState put, long until) {
    }
}
