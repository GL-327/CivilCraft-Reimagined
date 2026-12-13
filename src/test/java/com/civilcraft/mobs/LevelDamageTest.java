package com.civilcraft.mobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LevelDamageTest {
	private static final double EPS = 1e-9;
	/** A zombie's vanilla hit on normal is 3 points, 15 HP. */
	private static final double ZOMBIE_HIT = 15;
	private static final double FRESH_HP = 100;

	@Test
	void levelOneIsUnchanged() {
		assertEquals(1, MobTiers.levelDamage(1), EPS);
		assertEquals(1, MobTiers.levelDamage(0), EPS);
	}

	@Test
	void meaningfulEarlySteeperLater() {
		assertTrue(MobTiers.levelDamage(10) > 2.5 && MobTiers.levelDamage(10) < 3.5);
		assertTrue(MobTiers.levelDamage(25) > 11 && MobTiers.levelDamage(25) < 16);
		assertTrue(MobTiers.levelDamage(60) > 75 && MobTiers.levelDamage(60) < 105);
		double last = 0;
		for (int level = 1; level <= 240; level += 10) {
			double step = MobTiers.levelDamage(level + 10) - MobTiers.levelDamage(level);
			assertTrue(step > last, "step at " + level);
			last = step;
		}
	}

	@Test
	void damageClimbsSlowerThanHealthAtTheTop() {
		for (int level = 50; level <= 80; level += 10) {
			assertTrue(MobTiers.levelDamage(level) < MobTiers.levelScale(level), "level " + level);
		}
		assertTrue(MobTiers.levelDamage(78) < 220);
	}

	@Test
	void tierMultipliesOnTopOfLevel() {
		assertEquals(MobTiers.levelDamage(30) * MobTiers.tier(4).damage(), MobTiers.damageScale(30, 4), EPS);
		assertEquals(MobTiers.levelDamage(30), MobTiers.damageScale(30, 0), EPS);
	}

	@Test
	void freshPlayersAreNotOneShotInTheFirstRings() {
		for (int ring = 0; ring <= 1; ring++) {
			Danger.Ring r = Danger.RINGS.get(ring);
			double hit = ZOMBIE_HIT * MobTiers.damageScale(r.minLevel() + SpawnLevel.SPREAD, r.maxTier());
			assertTrue(hit < FRESH_HP, r.name() + " hits for " + hit);
		}
	}
}
