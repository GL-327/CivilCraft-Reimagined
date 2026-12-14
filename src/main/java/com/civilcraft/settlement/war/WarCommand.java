package com.civilcraft.settlement.war;

import com.civilcraft.core.Perms;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;

/** {@code /cca war start|window|end}: test and rescue tools for admins. */
final class WarCommand {
	private WarCommand() {
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> register(dispatcher));
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("cca").then(Commands.literal("war").requires(Perms.admin())
			.then(Commands.literal("start")
				.then(Commands.argument("attacker", StringArgument.string()).suggests(names())
					.then(Commands.argument("defender", StringArgument.string()).suggests(names()).executes(context -> {
						Settlement attacker = named(StringArgument.getString(context, "attacker"));
						Settlement defender = named(StringArgument.getString(context, "defender"));
						String problem = Wars.declareFree(attacker, defender);
						if (problem != null) {
							throw failure(problem);
						}
						say(context.getSource(), "War declared, free of cost. Use /cca war window to skip the preparation.");
						return 1;
					}))))
			.then(Commands.literal("window").then(Commands.argument("settlement", StringArgument.greedyString()).suggests(names()).executes(context -> {
				War war = warOf(StringArgument.getString(context, "settlement"));
				long now = System.currentTimeMillis();
				war.prepEnd = now;
				war.windows = new long[] {now, now + 2 * WarRules.WINDOW_LENGTH};
				say(context.getSource(), "The first siege window is open now and the second opens in two hours.");
				return 1;
			})))
			.then(Commands.literal("end").then(Commands.argument("settlement", StringArgument.string()).suggests(names())
				.executes(context -> end(context.getSource(), StringArgument.getString(context, "settlement"), Wars.Outcome.CANCELLED))
				.then(Commands.literal("attackers").executes(context -> end(context.getSource(), StringArgument.getString(context, "settlement"), Wars.Outcome.ATTACKERS)))
				.then(Commands.literal("defenders").executes(context -> end(context.getSource(), StringArgument.getString(context, "settlement"), Wars.Outcome.DEFENDERS)))))
			.then(Commands.literal("list").executes(context -> {
				for (War war : Wars.all()) {
					say(context.getSource(), Wars.nameOf(war.attacker) + " against " + Wars.nameOf(war.defender) + ", held " + Wars.clock(war.held)
						+ ", windows " + Wars.format(war.windows[0]) + " and " + Wars.format(war.windows[1]));
				}
				return Wars.all().size();
			}))));
	}

	private static int end(CommandSourceStack source, String settlement, Wars.Outcome outcome) throws CommandSyntaxException {
		Wars.finish(warOf(settlement), outcome);
		say(source, "War ended: " + outcome.name().toLowerCase() + ".");
		return 1;
	}

	private static War warOf(String name) throws CommandSyntaxException {
		War war = Wars.of(named(name));
		if (war == null) {
			throw failure(name + " is not at war.");
		}
		return war;
	}

	private static Settlement named(String name) throws CommandSyntaxException {
		Settlement settlement = Settlements.byName(name);
		if (settlement == null) {
			throw failure("No settlement called " + name + ".");
		}
		return settlement;
	}

	private static com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack> names() {
		return SuggestionProviders.serverOnly((server, context, builder) -> SuggestionContext.suggest(Settlements.all().stream().map(s -> "\"" + s.name + "\"").toList(), builder));
	}

	private static void say(CommandSourceStack source, String text) {
		source.sendSuccess(() -> Component.literal(text), false);
	}

	private static CommandSyntaxException failure(String message) {
		return new SimpleCommandExceptionType(Component.literal(message)).create();
	}
}
