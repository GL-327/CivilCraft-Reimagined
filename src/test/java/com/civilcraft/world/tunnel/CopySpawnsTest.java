package com.civilcraft.world.tunnel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CopySpawnsTest {
	@Test
	void theCrowdGrowsWithDepthAndStopsAtTheWall() {
		assertEquals(6, CopySpawns.crowd(1));
		assertEquals(22, CopySpawns.crowd(Depth.LAST_OPEN));
		for (int copy = 2; copy <= Depth.LAST_OPEN; copy++) {
			assertTrue(CopySpawns.crowd(copy) >= CopySpawns.crowd(copy - 1));
		}
	}

	@Test
	void theSystemOpensOneHundredAndTheOneAfter() {
		assertEquals(100, Depth.LAST_OPEN);
		assertTrue(Depth.heaven(101));
		assertTrue(!Depth.heaven(100) && !Depth.heaven(102));
		assertEquals(1, Depth.wear(Depth.LAST_OPEN), 1e-9);
	}
}
