package com.civilcraft.items;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/** The arithmetic of one click on the grid's result slot. Works on plain stack arrays so it needs no menu. */
final class Crafting {
	private Crafting() {
	}

	/**
	 * How many crafts a click makes: one, or with {@code all} as many as the ingredients allow, never more than
	 * {@code room} result items fit.
	 */
	static int crafts(Recipe.Match match, ItemStack[] grid, boolean all, int room) {
		int possible = Math.min(match.maxCrafts(grid), room / match.recipe().resultCount());
		return all ? possible : Math.min(1, possible);
	}

	/** Takes the ingredients of {@code crafts} crafts out of the grid and returns the result, split into stacks. */
	static List<ItemStack> craft(Recipe.Match match, ItemStack[] grid, int crafts) {
		List<ItemStack> out = new ArrayList<>();
		if (crafts < 1 || crafts > match.maxCrafts(grid)) {
			return out;
		}
		match.consume(grid, crafts);
		int total = crafts * match.recipe().resultCount();
		int maxStack = CustomItems.resolve(match.recipe().result(), 1).getMaxStackSize();
		while (total > 0) {
			int part = Math.min(total, maxStack);
			out.add(CustomItems.resolve(match.recipe().result(), part));
			total -= part;
		}
		return out;
	}
}
