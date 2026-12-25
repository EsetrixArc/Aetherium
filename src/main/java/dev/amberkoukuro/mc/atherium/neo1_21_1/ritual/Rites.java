package dev.amberkoukuro.mc.atherium.neo1_21_1.ritual;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.Entropy;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.PedestalEntity;
import dev.amberkoukuro.mc.atherium.neo1_21_1.cataclysm.Cataclysms;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Creature;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.CreatureType;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.GreatFight;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.School;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Inquiry;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Milestone;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Progress;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModBlocks;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModEntities;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModSounds;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Servants;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Terrain;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.*;

public final class Rites {
    public static final double LEASH = 24;
    private static final int GRACE = 60;
    private static final double METEOR_REACH = 52;
    private static final Map<ResourceKey<Level>, Map<BlockPos, Rite>> ACTIVE = new HashMap<>();
    private static final CreatureType[][][] TRIALS = {
            {},
            {{CreatureType.ENTROPY_HUSK, CreatureType.ENTROPY_HUSK, CreatureType.ENTROPY_HUSK},
                    {CreatureType.RUNE_CRAWLER, CreatureType.RUNE_CRAWLER, CreatureType.SPELL_EATER}},
            {{CreatureType.ENTROPY_HUSK, CreatureType.ENTROPY_HUSK, CreatureType.ENTROPY_HUSK,
                    CreatureType.ENTROPY_HUSK},
                    {CreatureType.RUNE_CRAWLER, CreatureType.RUNE_CRAWLER, CreatureType.RUNE_CRAWLER,
                            CreatureType.SPELL_EATER, CreatureType.SPELL_EATER},
                    {CreatureType.HOLLOW_CHOIR, CreatureType.HOLLOW_CHOIR, CreatureType.ENTROPY_HUSK,
                            CreatureType.ENTROPY_HUSK, CreatureType.SPELL_EATER}},
    };

    private Rites() {
    }

    public static boolean running(ServerLevel level, BlockPos focus) {
        return ACTIVE.getOrDefault(level.dimension(), Map.of()).containsKey(focus);
    }

    static void reset() {
        ACTIVE.values().forEach(rites -> rites.values().forEach(rite -> rite.bar.removeAllPlayers()));
        ACTIVE.clear();
        Bloom.PATCHES.clear();
        Skyrock.reset();
    }

    @SubscribeEvent
    static void stopped(ServerStoppedEvent event) {
        reset();
    }

