package com.civilcraft.politics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.politics.Clerk.Entrant;
import com.civilcraft.politics.Clerk.How;
import com.civilcraft.politics.Clerk.Member;
import com.civilcraft.politics.Clerk.Race;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The dull-case rules on their own, with no server and no clock but the numbers passed in. */
class ClerkTest {
	private static final long NOW = 1_800_000_000_000L;
	private static final long HOUR = Government.HOUR;
	private static final long DAY = Government.DAY;

	private static UUID id(int n) {
		return new UUID(0, n);
	}

	private static Entrant entrant(int n, int votes, long playHours, long filedAt) {
		return new Entrant(id(n), votes, playHours * HOUR, filedAt, NOW);
	}

	@Test
	void nobodyStandingGivesNoWinner() {
		Race race = Clerk.run(List.of(), true, NOW);
		assertNull(race.winner());
		assertEquals(How.NONE, race.how());
	}

	@Test
	void aLoneCandidateWinsUnopposedWithNoVotes() {
		Race race = Clerk.run(List.of(entrant(1, 0, 20, 5)), true, NOW);
		assertEquals(id(1), race.winner());
		assertNull(race.runnerUp());
		assertEquals(How.UNOPPOSED, race.how());
	}

	@Test
	void moreVotesWinAndTheRunnerUpIsSecond() {
		Race race = Clerk.run(List.of(entrant(1, 2, 20, 5), entrant(2, 5, 10, 6), entrant(3, 1, 50, 7)), true, NOW);
		assertEquals(id(2), race.winner());
		assertEquals(id(1), race.runnerUp());
		assertEquals(How.ELECTED, race.how());
	}

	@Test
	void aTieGoesToTheLongerPlayerThenTheEarlierFilerThenTheLowerId() {
		assertEquals(id(2), Clerk.run(List.of(entrant(1, 3, 20, 5), entrant(2, 3, 30, 9)), true, NOW).winner());
		Race byFiling = Clerk.run(List.of(entrant(1, 3, 20, 9), entrant(2, 3, 20, 5)), true, NOW);
		assertEquals(id(2), byFiling.winner());
		assertEquals(How.TIE_BREAK, byFiling.how());
		assertEquals(id(1), Clerk.run(List.of(entrant(2, 3, 20, 5), entrant(1, 3, 20, 5)), true, NOW).winner());
	}

	@Test
	void tooFewVotersMeansBallotsAreIgnoredAndPlaytimeDecides() {
		Race race = Clerk.run(List.of(entrant(1, 9, 10, 5), entrant(2, 0, 40, 6)), false, NOW);
		assertEquals(id(2), race.winner());
		assertEquals(How.SENIORITY, race.how());
		assertFalse(Clerk.ballotsCount(Clerk.MIN_ELECTORATE - 1));
		assertTrue(Clerk.ballotsCount(Clerk.MIN_ELECTORATE));
	}

	@Test
	void aCandidateAwayForAWeekIsSkipped() {
		Entrant gone = new Entrant(id(1), 9, 90 * HOUR, 1, NOW - 8 * DAY);
		Race race = Clerk.run(List.of(gone, entrant(2, 0, 10, 2)), true, NOW);
		assertEquals(id(2), race.winner());
		assertEquals(How.UNOPPOSED, race.how());
		assertTrue(Clerk.run(List.of(gone), true, NOW).ranked().isEmpty());
	}

	@Test
	void theClerkAppointsTheLongestPlayedActiveCitizenWhoHoldsNothing() {
		List<Member> pool = List.of(new Member(id(1), 90 * HOUR, NOW - 9 * DAY), new Member(id(2), 40 * HOUR, NOW), new Member(id(3), 60 * HOUR, NOW), new Member(id(4), 60 * HOUR, NOW - HOUR));
		assertEquals(id(3), Clerk.appoint(pool, Set.of(), NOW));
		assertEquals(id(4), Clerk.appoint(pool, Set.of(id(3)), NOW));
		assertNull(Clerk.appoint(pool, Set.of(id(2), id(3), id(4)), NOW));
		assertNull(Clerk.appoint(List.of(), Set.of(), NOW));
	}

	@Test
	void aPartyLeaderWhoLeftHandsOverToTheLongestPlayedActiveMember() {
		List<Member> members = List.of(new Member(id(1), 90 * HOUR, NOW - 20 * DAY), new Member(id(2), 40 * HOUR, NOW), new Member(id(3), 70 * HOUR, NOW - 2 * DAY));
		assertTrue(Clerk.left(NOW - 20 * DAY, NOW));
		assertEquals(id(3), Clerk.heir(members, id(1), NOW));
		assertNull(Clerk.heir(List.of(new Member(id(1), HOUR, NOW)), id(1), NOW));
	}

	@Test
	void aPartyNobodyHasVisitedFor45DaysIsAGhost() {
		assertTrue(Clerk.ghostParty(List.of(new Member(id(1), HOUR, NOW - 46 * DAY), new Member(id(2), HOUR, NOW - 50 * DAY)), NOW));
		assertFalse(Clerk.ghostParty(List.of(new Member(id(1), HOUR, NOW - 46 * DAY), new Member(id(2), HOUR, NOW - 2 * DAY)), NOW));
	}

	@Test
	void aVacantSeatWaitsADayForAnElection() {
		assertFalse(Clerk.vacancyDue(NOW - 23 * HOUR, NOW));
		assertTrue(Clerk.vacancyDue(NOW - 24 * HOUR, NOW));
	}
}
