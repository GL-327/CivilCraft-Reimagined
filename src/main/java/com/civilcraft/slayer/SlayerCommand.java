package com.civilcraft.slayer;

import com.civilcraft.core.Perms;
import com.civilcraft.slayer.understudy.Understudy;
import com.civilcraft.core.player.Profiles;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** {@code /bounty} and {@code /bounties} for everyone, {@code /cca bounty ...} for admins. */
final class SlayerCommand {
	private SlayerCommand() {
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
			dispatcher.register(Commands.literal("bounty").executes(SlayerCommand::board));
			dispatcher.register(Commands.literal("bounties").executes(SlayerCommand::board));
			// The old name still opens the board for anyone who learned it before the rename.
			dispatcher.register(Commands.literal("slayer").executes(SlayerCommand::board));
			dispatcher.register(Commands.literal("cca")
				.then(Commands.literal("bounty").requires(Perms.admin())
					.then(Commands.literal("spawn")
						.then(Commands.argument("family", StringArgument.word()).suggests(SuggestionProviders.serverOnly((server, c, b) -> families(b)))
							.then(Commands.argument("tier", IntegerArgument.integer(1, 2)).executes(SlayerCommand::spawn))))
					.then(Commands.literal("understudy").executes(c -> {
						Understudy.spawn(c.getSource().getPlayerOrException());
						return 1;
					}))
					.then(Commands.literal("charge").executes(SlayerCommand::charge))
					.then(Commands.literal("level")
						.then(Commands.argument("player", EntityArgument.player())
							.then(Commands.argument("family", StringArgument.word()).suggests(SuggestionProviders.serverOnly((server, c, b) -> families(b)))
								.then(Commands.argument("level", IntegerArgument.integer(0, Levels.MAX)).executes(SlayerCommand::level)))))));
		});
	}

	private static int board(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		SlayerMenu.open(c.getSource().getPlayerOrException());
		return 1;
	}

	private static CompletableFuture<Suggestions> families(SuggestionsBuilder builder) {
		return SuggestionContext.suggest(Slayers.families().stream().map(SlayerFamily::id).toList(), builder);
	}

	private static SlayerFamily family(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		SlayerFamily family = Slayers.family(StringArgument.getString(c, "family"));
		if (family == null) {
			throw new SimpleCommandExceptionType(Component.literal("No such bounty family.")).create();
		}
		return family;
	}

	private static int spawn(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerPlayer player = c.getSource().getPlayerOrException();
		SlayerFamily family = family(c);
		SlayerTier tier = family.tier(IntegerArgument.getInteger(c, "tier"));
		if (tier == null) {
			throw new SimpleCommandExceptionType(Component.literal(family.name() + " has no such tier.")).create();
		}
		Rituals.spawn(player, family, tier);
		return 1;
	}

	private static int charge(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerPlayer player = c.getSource().getPlayerOrException();
		if (!Quests.fill(player)) {
			throw new SimpleCommandExceptionType(Component.literal("You have no contract charging.")).create();
		}
		c.getSource().sendSuccess(() -> Component.literal("Contract charged."), false);
		return 1;
	}

	private static int level(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerPlayer target = EntityArgument.getPlayer(c, "player");
		SlayerFamily family = family(c);
		int level = IntegerArgument.getInteger(c, "level");
		Slayers.setLevel(target.getUUID(), family, level);
		Profiles.of(target).markDirty();
		c.getSource().sendSuccess(() -> Component.literal(target.getPlainTextName() + " is now " + family.name() + " bounty level " + level + "."), true);
		return 1;
	}
}
