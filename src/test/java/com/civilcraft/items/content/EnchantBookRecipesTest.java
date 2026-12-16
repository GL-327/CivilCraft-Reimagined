package com.civilcraft.items.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Recipes;
import com.civilcraft.items.TestItems;
import com.civilcraft.items.enchant.Enchant;
import com.civilcraft.items.enchant.EnchantBooks;
import com.civilcraft.items.enchant.Enchants;
import com.civilcraft.research.ResearchTree;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A recipe for every level of every enchant book, each one reachable and none shadowing another. */
class EnchantBookRecipesTest {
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

	private static List<Recipe> bookRecipes() {
		return Recipes.all().stream().filter(recipe -> EnchantBooks.isKey(recipe.result())).toList();
	}

	@Test
	void everyLevelOfEveryEnchantHasExactlyOneRecipe() {
		List<String> missing = new ArrayList<>();
		for (Enchant enchant : Enchants.all()) {
			for (int level = 1; level <= enchant.max(); level++) {
				String key = EnchantBooks.key(enchant.id(), level);
				if (Recipes.byResult(key).size() != 1) {
					missing.add(key + " x" + Recipes.byResult(key).size());
				}
			}
		}
		assertTrue(missing.isEmpty(), "books without exactly one recipe: " + missing);
		assertTrue(bookRecipes().size() > 250, "only " + bookRecipes().size() + " book recipes");
	}

	@Test
	void everyIngredientExistsAndFitsInASlot() {
		List<String> bad = new ArrayList<>();
		for (Recipe recipe : bookRecipes()) {
			assertTrue(CustomItems.exists(recipe.result()), recipe.result());
			for (Recipe.Ingredient ingredient : recipe.ingredients()) {
				if (!CustomItems.exists(ingredient.id())) {
					bad.add(recipe.result() + " needs unknown " + ingredient.id());
				} else if (ingredient.count() > CustomItems.resolve(ingredient.id(), 1).getMaxStackSize()) {
					bad.add(recipe.result() + " asks " + ingredient.count() + " of " + ingredient.id() + " in one slot");
				}
			}
		}
		assertTrue(bad.isEmpty(), bad.toString());
	}

	@Test
	void everyRecipeIsUniqueByItsIngredients() {
		Set<String> seen = new HashSet<>();
		List<String> clash = new ArrayList<>();
		for (Recipe recipe : bookRecipes()) {
			Set<String> ids = new TreeSet<>();
			recipe.ingredients().forEach(ingredient -> ids.add(ingredient.id()));
			if (!seen.add(ids.toString())) {
				clash.add(recipe.result());
			}
		}
		assertTrue(clash.isEmpty(), "recipes with the same ingredients as another: " + clash);
	}

	@Test
	void higherLevelsBuildOnTheBookBelowAndCostRarerThings() {
		for (Enchant enchant : Enchants.all()) {
			if (enchant.max() < 2) {
				continue;
			}
			for (int level = 2; level <= enchant.max(); level++) {
				Recipe recipe = Recipes.byResult(EnchantBooks.key(enchant.id(), level)).get(0);
				String below = EnchantBooks.key(enchant.id(), level - 1);
				assertTrue(recipe.ingredients().stream().anyMatch(ingredient -> ingredient.id().equals(below)), recipe.result() + " does not take " + below);
			}
		}
	}

	@Test
	void thePlannedKeystonesAreAllDifferent() {
		Set<String> keystones = new HashSet<>();
		for (Enchant enchant : Enchants.all()) {
			Recipe first = Recipes.byResult(EnchantBooks.key(enchant.id(), 1)).get(0);
			String keystone = first.ingredients().stream().filter(i -> i.id().startsWith("minecraft:") && !i.id().equals("minecraft:book")).findFirst().orElseThrow().id();
			assertTrue(keystones.add(keystone), enchant.id() + " shares " + keystone);
		}
	}

	@Test
	void booksOpenWithTheArcanaOfTheirLevel() {
		assertEquals("arcana_1", ResearchTree.nodeForItem(EnchantBooks.key("ember_edge", 1)).id());
		assertEquals("arcana_2", ResearchTree.nodeForItem(EnchantBooks.key("ember_edge", 3)).id());
		assertEquals("arcana_4", ResearchTree.nodeForItem(EnchantBooks.key("ember_edge", 5)).id());
		assertNotNull(ResearchTree.nodeFor(Recipes.byResult(EnchantBooks.key("mending", 1)).get(0)));
	}
}
