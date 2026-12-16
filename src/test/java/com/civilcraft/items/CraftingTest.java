package com.civilcraft.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CraftingTest {
	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	@BeforeEach
	void declare() {
		TestItems.reset();
		CustomItem.of("test_ingot", "Test Ingot", ItemKind.MATERIAL, Rarity.UNCOMMON).look(Look.of(Items.COAL)).register();
		CustomItem.of("test_arrow", "Test Arrow", ItemKind.MATERIAL, Rarity.COMMON).look(Look.of(Items.COAL)).register();
		Recipe.shapeless("test_ingot", 1).with("minecraft:iron_ingot", 32, 5).register();
		Recipe.shapeless("test_arrow", 40).with("test_ingot", 1).with("minecraft:stick", 1).register();
	}

	private static ItemStack[] grid(int... countsOfIron) {
		ItemStack[] grid = new ItemStack[9];
		Arrays.fill(grid, ItemStack.EMPTY);
		for (int i = 0; i < countsOfIron.length; i++) {
			grid[i] = new ItemStack(Items.IRON_INGOT, countsOfIron[i]);
		}
		return grid;
	}

	@Test
	void singleCraftTakesExactlyTheRecipeAndKeepsTheLeftover() {
		ItemStack[] grid = grid(40, 40, 40, 40, 40);
		Recipe.Match match = Recipes.matching(Station.GRID, grid);
		assertNotNull(match);
		assertEquals(1, Crafting.crafts(match, grid, false, 64));

		List<ItemStack> made = Crafting.craft(match, grid, 1);
		assertEquals(1, made.size());
		assertEquals("test_ingot", CustomItems.idOf(made.get(0)));
		assertEquals(1, made.get(0).getCount());
		for (int slot = 0; slot < 5; slot++) {
			assertEquals(8, grid[slot].getCount());
		}
	}

	@Test
	void shiftCraftMakesAsManyAsTheIngredientsAllow() {
		ItemStack[] grid = grid(64, 64, 64, 64, 96);
		Recipe.Match match = Recipes.matching(Station.GRID, grid);
		assertNotNull(match);
		assertEquals(2, Crafting.crafts(match, grid, true, 64));
		Crafting.craft(match, grid, 2);
		assertEquals(0, grid[0].getCount());
		assertTrue(grid[0].isEmpty());
		assertEquals(32, grid[4].getCount());
	}

	@Test
	void shiftCraftNeverMakesMoreThanFits() {
		ItemStack[] grid = grid(64, 64, 64, 64, 64);
		Recipe.Match match = Recipes.matching(Station.GRID, grid);
		assertNotNull(match);
		assertEquals(1, Crafting.crafts(match, grid, true, 1));
		assertEquals(0, Crafting.crafts(match, grid, true, 0));
		assertEquals(0, Crafting.crafts(match, grid, false, 0));
	}

	@Test
	void resultsLargerThanAStackAreSplit() {
		ItemStack[] grid = new ItemStack[9];
		Arrays.fill(grid, ItemStack.EMPTY);
		grid[0] = CustomItems.stack("test_ingot", 3);
		grid[1] = new ItemStack(Items.STICK, 3);
		Recipe.Match match = Recipes.matching(Station.GRID, grid);
		assertNotNull(match);
		int crafts = Crafting.crafts(match, grid, true, 1_000);
		assertEquals(3, crafts);
		List<ItemStack> made = Crafting.craft(match, grid, crafts);
		assertEquals(List.of(64, 56), made.stream().map(ItemStack::getCount).toList());
		assertTrue(grid[0].isEmpty() && grid[1].isEmpty());
	}

	@Test
	void craftingMoreThanAvailableDoesNothing() {
		ItemStack[] grid = grid(32, 32, 32, 32, 32);
		Recipe.Match match = Recipes.matching(Station.GRID, grid);
		assertNotNull(match);
		assertTrue(Crafting.craft(match, grid, 2).isEmpty());
		assertTrue(Crafting.craft(match, grid, 0).isEmpty());
		assertEquals(32, grid[0].getCount());
	}

	@Test
	void fullSetsIsTheLeastOfWhatEachSlotHolds() {
		assertEquals(2, Recipe.fullSets(new int[] {64, 64, 64, 64, 96}, new int[] {32, 32, 32, 32, 32}));
		assertEquals(3, Recipe.fullSets(new int[] {9, 7, 100}, new int[] {3, 1, 0}));
		assertEquals(0, Recipe.fullSets(new int[] {31, 64}, new int[] {32, 1}));
		assertEquals(0, Recipe.fullSets(new int[] {5, 5}, new int[] {0, 0}));
	}

	@Test
	void shiftClickLoopCraftsOncePerFullSet() {
		// What the vanilla shift click does: keep taking the result while the grid still holds a full set. Each take pays
		// 1 from every slot at once and the rest of what the slot owes afterwards.
		int[] have = {70, 20, 9, 0};
		int[] need = {5, 2, 3, 0};
		int expected = Recipe.fullSets(have, need);
		assertEquals(3, expected);
		int crafts = 0;
		while (Recipe.fullSets(have, need) > 0) {
			for (int slot = 0; slot < have.length; slot++) {
				if (need[slot] > 0) {
					have[slot] -= 1;
					have[slot] -= need[slot] - 1;
				}
			}
			crafts++;
		}
		assertEquals(expected, crafts);
		assertEquals(55, have[0]);
		assertEquals(14, have[1]);
		assertEquals(0, have[2]);
	}

	private static ItemStack[] laid(String rows, ItemStack... byLetter) {
		ItemStack[] grid = new ItemStack[9];
		Arrays.fill(grid, ItemStack.EMPTY);
		for (int slot = 0; slot < 9; slot++) {
			char letter = rows.charAt(slot);
			if (letter != '.') {
				grid[slot] = byLetter[letter - 'a'].copy();
			}
		}
		return grid;
	}

	@Test
	void gearShapesMatchShiftedAndMirrored() {
		CustomItem.of("test_axe", "Test Axe", ItemKind.AXE, Rarity.COMMON).look(Look.of(Items.STONE_AXE)).register();
		CustomItem.of("test_shovel", "Test Shovel", ItemKind.SHOVEL, Rarity.COMMON).look(Look.of(Items.STONE_SHOVEL)).register();
		CustomItem.of("test_boots", "Test Boots", ItemKind.BOOTS, Rarity.COMMON).look(Look.of(Items.LEATHER_BOOTS).armor(ArmorLook.LEATHER, 0x55AA55)).register();
		Recipe.shapeless("test_axe", 1).with("minecraft:copper_ingot", 1, 3).with("minecraft:stick", 1, 2).register();
		Recipe.shapeless("test_shovel", 1).with("minecraft:sand", 12).with("minecraft:stick", 1, 2).register();
		Recipe.shapeless("test_boots", 1).with("minecraft:moss_block", 8).with("minecraft:string", 2).register();
		Recipes.shapeGear();
		ItemStack copper = new ItemStack(Items.COPPER_INGOT);
		ItemStack stick = new ItemStack(Items.STICK);
		for (String axe : List.of("aa.ab..b.", ".aa.ab..b", "aa.ba.b..", ".aa.ba.b.")) {
			Recipe.Match match = Recipes.matching(Station.GRID, laid(axe, copper, stick));
			assertNotNull(match, axe);
			assertEquals("test_axe", match.recipe().result());
		}
		ItemStack sand = new ItemStack(Items.SAND, 12);
		for (String shovel : List.of("a..b..b..", ".a..b..b.", "..a..b..b")) {
			Recipe.Match match = Recipes.matching(Station.GRID, laid(shovel, sand, stick));
			assertNotNull(match, shovel);
			assertEquals("test_shovel", match.recipe().result());
		}
		ItemStack moss = new ItemStack(Items.MOSS_BLOCK, 2);
		ItemStack string = new ItemStack(Items.STRING);
		for (String boots : List.of("abaaba...", "...abaaba")) {
			Recipe.Match match = Recipes.matching(Station.GRID, laid(boots, moss, string));
			assertNotNull(match, boots);
			assertEquals("test_boots", match.recipe().result());
		}
	}
}
