package com.civilcraft.items;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.ability.signature.Beams;
import com.civilcraft.items.content.ItemContent;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import java.util.List;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** World boss, incursion, signature and chase gear checked against the catalogue rows. */
class ShowpieceGearTest {
	private static final List<String> BOSS = List.of("colossus_helmet", "colossus_chestplate", "colossus_leggings", "colossus_boots", "galeshear_bow", "cinderwake_greatsword");
	private static final List<String> SIGNATURE = List.of("harveys_stick", "the_gavel", "hermes_shoes", "venomous_dagger", "voidwalkers_crown", "ender_phase_helmet",
		"hpebm_mk1", "hpebm_mk2", "hpebm_mk3", "hpebm_mk4", "hpebm_mk5");
	private static final List<String> CHASE = List.of("cinderscale_helmet", "cinderscale_chestplate", "cinderscale_leggings", "cinderscale_boots",
		"stormwing_helmet", "stormwing_chestplate", "stormwing_leggings", "stormwing_boots", "sovereign_edge", "abyssal_longbow", "ultra_overclocked_hpebm");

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

	private static StatMap total(String setId, boolean upgraded) {
		StatMap sum = new StatMap();
		for (CustomItem piece : Sets.find(setId).pieces()) {
			sum.addAll(piece.stats(upgraded));
		}
		return sum;
	}

	private static void assertStats(StatMap expected, StatMap actual, String what) {
		for (Stat stat : Stat.values()) {
			assertEquals(expected.get(stat), actual.get(stat), 1e-9, what + " " + stat);
		}
	}

	@Test
	void everyIdIsRegisteredWithARecipeAndGate() {
		assertEquals(6 + 11 + 11, BOSS.size() + SIGNATURE.size() + CHASE.size());
		for (String id : List.of("riftbinder_staff")) {
			assertTrue(CustomItems.exists(id), id);
		}
		for (String id : java.util.stream.Stream.of(BOSS, SIGNATURE, CHASE, List.of("riftbinder_staff")).flatMap(List::stream).toList()) {
			assertTrue(CustomItems.exists(id), id);
			List<Recipe> recipes = Recipes.byResult(id);
			assertFalse(recipes.isEmpty(), id + " has no recipe");
			for (Recipe recipe : recipes) {
				assertFalse(recipe.gates().isEmpty(), id + " is not gated");
				for (Recipe.Ingredient ingredient : recipe.ingredients()) {
					assertTrue(CustomItems.exists(ingredient.id()), id + " needs unknown " + ingredient.id());
				}
			}
		}
	}

	@Test
	void colossusSetTotalsMatchTheCatalogue() {
		assertStats(StatMap.of(HEALTH, 560, DEFENSE, 400, STRENGTH, 30, CRIT_DAMAGE, 20), total("colossus", false), "colossus");
		assertEquals(Station.GRID, Recipes.byResult("colossus_helmet").get(0).station());
		assertEquals(Rarity.LEGENDARY, CustomItems.get("colossus_boots").rarity());
	}

	@Test
	void dragonSetsHaveDormantAndAwakenedTotals() {
		assertStats(StatMap.of(HEALTH, 700, DEFENSE, 430, STRENGTH, 140, CRIT_CHANCE, 25, CRIT_DAMAGE, 140), total("cinderscale", false), "cinderscale dormant");
		assertStats(StatMap.of(HEALTH, 1_100, DEFENSE, 600, STRENGTH, 220, CRIT_CHANCE, 30, CRIT_DAMAGE, 210), total("cinderscale", true), "cinderscale awakened");
		assertStats(StatMap.of(HEALTH, 680, DEFENSE, 420, INTELLIGENCE, 450, ABILITY_DAMAGE, 20, SPEED, 30), total("stormwing", false), "stormwing dormant");
		assertStats(StatMap.of(HEALTH, 1_050, DEFENSE, 600, INTELLIGENCE, 680, ABILITY_DAMAGE, 30, SPEED, 40), total("stormwing", true), "stormwing awakened");
		for (String set : List.of("cinderscale", "stormwing")) {
			for (CustomItem piece : Sets.find(set).pieces()) {
				assertEquals(Rarity.MYTHIC, piece.rarity(), piece.id());
				assertEquals(Rarity.SOVEREIGN, piece.rarity(true), piece.id());
				assertEquals("Awakened " + piece.name(), piece.name(true));
				assertEquals(new Recipe.Gate("slayer", "warden:5"), Recipes.byBase(piece.id()).get(0).gates().get(0));
				assertEquals(Station.ALTAR, Recipes.byResult(piece.id()).stream().filter(r -> !r.isUpgrade()).findFirst().orElseThrow().station());
			}
			assertNotNull(Sets.find(set).bonuses().get(0).upgraded());
		}
	}