    public static boolean use(ServerPlayer player, BlockPos focus) {
        ServerLevel level = player.serverLevel();
        if (player.isSpectator()) {
            return false;
        }
        Rite running = ACTIVE.getOrDefault(level.dimension(), Map.of()).get(focus);
        if (running != null) {
            if (player.isShiftKeyDown() && running.caster.equals(player.getUUID())) {
                letGo(level, running);
                ACTIVE.get(level.dimension()).remove(focus);
            } else {
                say(player, "running");
            }
            return false;
        }

        Map<BlockPos, Item> offerings = new HashMap<>();
        for (BlockPos pos : Circle.pedestals(level, focus, Tier.GRAND.radius)) {
            if (level.getBlockEntity(pos) instanceof PedestalEntity pedestal && !pedestal.item().isEmpty()
                    && pedestal.channel() == null) {
                offerings.put(pos, pedestal.item().getItem());
            }
        }
        if (offerings.isEmpty()) {
            say(player, "empty");
            ghost(player, focus, Tier.LESSER, 0);
            return false;
        }
        var registry = level.registryAccess().registryOrThrow(Rituals.REGISTRY);
        Holder.Reference<Ritual> match = find(registry, offerings, null);
        for (Tier smaller : new Tier[]{Tier.GREATER, Tier.LESSER}) {
            if (match != null) {
                break;
            }
            Map<BlockPos, Item> within = new HashMap<>(offerings);
            within.keySet().removeIf(pos -> !Circle.inside(pos.getX() - focus.getX(), pos.getZ() - focus.getZ(),
                    smaller.radius));
            match = find(registry, within, smaller);
            if (match != null) {
                offerings = within;
            }
        }
        if (match == null) {
            List<ResourceLocation> laid = items(offerings);
            var partial = registry.holders().filter(r -> contains(r.value().offerings(), laid))
                    .min((a, b) -> a.value().offerings().size() - b.value().offerings().size()).orElse(null);
            if (partial == null) {
                say(player, "offerings");
            } else {
                say(player, "partial");
                ghost(player, focus, partial.value().tier(), partial.value().offerings().size());
            }
            fizzle(level, focus);
            return false;
        }
        Ritual ritual = match.value();
        ResourceLocation id = match.key().location();
        Tier tier = ritual.tier();
        for (BlockPos pos : offerings.keySet()) {
            if (!Circle.inside(pos.getX() - focus.getX(), pos.getZ() - focus.getZ(), tier.radius)) {
                say(player, "outside");
                ghost(player, focus, tier, ritual.offerings().size());
                return false;
            }
        }
        List<Circle.Gap> gaps = Circle.gaps(level, focus, tier);
        if (!gaps.isEmpty()) {
            long chalk = gaps.stream().filter(g -> g.part() == Circle.Part.CHALK).count();
            player.displayClientMessage(Component.translatable("message.atherium.ritual.unfinished",
                    Ritual.name(id), tier.displayName(), chalk, gaps.size() - chalk), false);
            ghost(player, focus, tier, ritual.offerings().size());
            fizzle(level, focus);
            return false;
        }
        if (!Progress.allows(player, ritual.stage())) {
            fizzle(level, focus);
            return false;
        }
        if (Kind.of(ritual) == Kind.SUMMON) {
            CreatureType called = CreatureType.valueOf(ritual.argument().toUpperCase(Locale.ROOT));
            if (called.kind == CreatureType.Kind.BOSS && !Inquiry.ready(player, called)) {
                say(player, "unknown_power");
                fizzle(level, focus);
                return false;
            }
            if (called.kind == CreatureType.Kind.BOSS && !level.getEntitiesOfClass(Creature.class,
                            new AABB(focus).inflate(48), c -> c.brain() instanceof GreatFight)
                    .isEmpty()) {
                say(player, "crowded");
                return false;
            }
        }
        if (ritual.needs().contains("night") && level.isDay() && level.dimensionType().hasSkyLight()) {
            say(player, "night");
            return false;
        }
        if (ritual.needs().contains("day") && !level.isDay()) {
            say(player, "day");
            return false;
        }
        if (ritual.needs().contains("full_moon") && level.getMoonPhase() != 0) {
            say(player, "moon");
            return false;
        }
        String cannot = cannot(player, ritual, focus);
        if (cannot != null) {
            say(player, cannot);
            fizzle(level, focus);
            return false;
        }
        if (ritual.needs().contains("sky") && !level.canSeeSky(focus.above())) {
            say(player, "sky");
            return false;
        }
        if (Kind.of(ritual) == Kind.ATTUNE && Magic.get(player).attuned.contains(ritual.argument())) {
            say(player, "attuned");
            return false;
        }
        if (ACTIVE.getOrDefault(level.dimension(), Map.of()).values().stream().anyMatch(other -> {
            double apart = other.ritual.tier().radius + tier.radius + 2;
            return other.focus.distSqr(focus) < apart * apart;
        })) {
            say(player, "crowded");
            return false;
        }

        Rite rite = new Rite(id, ritual, focus.immutable(), player.getUUID(), level.getGameTime());
        rite.offerings.putAll(offerings);
        for (BlockPos pos : rite.offerings.keySet()) {
            ((PedestalEntity) level.getBlockEntity(pos)).channel(rite.focus, rite.start, rite.length);
        }
        ACTIVE.computeIfAbsent(level.dimension(), d -> new HashMap<>()).put(rite.focus, rite);
        sound(level, focus, ModSounds.RITE_BEGIN.get(), 2);
        player.displayClientMessage(Component.translatable("message.atherium.ritual.begin", Ritual.name(id))
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        show(level, rite);
        return true;
    }

    private static String cannot(ServerPlayer player, Ritual ritual, BlockPos focus) {
        ServerLevel level = player.serverLevel();
        return switch (Kind.of(ritual)) {
            case DAWN, DUSK -> level.dimensionType().hasFixedTime() ? "no_time" : null;
            case WARD -> Wards.warded(level, focus.getX() + 0.5, focus.getZ() + 0.5) ? "warded" : null;
            case RECALL -> Lost.waiting(player) ? null : "nothing_lost";
            case DREAM -> Dreams.already(level, focus, Dreams.Dream.of(ritual.argument())) ? "already_dreaming" : null;
            case SKYROCK -> Skyrock.roomFor(level, focus) ? null : "no_room";
            case BARGAIN -> level.getEntitiesOfClass(Creature.class, new AABB(focus).inflate(48),
                    c -> c.creature() == CreatureType.TITHE_KEEPER && c.isAlive()).isEmpty() ? null : "keeper_here";
            default -> null;
        };
    }

    private static List<ResourceLocation> items(Map<BlockPos, Item> offerings) {
        return offerings.values().stream().map(BuiltInRegistries.ITEM::getKey).sorted().toList();
    }

    private static Holder.Reference<Ritual> find(Registry<Ritual> registry, Map<BlockPos, Item> offerings, Tier tier) {
        List<ResourceLocation> laid = items(offerings);
        return registry.holders()
                .filter(r -> (tier == null || r.value().tier() == tier)
                        && r.value().offerings().stream().sorted().toList().equals(laid))
                .findFirst().orElse(null);
    }

    private static boolean contains(List<ResourceLocation> wanted, List<ResourceLocation> laid) {
        List<ResourceLocation> left = new ArrayList<>(wanted);
        return laid.stream().allMatch(left::remove);
    }

    private static void say(ServerPlayer player, String what) {
        player.displayClientMessage(Component.translatable("message.atherium.ritual." + what), false);
    }

    private static void fizzle(ServerLevel level, BlockPos focus) {
        sound(level, focus, ModSounds.FIZZLE.get(), 1);
        level.sendParticles(ParticleTypes.SMOKE, focus.getX() + 0.5, focus.getY() + 0.8, focus.getZ() + 0.5, 12, 0.3,
                0.2, 0.3, 0.02);
    }

    private static void sound(ServerLevel level, BlockPos at, SoundEvent sound, float volume) {
        level.playSound(null, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, sound, SoundSource.PLAYERS, volume, 1);
    }

    public static void ghost(ServerPlayer player, BlockPos focus, Tier tier, int pedestals) {
        ServerLevel level = player.serverLevel();
        List<Circle.Gap> gaps = new ArrayList<>(Circle.gaps(level, focus, tier));
        int near = tier.radius == 2 ? 1 : 2;
        int have = Circle.pedestals(level, focus, tier.radius).size();
        int[][] spots = {{near, 0}, {-near, 0}, {0, near}, {0, -near}};
        for (int i = 0; i < spots.length && have < pedestals; i++) {
            BlockPos spot = focus.offset(spots[i][0], 0, spots[i][1]);
            if (!(level.getBlockEntity(spot) instanceof PedestalEntity)) {
                gaps.add(new Circle.Gap(spot, Circle.Part.PEDESTAL));
                have++;
            }
        }
        if (!level.getBlockState(focus).is(ModBlocks.get("ritual_focus"))) {
            gaps.add(new Circle.Gap(focus, Circle.Part.FOCUS));
        }
        RiteKit.KIT.send(player, player, Cue.of(RiteKit.GHOST).at(Vec3.atBottomCenterOf(focus))
                .points(gaps.stream().map(g -> Vec3.atBottomCenterOf(g.pos())).toList())
                .entities(gaps.stream().mapToInt(g -> g.part().ordinal()).toArray())
                .value(tier.radius).duration(gaps.isEmpty() ? 0 : 2400));
    }

    public static void showCircle(ServerPlayer player, ResourceLocation id) {
        ServerLevel level = player.serverLevel();
        Ritual ritual = level.registryAccess().registryOrThrow(Rituals.REGISTRY).get(id);
        if (ritual == null) {
            return;
        }
        BlockPos looked = null;
        if (player.pick(8, 1, false) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            looked = level.getBlockState(hit.getBlockPos()).is(ModBlocks.get("ritual_focus")) ? hit.getBlockPos()
                    : hit.getBlockPos().relative(hit.getDirection());
        }
        BlockPos focus = looked != null && level.getBlockState(looked).is(ModBlocks.get("ritual_focus")) ? looked
                : BlockPos.findClosestMatch(player.blockPosition(), 6, 3,
                        p -> level.getBlockState(p).is(ModBlocks.get("ritual_focus")))
                .orElse(looked != null ? looked : ahead(player, ritual.tier().radius + 2));
        ghost(player, focus, ritual.tier(), ritual.offerings().size());
        player.displayClientMessage(Component.translatable("message.atherium.ritual.shown", Ritual.name(id),
                ritual.tier().displayName()), false);
    }

    private static BlockPos ahead(ServerPlayer player, int distance) {
        ServerLevel level = player.serverLevel();
        Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
        BlockPos at = BlockPos.containing(player.position().add(look.scale(distance)));
        for (int y = 3; y >= -6; y--) {
            BlockPos spot = at.above(y);
            if (!level.getBlockState(spot.below()).getCollisionShape(level, spot.below()).isEmpty()
                    && level.getBlockState(spot).canBeReplaced()) {
                return spot;
            }
        }
        return at;
    }

    @SubscribeEvent
    static void tick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Bloom.tick(level);
        Skyrock.tick(level);
        Wards.tick(level);
        Map<BlockPos, Rite> rites = ACTIVE.get(level.dimension());
        if (rites == null) {
            return;
        }
        for (Iterator<Rite> it = rites.values().iterator(); it.hasNext(); ) {
            if (advance(level, it.next())) {
                it.remove();
            }
        }
    }

