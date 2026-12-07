package com.civilcraft.items;

import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FARMING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.STRENGTH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.items.reforge.Reforge;
import com.civilcraft.items.reforge.Reforges;
import com.civilcraft.stats.StatMap;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReforgesTest {
	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	@BeforeEach
	void declare() {
		TestItems.reset();
		Reforges.registerStats();
		CustomItem.of("test_blade", "Test Blade", ItemKind.SWORD, Rarity.RARE).look(Look.of(Items.IRON_SWORD))
			.stats(DAMAGE, 100, STRENGTH, 10).upgraded("Ascended", StatMap.of(DAMAGE, 200, STRENGTH, 20)).register();
		CustomItem.of("test_pick", "Test Pick", ItemKind.PICKAXE, Rarity.COMMON).look(Look.of(Items.IRON_PICKAXE)).register();
		CustomItem.of("test_hoe", "Test Hoe", ItemKind.HOE, Rarity.LEGENDARY).look(Look.of(Items.IRON_HOE)).register();
		CustomItem.of("test_ore", "Test Ore", ItemKind.MATERIAL, Rarity.COMMON).look(Look.of(Items.COAL)).register();
	}

	private static ItemStack reforged(String item, String reforge) {
		ItemStack stack = TestItems.stack(item);
		ItemData.setReforge(stack, reforge);
		return stack;
	}

	@Test
	void tableHasTwentyNineReforgesWithTheCatalogsNames() {
		List<Reforge> all = Reforges.all();
		assertEquals(29, all.size());
		assertEquals(List.of("Keen", "Brutal", "Precise", "Savage", "Frenzied", "Balanced", "Hungering", "Echoing", "Arcane", "Channeled",
			"Overcharged", "Rapid", "Deadeye", "Heavy", "Farsight", "Barbed", "Sturdy", "Hearty", "Fierce", "Wise", "Nimble", "Lucky",
			"Thorned", "Ironhide", "Swift", "Rich", "Tireless", "Lured", "Salted"), all.stream().map(Reforge::name).toList());
		for (Reforge reforge : all) {
			assertTrue(reforge.id().equals(reforge.name().toLowerCase()), reforge.id());
			assertFalse(reforge.applies().isEmpty());
			assertTrue(!reforge.bonuses().isEmpty() || reforge.effect() != null, reforge.id() + " does nothing");
		}
	}

	@Test
	void feesFollowTheItemsRarity() {
		long[] expected = {250, 750, 2_500, 8_000, 25_000, 60_000, 150_000};
		for (Rarity rarity : Rarity.values()) {
			assertEquals(expected[rarity.ordinal()], Reforges.cost(rarity));
			assertEquals(expected[rarity.ordinal()], Reforges.fee(rarity, 0));
		}
		assertEquals(2_375, Reforges.fee(Rarity.RARE, 5));
		assertEquals(250, Reforges.fee(Rarity.COMMON, -10));
		assertEquals(25, Reforges.fee(Rarity.COMMON, 500));
	}

	@Test
	void statsMatchTheCatalogAtCommonAndLegendary() {
		Reforge keen = Reforges.find("keen");
		assertEquals(2, keen.bonus(Rarity.COMMON, ItemKind.SWORD).get(STRENGTH));
		assertEquals(2, keen.bonus(Rarity.COMMON, ItemKind.SWORD).get(CRIT_DAMAGE));
		assertEquals(12, keen.bonus(Rarity.LEGENDARY, ItemKind.SWORD).get(STRENGTH));
		assertEquals(26, keen.bonus(Rarity.SOVEREIGN, ItemKind.SWORD).get(CRIT_DAMAGE));
		Reforge sturdy = Reforges.find("sturdy");
		assertEquals(3, sturdy.bonus(Rarity.COMMON, ItemKind.HELMET).get(com.civilcraft.stats.Stat.HEALTH));
		assertEquals(18, sturdy.bonus(Rarity.LEGENDARY, ItemKind.HELMET).get(com.civilcraft.stats.Stat.HEALTH));
		assertEquals(12, sturdy.bonus(Rarity.LEGENDARY, ItemKind.HELMET).get(DEFENSE));
		assertEquals(0, Reforges.find("lucky").bonus(Rarity.COMMON, ItemKind.BOOTS).get(com.civilcraft.stats.Stat.MAGIC_FIND));
		assertEquals(3, Reforges.find("lucky").bonus(Rarity.LEGENDARY, ItemKind.BOOTS).get(com.civilcraft.stats.Stat.MAGIC_FIND));
	}

	@Test
	void uniqueEffectValuesFollowTheCatalog() {
		assertEquals(1.5, Reforges.find("hungering").effectValue(Rarity.UNCOMMON));
		assertEquals(25, Reforges.find("echoing").effectValue(Rarity.RARE));
		assertEquals(22, Reforges.find("farsight").effectValue(Rarity.SOVEREIGN));
		assertEquals("Kills heal 1.5% of your max HP", Reforges.find("hungering").effectText(Rarity.UNCOMMON));
	}

	@Test
	void richAddsTheFortuneOfTheToolsOwnSkill() {
		Reforge rich = Reforges.find("rich");
		assertEquals(3, rich.bonus(Rarity.COMMON, ItemKind.PICKAXE).get(MINING_FORTUNE));
		assertEquals(18, rich.bonus(Rarity.LEGENDARY, ItemKind.HOE).get(FARMING_FORTUNE));
		assertEquals(0, rich.bonus(Rarity.LEGENDARY, ItemKind.HOE).get(MINING_FORTUNE));
	}

	@Test
	void weightsAreFourForStatsAndOneForUniqueEffects() {
		assertEquals(4, Reforges.find("keen").weight());
		assertEquals(1, Reforges.find("hungering").weight());
		assertEquals(1, Reforges.find("thorned").weight());
	}

	@Test
	void rollNeverRepeatsTheCurrentReforgeAndRespectsWhatAppliesTo() {
		Random random = new Random(7);
		for (ItemKind kind : ItemKind.values()) {
			if (Reforge.Group.of(kind) == null) {
				assertNull(Reforges.roll(kind, null, random), kind.name());
				continue;
			}
			Set<String> seen = new HashSet<>();
			for (Reforge current : Reforges.pool(kind, null)) {
				for (int i = 0; i < 60; i++) {
					Reforge rolled = Reforges.roll(kind, current.id(), random);
					assertNotNull(rolled);
					assertNotEquals(current.id(), rolled.id());
					assertTrue(Reforges.applies(rolled, kind), rolled.id() + " on " + kind);
					assertTrue(rolled.rollable());
					seen.add(rolled.id());
				}
			}
			assertEquals(Reforges.pool(kind, null).size(), seen.size(), "every reforge of " + kind + " can be reached");
		}
	}

	@Test
	void swordsAndBowsDoNotGetArmorReforges() {
		assertTrue(Reforges.pool(ItemKind.SWORD, null).stream().noneMatch(r -> r.id().equals("sturdy")));
		assertTrue(Reforges.pool(ItemKind.HELMET, null).stream().noneMatch(r -> r.id().equals("keen")));
		assertTrue(Reforges.pool(ItemKind.FISHING_ROD, null).stream().anyMatch(r -> r.id().equals("lured")));
		assertTrue(Reforges.pool(ItemKind.MATERIAL, null).isEmpty());
	}

	@Test
	void effectsWithoutAHookAreNotRolled() {
		for (ItemKind kind : ItemKind.values()) {
			for (Reforge reforge : Reforges.pool(kind, null)) {
				assertTrue(reforge.effect() == null || reforge.effect().live(), reforge.id());
			}
		}
		assertFalse(Reforges.pool(ItemKind.STAFF, null).stream().anyMatch(r -> r.id().equals("channeled")));
	}

	@Test
	void reforgeAddsItsStatsToTheStack() {
		assertEquals(10, ItemStats.of(TestItems.stack("test_blade")).get(STRENGTH));
		ItemStack keen = reforged("test_blade", "keen");
		StatMap stats = ItemStats.of(keen);
		assertEquals(15, stats.get(STRENGTH));
		assertEquals(5, stats.get(CRIT_DAMAGE));
		assertEquals(5, ItemStats.bonus(keen).get(STRENGTH));
	}

	@Test
	void theUpgradedFormPicksTheNextRarityColumn() {
		ItemStack keen = reforged("test_blade", "keen");
		ItemData.setUpgraded(keen, true);
		assertEquals(20 + 8, ItemStats.of(keen).get(STRENGTH));
	}

	@Test
	void aReforgeOnTheWrongKindOfItemAddsNothing() {
		ItemStack stack = reforged("test_blade", "sturdy");
		assertEquals(10, ItemStats.of(stack).get(STRENGTH));
		assertEquals(0, ItemStats.of(stack).get(DEFENSE));
		assertEquals(0, ItemStats.of(reforged("test_ore", "keen")).get(STRENGTH));
	}

	@Test
	void unknownReforgeIdsAreIgnored() {
		assertNull(Reforges.of(reforged("test_blade", "gone")));
		assertEquals(10, ItemStats.of(reforged("test_blade", "gone")).get(STRENGTH));
	}

	@Test
	void tooltipShowsThePrefixTheBonusAndLiveEffects() {
		ItemStack keen = reforged("test_blade", "keen");
		assertTrue(Tooltips.name(keen).getString().startsWith("Keen Test Blade"));
		String text = String.join("\n", Tooltips.lines(keen, null).stream().map(c -> c.getString()).toList());
		assertTrue(text.contains("Strength: +15 (+5)"), text);

		ItemStack hungering = reforged("test_blade", "hungering");
		String effect = String.join("\n", Tooltips.lines(hungering, null).stream().map(c -> c.getString()).toList());
		assertTrue(effect.contains("Hungering: Kills heal 2% of your max HP"), effect);
	}

	@Test
	void reforgeableItemsAreTheCombatAndToolKinds() {
		assertTrue(Reforges.reforgeable(TestItems.stack("test_blade")));
		assertTrue(Reforges.reforgeable(TestItems.stack("test_pick")));
		assertFalse(Reforges.reforgeable(TestItems.stack("test_ore")));
		assertFalse(Reforges.reforgeable(new ItemStack(Items.DIAMOND_SWORD)));
	}
}
