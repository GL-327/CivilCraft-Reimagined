package com.civilcraft.settlement.caravan;

import com.civilcraft.core.Perms;
import com.civilcraft.core.text.Txt;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** {@code /caravan} for the people on the road and {@code /cca caravan} for admins. */
final class CaravanCommand {
	private CaravanCommand() {
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
			registerPlayer(dispatcher);
			registerAdmin(dispatcher);
		});
	}

	private static void registerPlayer(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("caravan")
			.executes(context -> {
				ServerPlayer player = context.getSource().getPlayerOrException();
				Caravan caravan = Caravans.of(player.getUUID());
				if (caravan == null) {
					throw failure("You have no caravan. Start one at your Town Board.");
				}
				Txt.send(player, "&6Caravan to &f" + Caravans.destinationName(caravan) + "&6: &f" + caravan.goods + " &6goods, &f" + caravan.llamas + " &6llamas, at &f"
					+ (int) caravan.x + " " + (int) caravan.y + " " + (int) caravan.z + "&6, " + caravan.escorts.size() + " escorts.");
				return 1;
			})
			.then(Commands.literal("escort").executes(context -> {
				if (!Caravans.escort(context.getSource().getPlayerOrException())) {
					throw failure("There is no caravan within 24 blocks.");
				}
				Txt.send(context.getSource().getPlayerOrException(), "&6You escort the caravan. Stand near it when it is delivered to add 10% for the owner.");
				return 1;
			}))
			.then(Commands.literal("leave").executes(context -> {
				Caravans.stopEscorting(context.getSource().getPlayerOrException().getUUID());
				return 1;
			})));
	}

	private static void registerAdmin(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("cca").then(Commands.literal("caravan").requires(Perms.admin())
			.then(Commands.literal("list").executes(context -> {
				for (Caravan caravan : Caravans.all()) {
					say(context.getSource(), caravan.ownerName + ": " + caravan.goods + " goods, " + caravan.llamas + " llamas to " + Caravans.destinationName(caravan)
						+ ", walked " + (int) caravan.walked + ", at " + (int) caravan.x + " " + (int) caravan.y + " " + (int) caravan.z);
				}
				say(context.getSource(), Caravans.all().size() + " caravans, " + Caravans.ambushesLastDay() + " ambushes in the last day, budget left " + Txt.num(Caravans.budgetLeft()));
				return Caravans.all().size();
			}))
			.then(Commands.literal("start").then(Commands.argument("goods", IntegerArgumentType.integer(1, 80))
				.executes(context -> start(context.getSource(), IntegerArgumentType.getInteger(context, "goods"), Caravan.FACTOR))
				.then(Commands.argument("destination", StringArgumentType.greedyString()).executes(context -> {
					String name = StringArgumentType.getString(context, "destination");
					Settlement target = Settlements.byName(name);
					return start(context.getSource(), IntegerArgumentType.getInteger(context, "goods"), target == null ? Caravan.FACTOR : target.id);
				}))))));
	}

	/** A test train for the admin's own settlement, or the one whose claim they stand in; the goods are free. */
	private static int start(CommandSourceStack source, int goods, String destination) throws CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		Settlement origin = Settlements.at(player.level(), player.blockPosition());
		if (origin == null) {
			origin = Settlements.of(player.getUUID());
		}
		if (origin == null) {
			throw failure("Stand inside a settlement's claim.");
		}
		String problem = Caravans.start(player, origin, destination, goods, false);
		if (problem != null) {
			throw failure(problem);
		}
		return 1;
	}

	private static void say(CommandSourceStack source, String text) {
		source.sendSuccess(() -> Component.literal(text), false);
	}

	private static CommandSyntaxException failure(String message) {
		return new SimpleCommandExceptionType(Component.literal(message)).create();
	}
}
