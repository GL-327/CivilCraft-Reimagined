package com.civilcraft.slayer.understudy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.civilcraft.slayer.understudy.Lessons.Kind;
import com.civilcraft.slayer.understudy.Lessons.Outcome;
import com.civilcraft.stats.damage.Hit;
import org.junit.jupiter.api.Test;

class LessonsTest {
	private static final double MAX = 1_000_000;

	private static void finishScan(Lessons lessons) {
		for (int i = 0; i < Lessons.RESCAN_TICKS - 1; i++) {
			assertNull(lessons.tick());
		}
	}

	@Test
	void aRescanStartsWhenOneKindDealsSixPercent() {
		Lessons lessons = new Lessons();
		assertEquals(Outcome.NONE, lessons.dealt(Kind.MELEE, 59_999, MAX));
		assertEquals(Outcome.STARTED, lessons.dealt(Kind.MELEE, 1, MAX));
		assertEquals(Kind.MELEE, lessons.scanning());
	}

	@Test
	void theKindsKeepSeparateMeters() {
		Lessons lessons = new Lessons();
		lessons.dealt(Kind.MELEE, 40_000, MAX);
		assertEquals(Outcome.NONE, lessons.dealt(Kind.RANGED, 40_000, MAX));
		assertEquals(Outcome.STARTED, lessons.dealt(Kind.MELEE, 20_000, MAX));
	}

	@Test
	void aFullRescanRaisesTheRankAndEmptiesTheMeter() {
		Lessons lessons = new Lessons();
		lessons.dealt(Kind.RANGED, 60_000, MAX);
		finishScan(lessons);
		assertEquals(Kind.RANGED, lessons.tick());
		assertEquals(1, lessons.rank(Kind.RANGED));
		assertNull(lessons.scanning());
		assertEquals(0, lessons.meter(Kind.RANGED, MAX), 1e-9);
	}

	@Test
	void resistanceFollowsTheRanks() {
		assertEquals(0.0, Lessons.resistanceAt(0), 1e-9);
		assertEquals(0.40, Lessons.resistanceAt(1), 1e-9);
		assertEquals(0.70, Lessons.resistanceAt(2), 1e-9);
		assertEquals(0.88, Lessons.resistanceAt(3), 1e-9);
		assertEquals(0.97, Lessons.resistanceAt(4), 1e-9);
		assertEquals(0.97, Lessons.resistanceAt(9), 1e-9);
	}

	@Test
	void aDifferentKindDuringTheRescanBreaksItAndHalvesTheMeter() {
		Lessons lessons = new Lessons();
		lessons.dealt(Kind.MELEE, 60_000, MAX);
		assertEquals(Outcome.NONE, lessons.dealt(Kind.ABILITY, 29_999, MAX));
		assertEquals(Outcome.BROKEN, lessons.dealt(Kind.RANGED, 1, MAX));
		assertNull(lessons.scanning());
		assertEquals(0.5, lessons.meter(Kind.MELEE, MAX), 1e-9);
		finishScan(lessons);
		assertNull(lessons.tick());
		assertEquals(0, lessons.rank(Kind.MELEE));
	}

	@Test
	void theSameKindDuringTheRescanDoesNotBreakIt() {
		Lessons lessons = new Lessons();
		lessons.dealt(Kind.MELEE, 60_000, MAX);
		assertEquals(Outcome.NONE, lessons.dealt(Kind.MELEE, 500_000, MAX));
		assertEquals(Kind.MELEE, lessons.scanning());
	}

	@Test
	void aBrokenScanCanStartAgainFromTheHalvedMeter() {
		Lessons lessons = new Lessons();
		lessons.dealt(Kind.MELEE, 60_000, MAX);
		lessons.dealt(Kind.ABILITY, 30_000, MAX);
		assertEquals(Outcome.NONE, lessons.dealt(Kind.MELEE, 29_000, MAX));
		assertEquals(Outcome.STARTED, lessons.dealt(Kind.MELEE, 1_000, MAX));
	}

	@Test
	void rankStopsAtFourAndThenTheKindIsIgnored() {
		Lessons lessons = new Lessons();
		for (int round = 0; round < Lessons.MAX_RANK; round++) {
			assertEquals(Outcome.STARTED, lessons.dealt(Kind.MELEE, 60_000, MAX));
			finishScan(lessons);
			assertEquals(Kind.MELEE, lessons.tick());
		}
		assertEquals(4, lessons.rank(Kind.MELEE));
		assertEquals(Outcome.NONE, lessons.dealt(Kind.MELEE, 900_000, MAX));
		assertNull(lessons.scanning());
	}

	@Test
	void theShareFollowsTheCurrentMaxHealth() {
		Lessons lessons = new Lessons();
		assertEquals(Outcome.NONE, lessons.dealt(Kind.MELEE, 60_000, 2_000_000));
		assertEquals(Outcome.STARTED, lessons.dealt(Kind.MELEE, 60_000, 2_000_000));
	}

	@Test
	void damageKindsFallIntoFourMeters() {
		assertEquals(Kind.MELEE, Kind.of(Hit.Kind.MELEE));
		assertEquals(Kind.RANGED, Kind.of(Hit.Kind.RANGED));
		assertEquals(Kind.ABILITY, Kind.of(Hit.Kind.ABILITY));
		assertEquals(Kind.OTHER, Kind.of(Hit.Kind.TRUE));
		assertEquals(Kind.OTHER, Kind.of(Hit.Kind.MOB));
	}

	@Test
	void theScanReportsHowFarItHasGone() {
		Lessons lessons = new Lessons();
		assertEquals(0, lessons.scanProgress(), 1e-9);
		lessons.dealt(Kind.MELEE, 60_000, MAX);
		for (int i = 0; i < 10; i++) {
			lessons.tick();
		}
		assertEquals(0.25, lessons.scanProgress(), 1e-9);
	}
}
