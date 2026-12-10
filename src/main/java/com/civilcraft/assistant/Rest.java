package com.civilcraft.assistant;

import com.civilcraft.core.Perms;
import com.civilcraft.core.Tasks;
import com.civilcraft.core.config.Config;
import com.civilcraft.core.player.Profiles;
import com.civilcraft.core.text.Txt;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/**
 * M.I.C.A and Drius at rest. While {@link Config#assistantResting} is on they stay in the chip and keep to themselves: no lines in
 * chat or over the hotbar, no body, nothing of theirs on the sidebar and no {@code /ai} or {@code /drius}. The chip's own display
 * carries on without them. An admin can wake both for themselves with {@code /mica}, and put them back the same way.
 */
public final class Rest {
	private Rest() {
	}

	/** Whether she and Drius are there for this player: everyone while they are not resting, otherwise only an admin who woke them. */
	public static boolean awake(ServerPlayer player) {
		return !Config.get().assistantResting || Perms.isAdmin(player) && Profiles.of(player).get(Assistant.DATA).summoned;
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> {
			register(dispatcher, "mica");
			register(dispatcher, "MICA");
		});
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher, String name) {
		dispatcher.register(Commands.literal(name).requires(Perms.admin()).executes(context -> {
			toggle(context.getSource().getPlayerOrException());
			return 1;
		}));
	}

	private static void toggle(ServerPlayer player) {
		if (!Config.get().assistantResting) {
			player.sendSystemMessage(Txt.of("&7" + Assistant.name() + " and Drius are awake for everyone on this server. Set assistantResting in the config to rest them."));
			return;
		}
		AssistantData data = Profiles.of(player).get(Assistant.DATA);
		data.summoned = !data.summoned;
		Profiles.of(player).markDirty();
		// /ai is only offered to players she is awake for, so the client needs the new command list.
		Tasks.server().getCommands().sendCommands(player);
		if (data.summoned) {
			player.sendSystemMessage(Txt.of("&7" + Assistant.name() + " and Drius are awake for you. Everyone else still finds them at rest. &f/mica &7puts them back."));
			Assistant.say(player, "I'm up. Only you can hear me for now.", Direction.guess("I'm up."));
		} else {
			player.sendSystemMessage(Txt.of("&7" + Assistant.name() + " and Drius are back at rest. &f/mica &7wakes them again."));
		}
	}
}
