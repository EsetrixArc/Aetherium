package dev.amberkoukuro.mc.atherium.neo1_21_1.command;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.Entropy;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.CreatureType;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Investigation;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.School;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModComponents;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Spell;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.SpellMatrix;
import dev.amberkoukuro.mc.atherium.neo1_21_1.world.Builder;
import dev.amberkoukuro.mc.atherium.neo1_21_1.world.HollowStructures;
import dev.amberkoukuro.mc.atherium.neo1_21_1.world.Ruins;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** Operator commands for poking at every system. */
public final class AtheriumCommand {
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
                        // Only two at a time. TODO re-attuning should need a ritual.
                        if (attuned.size() > 2) {
                            attuned.removeFirst();
                        }
                    }
                    Magic.sync(player);
                    return "Attuned: " + attuned;
                }))
                .then(Commands.literal("spellkit")
                        .then(Commands.literal("demo").executes(c -> run(c, player -> {
                            dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.example.PulseDemo.KIT.cast(player);
                            return "Cast the SpellKit demo";
                        }))))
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
                    dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellKits.clearCooldowns(player);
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
                                                        new String[] {"A", "B", "C", "D", "E", "all"}, b))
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

    /** Builds in front of the player. This overwrites whatever stands there. */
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
            scroll.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                    Component.literal("Scroll: " + matrix.describe()));
            player.addItem(scroll);
            return "Made a " + matrix.describe() + " scroll";
        } catch (IllegalArgumentException e) {
            return "No such part";
        }
    }

    private static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggest(
            Enum<?>[] values, com.mojang.brigadier.suggestion.SuggestionsBuilder builder) {
        return SharedSuggestionProvider.suggest(
                Arrays.stream(values).map(v -> v.name().toLowerCase(Locale.ROOT)), builder);
    }

    private interface Action {
        String apply(ServerPlayer player, String value);
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> word(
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
            java.util.function.Function<ServerPlayer, String> action)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        String message = action.apply(context.getSource().getPlayerOrException());
        context.getSource().sendSuccess(() -> Component.literal(message), false);
        return 1;
    }

    private AtheriumCommand() {}
}
