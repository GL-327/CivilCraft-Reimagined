package com.civilcraft.world.tunnel.run;

import com.civilcraft.core.Perms;
import com.civilcraft.world.tunnel.Depth;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** {@code /cca tunnel run <depth>}, {@code skip} and {@code end}. */
final class RunCommand {
	private RunCommand() {
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("tunnel").requires(Perms.admin())
				.then(Commands.literal("run")
					.then(Commands.argument("depth", IntegerArgumentType.integer(1, Depth.runStops()))
						.executes(c -> run(c.getSource(), IntegerArgumentType.getInteger(c, "depth")))))
				.then(Commands.literal("skip").executes(c -> skip(c.getSource())))
				.then(Commands.literal("end").executes(c -> end(c.getSource()))))));
	}

	private static int run(CommandSourceStack source, int depth) throws CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		if (TunnelRuns.launchSolo(player, depth) == null) {
			source.sendFailure(Component.literal("You are already on a run."));
			return 0;
		}
		source.sendSuccess(() -> Component.literal("Run started at depth " + depth + ", no fee."), false);
		return 1;
	}

	private static int skip(CommandSourceStack source) throws CommandSyntaxException {
		Run run = TunnelRuns.runOf(source.getPlayerOrException().getUUID());
		if (run == null || !run.skip()) {
			source.sendFailure(Component.literal("There is no keeper to skip."));
			return 0;
		}
		source.sendSuccess(() -> Component.literal("The keeper falls."), false);
		return 1;
	}

	private static int end(CommandSourceStack source) throws CommandSyntaxException {
		Run run = TunnelRuns.runOf(source.getPlayerOrException().getUUID());
		if (run == null) {
			source.sendFailure(Component.literal("You are not on a run."));
			return 0;
		}
		run.recover();
		source.sendSuccess(() -> Component.literal("Run ended."), false);
		return 1;
	}
}
