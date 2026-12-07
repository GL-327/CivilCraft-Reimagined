package com.civilcraft.items.content;

import com.civilcraft.items.Recipe;

/** Recipe cost lines written as totals ("x96"): a stack holds 64 at most, so a bigger total is split over equal slots. */
public final class Costs {
	private Costs() {
	}

	/** Adds the ingredients as id and total pairs: {@code of(recipe, "feral_essence", 96, "enchanted_string", 6)}. */
	public static Recipe of(Recipe recipe, Object... idAndTotal) {
		for (int i = 0; i < idAndTotal.length; i += 2) {
			String id = (String) idAndTotal[i];
			int total = (Integer) idAndTotal[i + 1];
			int slots = (total + 63) / 64;
			if (total % slots != 0) {
				throw new IllegalArgumentException(id + " x" + total + " does not split into equal slots");
			}
			recipe.with(id, total / slots, slots);
		}
		return recipe;
	}
}
