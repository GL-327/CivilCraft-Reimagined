package com.civilcraft.mobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class MobTiersTest {
	private static final double EPS = 1e-9;

	@Test
	void tenTiersWithTheDesignMultipliers() {
		assertEquals(10, MobTiers.MAX);
		List<String> names = List.of("Enhanced", "Hardened", "Vicious", "Elite", "Champion", "Warlord", "Mythic", "Ancient", "Primordial", "Eternal");
		double[] hp = {1.5, 2.5, 4, 6, 9, 14, 22, 35, 55, 90};
		for (int t = 1; t <= 10; t++) {
			assertEquals(names.get(t - 1), MobTiers.tier(t).name());
			assertEquals(hp[t - 1], MobTiers.tier(t).hp(), EPS);
		}
		assertEquals(1.3, MobTiers.tier(1).damage(), EPS);
		assertEquals(13, MobTiers.tier(10).damage(), EPS);
	}

	@Test
	void damageAndHpOnlyClimb() {
		for (int t = 1; t <= MobTiers.MAX; t++) {
			assertTrue(MobTiers.tier(t).hp() > MobTiers.tier(t - 1).hp());
			assertTrue(MobTiers.tier(t).damage() > MobTiers.tier(t - 1).damage());
			assertTrue(MobTiers.tier(t).speed() >= MobTiers.tier(t - 1).speed());
		}
	}

	@Test
	void motesStartAtWarlord() {
		for (int t = 0; t < 6; t++) {
			assertEquals(-1, MobTiers.tier(t).motes());
		}
		for (int t = 6; t <= MobTiers.MAX; t++) {
			assertTrue(MobTiers.tier(t).motes() >= 0);
		}
	}

	@Test
	void outOfRangeTiersClamp() {
		assertEquals(MobTiers.NONE, MobTiers.tier(-3));
		assertEquals("Eternal", MobTiers.tier(99).name());
	}

	@Test
	void wildHpScalesWithLevelAndTier() {
		// A level 1 untiered zombie keeps vanilla x5.
		assertEquals(100, MobTiers.maxHp(20, 1, 0), EPS);
		assertEquals(400, MobTiers.maxHp(20, 1, 3), EPS);
		// A whole number, so no name plate reads 258.04.
		assertEquals(Math.round(100 * Math.pow(1.09, 11)), MobTiers.maxHp(20, 12, 0), 1e-6);
		assertTrue(MobTiers.levelScale(60) > 80 && MobTiers.levelScale(60) < 120);
		assertTrue(MobTiers.levelScale(100) < 600, "a level 100 mob is not hundreds of thousands of HP");
		assertEquals(MobTiers.levelScale(MobTiers.SOFT_FROM), Math.pow(1.09, MobTiers.SOFT_FROM - 1), 1e-9);
		assertEquals(1, MobTiers.damageScale(1, 0), EPS);
		assertEquals(1.3, MobTiers.damageScale(1, 1), EPS);
	}

	@Test
	void coinsOnlyForTieredKills() {
		assertEquals(0, MobTiers.coins(30, 0));
		assertTrue(MobTiers.coins(5, 1) > 0);
		assertTrue(MobTiers.coins(60, 10) > MobTiers.coins(5, 1));
	}

	@Test
	void tieredLootAlwaysHasEssence() {
		assertTrue(MobTiers.loot(0).drops().isEmpty());
		for (int t = 1; t <= MobTiers.MAX; t++) {
			assertEquals("feral_essence", MobTiers.loot(t).drops().getFirst().item());
		}
	}
}
