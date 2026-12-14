package com.civilcraft.politics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.politics.Schedule.Kind;
import com.civilcraft.politics.Schedule.Step;
import org.junit.jupiter.api.Test;

/** The election clock as pure rules: a fake "now" is just a number. */
class ScheduleTest {
	private static final long HOUR = Government.HOUR;
	private static final long DAY = Government.DAY;
	private static final long START = 1_800_000_000_000L;

	@Test
	void aFreshNationWithNobodyInOfficeOpensNominationsAtOnce() {
		assertEquals(Phase.NOMINATION, Schedule.firstPhase(false));
		assertEquals(Phase.TERM, Schedule.firstPhase(true));
	}

	@Test
	void nothingIsDueBeforeTheBoundary() {
		assertEquals(Kind.NONE, Schedule.due(Phase.VOTING, START, START + 48 * HOUR, 0, START + 48 * HOUR - 1).kind());
	}

	@Test
	void aBoundaryReachedOnTimeKeepsTheOldTime() {
		Step step = Schedule.due(Phase.TERM, START, START + 10 * DAY, 0, START + 10 * DAY + 1000);
		assertEquals(Kind.MOVE, step.kind());
		assertEquals(START + 10 * DAY, step.at());
	}

	@Test
	void aTermBoundaryMissedInDowntimeFiresNowSoTheNextPhaseGetsItsFullLength() {
		long now = START + 40 * DAY;
		Step step = Schedule.due(Phase.TERM, START, START + 10 * DAY, 0, now);
		assertEquals(Kind.MOVE, step.kind());
		assertEquals(now, step.at());
	}

	@Test
	void aVotingWindowSleptThroughIsHeldOpenOnceThenCloses() {
		long end = START + 48 * HOUR;
		long now = end + 5 * DAY;
		Step first = Schedule.due(Phase.VOTING, START, end, 0, now);
		assertEquals(Kind.EXTEND, first.kind());
		assertEquals(now + Schedule.CATCHUP_GRACE_MS, first.at());
		// After the extension is saved the same restart does nothing and the window is not extended again.
		assertEquals(Kind.NONE, Schedule.due(Phase.VOTING, START, first.at(), START, now).kind());
		long later = first.at() + 1;
		Step close = Schedule.due(Phase.VOTING, START, first.at(), START, later);
		assertEquals(Kind.MOVE, close.kind());
		assertEquals(first.at(), close.at());
	}

	@Test
	void aStageOverdueAfterItsExtensionMovesOnImmediately() {
		long end = START + 12 * HOUR;
		Step step = Schedule.due(Phase.NOMINATION, START, end, START, end + 3 * DAY);
		assertEquals(Kind.MOVE, step.kind());
		assertEquals(end + 3 * DAY, step.at());
	}

	@Test
	void remindersFireOnceInsideTheirWindow() {
		long end = START + 48 * HOUR;
		String id = Schedule.phaseId(Phase.VOTING, START);
		assertFalse(Schedule.reminderDue(Phase.VOTING, START, end, "", end - 13 * HOUR));
		assertTrue(Schedule.reminderDue(Phase.VOTING, START, end, "", end - 12 * HOUR));
		assertFalse(Schedule.reminderDue(Phase.VOTING, START, end, id, end - HOUR));
		assertFalse(Schedule.reminderDue(Phase.VOTING, START, end, "", end));
		assertTrue(Schedule.reminderDue(Phase.TERM, START, START + 10 * DAY, id, START + 10 * DAY - 24 * HOUR));
	}

	@Test
	void anEmptyChairShortensTheTermSoTheNextVoteComesSoon() {
		assertEquals(10 * DAY, Schedule.termLength(14 * DAY, 48 * HOUR, 48 * HOUR, true));
		assertEquals(Schedule.VACANT_TERM_MS, Schedule.termLength(14 * DAY, 48 * HOUR, 48 * HOUR, false));
		assertEquals(HOUR, Schedule.termLength(DAY, 48 * HOUR, 48 * HOUR, true));
	}
}
