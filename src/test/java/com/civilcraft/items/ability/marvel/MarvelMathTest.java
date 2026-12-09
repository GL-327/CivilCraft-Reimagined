package com.civilcraft.items.ability.marvel;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MarvelMathTest {
	@Test
	void fullCircleHitsALoneEnemyHardestAndNeverDropsBelowTheFloor() {
		assertEquals(5, FullCircle.multiplier(0));
		assertEquals(5, FullCircle.multiplier(1));
		assertEquals(4.5, FullCircle.multiplier(2));
		assertEquals(3, FullCircle.multiplier(5));
		assertEquals(2.5, FullCircle.multiplier(6));
		assertEquals(2.5, FullCircle.multiplier(40));
	}

	@Test
	void landslideGathersWeightAlongItsLength() {
		assertEquals(2, Landslide.multiplier(0));
		assertEquals(3, Landslide.multiplier(6), 1e-9);
		assertEquals(4, Landslide.multiplier(12));
		assertEquals(4, Landslide.multiplier(20));
		assertEquals(2, Landslide.multiplier(-1));
	}

	@Test
	void echoesFanWiderOnEveryThirdDraw() {
		assertArrayEquals(new double[] {-7, 7}, Echoes.yaws(false));
		assertArrayEquals(new double[] {-14, -7, 7, 14}, Echoes.yaws(true));
		// A caller cannot change the next volley by editing what it was handed.
		Echoes.yaws(false)[0] = 99;
		assertEquals(-7, Echoes.yaws(false)[0]);
	}
}
