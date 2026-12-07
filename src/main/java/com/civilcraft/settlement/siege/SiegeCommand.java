package com.civilcraft.settlement.siege;

import com.civilcraft.core.Perms;
import com.civilcraft.settlement.Settlement;
import com.civilcraft.settlement.Settlements;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

/** {@code /cca siege start <settlement>}: sends a siege at a settlement right now. */
final class SiegeCommand {
	private SiegeCommand() {
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("siege").requires(Perms.admin())
				.then(Commands.literal("start").then(Commands.argument("settlement", StringArgumentType.greedyString())
					.suggests((c, builder) -> SharedSuggestionProvider.suggest(Settlements.all().stream().map(s -> s.name).toList(), builder))
					.executes(c -> {
						Settlement settlement = Settlements.byName(StringArgumentType.getString(c, "settlement"));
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
