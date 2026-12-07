package com.civilcraft.items.relic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Recipes;
import com.civilcraft.items.Station;
import com.civilcraft.items.TestItems;
import com.civilcraft.items.content.ItemContent;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RelicsTest {
	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	@BeforeEach
	void clean() {
		TestItems.reset();
		ItemContent.registerAll();
	}

	@Test
	void thirtyRelicsWithTheCatalogsRarities() {
		assertEquals(30, RelicTable.all().size());
		Map<Rarity, Integer> counts = new EnumMap<>(Rarity.class);
		for (Relic relic : RelicTable.all()) {
			counts.merge(relic.rarity(), 1, Integer::sum);
			CustomItem item = CustomItems.get(relic.id());
			assertEquals(ItemKind.RELIC, item.kind());
			assertEquals(relic.rarity(), item.rarity());
		}
		assertEquals(Map.of(Rarity.COMMON, 2, Rarity.UNCOMMON, 6, Rarity.RARE, 7, Rarity.EPIC, 6, Rarity.LEGENDARY, 4, Rarity.MYTHIC, 3, Rarity.SOVEREIGN, 2), counts);
	}

	@Test
	void spotCheckedRows() {
		StatMap seal = CustomItems.get("sovereign_seal").stats();
		assertEquals(20, seal.get(Stat.STRENGTH));
		assertEquals(15, seal.get(Stat.CRIT_DAMAGE));
		assertEquals(5, seal.get(Stat.CRIT_CHANCE));
		assertEquals(40, CustomItems.get("abyssal_heart").stats().get(Stat.HEALTH));
		assertEquals(30, CustomItems.get("null_astrolabe").stats().get(Stat.INTELLIGENCE));
		assertEquals(3, CustomItems.get("silk_spool").stats().get(Stat.CRIT_CHANCE));
		assertEquals(10, CustomItems.get("tidal_locket").stats().get(Stat.FISHING_SPEED));
		assertTrue(CustomItems.get("feral_tooth").stats().isEmpty());

		Recipe stone = Recipes.byResult("whetstone_charm").getFirst();
		assertEquals(List.of(new Recipe.Ingredient("enchanted_cobblestone", 4)), stone.ingredients());
		assertEquals(List.of(new Recipe.Gate("collection", "cobblestone:3")), stone.gates());

		Recipe tooth = Recipes.byResult("feral_tooth").getFirst();
		assertEquals(256, tooth.ingredients().stream().filter(i -> i.id().equals("feral_essence")).mapToInt(Recipe.Ingredient::count).sum());

		Recipe heart = Recipes.byResult("abyssal_heart").getFirst();
		assertEquals(Station.ALTAR, heart.station());
		assertEquals(List.of(new Recipe.Gate("slayer", "warden:4")), heart.gates());
		assertEquals(Station.ALTAR, Recipes.byResult("sovereign_seal").getFirst().station());
		assertEquals(List.of(new Recipe.Gate("slayer", "zombie:2")), Recipes.byResult("gravewax_seal").getFirst().gates());
	}

	@Test
	void relicsBoughtWithTokensHaveNoRecipe() {
		assertTrue(Recipes.byResult("hunters_band").isEmpty());
		assertTrue(Recipes.byResult("almanac_of_seasons").isEmpty());
		assertNotNull(CustomItems.find("hunters_band"));
	}

	@Test
	void everyRecipeIsDeclaredOnce() {
		long crafted = RelicTable.all().stream().filter(relic -> relic.cost().length > 0).count();
		assertEquals(28, crafted);
		for (Relic relic : RelicTable.all()) {
			assertEquals(relic.cost().length > 0 ? 1 : 0, Recipes.byResult(relic.id()).size(), relic.id());
		}
	}

	@Test
	void slotProgressionFollowsTheCatalog() {
		assertEquals(Slots.START, 3);
		Slots.Step first = Slots.next(3);
		assertEquals(new Slots.Step(5, 10, 10_000, 0), first);
		assertEquals(new Slots.Step(9, 45, 120_000, 0), Slots.next(7));
		assertEquals(new Slots.Step(15, 115, 1_500_000, 0), Slots.next(13));
		assertEquals(new Slots.Step(21, 200, 12_000_000, 6), Slots.next(19));
		assertNull(Slots.next(21));
		assertEquals(9, Slots.steps().size());
		int slots = Slots.START;
		for (Slots.Step step : Slots.steps()) {
			assertEquals(slots + 2, step.slots());
			slots = step.slots();
		}
		assertEquals(Slots.MAX, slots);
	}

	@Test
	void tiersAndSlayerLevelGateAStep() {
		Slots.Step last = Slots.next(19);
		assertFalse(Slots.unlocked(last, 231, 5));
		assertFalse(Slots.unlocked(last, 199, 6));
		assertTrue(Slots.unlocked(last, 200, 6));
		assertTrue(Slots.unlocked(Slots.next(3), 10, 0));
		assertFalse(Slots.unlocked(Slots.next(3), 9, 6));
	}

	@Test
	void duplicatesOfOneRelicCountOnce() {
		assertEquals(Set.of("whetstone_charm", "oak_ward"), Relics.unique(List.of("whetstone_charm", "whetstone_charm", "oak_ward")));
		StatMap total = Relics.stats(List.of("whetstone_charm", "whetstone_charm", "oak_ward", "oak_ward", "oak_ward"));
		assertEquals(2, total.get(Stat.STRENGTH));
		assertEquals(4, total.get(Stat.HEALTH));
		assertEquals(0, Relics.stats(List.of("not_a_relic")).get(Stat.STRENGTH));
	}
}
