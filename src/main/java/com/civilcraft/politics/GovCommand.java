package com.civilcraft.politics;

import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** {@code /gov}, {@code /vote}, {@code /party} for players and {@code /cca politics} for admins. */
final class GovCommand {
	private GovCommand() {
	}

	static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("gov").executes(context -> {
			new GovMenu(context.getSource().getPlayerOrException()).open();
			return 1;
		}));
		dispatcher.register(Commands.literal("vote").executes(context -> {
			ServerPlayer player = context.getSource().getPlayerOrException();
			if (Government.phase() != Phase.VOTING) {
				Politics.tell(player, "There is no election vote right now. Use /gov for the schedule.", "");
				return 0;
			}
			new BallotMenu(player).open();
			return 1;
		}));
		dispatcher.register(Commands.literal("party").executes(context -> {
			new PartyMenu(context.getSource().getPlayerOrException()).open();
			return 1;
		}));

		LiteralArgumentBuilder<CommandSourceStack> phase = Commands.literal("phase");
		phase.then(step("next", null));
		for (Phase target : Phase.values()) {
			phase.then(step(target.name().toLowerCase(), target));
		}
		dispatcher.register(Commands.literal("cca")
			.then(Commands.literal("politics").requires(Perms.admin())
				.then(phase)
				.then(Commands.literal("jail").then(Commands.literal("set").executes(context -> setJail(context.getSource()))))));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> step(String name, Phase target) {
		return Commands.literal(name).executes(context -> {
			Phase wanted = target != null ? target : Government.phase().next();
			Politics.announce(Election.stepTo(wanted, Government.now()));
			context.getSource().sendSuccess(() -> Component.literal("The election cycle is now in " + Government.phase().label + "."), true);
			return 1;
		});
	}

	/** The holding area is wherever the admin stands; jailed players are kept within a few blocks of it. */
	private static int setJail(CommandSourceStack source) throws CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		if (player.level() != Tasks.server().overworld()) {
			source.sendFailure(Component.literal("The holding area belongs in the overworld."));
			return 0;
		}
		Government.state().jail = player.blockPosition();
		Government.save();
		source.sendSuccess(() -> Component.literal("The holding area is here. Jailed players are kept within " + (int) Lockup.CELL_RADIUS + " blocks."), true);
		return 1;
	}
}
