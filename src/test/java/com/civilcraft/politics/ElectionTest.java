package com.civilcraft.politics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Treasury;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ElectionTest extends PoliticsFixture {
	@Test
	void aFreshNationStartsInTermAndOpensNominationAfterTenDays() {
		assertEquals(Phase.TERM, Government.phase());
		assertNull(Government.chair());
		pass(10 * DAY - 1);
		assertTrue(Election.advance(now).isEmpty());
		pass(1);
		List<Election.Transition> done = Election.advance(now);
		assertEquals(1, done.size());
		assertEquals(Phase.NOMINATION, done.get(0).entered());
		assertEquals(48 * HOUR, Election.timeLeft(now));
	}

	@Test
	void aFullCycleElectsChairViceChairAndJudge() {
		UUID a = citizen("Ada");
		UUID b = citizen("Bo");
		UUID c = citizen("Cy");
		UUID d = citizen("Di");
		UUID e = citizen("Ed");
		nominationOpens();
		long treasury = Treasury.national().balance();
		file(a, Office.CHAIR);
		file(b, Office.CHAIR);
		file(c, Office.JUDGE);
		assertEquals(treasury + 10_000 + 10_000 + 5_000, Treasury.national().balance());
		votingOpens();
		vote(d, Office.CHAIR, a);
		vote(e, Office.CHAIR, a);
		vote(a, Office.CHAIR, b);
		vote(d, Office.JUDGE, c);
		List<Election.Transition> done = advanceToEnd();
		assertEquals(Phase.TERM, done.get(0).entered());
		assertEquals(a, Government.chair());
		assertEquals(b, Government.viceChair());
		assertEquals(c, Government.judge());
		assertEquals("Chair", Government.title(a));
		State.OfficeResult chair = done.get(0).result().offices.get(Office.CHAIR);
		assertEquals(2, chair.tally.get(0).votes);
		assertEquals(1, chair.tally.get(1).votes);
		assertEquals(1, Government.state().chairStreak);
	}

	private List<Election.Transition> advanceToEnd() {
		pass(48 * HOUR);
		return Election.advance(now);
	}

	@Test
	void aBoundaryMissedInDowntimeFiresOnceAndTheNextPhaseGetsItsFullLength() {
		pass(40 * DAY);
		List<Election.Transition> done = Election.advance(now);
		assertEquals(List.of(Phase.NOMINATION), done.stream().map(Election.Transition::entered).toList());
		assertEquals(Phase.NOMINATION, Government.phase());
		assertEquals(48 * HOUR, Election.timeLeft(now));
		assertTrue(Election.advance(now).isEmpty());
	}

	@Test
	void noCandidatesMeansTheSittingChairServesAnotherTerm() {
		UUID a = citizen("Ada");
		UUID b = citizen("Bo");
		seat(a, b, null);
		Government.state().chairStreak = 1;
		nominationOpens();
		votingOpens();
		List<Election.Transition> done = advanceToEnd();
		assertEquals(a, Government.chair());
		assertEquals(b, Government.viceChair());
		assertEquals(2, Government.state().chairStreak);
		assertTrue(done.get(0).result().offices.get(Office.CHAIR).note.contains("sitting Chair"));
	}

	@Test
	void noCandidatesAndNoChairLetsTheClerkAppointTheLongestPlayed() {
		UUID b = citizen("Bo");
		UUID c = citizen("Cy");
		playHours(c, 40);
		nominationOpens();
		votingOpens();
		List<Election.Transition> done = advanceToEnd();
		assertEquals(c, Government.chair());
		assertEquals(b, Government.judge());
		assertTrue(done.get(0).result().offices.get(Office.CHAIR).note.contains("clerk"));
	}

	@Test
	void theViceChairTakesTheChairBeforeTheClerkAppointsAnyoneToIt() {
		UUID a = citizen("Ada");
		UUID b = citizen("Bo");
		playHours(a, 50);
		seat(null, b, null);
		nominationOpens();
		votingOpens();
		advanceToEnd();
		assertEquals(b, Government.chair());
		assertEquals(a, Government.judge());
	}

	@Test
	void aNationNobodyIsEligibleForKeepsAnEmptyChairAndRetriesSoon() {
		newcomer("Ned");
		nominationOpens();
		votingOpens();
		advanceToEnd();
		assertNull(Government.chair());
		assertEquals(Schedule.VACANT_TERM_MS, Election.timeLeft(now));
	}

	@Test
	void aSingleChairCandidateWinsUnopposedAndKeepsTheirFee() {
		UUID a = citizen("Ada");
		UUID b = citizen("Bo");
		UUID c = citizen("Cy");
		seat(a, null, null);
		nominationOpens();
		long before = Coins.purse(b);
		file(b, Office.CHAIR);
		assertEquals(before - 10_000, Coins.purse(b));
		votingOpens();
		List<Election.Transition> done = advanceToEnd();
		Election.payRefunds();
		assertEquals(b, Government.chair());
		assertEquals(before - 10_000, Coins.purse(b));
		assertEquals("Unopposed.", done.get(0).result().offices.get(Office.CHAIR).note);
		assertNotNull(c);
	}

	@Test
	void aTieGoesToTheLongerPlayer() {
		UUID a = citizen("Ada");
		UUID b = citizen("Bo");
		UUID c = citizen("Cy");
		UUID d = citizen("Di");
		playHours(b, 50);
		nominationOpens();
		file(a, Office.CHAIR);
		file(b, Office.CHAIR);
		votingOpens();
		vote(c, Office.CHAIR, a);
		vote(d, Office.CHAIR, b);
		advanceToEnd();
		assertEquals(b, Government.chair());
		assertEquals(a, Government.viceChair());
	}

	@Test
	void zeroVotesFallBackToTheLongerPlayer() {
		UUID a = citizen("Ada");
		UUID b = citizen("Bo");
		citizen("Cy");
		playHours(b, 30);
		nominationOpens();
		file(a, Office.CHAIR);
		file(b, Office.CHAIR);
		votingOpens();
		advanceToEnd();
		assertEquals(b, Government.chair());
		assertEquals(a, Government.viceChair());
	}

	@Test
	void withTooFewVotersTheBallotsAreIgnoredAndPlaytimeDecides() {
		UUID a = citizen("Ada");
		UUID b = citizen("Bo");
		playHours(b, 30);
		nominationOpens();
		file(a, Office.CHAIR);
		file(b, Office.CHAIR);
		votingOpens();
		vote(a, Office.CHAIR, a);
		vote(b, Office.CHAIR, a);
		List<Election.Transition> done = advanceToEnd();
		assertEquals(b, Government.chair());
		assertTrue(done.get(0).result().offices.get(Office.CHAIR).note.contains("Too few voters"));
	}

	@Test
	void anOfflineWinnerTakesOfficeAndTheViceCoversOnlyAfterSeventyTwoHours() {
		UUID a = citizen("Ada");
		UUID b = citizen("Bo");
		UUID c = citizen("Cy");
		nominationOpens();
		file(a, Office.CHAIR);
		file(b, Office.CHAIR);
		votingOpens();
		vote(c, Office.CHAIR, a);
		vote(b, Office.CHAIR, a);
		everyone.remove(a);
		Citizens.seen(a, now - 5 * DAY);
		advanceToEnd();
		assertEquals(a, Government.chair());
		pass(71 * HOUR);
		assertEquals(a, Government.chair());
		pass(2 * HOUR);
		assertEquals(b, Government.chair());
		Citizens.seen(a, now);
		assertEquals(a, Government.chair());
	}

	@Test
	void ballotsCanBeChangedUntilVotingEndsAndFollowTheRules() {
		UUID a = citizen("Ada");
		UUID b = citizen("Bo");
		UUID c = citizen("Cy");
		UUID fresh = newcomer("Newt");
		nominationOpens();
		file(a, Office.CHAIR);
		file(b, Office.CHAIR);
		assertNotNull(Election.vote(c, Office.CHAIR, a, now));
		votingOpens();
		assertNotNull(Election.vote(fresh, Office.CHAIR, a, now));
		assertNotNull(Election.vote(c, Office.CHAIR, c, now));
		vote(c, Office.CHAIR, a);
		vote(c, Office.CHAIR, b);
		assertEquals(b, Election.ballot(c, Office.CHAIR));
		assertEquals(1, Election.turnout());
		assertNull(Election.ballot(c, Office.JUDGE));
	}

	@Test
	void filingRules() {
		UUID a = citizen("Ada");
		UUID fresh = newcomer("Newt");
		UUID poor = citizen("Pia");
		UUID removed = citizen("Rex");
		assertNotNull(Election.file(a, Office.CHAIR, null, now));
		nominationOpens();
		assertNotNull(Election.file(fresh, Office.CHAIR, null, now));
		playHours(fresh, 20);
		assertNotNull(Election.file(fresh, Office.CHAIR, null, now));
		Government.state().removed.put(removed, now - 10 * DAY);
		assertNotNull(Election.file(removed, Office.CHAIR, null, now));
		Government.state().removed.put(removed, now - 31 * DAY);
		assertNull(Election.file(removed, Office.JUDGE, null, now));
		assertNotNull(Election.file(removed, Office.CHAIR, null, now));
		file(a, Office.CHAIR);
		assertNotNull(Election.file(a, Office.JUDGE, null, now));
		Coins.take(poor, Coins.purse(poor), com.civilcraft.economy.Reason.ADMIN, "test");
		assertNotNull(Election.file(poor, Office.CHAIR, null, now));
		assertEquals(2, Election.candidates(Office.CHAIR).size() + Election.candidates(Office.JUDGE).size());
	}

	@Test
	void aChairMayServeTwoTermsInARowButNotThree() {
		UUID a = citizen("Ada");
		seat(a, null, null);
		Government.state().chairStreak = 2;
		nominationOpens();
		assertNotNull(Election.file(a, Office.CHAIR, null, now));
		assertNull(Election.file(a, Office.JUDGE, null, now));
	}

	@Test
	void theDictatorCannotStandAndTheElectionEndsTheirRule() {
		UUID a = citizen("Ada");
		UUID b = citizen("Bo");
		UUID c = citizen("Cy");
		seat(b, null, null);
		Government.state().dictator = a;
		assertNull(Government.chair());
		nominationOpens();
		assertNotNull(Election.file(a, Office.CHAIR, null, now));
		votingOpens();
		advanceToEnd();
		assertNull(Government.dictator());
		assertEquals(b, Government.chair());
		assertFalse(Government.isDictator(a));
		assertNotNull(c);
	}

	@Test
	void aSittingJudgeWhoWinsTheChairLeavesTheBench() {
		UUID a = citizen("Ada");
		UUID b = citizen("Bo");
		UUID c = citizen("Cy");
		UUID d = citizen("Di");
		seat(null, null, a);
		nominationOpens();
		file(a, Office.CHAIR);
		file(b, Office.CHAIR);
		votingOpens();
		vote(c, Office.CHAIR, a);
		vote(d, Office.CHAIR, a);
		advanceToEnd();
		assertEquals(a, Government.chair());
		assertNotEquals(a, Government.judge());
	}

	@Test
	void adminSteppingMovesThroughEachPhaseAndCountsOnTheWay() {
		assertEquals(List.of(Phase.NOMINATION), Election.stepTo(Phase.NOMINATION, now).stream().map(Election.Transition::entered).toList());
		assertEquals(List.of(Phase.VOTING, Phase.TERM), Election.stepTo(Phase.TERM, now).stream().map(Election.Transition::entered).toList());
		assertEquals(now + Schedule.VACANT_TERM_MS, Government.state().phaseEnd);
	}
}
