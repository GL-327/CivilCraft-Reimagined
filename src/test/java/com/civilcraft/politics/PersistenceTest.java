package com.civilcraft.politics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.data.JsonStore;
import com.civilcraft.economy.Ledger;
import java.util.List;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Everything the government remembers survives a restart: save, reload from disk, and carry on. */
class PersistenceTest extends PoliticsFixture {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private void restart() {
		JsonStore.saveAll();
		JsonStore.loadAll(dir);
	}

	@Test
	void anElectionInProgressResumesAfterARestartAndCountsOnce() {
		UUID a = citizen("Ada");
		UUID b = citizen("Bo");
		UUID c = citizen("Cy");
		nominationOpens();
		file(a, Office.CHAIR);
		file(b, Office.CHAIR);
		file(c, Office.JUDGE);
		votingOpens();
		vote(c, Office.CHAIR, a);
		vote(a, Office.JUDGE, c);
		restart();
		assertEquals(Phase.VOTING, Government.phase());
		assertEquals(a, Election.ballot(c, Office.CHAIR));
		assertEquals(3, Government.state().candidates.size());
		pass(48 * HOUR);
		List<Election.Transition> done = Election.advance(now);
		assertEquals(1, done.size());
		restart();
		assertEquals(a, Government.chair());
		assertEquals(b, Government.viceChair());
		assertEquals(c, Government.judge());
		assertEquals(1, Government.state().result.offices.get(Office.CHAIR).tally.get(0).votes);
		assertTrue(Election.advance(now).isEmpty());
	}

	@Test
	void ratesPerksPartiesPollsCasesAndACoupAllComeBack() {
		UUID chair = citizen("Chair");
		UUID vice = citizen("Vice");
		UUID judge = citizen("Judge");
		UUID leader = citizen("Leader");
		UUID p2 = citizen("P2");
		UUID p3 = citizen("P3");
		seat(chair, vice, judge);
		fundTreasury(1_000_000);
		Perks.dailyUpkeep(now);
		assertNull(Taxes.set(chair, Taxes.Kind.SALES, 300, now));
		assertNull(Perks.activate(chair, Perk.DEEP_VEINS, now));
		assertNull(Perks.activate(vice, Perk.NIGHT_MARKET, now));
		assertNull(Powers.setInterest(chair, 120));
		assertNull(Parties.startFounding(leader, "Lodge", 2, List.of(p2, p3), now));
		assertNull(Parties.acceptFounding(p2, now));
		assertNull(Parties.acceptFounding(p3, now));
		Government.state().jail = new BlockPos(1, 64, 2);
		UUID culprit = citizen("Culprit");
		Court.report(p2, culprit, "griefing", now);
		Court.report(p3, culprit, "again", now);
		assertNull(Court.open(judge, culprit, now));
		assertNull(Impeachment.open(p2, Office.CHAIR, now));
		restart();
		assertEquals(300, Taxes.rate(Taxes.Kind.SALES));
		assertEquals(0.012, Government.bankInterestRate());
		assertTrue(Perks.isActive(Perk.DEEP_VEINS));
		assertTrue(Perks.isActive(Perk.NIGHT_MARKET));
		assertEquals("Lodge", Parties.of(leader).name);
		assertEquals(3, Parties.of(leader).members.size());
		assertEquals(1, Government.state().cases.size());
		assertEquals(new BlockPos(1, 64, 2), Government.state().jail);
		assertNotNull(Impeachment.petition(Office.CHAIR));
		assertEquals(2, Decisions.vetoable(now).size());
		assertNull(Powers.veto(vice, Decisions.vetoable(now).get(0).id, now));
		assertEquals(chair, Government.chair());
		Ledger.stop();
		Ledger.start(dir);
	}

	@Test
	void aCoupInProgressAndItsDictatorSurviveARestart() {
		UUID leader = citizen("Leader");
		List<UUID> party = new java.util.ArrayList<>(List.of(leader));
		for (int i = 0; i < 3; i++) {
			party.add(citizen("R" + i));
		}
		pass(8 * DAY);
		assertNull(Coup.start(leader, party, new BlockPos(5, 70, 5), false, now));
		for (int i = 0; i < 300; i++) {
			pass(1000);
			Coup.tick(now, 4, 0);
		}
		restart();
		assertEquals(new BlockPos(5, 70, 5), Coup.current().seat);
		assertEquals(300_000, Coup.current().heldMs);
		assertEquals(4, Coup.current().members.size());
		for (int i = 0; i < 301; i++) {
			pass(1000);
			Coup.tick(now, 4, 0);
		}
		restart();
		assertEquals(leader, Government.dictator());
		assertNull(Coup.current());
	}
}
