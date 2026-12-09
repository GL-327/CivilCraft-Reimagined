package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Her pacing while the model works on an answer. No server. */
class PaceTest {
	@Test
	void aQuickAnswerChangesNothing() {
		assertFalse(Stage.paces(0));
		assertFalse(Stage.paces(Stage.PACE_AFTER_TICKS - 1));
		assertTrue(Stage.paces(Stage.PACE_AFTER_TICKS));
	}

	@Test
	void shePacesToAndFroAroundWhereSheStood() {
		// From her own spot: out a few steps and back.
		assertEquals(Stage.PACE_WIDTH, Stage.paceTo(0, 0, 60, true));
		assertEquals(0, Stage.paceTo(0, Stage.PACE_WIDTH, 60, true));
		// From the middle of where she may roam: to one end, then the other, and back again.
		int first = Stage.paceTo(30, 30, 60, true);
		int second = Stage.paceTo(30, first, 60, true);
		assertEquals(Stage.PACE_WIDTH, Math.abs(second - first));
		assertEquals(first, Stage.paceTo(30, second, 60, true));
		assertTrue(Math.min(first, second) <= 30 && Math.max(first, second) >= 30);
	}

	@Test
	void sheNeverPacesPastWhereSheMayGo() {
		assertEquals(60 - Stage.PACE_WIDTH, Stage.paceTo(60, 60, 60, true));
		// On the other side of the hotbar she stays on that side.
		assertEquals(Stage.MIRROR - Stage.PACE_WIDTH, Stage.paceTo(Stage.MIRROR, Stage.MIRROR, 60, true));
		for (int from : new int[] {0, 10, 30, 60, Stage.MIRROR, Stage.MIRROR - 60}) {
			int place = from;
			for (int leg = 0; leg < 6; leg++) {
				place = Stage.paceTo(from, place, 60, true);
				assertEquals(place, Stage.keep(place, 60, true), from + " leg " + leg);
				assertEquals(Stage.onLeft(from), Stage.onLeft(place), from + " leg " + leg);
			}
		}
	}

	@Test
	void withNoRoomSheThinksStandingStill() {
		assertEquals(0, Stage.paceTo(0, 0, 0, true));
		assertEquals(3, Stage.paceTo(3, 3, Stage.LEAST_PACE - 1, true));
		// A narrow stretch is paced over whole.
		assertEquals(12, Stage.paceTo(0, 0, 12, true));
	}
}
