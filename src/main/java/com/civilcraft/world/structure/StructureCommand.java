package com.civilcraft.world.structure;

import com.civilcraft.core.Perms;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** {@code /cca site place <spec> [rotation]}, {@code /cca site list} and {@code /cca site remove}. */
final class StructureCommand {
	private StructureCommand() {
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("site").requires(Perms.admin())
				.then(Commands.literal("place")
					.then(Commands.argument("spec", StringArgument.word())
						.suggests(SuggestionProviders.serverOnly((server, ctx, builder) -> SuggestionContext.suggest(Sites.all().stream().map(Sites.Site::id).toList(), builder)))
						.executes(c -> place(c.getSource(), StringArgument.getString(c, "spec"), 0))
						.then(Commands.argument("rotation", IntegerArgument.integer(0, 3))
							.executes(c -> place(c.getSource(), StringArgument.getString(c, "spec"), IntegerArgument.getInteger(c, "rotation"))))))
				.then(Commands.literal("list").executes(c -> list(c.getSource())))
				.then(Commands.literal("remove").executes(c -> remove(c.getSource()))))));
	}

	private static int place(CommandSourceStack source, String id, int rotation) throws CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		Sites.Site site = Sites.get(id);
		StructureSpec spec = site == null ? null : StructureSpec.load(id);
		if (spec == null) {
			source.sendFailure(Component.literal("No site spec called " + id + "."));
			return 0;
		}
		ServerLevel level = player.level();
		BlockPos at = player.blockPosition();
		Placer.Check check = Placer.check(level, spec, rotation, at.getX(), at.getZ(), false);
		if (check.plan() == null) {
			source.sendFailure(Component.literal(site.name() + " refused: " + check.refusal()));
			return 0;
		}
		Placer.place(check.plan(), true, null);
		source.sendSuccess(() -> Component.literal(site.name() + " placed here, rotation " + rotation + "."), true);
		return 1;
	}

	private static int list(CommandSourceStack source) {
		var sites = Structures.sites();
		if (sites.isEmpty()) {
			source.sendSuccess(() -> Component.literal("No sites placed."), false);
			return 0;
		}
		for (PlacedSite site : sites) {
			source.sendSuccess(() -> Component.literal(Sites.name(site.spec) + " in " + site.dimension + " at " + (int) site.centreX() + " " + site.y + " "
				+ (int) site.centreZ() + (site.opened ? ", opened" : ", closed")), false);
		}
		return sites.size();
	}

	private static int remove(CommandSourceStack source) throws CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		PlacedSite site = Structures.nearest(player.level(), player.blockPosition());
		ServerLevel level = site == null ? null : Structures.levelOf(site);
		if (site == null || level == null) {
			source.sendFailure(Component.literal("No site in this world."));
			return 0;
		}
		Placer.restore(level, site, true);
		source.sendSuccess(() -> Component.literal(Sites.name(site.spec) + " put back."), true);
		return 1;
	}
}
