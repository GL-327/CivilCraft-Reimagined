package com.civilcraft.items;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FEROCITY;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.HEALTH_REGEN;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.content.ItemContent;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The starter combat gear and the seven slayer families, checked against the catalogue rows. */
class SlayerGearTest {
	private record Expected(String set, Rarity rarity, Rarity ascended, Object[] base, Object[] ascendedStats) {
	}

	private static final List<Expected> SETS = List.of(
		new Expected("gravecaller", Rarity.RARE, Rarity.EPIC,
			new Object[] {HEALTH, 330, DEFENSE, 215, STRENGTH, 20, CRIT_DAMAGE, 20, HEALTH_REGEN, 10},
			new Object[] {HEALTH, 570, DEFENSE, 365, STRENGTH, 35, CRIT_DAMAGE, 35, HEALTH_REGEN, 20}),
		new Expected("broodsilk", Rarity.RARE, Rarity.EPIC,
			new Object[] {HEALTH, 220, DEFENSE, 150, STRENGTH, 30, CRIT_CHANCE, 20, CRIT_DAMAGE, 60, SPEED, 10},
			new Object[] {HEALTH, 400, DEFENSE, 270, STRENGTH, 55, CRIT_CHANCE, 25, CRIT_DAMAGE, 105, SPEED, 15}),
		new Expected("ossuary", Rarity.RARE, Rarity.EPIC,
			new Object[] {HEALTH, 250, DEFENSE, 175, STRENGTH, 40, CRIT_CHANCE, 10, CRIT_DAMAGE, 50},
			new Object[] {HEALTH, 430, DEFENSE, 300, STRENGTH, 70, CRIT_CHANCE, 15, CRIT_DAMAGE, 85}),
		new Expected("bogmantle", Rarity.RARE, Rarity.EPIC,
			new Object[] {HEALTH, 250, DEFENSE, 170, INTELLIGENCE, 200, ABILITY_DAMAGE, 5},
			new Object[] {HEALTH, 430, DEFENSE, 290, INTELLIGENCE, 330, ABILITY_DAMAGE, 10}),
		new Expected("nullweave", Rarity.EPIC, Rarity.LEGENDARY,
			new Object[] {HEALTH, 420, DEFENSE, 290, STRENGTH, 60, CRIT_CHANCE, 20, CRIT_DAMAGE, 100, SPEED, 10},
			new Object[] {HEALTH, 720, DEFENSE, 440, STRENGTH, 100, CRIT_CHANCE, 25, CRIT_DAMAGE, 140, SPEED, 15}),
		new Expected("warplate", Rarity.EPIC, Rarity.LEGENDARY,
			new Object[] {HEALTH, 450, DEFENSE, 310, STRENGTH, 70, CRIT_CHANCE, 5, CRIT_DAMAGE, 50, FEROCITY, 15},
			new Object[] {HEALTH, 760, DEFENSE, 470, STRENGTH, 110, CRIT_CHANCE, 10, CRIT_DAMAGE, 80, FEROCITY, 25}),
		new Expected("echoplate", Rarity.LEGENDARY, Rarity.MYTHIC,
			new Object[] {HEALTH, 900, DEFENSE, 560, STRENGTH, 70, CRIT_CHANCE, 10, CRIT_DAMAGE, 60},
			new Object[] {HEALTH, 1_040, DEFENSE, 640, STRENGTH, 85, CRIT_CHANCE, 12, CRIT_DAMAGE, 70}));

	private static final List<String> WEAPONS = List.of("grave_cleaver", "brood_fang", "marshal_longbow", "mire_scepter", "rift_katana", "warlord_halberd", "deepsworn_glaive");
	private static final List<String> STARTER = List.of("wildstalker_helmet", "wildstalker_chestplate", "wildstalker_leggings", "wildstalker_boots",
		"ironbark_helmet", "ironbark_chestplate", "ironbark_leggings", "ironbark_boots", "feral_blade", "ashwood_bow");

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

	private static StatMap total(String setId, boolean ascended) {
		StatMap sum = new StatMap();
		for (CustomItem piece : Sets.find(setId).pieces()) {
			sum.addAll(piece.stats(ascended));
		}
		return sum;
	}

	private static void assertStats(StatMap expected, StatMap actual, String what) {
		for (Stat stat : Stat.values()) {
			assertEquals(expected.get(stat), actual.get(stat), 1e-9, what + " " + stat);
		}
	}

	@Test
	void everyStarterAndSlayerIdIsRegistered() {
		List<String> ids = Stream.of(STARTER.stream(), WEAPONS.stream(),
			SETS.stream().flatMap(set -> Sets.find(set.set()).pieces().stream().map(CustomItem::id))).flatMap(s -> s).toList();
		assertEquals(10 + 7 + 28, ids.size());
		for (String id : ids) {
			assertTrue(CustomItems.exists(id), id);
		}
		assertEquals(28, SETS.stream().mapToInt(set -> Sets.find(set.set()).pieces().size()).sum());
	}

