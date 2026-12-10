package com.civilcraft.social;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;

/**
 * {@code /trade <player>} asks, {@code /trade accept [player]} and {@code /trade deny [player]} answer,
 * {@code /trade cancel} calls a trade or a request off and {@code /trade returns} hands over goods held from an earlier trade.
 */
final class TradeCommand {
	private TradeCommand() {
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("trade")
			.then(Commands.literal("accept")
				.executes(c -> Trades.accept(c.getSource().getPlayerOrException(), null))
				.then(Commands.argument("player", EntityArgument.player())
					.executes(c -> Trades.accept(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "player")))))
			.then(Commands.literal("deny")
				.executes(c -> Trades.deny(c.getSource().getPlayerOrException(), null))
				.then(Commands.argument("player", EntityArgument.player())
					.executes(c -> Trades.deny(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "player")))))
			.then(Commands.literal("cancel")
				.executes(c -> Trades.cancel(c.getSource().getPlayerOrException())))
			.then(Commands.literal("returns")
				.executes(c -> Trades.returns(c.getSource().getPlayerOrException())))
			.then(Commands.argument("player", EntityArgument.player())
				.executes(c -> Trades.request(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "player"))))));
	}
}
