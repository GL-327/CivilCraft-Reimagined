package com.civilcraft.politics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Treasury;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Thirteen active players: three officials and ten others, so 30% is 4 signatures and 40% turnout is 6 votes. */
class ImpeachmentTest extends PoliticsFixture {
	UUID chair;
	UUID vice;
	UUID judge;
	final List<UUID> crowd = new ArrayList<>();

	@BeforeEach
	void people() {
		chair = citizen("Chair");
		vice = citizen("Vice");
		judge = citizen("Judge");
		for (int i = 0; i < 10; i++) {
			crowd.add(citizen("P" + i));
		}
		seat(chair, vice, judge);
		pass(20 * DAY);
	}

	private void startVote(Office office) {
		assertNull(Impeachment.open(crowd.get(0), office, now));
		for (UUID id : crowd) {
			if (Impeachment.petition(office) == null) {
				break;
			}
			Impeachment.sign(id, office, now);
		}
		assertNotNull(Impeachment.poll(office));
	}

	private void cast(String pollId, int yes, int no) {
		for (int i = 0; i < yes + no; i++) {
			assertNull(Polls.vote(crowd.get(i), pollId, i < yes, now));
		}
	}

	@Test
	void aPetitionCostsCoinsAndNeedsThirtyPercentOfActivePlayersForTheChair() {
		long purse = Coins.purse(crowd.get(0));
		assertNull(Impeachment.open(crowd.get(0), Office.CHAIR, now));
		assertEquals(purse - 5_000, Coins.purse(crowd.get(0)));
		assertEquals(4, Impeachment.needed(Office.CHAIR, now));
		assertNull(Impeachment.sign(crowd.get(1), Office.CHAIR, now));
		assertNull(Impeachment.sign(crowd.get(2), Office.CHAIR, now));
		assertNotNull(Impeachment.sign(crowd.get(2), Office.CHAIR, now));
		assertNull(Impeachment.poll(Office.CHAIR));
		assertNull(Impeachment.sign(crowd.get(3), Office.CHAIR, now));
		assertNotNull(Impeachment.poll(Office.CHAIR));
		assertNull(Impeachment.petition(Office.CHAIR));
	}

	@Test
	void theViceChairNeedsThirtyAndTheJudgeTwentyFivePercent() {
		assertEquals(4, Impeachment.needed(Office.VICE_CHAIR, now));
		for (int i = 0; i < 10; i++) {
			citizen("Extra" + i);
		}
		assertEquals(7, Impeachment.needed(Office.CHAIR, now));
		assertEquals(6, Impeachment.needed(Office.JUDGE, now));
	}

	@Test
	void aJudgesPetitionStartsWithTenPercentCounted() {
		assertNull(Impeachment.open(judge, Office.CHAIR, now));
		assertEquals(1 + 2, Impeachment.count(Impeachment.petition(Office.CHAIR), now));
		assertNull(Impeachment.poll(Office.CHAIR));
		assertNull(Impeachment.sign(crowd.get(0), Office.CHAIR, now));
		assertNotNull(Impeachment.poll(Office.CHAIR));
	}

	@Test
	void guardRailsOnPetitions() {
		assertNotNull(Impeachment.open(chair, Office.CHAIR, now));
		assertNotNull(Impeachment.open(newcomer("Newt"), Office.CHAIR, now));
		assertNull(Impeachment.open(crowd.get(0), Office.CHAIR, now));
		assertNotNull(Impeachment.open(crowd.get(1), Office.CHAIR, now));
		pass(8 * DAY);
		Impeachment.expire(now);
		assertNull(Impeachment.petition(Office.CHAIR));
		assertNotNull(Impeachment.open(crowd.get(1), Office.CHAIR, now));
		pass(7 * DAY);
		assertNull(Impeachment.open(crowd.get(1), Office.CHAIR, now));
		Government.state().dictator = crowd.get(5);
		assertNotNull(Impeachment.open(crowd.get(2), Office.JUDGE, now));
	}

	@Test
	void theChairIsRemovedWithSixtyPercentYesAndFortyPercentTurnout() {
		startVote(Office.CHAIR);
		cast(Impeachment.poll(Office.CHAIR).id, 5, 1);
		pass(24 * HOUR);
		Polls.tick(now);
		assertEquals(vice, Government.chair());
		assertNull(Government.viceChair());
		assertTrue(Government.state().chairActing);
		assertEquals(now, Government.state().removed.get(chair));
		assertEquals(judge, Government.judge());
	}

