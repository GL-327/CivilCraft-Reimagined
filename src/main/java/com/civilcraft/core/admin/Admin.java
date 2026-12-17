package com.civilcraft.core.admin;

import com.civilcraft.core.Ids;
import com.civilcraft.core.Perms;
import com.civilcraft.mixin.CommandBoxAccessor;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.commands.Commands;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.resources.Identifier;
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

	/** Ahead of every other command registration, so the word is made here first. */
	private static final Identifier ROOT_PHASE = Ids.of("admin_root");

	public static void init() {
		// Every feature hangs its commands on the same word. Brigadier joins nodes of one name into one and keeps only
		// the requirement of the first, so the word is made before any of them and locked to admins here.
		CommandRegistrationCallback.EVENT.addPhaseOrdering(ROOT_PHASE, Event.DEFAULT_PHASE);
		CommandRegistrationCallback.EVENT.register(ROOT_PHASE, (dispatcher, buildContext, selection) ->
			dispatcher.register(Commands.literal(ROOT).requires(Perms.admin()).executes(context -> {
				Hub.open(context.getSource().getPlayerOrException());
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
