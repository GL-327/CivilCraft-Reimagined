package com.civilcraft.settlement.siege;

import com.civilcraft.core.Perms;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;

/** {@code /cca siege start <settlement>}: sends a siege at a settlement right now. */
final class SiegeCommand {
	private SiegeCommand() {
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("siege").requires(Perms.admin())
				.then(Commands.literal("start").then(Commands.argument("settlement", StringArgument.greedyString())
					.suggests(SuggestionProviders.serverOnly((server, c, builder) -> SuggestionContext.suggest(Settlements.all().stream().map(s -> s.name).toList(), builder)))
					.executes(c -> {
						Settlement settlement = Settlements.byName(StringArgument.getString(c, "settlement"));
						if (settlement == null) {
							throw new SimpleCommandExceptionType(Component.literal("No such settlement.")).create();
						}
						String problem = Sieges.start(settlement);
						if (problem != null) {
							throw new SimpleCommandExceptionType(Component.literal(problem)).create();
						}
						c.getSource().sendSuccess(() -> Component.literal("A siege marches on " + settlement.name + "."), false);
						return 1;
					}))))));
	}
}