    private static boolean advance(ServerLevel level, Rite rite) {
        int age = (int) (level.getGameTime() - rite.start);
        if (!level.isLoaded(rite.focus)) {
            letGo(level, rite);
            return true;
        }
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(rite.caster);
        boolean gone = caster == null || !caster.isAlive() || caster.serverLevel() != level
                || caster.distanceToSqr(Vec3.atCenterOf(rite.focus)) > LEASH * LEASH;
        boolean broken = !level.getBlockState(rite.focus).is(ModBlocks.get("ritual_focus"));
        for (var offering : rite.offerings.entrySet()) {
            broken |= !(level.getBlockEntity(offering.getKey()) instanceof PedestalEntity pedestal)
                    || !pedestal.item().is(offering.getValue());
        }
        if (gone || broken) {
            if (age < GRACE || caster == null) {
                letGo(level, rite);
            } else {
                fail(level, rite, caster, gone ? "abandoned" : "broken");
            }
            return true;
        }

        int radius = rite.ritual.tier().radius;
        Vec3 centre = Vec3.atBottomCenterOf(rite.focus);
        List<LivingEntity> within = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(rite.focus).inflate(radius, 2, radius), e -> e.isAlive()
                        && Circle.inside(e.getX() - centre.x, e.getZ() - centre.z, radius));
        long intruders = within.stream()
                .filter(e -> rite.drawn.contains(e.getUUID())
                        || e instanceof Enemy && e instanceof Mob && !Servants.serves(e, rite.caster))
                .count();
        long helpers = within.stream().filter(e -> e instanceof ServerPlayer p && p != caster && !p.isSpectator()).count();
        boolean candle = BlockPos.findClosestMatch(rite.focus, radius + 2, 2,
                p -> level.getBlockState(p).is(ModBlocks.get("witness_candle"))).isPresent();
        float drain = 0.0012F * intruders * (candle ? 0.5F : 1);
        if (age % 10 == 0 && !Circle.gaps(level, rite.focus, rite.ritual.tier()).isEmpty()) {
            rite.stability -= 0.08F;
            say(caster, "circle_broken");
        }
        rite.stability = Mth.clamp(rite.stability - drain + 0.0003F * helpers + (intruders == 0 ? 0.0002F : 0), 0, 1);
        if (rite.stability <= 0) {
            fail(level, rite, caster, "overrun");
            return true;
        }

