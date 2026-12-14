package com.civilcraft.items.compare;

import com.civilcraft.core.gui.Icon;
import com.civilcraft.core.gui.MainMenu;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.world.item.Items;

/** {@code /compare} ({@code /comp}, {@code /cmp}) and {@code /upgrades}, with the upgrades entry in the hub. */
public final class Compare {
	private Compare() {
	}

	public static void init() {
		MainMenu.add(27, Icon.of(Items.SMITHING_TABLE).name("&6Upgrade Catalog (/upgrades)")
			.lore("&7The next few steps up for your", "&7weapon, tool and armour. Says how to get each"), UpgradesMenu::open);
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> register(dispatcher));
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		for (String alias : new String[] {"compare", "comp", "cmp"}) {
			dispatcher.register(Commands.literal(alias).executes(context -> {
				CompareMenu.open(context.getSource().getPlayerOrException());
				return 1;
			}));
		}
		dispatcher.register(Commands.literal("upgrades").executes(context -> {
			UpgradesMenu.open(context.getSource().getPlayerOrException());
			return 1;
		}));
	}
}
