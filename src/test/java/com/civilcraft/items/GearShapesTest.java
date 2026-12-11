package com.civilcraft.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GearShapesTest {
	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	@BeforeEach
	void declare() {
		TestItems.reset();
		CustomItem.of("t_helm", "T Helm", ItemKind.HELMET, Rarity.COMMON).look(Look.of(Items.LEATHER_HELMET).armor(ArmorLook.LEATHER, 0x55AA55)).register();
		CustomItem.of("t_plate", "T Plate", ItemKind.CHESTPLATE, Rarity.COMMON).look(Look.of(Items.LEATHER_CHESTPLATE).armor(ArmorLook.LEATHER, 0x55AA55)).register();
		CustomItem.of("t_blade", "T Blade", ItemKind.SWORD, Rarity.COMMON).look(Look.of(Items.IRON_SWORD)).register();
		CustomItem.of("t_bow", "T Bow", ItemKind.BOW, Rarity.COMMON).look(Look.of(Items.BOW)).register();
		CustomItem.of("t_charm", "T Charm", ItemKind.RELIC, Rarity.COMMON).look(Look.of(Items.COAL)).register();
		Recipe.shapeless("t_helm", 1).with("minecraft:oak_leaves", 24).register();
		Recipe.shapeless("t_plate", 1).with("minecraft:bone", 16, 2).with("minecraft:iron_ingot", 3).with("minecraft:string", 5).register();
		Recipe.shapeless("t_blade", 1).with("minecraft:flint", 6).register();
		Recipe.shapeless("t_bow", 1).with("minecraft:bamboo", 9).with("minecraft:feather", 2).register();
		Recipe.shapeless("t_charm", 1).with("minecraft:gold_nugget", 8).register();
		Recipes.shapeGear();
	}

	private static Recipe only(String id) {
		return Recipes.byResult(id).getFirst();
	}

	private static Map<String, Integer> totals(Recipe recipe) {
		Map<String, Integer> totals = new HashMap<>();
		recipe.ingredients().forEach(ingredient -> totals.merge(ingredient.id(), ingredient.count(), Integer::sum));
		return totals;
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
	void aHelmetIsAHelmetShapeAndCostsExactlyWhatWasListed() {
		Recipe helm = only("t_helm");
		assertTrue(helm.isShaped());
		assertEquals(Map.of("minecraft:oak_leaves", 24), totals(helm));
		// XXX over X X: the hole is where the head goes.
		assertNotNull(helm.displayCell(0, 0));
		assertNotNull(helm.displayCell(2, 1));
		assertNull(helm.displayCell(1, 1));
		assertNull(helm.displayCell(0, 2));
		// 24 over five slots: four of five and one of four.
		int[] counts = helm.ingredients().stream().mapToInt(Recipe.Ingredient::count).sorted().toArray();
		assertEquals("[4, 5, 5, 5, 5]", Arrays.toString(counts));
	}

	@Test
	void otherIngredientsTakeASlotOfTheirOwnAndNothingIsLost() {
		Recipe plate = only("t_plate");
		assertTrue(plate.isShaped());
		assertEquals(Map.of("minecraft:bone", 32, "minecraft:iron_ingot", 3, "minecraft:string", 5), totals(plate));
		// The chest keeps its vanilla shape and the first other ingredient fills the gap at the neck.
		assertEquals("minecraft:iron_ingot", plate.displayCell(1, 0).id());
	}

	@Test
	void bladesGetAStickAndBowsGetString() {
		Recipe blade = only("t_blade");
		assertEquals(Map.of("minecraft:flint", 6, "minecraft:stick", 1), totals(blade));
		assertEquals("minecraft:stick", blade.displayCell(0, 2).id());
		Recipe bow = only("t_bow");
		assertEquals(9, totals(bow).get("minecraft:bamboo"));
		assertEquals(2, totals(bow).get("minecraft:feather"));
		// A vanilla bow is strung with three.
		assertEquals(3, totals(bow).get("minecraft:string"));
	}

	@Test
	void onlyGearIsReshaped() {
		assertFalse(only("t_charm").isShaped());
	}

	@Test
	void theExactShapeCraftsItAndAFlippedOneToo() {
		for (String id : new String[] {"t_helm", "t_plate", "t_blade", "t_bow"}) {
			Recipe recipe = only(id);
			ItemStack[] grid = exact(recipe);
			Recipe.Match match = Recipes.matching(Station.GRID, grid);
			assertNotNull(match, id);
			assertSame(recipe, match.recipe(), id);
			assertEquals(1, match.maxCrafts(grid), id);
		}
		ItemStack[] bow = exact(only("t_bow"));
		ItemStack[] flipped = new ItemStack[9];
		for (int i = 0; i < 9; i++) {
			flipped[i] = bow[(i / 3) * 3 + 2 - i % 3];
		}
		assertNotNull(Recipes.matching(Station.GRID, flipped));
	}

	@Test
	void oneShortAnywhereAndNothingIsMade() {
		Recipe helm = only("t_helm");
		for (int slot = 0; slot < 9; slot++) {
			ItemStack[] grid = exact(helm);
			if (grid[slot].isEmpty()) {
				continue;
			}
			grid[slot].shrink(1);
			Recipe.Match match = Recipes.matching(Station.GRID, grid);
			assertTrue(match == null || match.recipe() != helm || match.maxCrafts(grid) == 0, "slot " + slot);
		}
	}

	@Test
	void craftingTakesExactlyThePerSlotCountsAndNoMore() {
		Recipe helm = only("t_helm");
		ItemStack[] grid = exact(helm);
		for (ItemStack stack : grid) {
			if (!stack.isEmpty()) {
				stack.setCount(stack.getCount() * 3 + 2);
			}
		}
		Recipe.Match match = Recipes.matching(Station.GRID, grid);
		assertNotNull(match);
		assertEquals(3, match.maxCrafts(grid));
		// Room for two helmets only: the third craft is never made, so nothing is used for it.
		assertEquals(2, Crafting.crafts(match, grid, true, 2));
		assertEquals(2, Crafting.craft(match, grid, 2).stream().mapToInt(ItemStack::getCount).sum());
		int left = Arrays.stream(grid).mapToInt(ItemStack::getCount).sum();
		assertEquals(24 * 3 + 2 * 5 - 24 * 2, left);
		// Asking for more than the grid holds makes nothing and takes nothing.
		assertTrue(Crafting.craft(match, grid, 5).isEmpty());
		assertEquals(left, Arrays.stream(grid).mapToInt(ItemStack::getCount).sum());
	}
}
