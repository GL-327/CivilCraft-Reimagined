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
	void gentleEarlySteeperLater() {
		assertTrue(MobTiers.levelDamage(10) < 1.6);
		assertTrue(MobTiers.levelDamage(25) > 6 && MobTiers.levelDamage(25) < 8);
		assertTrue(MobTiers.levelDamage(60) > 50 && MobTiers.levelDamage(60) < 70);
		// Each step of ten levels adds more than the one before it.
		double last = 0;
		for (int level = 1; level <= 240; level += 10) {
			double step = MobTiers.levelDamage(level + 10) - MobTiers.levelDamage(level);
			assertTrue(step > last, "step at " + level);
			last = step;
		}
	}

	@Test
	void damageClimbsSlowerThanHealthAtTheTop() {
		for (int level = 20; level <= 80; level += 10) {
			assertTrue(MobTiers.levelDamage(level) < MobTiers.levelScale(level), "level " + level);
		}
		// The deepest copies stay within reach of top gear instead of the x700 health would give.
		assertTrue(MobTiers.levelDamage(78) < 150);
	}

	@Test
	void tierMultipliesOnTopOfLevel() {
		assertEquals(MobTiers.levelDamage(30) * 2.0, MobTiers.damageScale(30, 4), EPS);
		assertEquals(MobTiers.levelDamage(30), MobTiers.damageScale(30, 0), EPS);
	}

	@Test
	void freshPlayersAreNotOneShotInTheFirstRings() {
		// A level 1 file pulls Ring I and II to their floors. Even the worst tier those rings allow, rolled a little
		// above the floor, leaves a fresh 100 HP player standing after a zombie's hit.
		for (int ring = 0; ring <= 2; ring++) {
			Danger.Ring r = Danger.RINGS.get(ring);
			double hit = ZOMBIE_HIT * MobTiers.damageScale(r.minLevel() + SpawnLevel.SPREAD, r.maxTier());
			assertTrue(hit < FRESH_HP, r.name() + " hits for " + hit);
		}
	}
}
