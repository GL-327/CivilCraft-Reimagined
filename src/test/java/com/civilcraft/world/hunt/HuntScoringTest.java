package com.civilcraft.world.hunt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Hunt points, the weekly ranking, placement rewards and the clue ladder. */
class HuntScoringTest {
	private static UUID player(int n) {
		return new UUID(0, n);
	}

	@Test
	void ringMultipliersAreOneOnePointFiveTwoAndThree() {
		assertEquals(1, HuntScoring.ringMultiplier(1));
		assertEquals(1.5, HuntScoring.ringMultiplier(2));
		assertEquals(2, HuntScoring.ringMultiplier(3));
		assertEquals(3, HuntScoring.ringMultiplier(4));
		assertEquals(0, HuntScoring.ringMultiplier(0));
		assertEquals(0, HuntScoring.ringMultiplier(9));
	}

	@Test
	void aTieredMobIsWorthItsTierTimesTheRing() {
		assertEquals(1, HuntScoring.tieredKill(1, 1));
		assertEquals(7 * 2, HuntScoring.tieredKill(7, 3));
		assertEquals(10 * 3, HuntScoring.tieredKill(10, 4));
		assertEquals(4 * 1.5, HuntScoring.tieredKill(4, 2));
		assertEquals(0, HuntScoring.tieredKill(5, 0));
	}

	@Test
	void nemesisAndRiftGuardianPointsScaleWithRankAndTier() {
		assertEquals(300, HuntScoring.nemesis(1));
		assertEquals(900, HuntScoring.nemesis(3));
		assertEquals(100, HuntScoring.riftGuardian(1));
		assertEquals(400, HuntScoring.riftGuardian(4));
	}

	@Test
	void theQuarryAreWorthWhatTheCatalogLists() {
		assertEquals(200, Quarry.THUNDERHOOF.points());
		assertEquals(400, Quarry.BRAMBLEMAW.points());
		assertEquals(700, Quarry.GLOOMSTAG.points());
		assertEquals(1_000, Quarry.ASHBACK_BOAR.points());
		assertEquals(800, Quarry.SKYREAVER.points());
	}

	@Test
	void sharedKillsSplitByDamageShare() {
		Map<UUID, Double> shares = new LinkedHashMap<>();
		shares.put(player(1), 0.6);
		shares.put(player(2), 0.3);
		shares.put(player(3), 0.1);
		Map<UUID, Double> cuts = HuntScoring.split(1_000, shares);
		assertEquals(600, cuts.get(player(1)), 1e-9);
		assertEquals(300, cuts.get(player(2)), 1e-9);
		assertEquals(100, cuts.get(player(3)), 1e-9);
		assertEquals(1_000, cuts.values().stream().mapToDouble(Double::doubleValue).sum(), 1e-9);
	}

	@Test
	void theHuntersBandAddsFivePercent() {
		assertEquals(210, HuntScoring.withRelic(200, 5), 1e-9);
		assertEquals(200, HuntScoring.withRelic(200, 0), 1e-9);
	}

	@Test
	void theLeaderboardIsMostPointsFirstWithStableTies() {
		Map<UUID, Double> points = new HashMap<>();
		points.put(player(3), 500.0);
		points.put(player(1), 900.0);
		points.put(player(2), 500.0);
		points.put(player(4), 10.0);
		List<HuntScoring.Place> places = HuntScoring.ranking(points);
		assertEquals(List.of(player(1), player(2), player(3), player(4)), places.stream().map(HuntScoring.Place::player).toList());
		assertEquals(List.of(1, 2, 3, 4), places.stream().map(HuntScoring.Place::rank).toList());
		assertEquals(places, HuntScoring.ranking(points));
	}

	@Test
	void placementTokensFollowTheCatalogTable() {
		int[] expected = {12, 10, 8, 6, 6, 4, 4, 4, 4, 4};
		for (int rank = 1; rank <= 10; rank++) {
			assertEquals(expected[rank - 1], HuntScoring.tokens(rank, 5_000), "rank " + rank);
		}
		assertEquals(2, HuntScoring.tokens(11, 100));
		assertEquals(2, HuntScoring.tokens(40, 5_000));
	}

	@Test
	void placementCoinsFollowTheCatalogTable() {
		assertEquals(100_000, HuntScoring.coins(1, 5_000));
		assertEquals(60_000, HuntScoring.coins(2, 5_000));
		assertEquals(40_000, HuntScoring.coins(3, 5_000));
		for (int rank = 4; rank <= 10; rank++) {
			assertEquals(15_000, HuntScoring.coins(rank, 5_000), "rank " + rank);
		}
		assertEquals(0, HuntScoring.coins(11, 5_000));
	}

	@Test
	void nothingIsPaidBelowOneHundredPoints() {
		assertEquals(0, HuntScoring.tokens(1, 99));
		assertEquals(0, HuntScoring.coins(1, 99));
		assertEquals(0, HuntScoring.tokens(15, 99.9));
		assertTrue(HuntScoring.tokens(1, HuntScoring.MIN_POINTS) > 0);
	}

	@Test
	void aWholeHuntScoresRanksAndPays() {
		Map<UUID, Double> points = new HashMap<>();
		// Ada kills two tiered mobs in ring III and half of Gloomstag; Bo shares the stag and kills a ring IV mob.
		double ada = HuntScoring.tieredKill(6, 3) + HuntScoring.tieredKill(4, 3) + 700 * 0.5;
		double bo = 700 * 0.5 + HuntScoring.tieredKill(8, 4);
		points.put(player(1), ada);
		points.put(player(2), bo);
		points.put(player(3), 40.0);
		List<HuntScoring.Place> places = HuntScoring.ranking(points);
		assertEquals(player(2), places.get(0).player());
		assertEquals(12, HuntScoring.tokens(places.get(0).rank(), places.get(0).points()));
		assertEquals(100_000, HuntScoring.coins(places.get(0).rank(), places.get(0).points()));
		assertEquals(10, HuntScoring.tokens(places.get(1).rank(), places.get(1).points()));
		assertEquals(0, HuntScoring.tokens(places.get(2).rank(), places.get(2).points()));
	}

	@Test
	void cluesSharpenStageByStage() {
		String ring = HuntScoring.clue(0, "Ring III", 2_000, -2_000, "north-east", 2_040, -1_970);
		String direction = HuntScoring.clue(1, "Ring III", 2_000, -2_000, "north-east", 2_040, -1_970);
		String area = HuntScoring.clue(2, "Ring III", 2_000, -2_000, "north-east", 2_040, -1_970);
		String near = HuntScoring.clue(3, "Ring III", 2_000, -2_000, "north-east", 2_040, -1_970);
		String spot = HuntScoring.clue(4, "Ring III", 2_000, -2_000, "north-east", 2_040, -1_970);
		assertEquals("somewhere in Ring III", ring);
		assertEquals("north-east of spawn, about 3000 blocks out", direction);
		assertEquals("near X 2000, Z -2000", area);
		assertEquals("near X 2000, Z -2000", near);
		assertEquals("at X 2040, Z -1970", spot);
		assertEquals(spot, HuntScoring.clue(9, "Ring III", 2_000, -2_000, "north-east", 2_040, -1_970));
	}
}
