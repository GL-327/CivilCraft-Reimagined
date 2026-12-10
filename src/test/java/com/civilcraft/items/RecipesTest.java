package com.civilcraft.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RecipesTest {
	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	@BeforeEach
	void declare() {
		TestItems.reset();
		CustomItem.of("test_ingot", "Test Ingot", ItemKind.MATERIAL, Rarity.UNCOMMON).look(Look.of(Items.COAL)).register();
		CustomItem.of("test_blade", "Test Blade", ItemKind.SWORD, Rarity.RARE).look(Look.of(Items.IRON_SWORD))
			.upgraded("Ascended", com.civilcraft.stats.StatMap.of()).register();
	}

	private static ItemStack[] grid(Object... cells) {
		ItemStack[] grid = new ItemStack[9];
		Arrays.fill(grid, ItemStack.EMPTY);
		for (int i = 0; i < cells.length; i += 2) {
			grid[(Integer) cells[i]] = (ItemStack) cells[i + 1];
		}
		return grid;
	}

	private static ItemStack iron(int count) {
		return new ItemStack(Items.IRON_INGOT, count);
	}

	@Test
	void shapelessWithCountsMatchesFiveSlotsOfThirtyTwo() {
		Recipe.shapeless("test_ingot", 1).with("minecraft:iron_ingot", 32, 5).register();
		Recipe.Match match = Recipes.matching(Station.GRID, grid(0, iron(32), 2, iron(40), 4, iron(64), 6, iron(32), 8, iron(33)));
		assertNotNull(match);
		assertEquals(1, match.maxCrafts(grid(0, iron(32), 2, iron(40), 4, iron(64), 6, iron(32), 8, iron(33))));
	}

	@Test
	void shapelessRejectsShortSlotsMissingSlotsAndStrangers() {
		Recipe.shapeless("test_ingot", 1).with("minecraft:iron_ingot", 32, 5).register();
		assertNull(Recipes.matching(Station.GRID, grid(0, iron(32), 1, iron(32), 2, iron(32), 3, iron(32), 4, iron(31))));
		assertNull(Recipes.matching(Station.GRID, grid(0, iron(32), 1, iron(32), 2, iron(32), 3, iron(32))));
		assertNull(Recipes.matching(Station.GRID, grid(0, iron(32), 1, iron(32), 2, iron(32), 3, iron(32), 4, iron(32), 5, new ItemStack(Items.STICK))));
	}

	@Test
	void shapelessIgnoresPositionAndOrder() {
		Recipe.shapeless("test_ingot", 1).with("minecraft:diamond", 4).with("minecraft:iron_ingot", 10).register();
		ItemStack[] grid = grid(8, new ItemStack(Items.DIAMOND, 4), 0, iron(10));
		assertNotNull(Recipes.matching(Station.GRID, grid));
	}

	@Test
	void shapelessCanWantTheSameItemWithDifferentCounts() {
		Recipe.shapeless("test_ingot", 1).with("minecraft:iron_ingot", 10).with("minecraft:iron_ingot", 3).register();
		assertNotNull(Recipes.matching(Station.GRID, grid(0, iron(3), 1, iron(10))));
		assertNull(Recipes.matching(Station.GRID, grid(0, iron(3), 1, iron(9))));
	}

	@Test
	void shapedPatternMatchesAnywhereInTheGridButKeepsItsShape() {
		Recipe.shaped("test_blade", 1, "XX", " S").with('X', "test_ingot", 2).with('S', "minecraft:stick").register();
		ItemStack ingot = TestItems.stack("test_ingot");
		ingot.setCount(5);
		ItemStack stick = new ItemStack(Items.STICK, 3);
		assertNotNull(Recipes.matching(Station.GRID, grid(0, ingot, 1, ingot, 4, stick)));
		assertNotNull(Recipes.matching(Station.GRID, grid(4, ingot, 5, ingot, 8, stick)));
		assertNull(Recipes.matching(Station.GRID, grid(0, ingot, 1, ingot, 3, stick)));
		assertNull(Recipes.matching(Station.GRID, grid(0, ingot, 1, ingot, 4, stick, 8, stick)));
		ItemStack thin = TestItems.stack("test_ingot");
		assertNull(Recipes.matching(Station.GRID, grid(0, thin, 1, ingot, 4, stick)));
	}

	@Test
	void mirroredPatternOnlyMatchesWhenDeclared() {
		Recipe.shaped("test_blade", 1, "XX", " S").with('X', "test_ingot").with('S', "minecraft:stick").register();
		ItemStack ingot = TestItems.stack("test_ingot");
		ItemStack stick = new ItemStack(Items.STICK);
		ItemStack[] mirrored = grid(0, ingot, 1, ingot, 3, stick);
		assertNull(Recipes.matching(Station.GRID, mirrored));

		TestItems.reset();
		CustomItem.of("test_ingot", "Test Ingot", ItemKind.MATERIAL, Rarity.UNCOMMON).look(Look.of(Items.COAL)).register();
		CustomItem.of("test_blade", "Test Blade", ItemKind.SWORD, Rarity.RARE).look(Look.of(Items.IRON_SWORD)).register();
		Recipe.shaped("test_blade", 1, "XX", " S").with('X', "test_ingot").with('S', "minecraft:stick").mirrorable().register();
		assertNotNull(Recipes.matching(Station.GRID, grid(0, TestItems.stack("test_ingot"), 1, TestItems.stack("test_ingot"), 3, stick)));
	}

	@Test
	void stationsAreSeparate() {
		Recipe.shapeless("test_ingot", 1).with("minecraft:iron_ingot", 2).station(Station.ALTAR).register();
		assertNull(Recipes.matching(Station.GRID, grid(0, iron(2))));
		assertNotNull(Recipes.matching(Station.ALTAR, grid(0, iron(2))));
	}

	@Test
	void altarUpgradeNamesACentreItemAndIsFoundByIt() {
		Recipe upgrade = Recipe.upgrade("test_blade").with("test_ingot", 64).with("minecraft:diamond", 8).register();
		assertTrue(upgrade.isUpgrade());
		assertEquals("test_blade", upgrade.base());
		assertEquals(Station.ALTAR, upgrade.station());
		assertEquals(List.of(upgrade), Recipes.byBase("test_blade"));
		assertEquals(List.of(), Recipes.byResult("test_blade"));
		assertEquals(List.of(upgrade), Recipes.usedIn("test_ingot"));
		assertNull(Recipes.matching(Station.ALTAR, grid(0, new ItemStack(Items.DIAMOND, 8), 1, TestItems.stack("test_ingot"))));
		assertTrue(Recipes.problems().isEmpty());
	}

	@Test
	void upgradeRecipesAllowEightSlotsOnly() {
		Recipe tooMany = Recipe.upgrade("test_blade").with("test_ingot", 1, 9);
		assertThrows(IllegalStateException.class, tooMany::register);
	}

	@Test
	void lookupsByResultAndIngredient() {
		Recipe a = Recipe.shapeless("test_ingot", 1).with("minecraft:iron_ingot", 32, 5).register();
		Recipe b = Recipe.shapeless("test_blade", 1).with("test_ingot", 4).with("minecraft:stick", 8).register();
		assertEquals(List.of(a), Recipes.byResult("test_ingot"));
		assertEquals(List.of(a), Recipes.byResult("civilcraft:test_ingot"));
		assertEquals(List.of(b), Recipes.usedIn("test_ingot"));
		assertEquals(List.of(b), Recipes.usedIn("minecraft:stick"));
	}

	@Test
	void badDeclarationsFailWhenBuilt() {
		assertThrows(IllegalStateException.class, () -> Recipe.shaped("test_blade", 1, "XY").with('X', "test_ingot").register());
		assertThrows(IllegalStateException.class, () -> Recipe.shaped("test_blade", 1, "X").with('X', "test_ingot").with('Z', "test_ingot").register());
		// An empty column at the edge is ambiguous; a gap inside, like between a pair of boots, is not.
		assertThrows(IllegalStateException.class, () -> Recipe.shaped("test_blade", 1, " X").with('X', "test_ingot").register());
		assertDoesNotThrow(() -> Recipe.shaped("test_blade", 1, "X X").with('X', "test_ingot").register());
		assertThrows(IllegalStateException.class, () -> Recipe.shapeless("test_blade", 1).register());
		assertThrows(IllegalStateException.class, () -> Recipe.shapeless("test_blade", 1).with("test_ingot", 65).register());
		assertThrows(IllegalStateException.class, () -> Recipe.shapeless("test_blade", 1).with("test_ingot", 1, 10).register());
	}

	@Test
	void unknownIdsAreReportedByValidation() {
		Recipe.shapeless("test_blade", 1).with("test_missing", 1).register();
		Recipe.shapeless("test_nothing", 1).with("minecraft:stick", 1).register();
		List<String> problems = Recipes.problems();
		assertTrue(problems.stream().anyMatch(p -> p.contains("test_missing")), problems.toString());
		assertTrue(problems.stream().anyMatch(p -> p.contains("test_nothing")), problems.toString());
		assertThrows(IllegalStateException.class, CustomItems::validate);
	}
}
