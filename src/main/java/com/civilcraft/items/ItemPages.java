package com.civilcraft.items;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Opens item screens from other packages. */
public final class ItemPages {
	private ItemPages() {
	}

	/** The page of a custom item: its tooltip, recipe and where it is used. */
	public static void open(ServerPlayer player, CustomItem item) {
		new ItemPage(player, item).open();
	}

	/** The recipe checker on a stack, which also covers plain game items. */
	public static void checkRecipe(ServerPlayer player, ItemStack stack) {
		CheckRecipeMenu.openResult(player, stack.isEmpty() ? null : RecipeLookup.inspect(player.level(), stack));
	}
}
