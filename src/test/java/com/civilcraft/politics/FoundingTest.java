package com.civilcraft.politics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.data.JsonStore;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** A brand new server and what happens with no admin: the government gets seated and keeps itself filled. */
class FoundingTest extends PoliticsFixture {
	final List<String> heard = new ArrayList<>();

	@Override
	boolean foundingElection() {
		return true;
	}

	@BeforeEach
	void listen() {
		ActLog.broadcaster = heard::add;
	}

	@AfterEach
	void hush() {
		ActLog.broadcaster = text -> {
		};
	}

	private void restart() {
		JsonStore.saveAll();
		JsonStore.loadAll(dir);
	}

	@Test
	void aFreshServerOpensItsFirstElectionAtOnce() {
		assertEquals(Phase.NOMINATION, Government.phase());
		assertEquals(48 * HOUR, Election.timeLeft(now));
		assertNull(Government.chair());
	}

	@Test
	void aFreshServerReachesASeatedGovernmentWithNoAdminAction() {
		UUID a = citizen("Ada");
		UUID b = citizen("Bo");
		UUID c = citizen("Cy");
		UUID d = citizen("Di");
		playHours(c, 60);
		playHours(a, 40);
		playHours(d, 30);
		// Nobody files and nobody votes.
		pass(48 * HOUR);
		assertEquals(Phase.VOTING, Election.advance(now).get(0).entered());
		pass(48 * HOUR);
		List<Election.Transition> done = Election.advance(now);
		assertEquals(Phase.TERM, done.get(0).entered());
		assertEquals(c, Government.chair());
		assertEquals(a, Government.judge());
		assertEquals(d, Government.viceChair());
		assertNotNull(b);
		assertTrue(done.get(0).result().offices.get(Office.CHAIR).note.contains("clerk"));
		// The full term follows, and the next election is a normal one.
		assertEquals(10 * DAY, Election.timeLeft(now));
	}

	@Test
	void aServerWithNobodyEligibleKeepsTryingAndSeatsTheFirstCitizenToQualify() {
		pass(48 * HOUR);
		Election.advance(now);
		pass(48 * HOUR);
		Election.advance(now);
		assertNull(Government.chair());
		assertEquals(Phase.TERM, Government.phase());
		assertEquals(Schedule.VACANT_TERM_MS, Election.timeLeft(now));
		Vacancies.tick(now);
		UUID late = citizen("Late");
		pass(23 * HOUR);
		Vacancies.tick(now);
		assertNull(Government.chair());
		pass(2 * HOUR);
		Vacancies.tick(now);
		assertEquals(late, Government.chair());
		assertTrue(heard.stream().anyMatch(text -> text.contains("by the clerk")));
	}

	@Test
	void aRestartMidElectionResumesWithoutRepeatingAnything() {
		UUID a = citizen("Ada");
		UUID b = citizen("Bo");
		UUID c = citizen("Cy");
		file(a, Office.CHAIR);
		file(b, Office.CHAIR);
		pass(20 * HOUR);
		restart();
		assertTrue(Election.advance(now).isEmpty());
		assertEquals(2, Election.candidates(Office.CHAIR).size());
		pass(28 * HOUR);
		assertEquals(List.of(Phase.VOTING), Election.advance(now).stream().map(Election.Transition::entered).toList());
		vote(c, Office.CHAIR, a);
		restart();
		assertTrue(Election.advance(now).isEmpty());
		pass(48 * HOUR);
		List<Election.Transition> done = Election.advance(now);
		assertEquals(1, done.size());
		assertEquals(Phase.TERM, done.get(0).entered());
		restart();
		assertTrue(Election.advance(now).isEmpty());
		assertEquals(1, Government.state().chairStreak);
	}

	@Test
	void votingThatEndedWhileTheServerWasDownStaysOpenOnceForAGrace() {
		UUID a = citizen("Ada");
		UUID b = citizen("Bo");
		UUID c = citizen("Cy");
		file(a, Office.CHAIR);
		file(b, Office.CHAIR);
		pass(48 * HOUR);
		Election.advance(now);
		pass(5 * DAY);
		restart();
		assertTrue(Election.advance(now).isEmpty());
		assertEquals(Phase.VOTING, Government.phase());
		assertEquals(Schedule.CATCHUP_GRACE_MS, Election.timeLeft(now));
		assertEquals(1, heard.stream().filter(text -> text.contains("ran out while the server was off")).count());
		restart();
		assertTrue(Election.advance(now).isEmpty());
		assertEquals(1, heard.stream().filter(text -> text.contains("ran out while the server was off")).count());
		vote(c, Office.CHAIR, b);
		pass(Schedule.CATCHUP_GRACE_MS);
		List<Election.Transition> done = Election.advance(now);
		assertEquals(1, done.size());
		assertEquals(b, Government.chair());
	}

	@Test
	void remindersGoOutOnceBeforeAStageCloses() {
		pass(35 * HOUR);
		assertNull(Election.reminder(now));
		pass(HOUR);
		String text = Election.reminder(now);
		assertNotNull(text);
		assertTrue(text.contains("Nominations close in"));
		assertNull(Election.reminder(now));
		restart();
		pass(HOUR);
		assertNull(Election.reminder(now));
		pass(11 * HOUR);
		Election.advance(now);
		assertNull(Election.reminder(now));
		pass(36 * HOUR);
		assertTrue(Election.reminder(now).contains("Voting closes in"));
	}
}
