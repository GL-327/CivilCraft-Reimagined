package com.civilcraft.items.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class UpkeepTest {
	@Test
	void unbreakingGivesATenthALevelOfFreeCasts() {
		assertEquals(0, Upkeep.freeChance(0), 1e-9);
		assertEquals(0.3, Upkeep.freeChance(3), 1e-9);
		assertEquals(0.5, Upkeep.freeChance(9), 1e-9);
	}

	@Test
	void mendingGivesBackMoreForEachPieceUpToACap() {
		assertEquals(0, Upkeep.mendShare(10, 0), 1e-9);
		assertEquals(0.04, Upkeep.mendShare(10, 1), 1e-9);
		assertEquals(0.08, Upkeep.mendShare(10, 2), 1e-9);
		assertEquals(Upkeep.MEND_CAP, Upkeep.mendShare(500, 6), 1e-9);
		assertEquals(0, Upkeep.mendShare(0, 3), 1e-9);
	}
}
