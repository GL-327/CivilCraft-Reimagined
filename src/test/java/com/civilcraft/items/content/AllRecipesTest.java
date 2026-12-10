package com.civilcraft.items.content;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Recipes;
import com.civilcraft.items.Station;
import com.civilcraft.items.TestItems;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Every recipe in the game, as the batches register it. */
class AllRecipesTest {
	private static final Set<ItemKind> GEAR = EnumSet.of(ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS,
		ItemKind.SWORD, ItemKind.DAGGER, ItemKind.AXE, ItemKind.TOOL_AXE, ItemKind.PICKAXE, ItemKind.SHOVEL, ItemKind.HOE, ItemKind.BOW,
		ItemKind.STAFF, ItemKind.FISHING_ROD);

	@BeforeAll
	static void load() {
		TestItems.bootstrap();
		TestItems.reset();
		ItemContent.registerAll();
	}

	@AfterAll
	static void clear() {
		TestItems.reset();
	}

	/** In tests every custom item borrows a vanilla item to stand in for it, so a grid that uses one of those cannot be checked. */
	private static boolean testable(Recipe recipe) {
		for (Recipe.Ingredient ingredient : recipe.ingredients()) {
			if (!ingredient.id().equals(CustomItems.idOf(CustomItems.resolve(ingredient.id(), 1)))) {
				return false;
			}
		}
		return true;
	}

	private static ItemStack[] exact(Recipe recipe) {
		ItemStack[] grid = new ItemStack[9];
		Arrays.fill(grid, ItemStack.EMPTY);
		for (int y = 0; y < 3; y++) {
			for (int x = 0; x < 3; x++) {
				Recipe.Ingredient cell = recipe.displayCell(x, y);
				if (cell != null) {
					grid[y * 3 + x] = CustomItems.resolve(cell.id(), cell.count());
				}
			}
		}
		return grid;
	}

	@Test
	void everyGridRecipeCraftsWhatItSaysFromItsOwnLayout() {
		List<String> shadowed = new ArrayList<>();
		int checked = 0;
		for (Recipe recipe : Recipes.all()) {
			if (recipe.station() != Station.GRID || recipe.isUpgrade() || !testable(recipe)) {
				continue;
			}
			checked++;
			Recipe.Match match = Recipes.matching(Station.GRID, exact(recipe));
			if (match == null || match.recipe() != recipe) {
				shadowed.add(recipe.result() + (match == null ? " (no match)" : " (makes " + match.recipe().result() + ")"));
			}
		}
		assertTrue(shadowed.isEmpty(), "recipes that cannot be crafted from their own layout: " + shadowed);
		assertTrue(checked > 200, "only " + checked + " recipes could be checked");
	}

	@Test
	void armourWeaponsAndToolsAreLaidOutInAShape() {
		List<String> loose = new ArrayList<>();
		for (Recipe recipe : Recipes.all()) {
			CustomItem item = CustomItems.find(recipe.result());
			if (recipe.station() == Station.GRID && !recipe.isUpgrade() && item != null && GEAR.contains(item.kind()) && !recipe.isShaped()) {
				java.util.Map<String, Integer> totals = new java.util.LinkedHashMap<>();
				recipe.ingredients().forEach(i -> totals.merge(i.id(), i.count(), Integer::sum));
				loose.add(recipe.result() + " " + item.kind() + " " + totals);
			}
		}
		assertTrue(loose.isEmpty(), "gear recipes still loose: " + loose);
	}
}
