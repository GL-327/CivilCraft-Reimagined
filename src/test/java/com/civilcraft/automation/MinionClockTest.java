package com.civilcraft.automation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Looking at a minion must not cost it the cycle it was in the middle of. */
class MinionClockTest {
	@Test
	void anUnfinishedCycleIsCarriedOver() {
		// 40 s went by on a 26 s cycle: one action, 14 s left over, so the next count starts 14 s ago.
		assertEquals(26_000, Minions.carriedFrom(0, 40_000, 0, 14_000));
		assertEquals(40_000, Minions.carriedFrom(0, 40_000, 0, 0));
	}

	@Test
	void fuelledTimeIsGoneBackOverAtHalfLength() {
		assertEquals(33_000, Minions.carriedFrom(0, 40_000, 99_000, 14_000), "fuel burned the whole time");
		// Fuel ran out 4 s ago: those 4 s count once and the 10 s before them were 5 s of fuelled time.
		assertEquals(31_000, Minions.carriedFrom(0, 40_000, 36_000, 14_000));
	}

	@Test
	void itNeverStartsBeforeTheLastCount() {
		assertEquals(30_000, Minions.carriedFrom(30_000, 40_000, 0, 60_000));
	}
}
