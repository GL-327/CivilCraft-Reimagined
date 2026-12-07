package com.civilcraft.settlement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TiersTest {
	@Test
	void thresholdsMatchTheCatalog() {
		assertEquals(1, Tiers.forAppeal(0));
		assertEquals(1, Tiers.forAppeal(249));
		assertEquals(2, Tiers.forAppeal(250));
		assertEquals(2, Tiers.forAppeal(599));
		assertEquals(3, Tiers.forAppeal(600));
		assertEquals(4, Tiers.forAppeal(1_100));
		assertEquals(5, Tiers.forAppeal(1_800));
		assertEquals(6, Tiers.forAppeal(2_700));
		assertEquals(6, Tiers.forAppeal(99_999));
	}

	@Test
	void theTableHoldsTheCatalogNumbers() {
		int[] radius = {24, 32, 48, 64, 80, 96};
		int[] citizens = {2, 4, 8, 12, 16, 20};
		long[] upkeep = {1_000, 3_000, 8_000, 15_000, 25_000, 40_000};
		for (int level = 1; level <= 6; level++) {
			assertEquals(radius[level - 1], Tiers.of(level).radius());
			assertEquals(citizens[level - 1], Tiers.of(level).citizens());
			assertEquals(upkeep[level - 1], Tiers.of(level).upkeep());
		}
	}

	@Test
	void stationsUnlockWithTheirTier() {
		assertTrue(Tiers.mayPlace(1, "town_board"));
		assertFalse(Tiers.mayPlace(2, "reforge_anvil"));
		assertTrue(Tiers.mayPlace(3, "reforge_anvil"));
		assertTrue(Tiers.mayPlace(3, "settlement_banker"));
		assertFalse(Tiers.mayPlace(3, "settlement_slayer_altar"));
		assertTrue(Tiers.mayPlace(4, "settlement_slayer_altar"));
		assertFalse(Tiers.mayPlace(5, "market_stall"));
		assertTrue(Tiers.mayPlace(6, "market_stall"));
		assertTrue(Tiers.mayPlace(6, "town_board"));
	}

	@Test
	void goodsPerCitizenFollowTheTier() {
		assertEquals(3, Tiers.goodsPerCitizen(1));
		assertEquals(3, Tiers.goodsPerCitizen(2));
		assertEquals(4, Tiers.goodsPerCitizen(3));
		assertEquals(4, Tiers.goodsPerCitizen(4));
		assertEquals(5, Tiers.goodsPerCitizen(5));
		assertEquals(5, Tiers.goodsPerCitizen(6));
	}
}
