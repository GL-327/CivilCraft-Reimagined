package com.civilcraft.profile;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.world.item.Items;

/**
 * Reading another player's file: {@code /profile <player>}, {@code /profile} for your own or a head in the list of
 * people on site from the hub. The file is read only. Everything in it is a display copy and no click does anything.
 */
public final class ProfileView {
	static final String COLOUR = "&#8fb3c9";
	private static final int HUB_ORDER = 7;

	private ProfileView() {
	}

	public static void init() {
		MainMenu.add(HUB_ORDER, Icon.of(Items.PLAYER_HEAD).name(COLOUR + "People on site").lore("&7Everyone here now.", "&7Click a head to read their file."),
			RosterMenu::open);
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) ->
			dispatcher.register(Commands.literal("profile")
				.executes(context -> {
					var viewer = context.getSource().getPlayerOrException();
					ProfileMenu.open(viewer, viewer);
					return 1;
				})
				.then(Commands.argument("player", EntityArgument.player()).executes(context -> {
					ProfileMenu.open(context.getSource().getPlayerOrException(), EntityArgument.getPlayer(context, "player"));
					return 1;
				}))));
	}
}