        Tier tier = rite.ritual.tier();
        while (Config.RITE_TRIALS.get() && rite.waves < tier.waves && age < rite.length - GRACE
                && age >= GRACE + rite.waves * (rite.length - 160) / tier.waves) {
            wave(level, rite, caster, rite.waves++);
        }
        if (age >= rite.length) {
            succeed(level, rite, caster);
            return true;
        }
        ambient(level, rite, age);
        if (age % 10 == 0) {
            show(level, rite);
        }
        if (age % 40 == 20) {
            sound(level, rite.focus, ModSounds.RITE_PULSE.get(), 1.5F);
        }
        return false;
    }

    private static void show(ServerLevel level, Rite rite) {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(rite.caster);
        if (caster == null) {
            return;
        }
        rite.bar.setProgress(Mth.clamp((level.getGameTime() - rite.start) / (float) rite.length, 0, 1));
        rite.bar.setName(Component.translatable("message.atherium.ritual.bar", Ritual.name(rite.id),
                Mth.ceil(rite.stability * 100)));
        rite.bar.setColor(rite.stability > 0.66F ? BossEvent.BossBarColor.BLUE
                : rite.stability > 0.33F ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.RED);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(Vec3.atCenterOf(rite.focus)) < 40 * 40) {
                rite.bar.addPlayer(player);
            } else {
                rite.bar.removePlayer(player);
            }
        }
        RiteKit.KIT.near(caster, Vec3.atCenterOf(rite.focus), cue(level, rite, RiteKit.STATE));
    }

    private static Cue.Builder cue(ServerLevel level, Rite rite, String name) {
        int tint = switch (rite.kind) {
            case ATTUNE -> School.valueOf(rite.ritual.argument().toUpperCase(Locale.ROOT)).color;
            case DREAM -> Dreams.Dream.of(rite.ritual.argument()).colour;
            default -> -1;
        };
        return Cue.of(name).at(Vec3.atBottomCenterOf(rite.focus))
                .points(rite.offerings.keySet().stream().map(Vec3::atBottomCenterOf).toList())
                .entities(rite.ritual.tier().ordinal(), rite.kind.ordinal(), tint)
                .value(Math.round(rite.stability * 1000))
                .age(level.getGameTime() - rite.start)
                .duration(rite.length);
    }

    private static void ambient(ServerLevel level, Rite rite, int age) {
        if (age % 4 == 0) {
            int radius = rite.ritual.tier().radius;
            double a = level.getRandom().nextDouble() * Math.PI * 2;
            level.sendParticles(ParticleTypes.ENCHANT, rite.focus.getX() + 0.5 + Math.cos(a) * radius,
                    rite.focus.getY() + 0.6, rite.focus.getZ() + 0.5 + Math.sin(a) * radius, 4, 0.2, 0.3, 0.2, 0.5);
        }
    }

    private static void wave(ServerLevel level, Rite rite, ServerPlayer caster, int wave) {
        sound(level, rite.focus, ModSounds.RITE_WAVE.get(), 3);
        say(caster, "wave");
        RandomSource random = level.getRandom();
        int radius = rite.ritual.tier().radius;
        for (CreatureType type : TRIALS[rite.ritual.tier().ordinal()][wave]) {
            Vec3 at = footing(level, rite.focus, radius + 4 + random.nextInt(4), random);
            if (at == null) {
                continue;
            }
            Creature creature = ModEntities.creature(type).spawn(level, BlockPos.containing(at), MobSpawnType.EVENT);
            if (creature != null) {
                creature.march(Vec3.atBottomCenterOf(rite.focus));
                rite.drawn.add(creature.getUUID());
                puff(level, creature.position(), ParticleTypes.PORTAL, 40);
            }
        }
    }

    private static Vec3 footing(ServerLevel level, BlockPos focus, double distance, RandomSource random) {
        for (int tries = 0; tries < 12; tries++) {
            double a = random.nextDouble() * Math.PI * 2;
            BlockPos column = BlockPos.containing(focus.getX() + 0.5 + Math.cos(a) * distance, focus.getY(),
                    focus.getZ() + 0.5 + Math.sin(a) * distance);
            for (int y = 4; y >= -4; y--) {
                BlockPos at = column.above(y);
                if (!level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty()
                        && level.getBlockState(at).getCollisionShape(level, at).isEmpty()
                        && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()) {
                    return Vec3.atBottomCenterOf(at);
                }
            }
        }
        return null;
    }

    private static void puff(ServerLevel level, Vec3 at, ParticleOptions particle, int count) {
        level.sendParticles(particle, at.x, at.y + 1, at.z, count, 0.3, 0.6, 0.3, 0.1);
    }

    private static void close(ServerLevel level, Rite rite) {
        rite.bar.removeAllPlayers();
        for (BlockPos pos : rite.offerings.keySet()) {
            if (level.getBlockEntity(pos) instanceof PedestalEntity pedestal) {
                pedestal.release();
            }
        }
    }

    private static void letGo(ServerLevel level, Rite rite) {
        close(level, rite);
        fizzle(level, rite.focus);
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(rite.caster);
        if (caster != null) {
            say(caster, "let_go");
            RiteKit.KIT.near(caster, Vec3.atCenterOf(rite.focus), cue(level, rite, RiteKit.FAIL));
        }
    }

    private static void fail(ServerLevel level, Rite rite, ServerPlayer caster, String why) {
        close(level, rite);
        RandomSource random = level.getRandom();
        Vec3 centre = Vec3.atBottomCenterOf(rite.focus);
        int burnt = random.nextInt(rite.offerings.size()), i = 0;
        for (var offering : rite.offerings.entrySet()) {
            if (level.getBlockEntity(offering.getKey()) instanceof PedestalEntity pedestal
                    && pedestal.item().is(offering.getValue())) {
                ItemStack stack = pedestal.item();
                pedestal.setItem(ItemStack.EMPTY);
                if (i == burnt) {
                    puff(level, Vec3.atBottomCenterOf(offering.getKey()), ParticleTypes.LARGE_SMOKE, 20);
                } else {
                    Vec3 top = Vec3.atBottomCenterOf(offering.getKey()).add(0, 1.2, 0);
                    Vec3 out = top.subtract(centre).multiply(1, 0, 1).normalize().scale(0.25);
                    level.addFreshEntity(new ItemEntity(level, top.x, top.y, top.z, stack, out.x, 0.3, out.z));
                }
            }
            i++;
        }
        int weight = rite.ritual.tier().ordinal() + 1;
        double reach = rite.ritual.tier().radius + 3;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(rite.focus).inflate(reach, 3, reach),
                e -> e.isAlive() && !rite.drawn.contains(e.getUUID()) && !(e instanceof ServerPlayer p && p.isCreative()))) {
            e.hurt(level.damageSources().magic(), 4 * weight);
            Vec3 out = e.position().subtract(centre).multiply(1, 0, 1);
            out = out.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : out.normalize();
            e.push(out.x * 0.8, 0.5, out.z * 0.8);
            e.hurtMarked = true;
        }
        RegionData.of(level).addEntropy(level, rite.focus, 15 * weight);
        backfire(level, rite, caster);
        for (int n = 0; n < weight && Config.RITE_TRIALS.get(); n++) {
            Vec3 at = footing(level, rite.focus, 2 + random.nextInt(2), random);
            if (at != null) {
                ModEntities.creature(CreatureType.ENTROPY_HUSK).spawn(level, BlockPos.containing(at),
                        MobSpawnType.EVENT);
            }
        }
        level.sendParticles(ParticleTypes.EXPLOSION, centre.x, centre.y + 1, centre.z, 8, 1.5, 0.5, 1.5, 0);
        sound(level, rite.focus, ModSounds.RITE_FAIL.get(), 3);
        if (caster != null) {
            if (!caster.isCreative()) {
                Entropy.add(caster, 8 * weight, School.ARCANA);
            }
            caster.displayClientMessage(Component.translatable("message.atherium.ritual.failed." + why)
                    .withStyle(ChatFormatting.RED), false);
            RiteKit.KIT.near(caster, centre, cue(level, rite, RiteKit.FAIL));
        }
    }

    private static void backfire(ServerLevel level, Rite rite, ServerPlayer caster) {
        RandomSource random = level.getRandom();
        BlockPos focus = rite.focus;
        switch (rite.kind) {
            case STORM, CLEAR_WEATHER -> {
                level.setWeatherParameters(0, 2400, true, true);
                for (int i = 0; i < 4; i++) {
                    var bolt = EntityType.LIGHTNING_BOLT.create(level);
                    bolt.moveTo(focus.getX() + 0.5 + random.nextGaussian() * 5, focus.getY(),
                            focus.getZ() + 0.5 + random.nextGaussian() * 5);
                    bolt.setVisualOnly(true);
                    level.addFreshEntity(bolt);
                }
            }
            case DAWN, DUSK -> level.setDayTime(level.getDayTime() + 2000 + random.nextInt(20_000));
            case BLOOM -> {
                for (BlockPos pos : BlockPos.betweenClosed(focus.offset(-8, -2, -8), focus.offset(8, 2, 8))) {
                    BlockState state = level.getBlockState(pos);
                    if ((state.is(Blocks.SHORT_GRASS) || state.is(Blocks.FERN)
                            || state.is(BlockTags.SMALL_FLOWERS))
                            && Blocks.DEAD_BUSH.defaultBlockState().canSurvive(level, pos)) {
                        level.setBlock(pos, Blocks.DEAD_BUSH.defaultBlockState(), 3);
                    }
                }
            }
            case SUMMON, FAMILIAR, RECALL, BARGAIN, VIGIL -> {
                if (!Config.RITE_TRIALS.get()) {
                    return;
                }
                Vec3 at = footing(level, focus, 3, random);
                if (at != null) {
                    ModEntities.creature(random.nextBoolean() ? CreatureType.SPELL_EATER : CreatureType.HOLLOW_CHOIR)
                            .spawn(level, BlockPos.containing(at), MobSpawnType.EVENT);
                    if (caster != null) {
                        say(caster, "wrong_thing");
                    }
                }
            }
            default -> {
            }
        }
    }

    private static void succeed(ServerLevel level, Rite rite, ServerPlayer caster) {
        close(level, rite);
        List<ItemStack> given = new ArrayList<>();
        for (BlockPos pos : rite.offerings.keySet()) {
            if (level.getBlockEntity(pos) instanceof PedestalEntity pedestal) {
                given.add(pedestal.item().copyWithCount(1));
                ItemStack left = pedestal.item().getCraftingRemainingItem();
                pedestal.setItem(left);
                puff(level, Vec3.atBottomCenterOf(pos), ParticleTypes.ENCHANT, 30);
            }
        }
        for (UUID id : rite.drawn) {
            if (level.getEntity(id) instanceof Mob mob && mob.isAlive()) {
                puff(level, mob.position(), ParticleTypes.REVERSE_PORTAL, 40);
                mob.discard();
            }
        }
        sound(level, rite.focus, ModSounds.RITE_SUCCESS.get(), 4);
        RiteKit.KIT.near(caster, Vec3.atCenterOf(rite.focus), cue(level, rite, RiteKit.SUCCESS));
        apply(level, rite, caster, given);
        caster.displayClientMessage(Component.translatable("message.atherium.ritual.done", Ritual.name(rite.id))
                .withStyle(ChatFormatting.LIGHT_PURPLE), false);

        int radius = rite.ritual.tier().radius;
        for (ServerPlayer player : level.players()) {
            Vec3 offset = player.position().subtract(Vec3.atBottomCenterOf(rite.focus));
            if (player == caster || Circle.inside(offset.x, offset.z, radius)) {
                Progress.complete(player, Milestone.FIRST_RITE);
                if (rite.ritual.tier() == Tier.GRAND) {
                    Progress.complete(player, Milestone.GRAND_RITE);
                }
            }
        }
    }

    private static void apply(ServerLevel level, Rite rite, ServerPlayer caster, List<ItemStack> given) {
        BlockPos focus = rite.focus;
        Vec3 above = Vec3.atBottomCenterOf(focus).add(0, 1.5, 0);
        String argument = rite.ritual.argument();
        var data = Magic.get(caster);
        switch (rite.kind) {
            case CLEAR_WEATHER -> level.setWeatherParameters(12000, 0, false, false);
            case STORM -> level.setWeatherParameters(0, 12000, true, true);
            case SANCTIFY -> {
                RegionData.of(level).addEntropy(level, focus, -200);
                RegionData.of(level).clearImprint(level, focus);
            }
            case FORGET -> {
                data.forbidden = 0;
                data.entropy = 0;
                Magic.sync(caster);
            }
            case BLOOM -> Bloom.begin(level, focus);
            case ITEM -> {
                ResourceLocation item = ResourceLocation.parse(argument);
                ItemEntity made = new ItemEntity(level, above.x, above.y, above.z,
                        new ItemStack(BuiltInRegistries.ITEM.get(item)), 0, 0.15, 0);
                made.setUnlimitedLifetime();
                level.addFreshEntity(made);
            }
            case ATTUNE -> {
                if (data.attuned.size() >= 2) {
                    caster.sendSystemMessage(Component.translatable("message.atherium.ritual.loosened",
                            School.valueOf(data.attuned.remove(0).toUpperCase(Locale.ROOT)).displayName()));
                }
                data.attuned.add(argument);
                Magic.sync(caster);
                caster.sendSystemMessage(Component.translatable("message.atherium.ritual.attuned_to",
                                School.valueOf(argument.toUpperCase(Locale.ROOT)).displayName())
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
                Progress.complete(caster, Milestone.ATTUNE);
            }
            case FAMILIAR -> {
                Creature familiar = summon(level, argument, above);
                if (familiar != null) {
                    familiar.setOwner(caster);
                    Progress.complete(caster, Milestone.COMPANION);
                }
            }
            case SUMMON -> {
                CreatureType type = CreatureType.valueOf(argument.toUpperCase(Locale.ROOT));
                if (type.kind == CreatureType.Kind.BOSS) {
                    Creature power = ModEntities.creature(type).spawn(level, focus.above(), MobSpawnType.MOB_SUMMONED);
                    if (power != null && power.brain() instanceof GreatFight fight) {
                        fight.begin(power, focus, given);
                    } else {
                        for (ItemStack stack : given) {
                            level.addFreshEntity(new ItemEntity(level, above.x, above.y, above.z, stack, 0, 0.15, 0));
                        }
                    }
                    return;
                }
                Vec3 away = Vec3.atBottomCenterOf(focus).subtract(caster.position()).multiply(1, 0, 1);
                away = away.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : away.normalize();
                Vec3 at = room(level, focus, away, rite.ritual.tier().radius + 3, ModEntities.creature(type));
                Creature summoned = summon(level, argument, at);
                if (summoned != null) {
                    summoned.setPersistenceRequired();
                    if (!caster.isCreative()) {
                        summoned.setTarget(caster);
                    }
                    for (int y = 0; y < 14; y += 2) {
                        puff(level, at.add(0, y, 0), ParticleTypes.SOUL_FIRE_FLAME, 20);
                    }
                }
            }
            case DAWN, DUSK -> {
                long wanted = rite.kind == Kind.DAWN ? 1000 : 13_000;
                long now = level.getDayTime();
                level.setDayTime(now + Math.floorMod(wanted - now, 24_000L));
            }
            case WARD -> Wards.raise(level, focus);
            case RECALL -> {
                var back = Lost.recall(level, caster, room(level, focus, new Vec3(1, 0, 0), 1.5,
                        EntityType.WOLF));
                if (back != null) {
                    caster.sendSystemMessage(Component.translatable("message.atherium.ritual.recalled",
                            back.getDisplayName()).withStyle(ChatFormatting.AQUA));
                }
            }
            case DREAM -> Dreams.begin(level, focus, Dreams.Dream.of(argument));
            case SKYROCK -> Skyrock.begin(level, focus);
            case BARGAIN -> {
                Vec3 look = Vec3.atBottomCenterOf(focus).subtract(caster.position()).multiply(1, 0, 1);
                look = look.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : look.normalize();
                Creature keeper = summon(level, "tithe_keeper", room(level, focus, look, 2.5,
                        ModEntities.creature(CreatureType.TITHE_KEEPER)));
                if (keeper != null) {
                    keeper.setPersistenceRequired();
                    say(caster, "keeper_comes");
                }
            }
            case VIGIL -> {
                int radius = rite.ritual.tier().radius;
                List<ServerPlayer> kept = level.players().stream().filter(p -> {
                    Vec3 offset = p.position().subtract(Vec3.atBottomCenterOf(focus));
                    return !p.isSpectator() && (p == caster || Circle.inside(offset.x, offset.z, radius));
                }).toList();
                int lasts = 24_000 + 12_000 * (kept.size() - 1);
                for (ServerPlayer player : kept) {
                    player.addEffect(new MobEffectInstance(RiteEffects.MOONLIT, lasts, 0,
                            false, false, true));
                    player.sendSystemMessage(Component.translatable("message.atherium.ritual.moonlit")
                            .withStyle(ChatFormatting.AQUA));
                }
            }
            case METEOR -> {
                Vec3 look = Vec3.directionFromRotation(0, caster.getYRot());
                Vec3 spot = Vec3.atCenterOf(focus).add(look.scale(METEOR_REACH));
                BlockPos ground = Terrain.surface(caster, spot.x, spot.z, focus.getY() + 40);
                Vec3 target = new Vec3(spot.x, ground == null ? focus.getY() : ground.getY() + 1, spot.z);
                if (!Cataclysms.fall(caster, target)) {
                    say(caster, "meteor_busy");
                }
            }
        }
    }

    private static Vec3 room(ServerLevel level, BlockPos focus, Vec3 away, double distance, EntityType<?> type) {
        double wanted = Math.atan2(away.z, away.x);
        for (int turn = 0; turn < 16; turn++) {
            double angle = wanted + (turn + 1) / 2 * (turn % 2 == 0 ? 1 : -1) * Math.PI / 8;
            double x = focus.getX() + 0.5 + Math.cos(angle) * distance;
            double z = focus.getZ() + 0.5 + Math.sin(angle) * distance;
            for (int y = 6; y >= -6; y--) {
                BlockPos at = BlockPos.containing(x, focus.getY() + y, z);
                if (!level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty()
                        && level.noCollision(type.getSpawnAABB(at.getX() + 0.5, at.getY(), at.getZ() + 0.5))) {
                    return Vec3.atBottomCenterOf(at);
                }
            }
        }
        return Vec3.atBottomCenterOf(focus.above());
    }

    private static Creature summon(ServerLevel level, String type, Vec3 at) {
        return ModEntities.creature(CreatureType.valueOf(type.toUpperCase(Locale.ROOT)))
                .spawn(level, BlockPos.containing(at), MobSpawnType.MOB_SUMMONED);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void died(LivingDeathEvent event) {
        Lost.died(event.getEntity());
    }

    @SubscribeEvent
    static void spawning(FinalizeSpawnEvent event) {
        Wards.spawning(event);
    }

    @SubscribeEvent
    static void hurt(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getNewDamage() > 0) {
            ACTIVE.getOrDefault(player.level().dimension(), Map.of()).values().stream()
                    .filter(rite -> rite.caster.equals(player.getUUID()))
                    .forEach(rite -> rite.stability -= 0.004F * event.getNewDamage());
        }
    }

    public static void skip(ServerLevel level, BlockPos focus, int ticks) {
        Rite rite = ACTIVE.getOrDefault(level.dimension(), Map.of()).get(focus);
        if (rite != null) {
            rite.start -= ticks;
        }
    }

    private static final class Rite {
        final ResourceLocation id;
        final Ritual ritual;
        final Kind kind;
        final BlockPos focus;
        final UUID caster;
        final Map<BlockPos, Item> offerings = new HashMap<>();
        final List<UUID> drawn = new ArrayList<>();
        final ServerBossEvent bar;
        final int length;
        long start;
        float stability = 1;
        int waves;

        Rite(ResourceLocation id, Ritual ritual, BlockPos focus, UUID caster, long start) {
            this.id = id;
            this.ritual = ritual;
            this.kind = Kind.of(ritual);
            this.focus = focus;
            this.caster = caster;
            this.start = start;
            this.length = Math.max(100, (int) (ritual.tier().length * Config.RITE_LENGTH.get()));
            this.bar = new ServerBossEvent(Ritual.name(id), BossEvent.BossBarColor.BLUE,
                    BossEvent.BossBarOverlay.NOTCHED_10);
            bar.setProgress(0);
        }
    }

    private static final class Bloom {
        private static final List<Patch> PATCHES = new ArrayList<>();
        private static final int RADIUS = 14, PULSES = 6, GAP = 20;

        static void begin(ServerLevel level, BlockPos centre) {
            PATCHES.add(new Patch(level.dimension(), centre, level.getGameTime()));
        }

        static void tick(ServerLevel level) {
            PATCHES.removeIf(patch -> {
                if (patch.dimension != level.dimension()) {
                    return false;
                }
                long age = level.getGameTime() - patch.start;
                if (age % GAP == 0) {
                    pulse(level, patch.centre);
                }
                return age >= PULSES * GAP;
            });
        }

        private static void pulse(ServerLevel level, BlockPos centre) {
            RandomSource random = level.getRandom();
            for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-RADIUS, -3, -RADIUS),
                    centre.offset(RADIUS, 3, RADIUS))) {
                if (!level.isLoaded(pos) || pos.distSqr(centre) > RADIUS * RADIUS) {
                    continue;
                }
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof BonemealableBlock plant && random.nextFloat()
                        < (state.is(Blocks.GRASS_BLOCK) ? 0.008F : 0.6F)
                        && plant.isValidBonemealTarget(level, pos, state)
                        && plant.isBonemealSuccess(level, random, pos, state)) {
                    plant.performBonemeal(level, random, pos.immutable(), state);
                    if (random.nextInt(3) == 0) {
                        level.levelEvent(1505, pos.immutable(), 6);
                    }
                }
            }
        }

        private record Patch(ResourceKey<Level> dimension, BlockPos centre, long start) {
        }
    }
}
