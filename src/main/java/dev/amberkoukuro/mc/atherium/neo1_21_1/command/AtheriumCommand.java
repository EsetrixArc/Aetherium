package dev.amberkoukuro.mc.atherium.neo1_21_1.command;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.Entropy;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.CreatureType;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.GreatFight;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Investigation;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.School;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Milestone;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Progress;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Stage;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModComponents;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModEntities;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Spell;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.SpellMatrix;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellKits;
import dev.amberkoukuro.mc.atherium.neo1_21_1.world.AstralWastes;
import dev.amberkoukuro.mc.atherium.neo1_21_1.world.Builder;
import dev.amberkoukuro.mc.atherium.neo1_21_1.world.HollowStructures;
import dev.amberkoukuro.mc.atherium.neo1_21_1.world.Ruins;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class AtheriumCommand {
    private AtheriumCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("atherium")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("mana")
                        .then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                                .executes(c -> run(c, player -> {
                                    Mana.get(player).set(FloatArgumentType.getFloat(c, "amount"));
                                    Mana.sync(player);
                                    return "Mana set";
                                }))))
                .then(Commands.literal("entropy")
                        .then(Commands.argument("amount", FloatArgumentType.floatArg(-100, 100))
                                .executes(c -> run(c, player -> {
                                    Entropy.add(player, FloatArgumentType.getFloat(c, "amount"), School.ARCANA);
                                    return "Entropy: " + Math.round(Magic.get(player).entropy);
                                }))))
                .then(word("learn", "spell",
                        Stream.concat(Stream.of("all"), Arrays.stream(Spell.values()).map(Spell::id)),
                        (player, value) -> {
                            if (value.equals("all")) {
                                Arrays.stream(Spell.values()).forEach(s -> Magic.get(player).known.add(s.id()));
                                Magic.sync(player);
                                return "Learnt every spell";
                            }
                            Spell spell = Spell.byId(value);
                            return spell != null && Magic.learn(player, spell) ? "Learnt " + value : "Nothing new";
                        }))
                .then(word("attune", "school", Arrays.stream(School.values()).map(School::id), (player, value) -> {
                    var attuned = Magic.get(player).attuned;
                    School school = School.valueOf(value.toUpperCase(Locale.ROOT));
                    if (!attuned.remove(school.id())) {
                        attuned.add(school.id());
                        if (attuned.size() > 2) {
                            attuned.removeFirst();
                        }
                    }
                    Magic.sync(player);
                    return "Attuned: " + attuned;
                }))
                .then(Commands.literal("progress")
                        .executes(c -> run(c, AtheriumCommand::progress))
                        .then(word("set", "stage", Arrays.stream(Stage.values()).map(Stage::id), (player, value) -> {
                            Progress.set(player, Stage.valueOf(value.toUpperCase(Locale.ROOT)));
                            return "Stage set to " + value;
                        }))
                        .then(word("complete", "milestone", Arrays.stream(Milestone.values()).map(Milestone::id),
                                (player, value) -> {
                                    Progress.complete(player, Milestone.valueOf(value.toUpperCase(Locale.ROOT)));
                                    return "Completed " + value;
                                }))
                        .then(Commands.literal("reset").executes(c -> run(c, player -> {
                            Progress.set(player, Stage.AWAKENING);
                            return "Progress reset";
                        }))))
                .then(Commands.literal("wastes").executes(c -> run(c, player ->
                        AstralWastes.travel(player) ? "Across" : "The Astral Wastes are not in this world")))
                .then(Commands.literal("leviathan").executes(c -> run(c, player -> leviathan(player, 1)))
                        .then(Commands.argument("phase", IntegerArgumentType.integer(1, 3))
                                .executes(c -> run(c, player ->
                                        leviathan(player, IntegerArgumentType.getInteger(c, "phase"))))))
                .then(Commands.literal("boss")
                        .then(Commands.argument("boss", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(CreatureType.values())
                                        .filter(t -> t.kind == CreatureType.Kind.BOSS).map(CreatureType::id), b))
                                .then(Commands.argument("stage",
                                                IntegerArgumentType.integer(0, Investigation.ENDED.ordinal()))
                                        .executes(c -> run(c, player -> {
                                            String boss = StringArgumentType.getString(c, "boss");
                                            int stage = IntegerArgumentType.getInteger(c, "stage");
                                            Magic.get(player).counters.put("boss." + boss, stage);
                                            Magic.sync(player);
                                            return boss + ": " + Investigation.values()[stage];
                                        })))))
                .then(Commands.literal("cooldowns").executes(c -> run(c, player -> {
                    SpellKits.clearCooldowns(player);
                    return "Ninefold Blade cooldowns cleared";
                })))
                .then(Commands.literal("matrix")
                        .then(Commands.argument("form", StringArgumentType.word())
                                .suggests((c, b) -> suggest(SpellMatrix.Form.values(), b))
                                .then(Commands.argument("element", StringArgumentType.word())
                                        .suggests((c, b) -> suggest(SpellMatrix.Element.values(), b))
                                        .then(Commands.argument("modifier", StringArgumentType.word())
                                                .suggests((c, b) -> suggest(SpellMatrix.Modifier.values(), b))
                                                .executes(c -> run(c, player -> matrix(c, player)))))))
                .then(Commands.literal("structures")
                        .then(Commands.literal("hollowking")
                                .then(Commands.literal("spawn")
                                        .then(Commands.argument("model", StringArgumentType.word())
                                                .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                                        new String[]{"A", "B", "C", "D", "E", "all"}, b))
                                                .executes(c -> run(c, player -> structures(player,
                                                        StringArgumentType.getString(c, "model"))))))))
                .then(Commands.literal("structures")
                        .then(word("spawn", "name", Arrays.stream(Ruins.values()).map(Ruins::id), (player, value) -> {
                            var away = player.getDirection();
                            Ruins ruin = Ruins.valueOf(value.toUpperCase(Locale.ROOT));
                            var origin = player.blockPosition().relative(away, 5);
                            Builder.draw(ruin, origin, away, player.getRandom().nextLong())
                                    .place(player.serverLevel(), null);
                            return "Built the " + ruin.title();
                        })))
                .then(Commands.literal("region").executes(c -> run(c, player -> {
                    var level = player.serverLevel();
                    var regions = RegionData.of(level);
                    var pos = player.blockPosition();
                    return "Aether " + Math.round(regions.aether(level, pos)) + ", Entropy "
                            + Math.round(regions.entropy(level, pos)) + ", Imprint " + regions.imprint(level, pos);
                }))));
    }

    private static String progress(ServerPlayer player) {
        var data = Magic.get(player);
        Stage stage = Progress.stage(data);
        String left = Milestone.of(stage).stream().filter(m -> !Progress.done(data, m)).map(Milestone::id)
                .collect(Collectors.joining(", "));
        return "Stage " + stage.id() + (left.isEmpty() ? ", nothing left to do" : ", still to do: " + left);
    }

    private static String leviathan(ServerPlayer player, int phase) {
        var level = player.serverLevel();
        var ahead = Vec3.directionFromRotation(0, player.getYRot()).scale(18);
        var at = BlockPos.containing(player.position().add(ahead));
        at = at.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                at.getX(), at.getZ()));
        var boss = ModEntities.creature(CreatureType.ASTRAL_LEVIATHAN).create(level);
        boss.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        level.addFreshEntity(boss);
        GreatFight fight = (GreatFight) boss.brain();
        fight.begin(boss, at, List.of());
        fight.skip(phase);
        return "The Astral Leviathan is coming down" + (phase > 1 ? ", to begin at phase " + phase : "");
    }

    private static String structures(ServerPlayer player, String model) {
        var away = player.getDirection();
        var origin = player.blockPosition().relative(away, 5);
        if (model.equalsIgnoreCase("all")) {
            HollowStructures.buildAll(player.serverLevel(), origin, away);
            return "Built all the Hollow King models";
        }
        for (HollowStructures design : HollowStructures.values()) {
            if (design.name().equalsIgnoreCase(model)) {
                design.build(player.serverLevel(), origin, away);
                return "Built model " + design.name() + ": " + design.title();
            }
        }
        return "Choose A, B, C, D, E or all";
    }

    private static String matrix(CommandContext<CommandSourceStack> c, ServerPlayer player) {
        try {
            SpellMatrix matrix = SpellMatrix.of(StringArgumentType.getString(c, "form"),
                    StringArgumentType.getString(c, "element"), StringArgumentType.getString(c, "modifier"));
            var scroll = ModItems.stack("spell_scroll");
            scroll.set(ModComponents.MATRIX, matrix);
            scroll.set(DataComponents.CUSTOM_NAME,
                    Component.literal("Scroll: " + matrix.describe()));
            player.addItem(scroll);
            return "Made a " + matrix.describe() + " scroll";
        } catch (IllegalArgumentException e) {
            return "No such part";
        }
    }

    private static CompletableFuture<Suggestions> suggest(
            Enum<?>[] values, SuggestionsBuilder builder) {
        return SharedSuggestionProvider.suggest(
                Arrays.stream(values).map(v -> v.name().toLowerCase(Locale.ROOT)), builder);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> word(
            String name, String argument, Stream<String> options, Action action) {
        var list = options.toList();
        return Commands.literal(name).then(Commands.argument(argument, StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(list, b))
                .executes(c -> run(c, player -> {
                    String value = StringArgumentType.getString(c, argument);
                    return list.contains(value) ? action.apply(player, value) : "Unknown: " + value;
                })));
    }

    private static int run(CommandContext<CommandSourceStack> context,
                           Function<ServerPlayer, String> action)
            throws CommandSyntaxException {
        String message = action.apply(context.getSource().getPlayerOrException());
        context.getSource().sendSuccess(() -> Component.literal(message), false);
        return 1;
    }

    private interface Action {
        String apply(ServerPlayer player, String value);
    }
}
