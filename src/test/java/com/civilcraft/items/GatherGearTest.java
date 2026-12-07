package com.civilcraft.items;

import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FARMING_FORTUNE;
import static com.civilcraft.stats.Stat.FISHING_SPEED;
import static com.civilcraft.stats.Stat.FORAGING_FORTUNE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_SPEED;
import static com.civilcraft.stats.Stat.SEA_CREATURE_CHANCE;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.fishing.Angler;
import com.civilcraft.items.content.ItemContent;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The gathering gear (mining, farming, foraging, fishing) against the catalogue rows. */
class GatherGearTest {
	private static final List<String> TOOLS = List.of("tempered_pickaxe", "seismic_pickaxe", "daniels_pickaxe", "furrow_hoe", "bountiful_hoe",
		"splitting_axe", "timberfall_axe", "riverglass_rod", "tidecaller_rod", "emberline_rod", "magmaweave_rod");
	private static final List<String> SETS = List.of("prospector", "deepdelver", "tiller", "harvestwarden", "canopy", "angler", "tideborn");

	@BeforeAll
	static void register() {
		TestItems.bootstrap();
		TestItems.reset();
		ItemContent.registerAll();
		CustomItems.validate();
	}

	@AfterAll
	static void clean() {
		TestItems.reset();
	}

	private static StatMap total(String setId) {
		StatMap sum = new StatMap();
		for (CustomItem piece : Sets.find(setId).pieces()) {
			sum.addAll(piece.stats());
		}
		return sum;
	}

	private static void assertSet(String setId, Rarity rarity, int tier, Object... stats) {
		assertEquals(4, Sets.find(setId).pieces().size(), setId);
		StatMap expected = StatMap.of(stats);
		StatMap actual = total(setId);
		for (Stat stat : Stat.values()) {
			assertEquals(expected.get(stat), actual.get(stat), 1e-9, setId + " " + stat);
		}
		for (CustomItem piece : Sets.find(setId).pieces()) {
			assertEquals(rarity, piece.rarity(), piece.id());
			assertEquals(tier, piece.tier(), piece.id());
		}
		assertEquals(1, Sets.find(setId).bonuses().size());
	}

	@Test
	void everyGatheringIdIsRegistered() {
		List<String> ids = new ArrayList<>(TOOLS);
		ids.add("garden_heart_overalls");
		for (String set : SETS) {
			Sets.find(set).pieces().forEach(piece -> ids.add(piece.id()));
		}
		assertEquals(11 + 1 + 28, ids.size());
		ids.forEach(id -> assertTrue(CustomItems.exists(id), id));
		assertFalse(CustomItems.exists("deepcore_pickaxe"));
	}

	@Test
	void setTotalsMatchTheCatalogue() {
		assertSet("prospector", Rarity.UNCOMMON, 1, HEALTH, 60, DEFENSE, 40, MINING_FORTUNE, 40, MINING_SPEED, 40);
		assertSet("deepdelver", Rarity.RARE, 2, HEALTH, 110, DEFENSE, 80, MINING_FORTUNE, 90, MINING_SPEED, 80);
		assertSet("tiller", Rarity.UNCOMMON, 1, HEALTH, 60, DEFENSE, 40, FARMING_FORTUNE, 40, SPEED, 10);
		assertSet("harvestwarden", Rarity.RARE, 2, HEALTH, 110, DEFENSE, 80, FARMING_FORTUNE, 90, SPEED, 20);
		assertSet("canopy", Rarity.RARE, 2, HEALTH, 110, DEFENSE, 80, FORAGING_FORTUNE, 90, SPEED, 20);
		assertSet("angler", Rarity.UNCOMMON, 1, HEALTH, 60, DEFENSE, 40, FISHING_SPEED, 20, SEA_CREATURE_CHANCE, 4);
		assertSet("tideborn", Rarity.RARE, 2, HEALTH, 110, DEFENSE, 80, FISHING_SPEED, 40, SEA_CREATURE_CHANCE, 8, STRENGTH, 20);
	}

	@Test
	void toolsCarryTheirStatsAndAbilities() {
		assertEquals(60, CustomItems.get("tempered_pickaxe").stats().get(MINING_SPEED));
		assertEquals(130, CustomItems.get("daniels_pickaxe").stats().get(MINING_FORTUNE));
		assertEquals(Rarity.LEGENDARY, CustomItems.get("daniels_pickaxe").rarity());
		List<Ability> daniels = CustomItems.get("daniels_pickaxe").abilities();
		assertEquals(2, daniels.size());
		assertEquals(Trigger.RIGHT_CLICK, daniels.get(1).trigger());
		assertEquals(60, daniels.get(1).mana());
		assertEquals(60, daniels.get(1).cooldownSeconds());
		assertEquals(40, CustomItems.get("seismic_pickaxe").abilities().get(0).mana());
		assertEquals(30, CustomItems.get("seismic_pickaxe").abilities().get(0).cooldownSeconds());
		assertEquals(75, CustomItems.get("bountiful_hoe").stats().get(FARMING_FORTUNE));
		assertEquals(30, CustomItems.get("timberfall_axe").abilities().get(1).mana());
		assertEquals(20, CustomItems.get("timberfall_axe").abilities().get(1).cooldownSeconds());
		assertEquals(110, CustomItems.get("tidecaller_rod").stats().get(Stat.DAMAGE));
		assertEquals(60, CustomItems.get("tidecaller_rod").abilities().get(0).mana());
		assertEquals(240, CustomItems.get("magmaweave_rod").stats().get(Stat.DAMAGE));
		assertEquals(80, CustomItems.get("magmaweave_rod").abilities().get(0).mana());
		assertEquals(30, CustomItems.get("magmaweave_rod").abilities().get(0).cooldownSeconds());
		StatMap overalls = CustomItems.get("garden_heart_overalls").stats();
		assertEquals(125, overalls.get(HEALTH));
		assertEquals(85, overalls.get(DEFENSE));
		assertEquals(120, overalls.get(FARMING_FORTUNE));
		assertEquals(15, overalls.get(SPEED));
		assertEquals(ItemKind.LEGGINGS, CustomItems.get("garden_heart_overalls").kind());
	}

	@Test
	void everyGatheringItemHasARecipeWhoseIngredientsExist() {
		List<String> ids = new ArrayList<>(TOOLS);
		ids.add("garden_heart_overalls");
		for (String set : SETS) {
			Sets.find(set).pieces().forEach(piece -> ids.add(piece.id()));
		}
		for (String id : ids) {
			List<Recipe> recipes = Recipes.byResult(id);
			assertFalse(recipes.isEmpty(), id);
			for (Recipe recipe : recipes) {
				assertNotNull(recipe.gates(), id);
				assertFalse(recipe.gates().isEmpty(), id);
				for (Recipe.Ingredient ingredient : recipe.ingredients()) {
					assertTrue(ingredient.id().startsWith("minecraft:") || CustomItems.exists(ingredient.id()), id + " needs " + ingredient.id());
				}
			}
		}
		assertEquals(Station.ALTAR, Recipes.byResult("daniels_pickaxe").get(0).station());
		assertEquals(Station.ALTAR, Recipes.byResult("garden_heart_overalls").get(0).station());
	}

	@Test
	void lavaRodsAreTheEmberlineLine() {
		assertTrue(Angler.isLavaRod(TestItems.stack("emberline_rod")));
		assertTrue(Angler.isLavaRod(TestItems.stack("magmaweave_rod")));
		assertFalse(Angler.isLavaRod(TestItems.stack("tidecaller_rod")));
	}
}