	@Test
	void weaponStatsAndAbilitiesMatchTheCatalogue() {
		CustomItem edge = CustomItems.get("sovereign_edge");
		assertEquals(700, edge.stats().get(DAMAGE));
		assertEquals(280, edge.stats().get(STRENGTH));
		assertEquals(150, edge.abilities().get(0).mana());
		assertEquals(20, edge.abilities().get(0).cooldownSeconds());
		CustomItem abyssal = CustomItems.get("abyssal_longbow");
		assertEquals(Trigger.SNEAK_RIGHT_CLICK, abyssal.abilities().get(1).trigger());
		assertEquals(140, abyssal.abilities().get(1).mana());
		CustomItem ultra = CustomItems.get("ultra_overclocked_hpebm");
		assertEquals(300, ultra.abilities().get(1).mana());
		assertEquals(45, ultra.abilities().get(1).cooldownSeconds());
		assertEquals(Rarity.SOVEREIGN, ultra.rarity());
		assertTrue(ultra.isChannelled());
		assertEquals(80, CustomItems.get("harveys_stick").abilities().get(0).mana());
		assertEquals(70, CustomItems.get("the_gavel").abilities().get(1).mana());
		assertEquals(8, CustomItems.get("the_gavel").abilities().get(1).cooldownSeconds());
		assertEquals(15, CustomItems.get("venomous_dagger").abilities().get(1).cooldownSeconds());
		assertEquals(100, CustomItems.get("cinderwake_greatsword").abilities().get(0).mana());
		assertEquals(45, CustomItems.get("riftbinder_staff").abilities().get(0).mana());
	}

	@Test
	void hermesAndPhaseHelmetStatsMatchTheBoardShares() {
		assertEquals(70, CustomItems.get("hermes_shoes").stats().get(HEALTH));
		assertEquals(40, CustomItems.get("hermes_shoes").stats().get(SPEED));
		assertEquals(105, CustomItems.get("ender_phase_helmet").stats().get(HEALTH));
		assertEquals(73, CustomItems.get("ender_phase_helmet").stats().get(DEFENSE));
		assertEquals(100, CustomItems.get("voidwalkers_crown").stats().get(INTELLIGENCE));
	}

	@Test
	void hpebmLineUpgradesFromTheMarkBeforeAtTheAltar() {
		for (int mk = 2; mk <= 5; mk++) {
			Recipe recipe = Recipes.byResult("hpebm_mk" + mk).get(0);
			assertEquals(Station.ALTAR, recipe.station());
			String previous = "hpebm_mk" + (mk - 1);
			assertTrue(recipe.ingredients().stream().anyMatch(i -> i.id().equals(previous)), "mk" + mk);
		}
		assertEquals(Station.GRID, Recipes.byResult("hpebm_mk1").get(0).station());
		assertTrue(Recipes.byResult("ultra_overclocked_hpebm").get(0).ingredients().stream().anyMatch(i -> i.id().equals("hpebm_mk5")));
		assertEquals(Rarity.MYTHIC, CustomItems.get("hpebm_mk5").rarity());
		assertEquals(480, CustomItems.get("hpebm_mk5").stats().get(INTELLIGENCE));
	}

	@Test
	void beamWeaponsNeverUseSpyglassAndHaveLongRange() {
		for (String id : List.of("hpebm_mk1", "hpebm_mk2", "hpebm_mk3", "hpebm_mk4", "hpebm_mk5", "ultra_overclocked_hpebm", "core_lance", "spindle_rail")) {
			assertFalse(CustomItems.get(id).look().base() == Items.SPYGLASS, id + " must never use spyglass base");
		}
		assertEquals(64, Beams.SPECS.get("hpebm_mk1").range());
		assertEquals(80, Beams.SPECS.get("hpebm_mk2").range());
		assertEquals(100, Beams.SPECS.get("hpebm_mk3").range());
		assertEquals(128, Beams.SPECS.get("hpebm_mk4").range());
		assertEquals(160, Beams.SPECS.get("hpebm_mk5").range());
		assertEquals(200, Beams.SPECS.get("ultra_overclocked_hpebm").range());
		assertEquals(140, Beams.SPECS.get("core_lance").range());
	}
}
