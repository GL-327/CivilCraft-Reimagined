package com.civilcraft.assistant;

import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;

/**
 * M.I.C.A and Drius at rest by default. While {@link Config#assistantResting} is true they stay off for players
 * until an admin enables them for a specific player with {@code /MICA <player>} (or {@code /mica <player> on|off}).
 */
public final class Rest {
	private Rest() {
	}

	/** True when M.I.C.A is active for this player: server-wide when not resting, or enabled for them by an admin. */
	public static boolean awake(ServerPlayer player) {
		return !Config.get().assistantResting || Profiles.of(player).get(Assistant.DATA).summoned;
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> {
			register(dispatcher, "mica");
			register(dispatcher, "MICA");
		});
		// If a player already had M.I.C.A enabled before a restart, bring up the local AI automatically when they join.
		ServerPlayerEvents.JOIN.register(player -> {
			if (awake(player)) {
				AiCommand.BRAINS.local.startNow();
			}
		});
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher, String name) {
		dispatcher.register(Commands.literal(name).requires(Perms.admin())
			.executes(context -> {
				ServerPlayer self = context.getSource().getPlayerOrException();
				return setFor(context.getSource(), self, null);
			})
			.then(Commands.argument("player", EntityArgument.player())
				.executes(context -> setFor(context.getSource(), EntityArgument.getPlayer(context, "player"), null))
				.then(Commands.literal("on")
					.executes(context -> setFor(context.getSource(), EntityArgument.getPlayer(context, "player"), Boolean.TRUE)))
				.then(Commands.literal("off")
					.executes(context -> setFor(context.getSource(), EntityArgument.getPlayer(context, "player"), Boolean.FALSE)))));
	}

	private static int setFor(CommandSourceStack source, ServerPlayer target, Boolean explicit) {
		if (!Config.get().assistantResting) {
			source.sendSuccess(() -> Txt.of("&7" + Assistant.name() + " is already active for everyone on this server (assistantResting is false)."), false);
			return 1;
		}
		AssistantData data = Profiles.of(target).get(Assistant.DATA);
		boolean next = explicit != null ? explicit : !data.summoned;
		data.summoned = next;
		Profiles.of(target).markDirty();
		// /ai is only offered to players she is awake for, so the client needs the refreshed command tree.
		Tasks.server().getCommands().sendCommands(target);
		boolean self = source.getEntity() == target;
		String who = target.getPlainTextName();
		if (next) {
			AiCommand.BRAINS.local.startNow();
			if (self) {
				source.sendSuccess(() -> Txt.of("&a" + Assistant.name() + " &7is now &aenabled &7for you. Run &f/MICA &7again to turn her off."), false);
			} else {
				source.sendSuccess(() -> Txt.of("&a" + Assistant.name() + " &7is now &aenabled &7for &f" + who + "&7."), true);
				target.sendSystemMessage(Txt.of("&d" + Assistant.name() + " &7has been enabled for you. Use &f/ai <question> &7anytime or let her guide you passively."));
			}
			Assistant.say(target, "I'm awake, " + who + ". I'll keep an eye out for you and call out anything dangerous nearby.",
				Direction.of("happy", "wave", "hop", "note", Direction.Place.OUT));
		} else {
			if (self) {
				source.sendSuccess(() -> Txt.of("&7" + Assistant.name() + " is now &coff &7for you."), false);
			} else {
				source.sendSuccess(() -> Txt.of("&7" + Assistant.name() + " is now &coff &7for &f" + who + "&7."), true);
				target.sendSystemMessage(Txt.of("&7" + Assistant.name() + " has been put back to rest for you."));
			}
		}
		return 1;
	}
}