	@Test
	void slayerSetTotalsMatchTheCatalogue() {
		for (Expected set : SETS) {
			assertStats(StatMap.of(set.base()), total(set.set(), false), set.set() + " base");
			assertStats(StatMap.of(set.ascendedStats()), total(set.set(), true), set.set() + " ascended");
			for (CustomItem piece : Sets.find(set.set()).pieces()) {
				assertEquals(set.rarity(), piece.rarity(), piece.id());
				assertEquals(set.ascended(), piece.rarity(true), piece.id());
				assertTrue(piece.hasUpgrade(), piece.id());
				assertEquals("Ascended " + piece.name(), piece.name(true));
			}
			assertEquals(1, Sets.find(set.set()).bonuses().size());
			assertNotNull(Sets.find(set.set()).bonuses().get(0).upgraded());
		}
	}

	@Test
	void starterSetTotalsMatchTheCatalogue() {
		assertStats(StatMap.of(HEALTH, 150, DEFENSE, 100, STRENGTH, 15, CRIT_CHANCE, 5, CRIT_DAMAGE, 15), total("wildstalker", false), "wildstalker");
		assertStats(StatMap.of(HEALTH, 180, DEFENSE, 130), total("ironbark", false), "ironbark");
		assertEquals(Rarity.UNCOMMON, CustomItems.get("ironbark_boots").rarity());
		assertEquals(StatMap.of(Stat.DAMAGE, 75).get(Stat.DAMAGE), CustomItems.get("feral_blade").stats().get(Stat.DAMAGE));
		assertEquals(70, CustomItems.get("ashwood_bow").stats().get(Stat.DAMAGE));
	}

	@Test
	void weaponsHaveTheirAscendedRowAndAbilities() {
		CustomItem lunge = CustomItems.get("brood_fang");
		assertEquals(115, lunge.stats().get(Stat.DAMAGE));
		assertEquals(210, lunge.stats(true).get(Stat.DAMAGE));
		assertEquals(30, lunge.stats(true).get(Stat.ATTACK_SPEED));
		assertEquals(30, lunge.abilities().get(0).mana());
		assertEquals(4, lunge.abilities().get(0).cooldownSeconds());

		assertEquals(50, CustomItems.get("mire_scepter").abilities().get(0).mana());
		assertEquals(80, CustomItems.get("mire_scepter").abilities(true).get(0).mana());
		assertEquals(60, CustomItems.get("rift_katana").abilities().get(0).mana());
		assertEquals(80, CustomItems.get("rift_katana").abilities(true).get(1).mana());
		assertEquals(70, CustomItems.get("warlord_halberd").abilities().get(0).mana());
		assertEquals(8, CustomItems.get("warlord_halberd").abilities().get(0).cooldownSeconds());
		assertEquals(90, CustomItems.get("deepsworn_glaive").abilities().get(0).mana());
		assertEquals(6, CustomItems.get("deepsworn_glaive").abilities().get(0).cooldownSeconds());
		List<Ability> bow = CustomItems.get("marshal_longbow").abilities(true);
		assertEquals(Trigger.SNEAK_RIGHT_CLICK, bow.get(1).trigger());
		assertEquals(80, bow.get(1).mana());
		assertEquals(25, bow.get(1).cooldownSeconds());
		assertEquals(Rarity.MYTHIC, CustomItems.get("deepsworn_glaive").rarity(true));
	}

	@Test
	void everyRecipeIsUnlockedByTheRightLevelAndIngredientsExist() {
		for (String id : Stream.concat(STARTER.stream(), Stream.concat(WEAPONS.stream(),
			SETS.stream().flatMap(set -> Sets.find(set.set()).pieces().stream().map(CustomItem::id)))).toList()) {
			List<Recipe> recipes = Recipes.byResult(id);
			assertTrue(!recipes.isEmpty(), id + " has no recipe");
			for (Recipe recipe : recipes) {
				assertTrue(!recipe.gates().isEmpty(), id + " is not gated");
				for (Recipe.Ingredient ingredient : recipe.ingredients()) {
					assertTrue(CustomItems.exists(ingredient.id()), id + " needs unknown " + ingredient.id());
				}
			}
		}
		Recipe weaponCraft = Recipes.byResult("grave_cleaver").stream().filter(r -> !r.isUpgrade()).findFirst().orElseThrow();
		assertEquals(new Recipe.Gate("slayer", "zombie:1"), weaponCraft.gates().get(0));
		assertEquals(new Recipe.Gate("slayer", "zombie:4"), Recipes.byBase("grave_cleaver").get(0).gates().get(0));
		assertEquals(new Recipe.Gate("slayer", "warden:2"), Recipes.byResult("echoplate_helmet").stream().filter(r -> !r.isUpgrade()).findFirst().orElseThrow().gates().get(0));
		assertEquals(new Recipe.Gate("slayer", "warden:5"), Recipes.byBase("echoplate_helmet").get(0).gates().get(0));
		assertEquals(Station.ALTAR, Recipes.byBase("rift_katana").get(0).station());
		// x96 is spread over the chestplate's shape; however it is laid out it still costs 96.
		assertEquals(96, Recipes.byResult("wildstalker_chestplate").get(0).ingredients().stream().filter(i -> i.id().equals("feral_essence")).mapToInt(Recipe.Ingredient::count).sum());
	}
}
