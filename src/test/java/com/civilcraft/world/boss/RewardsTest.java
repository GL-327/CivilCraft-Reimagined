package com.civilcraft.world.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.skills.XpTable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** HP scaling, participation tiers and the loot rolls, held against the catalog's tables. */
class RewardsTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static UUID player(int n) {
		return new UUID(0, n);
	}

	@Test
	void hpGrowsByOneHundredThousandPerExtraParticipant() {
		assertEquals(150_000, Rewards.hp(1));
		assertEquals(250_000, Rewards.hp(2));
		assertEquals(850_000, Rewards.hp(8));
		assertEquals(150_000, Rewards.hp(0));
	}

	@Test
	void hpStopsGrowingAtFifteenFighters() {
		assertEquals(1_550_000, WorldBossFight.hpFor(15));
		assertEquals(1_550_000, WorldBossFight.hpFor(40));
		assertEquals(150_000, WorldBossFight.hpFor(1));
	}

	@Test
	void everyBossStartsAtTheBaseHpAndScalesFromIt() {
		for (var type : List.of(StoneColossus.TYPE, GaleTyrant.TYPE, AshenWyrm.TYPE, Benchmark.TYPE, Highwater.TYPE, SecondSun.TYPE)) {
			assertEquals(150_000, type.profile().maxHp(), type.id());
		}
	}

	@Test
	void theTopThreeAreTierOneWhateverTheirShare() {
		Map<UUID, Double> shares = new HashMap<>();
		shares.put(player(1), 0.07);
		shares.put(player(2), 0.05);
		shares.put(player(3), 0.045);
		shares.put(player(4), 0.044);
		Map<UUID, Integer> tiers = Rewards.tiers(shares, Map.of());
		assertEquals(1, tiers.get(player(1)));
		assertEquals(1, tiers.get(player(2)));
		assertEquals(1, tiers.get(player(3)));
		assertEquals(2, tiers.get(player(4)));
	}

	@Test
	void twelvePercentIsTierOneEvenOutsideTheTopThree() {
		Map<UUID, Double> shares = new HashMap<>();
		for (int i = 1; i <= 8; i++) {
			shares.put(player(i), 0.125);
		}
		Map<UUID, Integer> tiers = Rewards.tiers(shares, Map.of());
		assertEquals(8, tiers.size());
		assertTrue(tiers.values().stream().allMatch(tier -> tier == 1));
	}

	@Test
	void thresholdsForTierTwoAndThreeAreFourPercentAndHalfAPercent() {
		assertEquals(2, Rewards.tier(0.04, 0, false));
		assertEquals(3, Rewards.tier(0.0399, 0, false));
		assertEquals(3, Rewards.tier(0.005, 0, false));
		assertEquals(0, Rewards.tier(0.0049, 0, false));
		assertEquals(1, Rewards.tier(0.12, 0, false));
		assertEquals(2, Rewards.tier(0.1199, 0, false));
	}

	@Test
	void aMechanicActionIsWorthTwoPercentAndAlwaysEarnsTierThree() {
		assertEquals(0.02, Rewards.adjusted(0, 1), 1e-9);
		assertEquals(0.30, Rewards.adjusted(0.26, 2), 1e-9);
		Map<UUID, Double> shares = new HashMap<>();
		for (int i = 1; i <= 5; i++) {
			shares.put(player(i), 0.2);
		}
		Map<UUID, Integer> tiers = Rewards.tiers(shares, Map.of(player(9), 1));
		// A player who dealt nothing but closed a vent is still rewarded, as tier three.
		assertEquals(3, tiers.get(player(9)));
		// Three actions lift a 2% fighter from tier three to tier two (0.02 + 0.06 = 8%).
		Map<UUID, Double> small = new HashMap<>(shares);
		small.put(player(6), 0.02);
		assertEquals(3, Rewards.tiers(small, Map.of()).get(player(6)));
		assertEquals(2, Rewards.tiers(small, Map.of(player(6), 3)).get(player(6)));
	}

	@Test
	void creditCanPushSomeoneIntoTheTopThree() {
		Map<UUID, Double> shares = new HashMap<>();
		shares.put(player(1), 0.3);
		shares.put(player(2), 0.25);
		shares.put(player(3), 0.2);
		shares.put(player(4), 0.1);
		Map<UUID, Integer> tiers = Rewards.tiers(shares, Map.of(player(4), 5));
		assertEquals(1, tiers.get(player(4)));
		assertEquals(1, tiers.get(player(3)));
	}

	@Test
	void someoneWhoDidNothingGetsNothing() {
		Map<UUID, Double> shares = new HashMap<>();
		shares.put(player(1), 0.0);
		shares.put(player(2), 0.001);
		Map<UUID, Integer> tiers = Rewards.tiers(shares, Map.of());
		assertNull(tiers.get(player(1)));
		assertEquals(1, tiers.get(player(2)));
	}

	@Test
	void combatXpPerTierIsFifteenThousandTimesTheCatalogFactor() {
		assertEquals(15_000, XpTable.worldBoss(1), 1e-6);
		assertEquals(10_500, XpTable.worldBoss(2), 1e-6);
		assertEquals(6_000, XpTable.worldBoss(3), 1e-6);
	}

	@Test
	void colossusTableMatchesTheCatalog() {
		Rewards.Table table = StoneColossus.TABLE;
		assertEquals("colossus_heartrock", table.trophy());
		assertEquals(List.of(3, 2, 1), List.of(table.trophies()[0], table.trophies()[1], table.trophies()[2]));
		assertEquals(List.of(40_000L, 25_000L, 10_000L), List.of(table.coins()[0], table.coins()[1], table.coins()[2]));
		assertEquals(new Rewards.Rare("pet_pebble_golem", 0.03, 0.01), table.rares().get(0));
		assertEquals(new Rewards.Rare("enchant_book:giants_bane:5", 0.05, 0), table.rares().get(1));
	}

	@Test
	void tyrantTableMatchesTheCatalog() {
		Rewards.Table table = GaleTyrant.TABLE;
		assertEquals("gale_eye", table.trophy());
		assertEquals(List.of(3, 2, 1), List.of(table.trophies()[0], table.trophies()[1], table.trophies()[2]));
		assertEquals(List.of(40_000L, 25_000L, 10_000L), List.of(table.coins()[0], table.coins()[1], table.coins()[2]));
		assertEquals(List.of(
			new Rewards.Rare("enchant_book:thunderclap:3", 0.10, 0),
			new Rewards.Rare("enchant_book:thunderclap:4", 0.03, 0),
			new Rewards.Rare("enchant_book:second_wind:3", 0.08, 0)), table.rares());
	}

	@Test
	void wyrmTableMatchesTheCatalog() {
		Rewards.Table table = AshenWyrm.TABLE;
		assertEquals("wyrm_cinder_heart", table.trophy());
		assertEquals(List.of(2, 1, 1), List.of(table.trophies()[0], table.trophies()[1], table.trophies()[2]));
		assertEquals(List.of(1.0, 1.0, 0.4), List.of(table.trophyChance()[0], table.trophyChance()[1], table.trophyChance()[2]));
		assertEquals(List.of(120_000L, 70_000L, 30_000L), List.of(table.coins()[0], table.coins()[1], table.coins()[2]));
		assertEquals(List.of(
			new Rewards.Rare("pet_cinder_drakeling", 0.015, 0),
			new Rewards.Rare("enchant_book:ember_edge:4", 0.08, 0),
			new Rewards.Rare("enchant_book:ember_edge:5", 0.02, 0)), table.rares());
	}

	@Test
	void benchmarkTableMatchesTheCatalog() {
		Rewards.Table table = Benchmark.TABLE;
		assertEquals("datum_pin", table.trophy());
		assertEquals(List.of(3, 2, 1), List.of(table.trophies()[0], table.trophies()[1], table.trophies()[2]));
		assertEquals(List.of(40_000L, 25_000L, 10_000L), List.of(table.coins()[0], table.coins()[1], table.coins()[2]));
		assertEquals(List.of(
			new Rewards.Rare("theodolite", 0.06, 0),
			new Rewards.Rare("gunters_chain", 0.04, 0),
			new Rewards.Rare("chainman_helmet", 0.05, 0)), table.rares());
	}

	@Test
	void highwaterTableMatchesTheCatalog() {
		Rewards.Table table = Highwater.TABLE;
		assertEquals("tide_glass", table.trophy());
		assertEquals(List.of(3, 2, 1), List.of(table.trophies()[0], table.trophies()[1], table.trophies()[2]));
		assertEquals(List.of(40_000L, 25_000L, 10_000L), List.of(table.coins()[0], table.coins()[1], table.coins()[2]));
		assertEquals(List.of(
			new Rewards.Rare("tide_table", 0.06, 0),
			new Rewards.Rare("breaker_cutlass", 0.04, 0),
			new Rewards.Rare("slackwater_chestplate", 0.05, 0)), table.rares());
	}

	@Test
	void secondSunTableMatchesTheCatalog() {
		Rewards.Table table = SecondSun.TABLE;
		assertEquals("noon_brass", table.trophy());
		assertEquals(List.of(3, 2, 1), List.of(table.trophies()[0], table.trophies()[1], table.trophies()[2]));
		assertEquals(List.of(40_000L, 25_000L, 10_000L), List.of(table.coins()[0], table.coins()[1], table.coins()[2]));
		assertEquals(List.of(
			new Rewards.Rare("second_shadow_charm", 0.06, 0),
			new Rewards.Rare("hour_hand", 0.04, 0),
			new Rewards.Rare("gnomon_helmet", 0.05, 0)), table.rares());
	}

	@Test
	void aRollThatMissesEverythingKeepsOnlyTheGuaranteedTrophies() {
		Rewards.Outcome outcome = Rewards.roll(StoneColossus.TABLE, 1, 0, 0, () -> 0.99);
		assertEquals(Map.of("colossus_heartrock", 3), outcome.items());
		assertEquals(40_000, outcome.coins());
		Rewards.Outcome third = Rewards.roll(StoneColossus.TABLE, 3, 0, 0, () -> 0.99);
		assertEquals(Map.of("colossus_heartrock", 1), third.items());
		assertEquals(10_000, third.coins());
	}

	@Test
	void aRollThatHitsEverythingAddsTheBonusTrophyAndEveryRare() {
		Rewards.Outcome outcome = Rewards.roll(StoneColossus.TABLE, 1, 0, 0, () -> 0.0);
		assertEquals(4, outcome.items().get("colossus_heartrock"));
		assertEquals(1, outcome.items().get("pet_pebble_golem"));
		assertEquals(1, outcome.items().get("enchant_book:giants_bane:5"));
	}

	@Test
	void tierTwoRollsOnlyTheGolemPet() {
		Rewards.Outcome outcome = Rewards.roll(StoneColossus.TABLE, 2, 0, 0, () -> 0.0);
		assertEquals(3, outcome.items().get("colossus_heartrock"));
		assertEquals(1, outcome.items().get("pet_pebble_golem"));
		assertFalse(outcome.items().containsKey("enchant_book:giants_bane:5"));
		Rewards.Outcome low = Rewards.roll(StoneColossus.TABLE, 3, 0, 0, () -> 0.0);
		assertFalse(low.items().containsKey("pet_pebble_golem"));
	}

	@Test
	void theWyrmsTierThreeCoreIsOnlyFortyPercent() {
		assertEquals(Map.of(), Rewards.roll(AshenWyrm.TABLE, 3, 0, 0, () -> 0.5).items());
		assertEquals(Map.of("wyrm_cinder_heart", 1), Rewards.roll(AshenWyrm.TABLE, 3, 0, 0, () -> 0.3).items());
	}

	@Test
	void magicFindScalesTheTrophyBonusAndRareChances() {
		// 25% base trophy bonus becomes 50% at 100 Magic Find: a roll of 0.4 misses without it and hits with it.
		assertEquals(3, Rewards.roll(StoneColossus.TABLE, 1, 0, 0, () -> 0.4).items().get("colossus_heartrock"));
		assertEquals(4, Rewards.roll(StoneColossus.TABLE, 1, 100, 0, () -> 0.4).items().get("colossus_heartrock"));
		// Giant's Bane 5%: a roll of 0.08 misses at 0 MF, hits at 100 MF (10%).
		assertFalse(Rewards.roll(StoneColossus.TABLE, 1, 0, 0, () -> 0.08).items().containsKey("enchant_book:giants_bane:5"));
		assertTrue(Rewards.roll(StoneColossus.TABLE, 1, 100, 0, () -> 0.08).items().containsKey("enchant_book:giants_bane:5"));
	}

	@Test
	void anOmenRavenRaisesTheRareChancesToo() {
		assertFalse(Rewards.roll(GaleTyrant.TABLE, 1, 0, 0, () -> 0.105).items().containsKey("enchant_book:thunderclap:3"));
		assertTrue(Rewards.roll(GaleTyrant.TABLE, 1, 0, 10, () -> 0.105).items().containsKey("enchant_book:thunderclap:3"));
	}

	@Test
	void chancesNeverExceedCertainty() {
		Rewards.Outcome outcome = Rewards.roll(GaleTyrant.TABLE, 1, 5_000, 500, () -> 0.999);
		assertEquals(4, outcome.items().get("gale_eye"));
		assertEquals(1, outcome.items().get("enchant_book:thunderclap:3"));
	}
}
