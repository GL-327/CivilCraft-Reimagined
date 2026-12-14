package com.civilcraft.core.admin;

import com.civilcraft.core.Perms;
import com.civilcraft.mixin.CommandBoxAccessor;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * The admin tool. {@code /cca} on its own opens a hub of chest menus from which everything typed under
 * {@code /cca} can be reached by clicking. The menus are read off the command tree, so a feature adds its commands
 * the usual way and they turn up here by themselves. The typed commands stay as they are.
 */
public final class Admin {
	/** The word every admin command starts with. */
	static final String ROOT = "cca";

	private Admin() {
	}

	public static void init() {
		// Every feature hangs its commands on the same word. Brigadier joins nodes of one name into one but keeps only
		// the requirement of the first, so one set here could be dropped without a sound. The check is made when the
		// command runs instead.
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) ->
			dispatcher.register(Commands.literal(ROOT).executes(context -> {
				ServerPlayer player = context.getSource().getPlayerOrException();
				if (!Perms.isAdmin(player)) {
					context.getSource().sendFailure(Component.literal("Only an admin can open the admin menu."));
					return 0;
				}
				Hub.open(player);
				return 1;
			})));
	}

	/** The command tree as it is now. The game builds a new one when data packs are reloaded, so it is never kept. */
	@SuppressWarnings("unchecked")
	static CommandDispatcher<SuggestionContext> dispatcher(ServerPlayer player) {
		Object box = player.level().getServer().getCommands().suggestionBox();
		return (CommandDispatcher<SuggestionContext>) ((CommandBoxAccessor) box).civilcraft$dispatcher();
	}
}
