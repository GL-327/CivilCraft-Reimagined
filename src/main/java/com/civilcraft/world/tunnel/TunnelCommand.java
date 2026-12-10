package com.civilcraft.world.tunnel;

import com.civilcraft.core.Perms;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /cca copy <1-101>} takes an admin to any copy the system opens, copy 101 included. {@code /cca tunnel copy <n>} does
 * the same, {@code /cca tunnel leave} goes back to the site and {@code /cca tunnel list} says which copies are loaded.
 */
final class TunnelCommand {
	private TunnelCommand() {
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
			dispatcher.register(Commands.literal("cca").then(copy().requires(Perms.admin())));
			dispatcher.register(Commands.literal("cca")
				.then(Commands.literal("tunnel").requires(Perms.admin())
					.then(copy())
					.then(Commands.literal("leave").executes(c -> leave(c.getSource())))
					.then(Commands.literal("list").executes(c -> list(c.getSource())))));
		});
	}

	private static LiteralArgumentBuilder<CommandSourceStack> copy() {
		return Commands.literal("copy").then(Commands.argument("copy", IntegerArgumentType.integer(1, Depth.HEAVEN)).executes(c -> {
			ServerPlayer player = c.getSource().getPlayerOrException();
			int copy = IntegerArgumentType.getInteger(c, "copy");
			CopyWorlds.send(player, copy, true);
			c.getSource().sendSuccess(() -> Component.literal(Depth.heaven(copy) ? "Copy 101." : "Copy " + copy + ", fidelity " + Depth.fidelity(copy) + "%."), false);
			return 1;
		}));
	}

	private static int leave(CommandSourceStack source) throws CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		if (!(player.level() instanceof ServerLevel level) || !Tunnel.isCopy(level)) {
			source.sendFailure(Component.literal("You are not in a copy."));
			return 0;
		}
		CopyWorlds.home(player);
		return 1;
	}

	private static int list(CommandSourceStack source) {
		List<Integer> open = CopyWorlds.openCopies();
		source.sendSuccess(() -> Component.literal(open.isEmpty() ? "No copies are loaded." : "Loaded: " + open), false);
		return open.size();
	}
}
