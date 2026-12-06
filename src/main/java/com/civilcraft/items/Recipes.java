package com.civilcraft.items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public final class Recipes {
	private static final List<Recipe> ALL = new ArrayList<>();

	private Recipes() {
	}

	/** Prefer {@code Recipe.shaped(...).register()}. Recipes are matched in registration order. */
	public static void register(Recipe recipe) {
		ALL.add(recipe);
	}

	public static List<Recipe> all() {
		return Collections.unmodifiableList(ALL);
	}

	/** Recipes that make this item. Altar upgrades are listed by {@link #byBase}. */
	public static List<Recipe> byResult(String id) {
		String canonical = CustomItems.canonical(id);
		return ALL.stream().filter(recipe -> !recipe.isUpgrade() && recipe.result().equals(canonical)).toList();
	}

	/** Altar upgrades whose centre item is this one. */
	public static List<Recipe> byBase(String id) {
		String canonical = CustomItems.canonical(id);
		return ALL.stream().filter(recipe -> canonical.equals(recipe.base())).toList();
	}

	/** Recipes that take this item as an ingredient. */
	public static List<Recipe> usedIn(String id) {
		String canonical = CustomItems.canonical(id);
		return ALL.stream().filter(recipe -> recipe.ingredients().stream().anyMatch(ingredient -> ingredient.id().equals(canonical))).toList();
	}

	/** The first recipe of the station that the 3x3 grid (row-major, 9 stacks, empty ones allowed) satisfies. */
	public static Recipe.@Nullable Match matching(Station station, ItemStack[] grid) {
		for (Recipe recipe : ALL) {
			if (recipe.station() == station) {
				Recipe.Match match = recipe.match(grid);
				if (match != null) {
					return match;
				}
			}
		}
		return null;
	}

	static List<String> problems() {
		List<String> problems = new ArrayList<>();
		for (Recipe recipe : ALL) {
			if (!CustomItems.exists(recipe.result())) {
				problems.add("Recipe for unknown item '" + recipe.result() + "'");
			}
			for (Recipe.Ingredient ingredient : recipe.ingredients()) {
				if (!CustomItems.exists(ingredient.id())) {
					problems.add("Recipe for " + recipe.result() + " uses unknown item '" + ingredient.id() + "'");
				}
			}
			if (recipe.isUpgrade()) {
				CustomItem base = CustomItems.find(recipe.base());
				if (base == null || !base.hasUpgrade()) {
					problems.add("Upgrade recipe for '" + recipe.base() + "', which has no upgraded form");
				}
			}
		}
		return problems;
	}

	/** Clears the recipes; for tests. */
	static void reset() {
		ALL.clear();
	}
}
