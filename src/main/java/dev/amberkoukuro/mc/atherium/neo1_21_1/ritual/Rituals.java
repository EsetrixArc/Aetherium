package dev.amberkoukuro.mc.atherium.neo1_21_1.ritual;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.PedestalEntity;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.Registry;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

/** Chalk circle, offerings on pedestals, then use the focus. TODO: timed events and mobs to fend off. */
public final class Rituals {
    public static final ResourceKey<Registry<Ritual>> REGISTRY =
            ResourceKey.createRegistryKey(Atherium.id("ritual"));

    public static void register(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(REGISTRY, Ritual.CODEC);
    }

    public static boolean perform(ServerPlayer player, BlockPos focus) {
        var level = player.serverLevel();
        int chalk = 0;
        List<PedestalEntity> pedestals = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(focus.offset(-3, -1, -3), focus.offset(3, 1, 3))) {
            if (level.getBlockState(pos).is(ModBlocks.get("chalk_line"))) {
                chalk++;
            } else if (level.getBlockEntity(pos) instanceof PedestalEntity p && !p.item().isEmpty()) {
                pedestals.add(p);
            }
        }
        var offered = pedestals.stream()
                .map(p -> BuiltInRegistries.ITEM.getKey(p.item().getItem()))
                .sorted().toList();
        var ritual = level.registryAccess().registryOrThrow(REGISTRY).stream()
                .filter(r -> r.offerings().stream().sorted().toList().equals(offered))
                .findFirst();
        if (ritual.isEmpty()) {
            return fail(player, "offerings");
        }
        if (chalk < ritual.get().chalk()) {
            return fail(player, "chalk");
        }
        pedestals.forEach(p -> p.setItem(ItemStack.EMPTY));
        level.sendParticles(ParticleTypes.ENCHANT, focus.getX() + 0.5, focus.getY() + 1.5, focus.getZ() + 0.5,
                200, 1.5, 0.8, 1.5, 0.5);
        String result = ritual.get().result();
        switch (result) {
            case "clear_weather" -> level.setWeatherParameters(12000, 0, false, false);
            case "storm" -> level.setWeatherParameters(0, 6000, true, true);
            case "meteor" -> EntityType.LIGHTNING_BOLT.spawn(level, focus.offset(8, 0, 8),
                    net.minecraft.world.entity.MobSpawnType.TRIGGERED);
            case "forget" -> {
                Magic.get(player).forbidden = 0;
                Magic.sync(player);
            }
            case "sanctify" -> {
                RegionData.of(level).addEntropy(level, focus, -100);
                RegionData.of(level).clearImprint(level, focus);
            }
            default -> {
                if (result.startsWith("item:")) {
                    var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(result.substring(5)));
                    level.addFreshEntity(new ItemEntity(level, focus.getX() + 0.5, focus.getY() + 1,
                            focus.getZ() + 0.5, new ItemStack(item)));
                }
            }
        }
        return true;
    }

    /** The witness candle's job: with one nearby, say what was wrong. */
    private static boolean fail(ServerPlayer player, String reason) {
        boolean witnessed = BlockPos.findClosestMatch(player.blockPosition(), 8, 3,
                pos -> player.level().getBlockState(pos).is(ModBlocks.get("witness_candle"))).isPresent();
        player.displayClientMessage(Component.translatable(
                witnessed ? "message.atherium.ritual." + reason : "message.atherium.ritual.failed"), true);
        return false;
    }

    private Rituals() {}
}
