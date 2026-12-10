package com.civilcraft.level;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LevelMathTest {
	@Test
	void aFreshFileIsLevelOne() {
		LevelMath.Breakdown fresh = LevelMath.breakdown(0, 0, 0, 0);
		assertEquals(0, fresh.total());
		assertEquals(1, fresh.level());
		assertEquals(LevelMath.POINTS_PER_LEVEL, fresh.toNext());
	}

	@Test
	void eachSourceIsWeighted() {
		LevelMath.Breakdown b = LevelMath.breakdown(12, 5, 3, 2);
		assertEquals(12, b.skills());
		assertEquals(5, b.collections());
		assertEquals(3, b.bestiary());
		assertEquals(6, b.slayer());
		assertEquals(26, b.total());
		assertEquals(3, b.level());
		assertEquals(4, b.toNext());
	}

	@Test
	void everyTenPointsIsALevel() {
		assertEquals(1, LevelMath.levelFor(9));
		assertEquals(2, LevelMath.levelFor(10));
		assertEquals(11, LevelMath.levelFor(100));
		assertEquals(1, LevelMath.levelFor(-5));
		for (int level = 1; level < 90; level++) {
			assertEquals(level, LevelMath.levelFor(LevelMath.pointsFor(level)));
			assertEquals(level, LevelMath.levelFor(LevelMath.pointsFor(level + 1) - 1));
		}
	}

	@Test
	void negativeInputsCountAsNothing() {
		assertEquals(0, LevelMath.breakdown(-3, -1, -1, -1).total());
	}

	@Test
	void aFullFileSitsAboveTheDeepestMobs() {
		// Seven skills to 50, 33 collections, 14 bestiary families and 7 slayers all maxed.
		int full = LevelMath.breakdown(7 * 49, 33 * 7, 14 * 7, 7 * 7).level();
		assertEquals(82, full);
		assertTrue(full > 60, "past the frontier ceiling");
	}
}
