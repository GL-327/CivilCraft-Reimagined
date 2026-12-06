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
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CoupTest extends PoliticsFixture {
	static final BlockPos SEAT = new BlockPos(0, 64, 0);

	UUID leader;
	UUID chair;
	UUID vice;
	UUID judge;
	List<UUID> party = new ArrayList<>();

	@BeforeEach
	void people() {
		leader = citizen("Leader");
		party.add(leader);
		for (int i = 0; i < 7; i++) {
			party.add(citizen("Rebel" + i));
		}
		chair = citizen("Chair");
		vice = citizen("Vice");
		judge = citizen("Judge");
		seat(chair, vice, judge);
		Coins.give(leader, 1_000_000, com.civilcraft.economy.Reason.ADMIN, "test");
		pass(8 * DAY);
	}

	private String start(int size) {
		return Coup.start(leader, party.subList(0, size), SEAT, false, now);
	}

	/** One tick a second for the given number of seconds. */
	private Coup.Outcome hold(int seconds, int members, int defenders) {
		Coup.Outcome last = Coup.Outcome.ONGOING;
		for (int i = 0; i < seconds && last == Coup.Outcome.ONGOING; i++) {
			pass(1000);
			last = Coup.tick(now, members, defenders);
		}
		return last;
	}

	@Test
	void startingCostsAMillionAndNeedsFourPlayers() {
		long purse = Coins.purse(leader);
		assertNotNull(start(3));
		assertEquals(purse, Coins.purse(leader));
		assertNull(start(4));
		assertEquals(purse - 1_000_000, Coins.purse(leader));
		assertNotNull(Coup.current());
		assertNotNull(start(4));
	}

	@Test
	void notDuringAnElectionOrWithinSevenDaysOfATermStartOrAnAttempt() {
		Government.state().phase = Phase.NOMINATION;
		assertNotNull(start(4));
		Government.state().phase = Phase.VOTING;
		assertNotNull(start(4));
		Government.state().phase = Phase.TERM;
		Government.state().termStart = now - 6 * DAY;
		assertNotNull(start(4));
		Government.state().termStart = now - 8 * DAY;
		Government.state().lastCoupAt = now - 6 * DAY;
		assertNotNull(start(4));
		Government.state().lastCoupAt = now - 8 * DAY;
		assertNull(start(4));
	}


	@Test
	void notWhenNominationsOpenBeforeTheWindowCouldClose() {
		Government.state().phaseEnd = now + 29 * 60_000L;
		assertNotNull(start(4));
		Government.state().phaseEnd = now + 31 * 60_000L;
		assertNull(start(4));
	}
	@Test
	void holdingTheZoneForTenMinutesMakesTheLeaderDictator() {
		assertNull(start(4));
		assertEquals(Coup.Outcome.ONGOING, hold(599, 4, 0));
		assertEquals(Coup.Outcome.SUCCESS, hold(5, 4, 0));
		assertEquals(leader, Government.dictator());
		assertNull(Government.chair());
		assertNull(Government.viceChair());
		assertNull(Government.judge());
		assertEquals(leader, Government.ruler());
		assertEquals("Dictator", Government.title(leader));
		assertNull(Coup.current());
	}

	@Test
	void fewerThanTwoConspiratorsInsideDoesNotCount() {
		assertNull(start(4));
		assertEquals(Coup.Outcome.ONGOING, hold(900, 1, 0));
		assertEquals(0, Coup.current().heldMs);
		assertEquals(Coup.Outcome.SUCCESS, hold(700, 2, 0));
	}

	@Test
	void aDefenderInsideTheZonePausesTheTimerWithoutResettingIt() {
		assertNull(start(4));
		hold(300, 4, 0);
		long held = Coup.current().heldMs;
		hold(600, 4, 1);
		assertEquals(held, Coup.current().heldMs);
		assertEquals(Coup.Outcome.SUCCESS, hold(301, 4, 0));
	}

	@Test
	void theCoupFailsWhenTheWindowClosesTooEarly() {
		long purse = Coins.purse(leader);
		assertNull(start(4));
		assertEquals(Coup.Outcome.FAILURE, hold(1801, 4, 1));
		assertNull(Government.dictator());
		assertEquals(chair, Government.chair());
		assertEquals(purse - 1_000_000, Coins.purse(leader));
		assertNotNull(Coup.canStart(leader, party.subList(0, 4), now));
		pass(13 * DAY);
		assertNotNull(Coup.canStart(leader, party.subList(0, 4), now));
		pass(2 * DAY);
		Government.state().phaseEnd = now + 5 * DAY;
		assertNull(Coup.canStart(leader, party.subList(0, 4), now));
	}

	@Test
	void aDefenderMustBeOutsideTheCoup() {
		assertNotNull(Coup.defend(chair));
		assertNull(start(4));
		assertNotNull(Coup.defend(party.get(1)));
		assertNull(Coup.defend(chair));
		assertTrue(Coup.current().defenders.contains(chair));
	}

	@Test
	void theDictatorRulesWithinTheirLimits() {
		fundTreasury(1_000_000);
		start(4);
		hold(700, 4, 0);
		long purse = Coins.purse(leader);
		assertNull(Coup.takeCut(leader));
		assertEquals(purse + 100_000, Coins.purse(leader));
		assertEquals(900_000, Treasury.national().balance());
		assertNotNull(Coup.takeCut(leader));
		assertNull(Coup.rename(leader, "The Iron Seat"));
		assertEquals("The Iron Seat", Government.state().plaque);
		assertNotNull(Coup.rename(chair, "Mine"));
		assertNull(Taxes.set(leader, Taxes.Kind.CARAVAN, 1200, now));
		assertNotNull(Powers.setInterest(leader, 151));
		assertNull(Powers.setInterest(leader, 150));
		assertNotNull(Court.open(judge, party.get(1), now));
	}

	@Test
	void theDictatorEndsWhenAnElectionCompletes() {
		start(4);
		hold(700, 4, 0);
		Government.state().chairStreak = 1;
		assertNotNull(Government.dictator());
		Election.stepTo(Phase.NOMINATION, now);
		assertNotNull(Government.dictator());
		Election.stepTo(Phase.TERM, now);
		assertNull(Government.dictator());
		assertEquals(chair, Government.chair());
	}

	@Test
	void theDictatorEndsAfterSeventyTwoOfflineHours() {
		start(4);
		hold(700, 4, 0);
		everyone.remove(leader);
		pass(71 * HOUR);
		Coup.checkDictator(now);
		assertNotNull(Government.dictator());
		pass(2 * HOUR);
		Coup.checkDictator(now);
		assertNull(Government.dictator());
		assertEquals(chair, Government.chair());
		assertEquals(judge, Government.judge());
	}

	@Test
	void aRevolutionCostsLessButNeedsSixPlayers() {
		start(4);
		hold(700, 4, 0);
		UUID rebel = party.get(1);
		Government.state().termStart = now - 30 * DAY;
		Government.state().phaseEnd = now + 12 * DAY;
		pass(8 * DAY);
		long purse = Coins.purse(rebel);
		assertNotNull(Coup.start(rebel, party.subList(1, 6), SEAT, false, now));
		assertNull(Coup.start(rebel, party.subList(1, 7), SEAT, false, now));
		assertEquals(purse - 500_000, Coins.purse(rebel));
		assertTrue(Coup.current().revolution);
		assertEquals(Coup.Outcome.SUCCESS, hold(700, 6, 0));
		assertEquals(rebel, Government.dictator());
	}

	@Test
	void theDictatorCannotStartACoupAgainstThemselves() {
		start(4);
		hold(700, 4, 0);
		assertNotNull(Coup.canStart(leader, party.subList(0, 6), now));
		assertFalse(Government.isChair(leader));
	}

	@Test
	void aCoupPaidFromThePartyFundLeavesThePurseAlone() {
		Parties.reset();
		Treasury.account("party:x").give(1_000_000, com.civilcraft.economy.Reason.ADMIN, "test");
		State.Party fundParty = new State.Party();
		fundParty.id = "x";
		fundParty.name = "Fund";
		fundParty.leader = leader;
		fundParty.members.add(leader);
		Government.state().parties.add(fundParty);
		long purse = Coins.purse(leader);
		assertNull(Coup.start(leader, party.subList(0, 4), SEAT, true, now));
		assertEquals(purse, Coins.purse(leader));
		assertEquals(0, Treasury.account("party:x").balance());
	}
}
