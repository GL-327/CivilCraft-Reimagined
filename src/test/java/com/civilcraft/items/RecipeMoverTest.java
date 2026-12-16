package com.civilcraft.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RecipeMoverTest {
	private Recipe.Ingredient[] layout;

	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	@BeforeEach
	void declare() {
		TestItems.reset();
		CustomItem.of("test_bar", "Test Bar", ItemKind.MATERIAL, Rarity.UNCOMMON).look(Look.of(Items.COAL)).register();
		CustomItem.of("test_spear", "Test Spear", ItemKind.SWORD, Rarity.COMMON).look(Look.of(Items.STONE_SWORD)).register();
		Recipe recipe = Recipe.shaped("test_spear", 1, " X", " X", "S ").with('X', "test_bar", 3).with('S', "minecraft:stick").register();
		layout = TableCrafting.layoutForGrid(recipe, Recipe.SIZE, Recipe.SIZE);
	}

	private static List<ItemStack> bag(ItemStack... stacks) {
		List<ItemStack> bag = new ArrayList<>(List.of(stacks));
		while (bag.size() < 36) {
			bag.add(ItemStack.EMPTY);
		}
		return bag;
	}

	@Test
	void layoutFollowsTheShapeOfTheRecipe() {
		assertNotNull(layout);
		assertNull(layout[0]);
		assertEquals("test_bar", layout[1].id());
		assertEquals("test_bar", layout[4].id());
		assertEquals("minecraft:stick", layout[6].id());
	}

	@Test
	void takesEachSlotsAmountAndLeavesTheRest() {
		List<ItemStack> bag = bag(CustomItems.stack("test_bar", 8), new ItemStack(Items.STICK, 2));
		ItemStack[] grid = RecipeMover.place(layout, bag);
		assertNotNull(grid);
		assertEquals(3, grid[1].getCount());
		assertEquals(3, grid[4].getCount());
		assertEquals(1, grid[6].getCount());
		assertEquals("test_bar", CustomItems.idOf(grid[1]));
		assertTrue(grid[0].isEmpty());
		assertEquals(2, bag.get(0).getCount());
		assertEquals(1, bag.get(1).getCount());
	}

	@Test
	void takesFromSeveralStacksAndSpendsNothingExtra() {
		List<ItemStack> bag = bag(CustomItems.stack("test_bar", 4), new ItemStack(Items.STICK, 2), CustomItems.stack("test_bar", 4));
		ItemStack[] grid = RecipeMover.place(layout, bag);
		assertNotNull(grid);
		assertEquals(2, bag.stream().filter(s -> !s.isEmpty() && "test_bar".equals(CustomItems.idOf(s))).mapToInt(ItemStack::getCount).sum());
		assertEquals(1, bag.get(1).getCount());
	}

	@Test
	void saysWhatIsMissingWhenTheBagIsShort() {
		List<ItemStack> bag = bag(CustomItems.stack("test_bar", 4));
		assertNull(RecipeMover.place(layout, new ArrayList<>(bag.stream().map(ItemStack::copy).toList())));
		String message = RecipeMover.missing(layout, bag);
		assertTrue(message.contains("2x Test Bar"), message);
		assertTrue(message.contains(" &cand "), message);
		assertTrue(message.contains("1x"), message);
	}

	@Test
	void joinsWithoutACommaBeforeTheAnd() {
		assertEquals("A", RecipeMover.joined(List.of("A")));
		assertEquals("A &cand B", RecipeMover.joined(List.of("A", "B")));
		assertEquals("A&c, B &cand C", RecipeMover.joined(List.of("A", "B", "C")));
	}
}
