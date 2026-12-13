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

	/**
	 * Lays every shapeless grid recipe for armour, weapons and tools out in its vanilla shape ({@link GearShapes}). Runs once,
	 * after every batch has registered.
	 */
	public static void shapeGear() {
		for (int i = 0; i < ALL.size(); i++) {
			Recipe recipe = ALL.get(i);
			CustomItem item = CustomItems.find(recipe.result());
			Recipe shaped = item == null ? null : GearShapes.shape(recipe, item.kind());
			if (shaped != null) {
				ALL.set(i, shaped);
			}
		}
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

	/**
	 * The recipe of the station that the 3x3 grid (row-major, 9 stacks, empty ones allowed) satisfies. When two lay out the same
	 * items, the one that asks for more wins, so each is reachable by putting in its own amounts; a tie goes to the first registered.
	 */
	public static Recipe.@Nullable Match matching(Station station, ItemStack[] grid) {
		return matchingFor(station, grid, recipe -> true);
	}

	/**
	 * Like {@link #matching(Station, ItemStack[])}, but only considers recipes accepted by {@code allowed} (such as unlocked gates),
	 * so a locked higher-count recipe never shadows an unlocked lower-count recipe.
	 */
	public static Recipe.@Nullable Match matchingFor(Station station, ItemStack[] grid, java.util.function.Predicate<Recipe> allowed) {
		Recipe.Match best = null;
		int bestNeed = -1;
		for (Recipe recipe : ALL) {
			if (recipe.station() == station && allowed.test(recipe)) {
				Recipe.Match match = recipe.match(grid);
				if (match != null) {
					int need = java.util.Arrays.stream(match.need()).sum();
					if (need > bestNeed) {
						best = match;
						bestNeed = need;
					}
				}
			}
		}
		return best;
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
