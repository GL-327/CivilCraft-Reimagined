package com.civilcraft.world.tunnel.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DepthsTest {
	@Test
	void fidelityFallsAndPayRises() {
		assertEquals(61, Depths.fidelity(1));
		assertEquals(38, Depths.fidelity(2));
		assertEquals(19, Depths.fidelity(3));
		assertEquals(4, Depths.fidelity(4));
		assertEquals(1, Depths.multiplier(1));
		assertEquals(4.5, Depths.multiplier(4));
		for (int depth = 2; depth <= 4; depth++) {
			assertTrue(Depths.mobLevel(depth) > Depths.mobLevel(depth - 1));
			assertTrue(Depths.mobTier(depth) > Depths.mobTier(depth - 1));
			assertTrue(Depths.multiplier(depth) > Depths.multiplier(depth - 1));
		}
	}

	@Test
	void theFirstDepthIsRingTwoAndTheLastIsBeyondTheFrontier() {
		assertTrue(Depths.mobLevel(1) >= 10 && Depths.mobLevel(1) <= 25);
		assertTrue(Depths.mobLevel(4) > 60);
	}

	@Test
	void thereAreOnlyFourDepths() {
		assertThrows(IllegalArgumentException.class, () -> Depths.fidelity(0));
		assertThrows(IllegalArgumentException.class, () -> Depths.multiplier(5));
	}
}
