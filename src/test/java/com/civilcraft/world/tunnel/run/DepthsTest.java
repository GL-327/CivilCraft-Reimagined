package com.civilcraft.world.tunnel.run;

import com.civilcraft.world.tunnel.Depth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DepthsTest {
	@Test
	void fidelityFallsAndPayRises() {
		for (int depth = 1; depth <= 4; depth++) {
			assertEquals(Depth.fidelity(Depth.runStop(depth)), Depths.fidelity(depth));
		}
		assertEquals(2, Depths.fidelity(4));
		assertEquals(1, Depths.multiplier(1));
		assertEquals(4.5, Depths.multiplier(4));
		for (int depth = 2; depth <= 4; depth++) {
			assertTrue(Depths.fidelity(depth) < Depths.fidelity(depth - 1));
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
