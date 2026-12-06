package com.civilcraft.politics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Treasury;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CourtTest extends PoliticsFixture {
	UUID chair;
	UUID vice;
	UUID judge;
	UUID r1;
	UUID r2;
	UUID culprit;

	@BeforeEach
	void people() {
		chair = citizen("Chair");
		vice = citizen("Vice");
		judge = citizen("Judge");
		r1 = citizen("Reporter1");
		r2 = citizen("Reporter2");
		culprit = citizen("Culprit");
		seat(chair, vice, judge);
	}

	private String caseAgainst(UUID target) {
		assertNull(Court.report(r1, target, "griefing", now));
		assertNull(Court.report(r2, target, "griefing the market", now));
		assertNull(Court.open(judge, target, now));
		return Government.state().cases.get(Government.state().cases.size() - 1).id;
	}

	@Test
	void aCaseNeedsTwoDifferentReporters() {
		assertNull(Court.report(r1, culprit, "griefing", now));
		assertNotNull(Court.report(r1, culprit, "again", now));
		assertNotNull(Court.open(judge, culprit, now));
		assertNull(Court.report(r2, culprit, "griefing", now));
		assertNotNull(Court.open(r1, culprit, now));
		assertNull(Court.open(judge, culprit, now));
		assertNotNull(Court.open(judge, culprit, now));
	}

	@Test
	void reportingRules() {
		assertNotNull(Court.report(newcomer("Newt"), culprit, "x", now));
		assertNotNull(Court.report(r1, r1, "x", now));
		assertNotNull(Court.report(r1, culprit, " ", now));
		for (int i = 0; i < 3; i++) {
			assertNull(Court.report(r1, citizen("T" + i), "x", now));
		}
		assertNotNull(Court.report(r1, culprit, "x", now));
	}

	@Test
	void aFineGoesToTheTreasuryUpToFiftyThousand() {
		String id = caseAgainst(culprit);
		assertNotNull(Court.fine(judge, id, 50_001, now));
		assertNotNull(Court.fine(chair, id, 100, now));
		long purse = Coins.purse(culprit);
		assertNull(Court.fine(judge, id, 50_000, now));
		assertEquals(purse - 50_000, Coins.purse(culprit));
		assertEquals(50_000, Treasury.national().balance());
		assertNotNull(Court.fine(judge, id, 10, now));
		assertEquals(1, Government.state().fines.size());
	}

	@Test
	void aShortPurseIsFinedWhatItHolds() {
		Coins.take(culprit, Coins.purse(culprit) - 300, com.civilcraft.economy.Reason.ADMIN, "test");
		String id = caseAgainst(culprit);
		assertNull(Court.fine(judge, id, 5_000, now));
		assertEquals(300, Government.state().fines.get(0).amount);
		assertEquals(0, Coins.purse(culprit));
	}

	@Test
	void theCourtPassesThreeSentencesADay() {
		for (int i = 0; i < 3; i++) {
			UUID target = citizen("Target" + i);
			assertNull(Court.fine(judge, caseAgainst(target), 100, now));
		}
		UUID fourth = citizen("Target4");
		String id = caseAgainst(fourth);
		assertNotNull(Court.fine(judge, id, 100, now));
		pass(25 * HOUR);
		assertNull(Court.fine(judge, id, 100, now));
	}

	@Test
	void officialsAnswerToImpeachmentNotTheCourt() {
		assertNull(Court.report(r1, chair, "x", now));
		assertNull(Court.report(r2, chair, "x", now));
		assertNotNull(Court.open(judge, chair, now));
		assertNull(Court.report(r1, vice, "x", now));
		assertNull(Court.report(r2, vice, "x", now));
		assertNotNull(Court.open(judge, vice, now));
	}

	@Test
	void jailNeedsAHoldingAreaAndIsBoundedByTheConfiguredMaximum() {
		String id = caseAgainst(culprit);
		assertNotNull(Court.jail(judge, id, 10, now));
		Government.state().jail = new BlockPos(0, 64, 0);
		assertNotNull(Court.jail(judge, id, 61, now));
		assertNotNull(Court.jail(judge, id, 0, now));
		assertNull(Court.jail(judge, id, 60, now));
		assertEquals(now + 60 * 60_000L, Court.jailedUntil(culprit));
	}

	@Test
	void aSentenceKeepsCountingWhenTheJudgeLeavesOfficeAndEndsOnItsOwn() {
		Government.state().jail = new BlockPos(0, 64, 0);
		Court.jail(judge, caseAgainst(culprit), 30, now);
		seat(chair, vice, null);
		pass(29 * 60_000L);
		assertTrue(Court.jailedUntil(culprit) > now);
		pass(2 * 60_000L);
		assertTrue(Court.jailedUntil(culprit) <= now);
	}

	@Test
	void exileIsBoundedAndPardonsEndEitherSentence() {
		String id = caseAgainst(culprit);
		assertNotNull(Court.exile(judge, id, 25, now));
		assertNull(Court.exile(judge, id, 24, now));
		assertTrue(Court.exiledUntil(culprit) > now);
		assertNotNull(Court.pardon(chair, culprit));
		assertNull(Court.pardon(judge, culprit));
		assertEquals(0, Court.exiledUntil(culprit));
		assertNotNull(Court.pardon(judge, culprit));
	}

	@Test
	void dismissingACaseClearsTheReports() {
		String id = caseAgainst(culprit);
		assertNull(Court.dismiss(judge, id));
		assertTrue(Government.state().cases.isEmpty());
		assertTrue(Court.reported(now).isEmpty());
	}

	@Test
	void oldReportsLapseAfterAWeek() {
		Court.report(r1, culprit, "x", now);
		pass(8 * DAY);
		Court.report(r2, culprit, "y", now);
		assertTrue(Court.reported(now).isEmpty());
	}

	@Test
	void nobodyHoldsCourtUnderADictator() {
		Government.state().dictator = r1;
		assertNull(Government.judge());
		assertNotNull(Court.open(judge, culprit, now));
	}
}
