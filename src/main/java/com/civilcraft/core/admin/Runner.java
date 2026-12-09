package com.civilcraft.core.admin;

import com.civilcraft.CivilCraft;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.commands.CommandResultCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Runs a command line as the player, just as the game runs one that was typed. It keeps what was said back. */
final class Runner {
	private Runner() {
	}

	static Outcome run(ServerPlayer player, String line) {
		// A typed command leaves a trace in the player's chat. One that was clicked together leaves it here.
		CivilCraft.LOGGER.info("{} ran /{} from the admin menu", player.getPlainTextName(), line);
		Listener source = new Listener(player);
		player.level().getServer().getCommands().performPrefixedCommand(source, line);
		return new Outcome(line, source.finished && !source.failed, List.copyOf(source.said));
	}

	/**
	 * The player's own command source, writing down what passes through it. Every message still reaches the player's
	 * chat. A feature that talks to the player directly, past the source, is not heard here.
	 */
	private static final class Listener extends CommandSourceStack {
		private final List<String> said = new ArrayList<>();
		private boolean finished;
		private boolean failed;

		// The same parts the player's own source is made of. It keeps the player's chat as its output, so admins who
		// are told about a command are still told once and the one who ran it is not told twice.
		Listener(ServerPlayer player) {
			super(player.commandSource(), player.position(), player.getRotationVector(), player.level(), player.permissions(),
				player.level().getServer(), player);
		}

		@Override
		public void sendSystemMessage(Component message) {
			said.add(message.getString());
			super.sendSystemMessage(message);
		}

		@Override
		public void sendSuccess(Supplier<Component> messageSupplier, boolean broadcast) {
			Component message = messageSupplier.get();
			said.add(message.getString());
			super.sendSuccess(() -> message, broadcast);
		}

		@Override
		public void sendFailure(Component message) {
			failed = true;
			said.add(message.getString());
			super.sendFailure(message);
		}

		/** The game reports here how the command ended. A line it could not read never gets this far. */
		@Override
		public CommandResultCallback callback() {
			return (success, result) -> {
				finished = true;
				failed |= !success;
			};
		}
	}
}
