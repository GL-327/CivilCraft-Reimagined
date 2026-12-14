package com.civilcraft.items.mastery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MasteryMathTest {
	@Test
	void curveHasTwentyFiveRisingLevels() {
		double last = 0;
		for (int level = 1; level <= MasteryCurve.MAX_LEVEL; level++) {
			double total = MasteryCurve.totalFor(level);
			assertTrue(total > last);
			assertEquals(level, MasteryCurve.levelFor(total));
			assertEquals(level - 1, MasteryCurve.levelFor(total - 1));
			last = total;
		}
		assertEquals(MasteryCurve.MAX_LEVEL, MasteryCurve.levelFor(1e12));
		assertEquals(0, MasteryCurve.levelFor(0));
		assertEquals(1.0, MasteryCurve.progress(1e12));
	}

	@Test
	void milestonesComeEveryFifthLevel() {
		assertEquals(0, MasteryCurve.milestones(4));
		assertEquals(1, MasteryCurve.milestones(5));
		assertEquals(5, MasteryCurve.milestones(25));
	}

	@Test
	void fairKillKeepsEverything() {
		assertEquals(1.0, KillScore.multiplier(new KillScore.Context(false, false, false, 0, 0)));
	}

	@Test
	void grinderSignalsCutHard() {
		assertTrue(KillScore.multiplier(new KillScore.Context(true, false, false, 0, 0)) <= 0.05);
		assertTrue(KillScore.multiplier(new KillScore.Context(false, true, false, 0, 0)) <= 0.2);
		assertTrue(KillScore.multiplier(new KillScore.Context(false, false, true, 0, 0)) <= 0.3);
		assertTrue(KillScore.multiplier(new KillScore.Context(true, true, true, 0, 0)) < 0.01);
	}

	@Test
	void repeatsAndCrowdsFallToAFloor() {
		double one = KillScore.multiplier(new KillScore.Context(false, false, false, 1, 0));
		double five = KillScore.multiplier(new KillScore.Context(false, false, false, 5, 0));
		assertTrue(one < 1 && five < one);
		assertEquals(KillScore.REPEAT_FLOOR, KillScore.multiplier(new KillScore.Context(false, false, false, 500, 0)));
		assertEquals(KillScore.CROWD_FLOOR, KillScore.multiplier(new KillScore.Context(false, false, false, 0, 500)));
		assertTrue(KillScore.multiplier(new KillScore.Context(false, false, false, 4, 4)) < five);
	}
}