	@Test
	void aVoteFailsOnTooFewYesOrTooLittleTurnout() {
		startVote(Office.CHAIR);
		cast(Impeachment.poll(Office.CHAIR).id, 2, 0);
		pass(24 * HOUR);
		Polls.tick(now);
		assertEquals(chair, Government.chair());

		startVote(Office.VICE_CHAIR);
		cast(Impeachment.poll(Office.VICE_CHAIR).id, 3, 3);
		pass(24 * HOUR);
		Polls.tick(now);
		assertEquals(vice, Government.viceChair());
	}

	@Test
	void sixtyPercentIsExactlyEnough() {
		startVote(Office.CHAIR);
		cast(Impeachment.poll(Office.CHAIR).id, 3, 2);
		assertTrue(Polls.passes(Impeachment.poll(Office.CHAIR), 10));
		Polls.vote(crowd.get(5), Impeachment.poll(Office.CHAIR).id, false, now);
		assertFalse(Polls.passes(Impeachment.poll(Office.CHAIR), 10));
	}

	@Test
	void theJudgeFallsToFiftyFivePercentAndThirtyFivePercentTurnout() {
		startVote(Office.JUDGE);
		State.Poll poll = Impeachment.poll(Office.JUDGE);
		assertEquals(55, poll.needPct);
		assertEquals(35, poll.turnoutPct);
		cast(poll.id, 4, 2);
		pass(24 * HOUR);
		Polls.tick(now);
		assertNull(Government.judge());
		assertEquals(chair, Government.chair());
	}

	@Test
	void aVoteCanBeChangedUntilItEndsAndOnlyOneIsHeldPerOfficePerTerm() {
		startVote(Office.CHAIR);
		String id = Impeachment.poll(Office.CHAIR).id;
		Polls.vote(crowd.get(0), id, true, now);
		Polls.vote(crowd.get(0), id, false, now);
		assertEquals(1, Impeachment.poll(Office.CHAIR).no.size());
		assertEquals(0, Impeachment.poll(Office.CHAIR).yes.size());
		pass(24 * HOUR);
		assertNotNull(Polls.vote(crowd.get(1), id, true, now));
		Polls.tick(now);
		assertNotNull(Impeachment.open(crowd.get(6), Office.CHAIR, now));
	}

	@Test
	void aRemovedChairCannotStandForThirtyDays() {
		startVote(Office.CHAIR);
		cast(Impeachment.poll(Office.CHAIR).id, 6, 0);
		pass(24 * HOUR);
		Polls.tick(now);
		Government.state().phase = Phase.NOMINATION;
		assertNotNull(Election.candidateProblem(chair, Office.JUDGE, now));
		pass(31 * DAY);
		assertNull(Election.candidateProblem(chair, Office.JUDGE, now));
	}

	@Test
	void anOverturnedFineIsRefundedFromTheTreasury() {
		fundTreasury(100_000);
		UUID target = crowd.get(7);
		Government.state().fines.add(fine("f1", target, 20_000));
		long purse = Coins.purse(target);
		assertNull(Polls.appeal(target, "f1", now));
		assertNotNull(Polls.appeal(target, "f1", now));
		cast(Government.state().polls.get(0).id, 4, 1);
		pass(24 * HOUR);
		Polls.tick(now);
		assertEquals(purse + 20_000, Coins.purse(target));
		assertEquals(80_000, Treasury.national().balance());
	}

	@Test
	void anAppealNeedsTwentyPercentTurnoutAndSixtyPercentYes() {
		UUID target = crowd.get(7);
		Government.state().fines.add(fine("f1", target, 20_000));
		assertNull(Polls.appeal(target, "f1", now));
		State.Poll poll = Government.state().polls.get(0);
		poll.yes.add(crowd.get(0));
		poll.yes.add(crowd.get(1));
		assertFalse(Polls.passes(poll, 13));
		poll.yes.add(crowd.get(2));
		assertTrue(Polls.passes(poll, 13));
		poll.no.addAll(crowd.subList(3, 6));
		assertFalse(Polls.passes(poll, 13));
	}

	@Test
	void anElectionDropsOpenPetitionsAndVotes() {
		assertNull(Impeachment.open(crowd.get(0), Office.CHAIR, now));
		startVote(Office.JUDGE);
		Impeachment.clear();
		assertNull(Impeachment.petition(Office.CHAIR));
		assertNull(Impeachment.poll(Office.JUDGE));
	}

	private static State.Fine fine(String id, UUID target, long amount) {
		State.Fine fine = new State.Fine();
		fine.id = id;
		fine.target = target;
		fine.amount = amount;
		fine.time = Government.now();
		return fine;
	}
}
