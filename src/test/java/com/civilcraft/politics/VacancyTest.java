package com.civilcraft.politics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.politics.State.Party;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Seats that empty between elections and parties that lose their leader refill themselves. */
class VacancyTest extends PoliticsFixture {
	@Test
	void anEmptyJudgeSeatIsFilledByTheClerkAfterADay() {
		UUID a = citizen("Ada");
		UUID b = citizen("Bo");
		UUID c = citizen("Cy");
		UUID d = citizen("Di");
		playHours(d, 40);
		seat(a, b, c);
		Impeachment.vacate(c);
		Vacancies.tick(now);
		assertNull(Government.judge());
		pass(23 * HOUR);
		Vacancies.tick(now);
		assertNull(Government.judge());
		pass(2 * HOUR);
		Vacancies.tick(now);
		assertEquals(d, Government.judge());
		assertEquals(a, Government.chair());
	}

	@Test
	void aChairWhoHasLeftIsReplacedByTheViceChairAndANewViceIsAppointed() {
		UUID a = citizen("Ada");
		UUID b = citizen("Bo");
		UUID c = citizen("Cy");
		UUID d = citizen("Di");
		seat(a, b, c);
		everyone.remove(a);
		Citizens.seen(a, now - 15 * DAY);
		Vacancies.tick(now);
		assertEquals(b, Government.state().chair);
		assertTrue(Government.state().chairActing);
		assertNull(Government.state().vice);
		pass(25 * HOUR);
		Vacancies.tick(now);
		Vacancies.tick(now);
		assertEquals(d, Government.state().vice);
		assertNotEquals(a, Government.state().chair);
	}

	@Test
	void theClerkNeverFillsASeatWithSomeoneWhoIsNotAllowedToStand() {
		UUID a = citizen("Ada");
		citizen("Bo");
		seat(null, null, a);
		newcomer("Ned");
		Vacancies.tick(now);
		pass(25 * HOUR);
		Vacancies.tick(now);
		assertNotEquals("Ned", Citizens.name(Government.state().chair));
	}

	@Test
	void noSeatIsFilledDuringAnElection() {
		UUID a = citizen("Ada");
		seat(null, null, null);
		nominationOpens();
		Vacancies.tick(now);
		pass(25 * HOUR);
		Vacancies.tick(now);
		assertNull(Government.state().chair);
		assertNotEquals(null, a);
	}

	private Party party(UUID leader, UUID second, UUID third) {
		assertNull(Parties.startFounding(leader, "Lodge Folk", 0, List.of(second, third), now));
		assertNull(Parties.acceptFounding(second, now));
		assertNull(Parties.acceptFounding(third, now));
		return Parties.of(leader);
	}

	@Test
	void aPartyWhoseLeaderHasLeftPassesTheLeadToTheLongestPlayedActiveMember() {
		UUID a = citizen("Ann");
		UUID b = citizen("Ben");
		UUID c = citizen("Cat");
		playHours(c, 60);
		Party party = party(a, b, c);
		everyone.remove(a);
		Citizens.seen(a, now - 15 * DAY);
		Parties.tick(now);
		assertEquals(c, party.leader);
	}

	@Test
	void aPartyNobodyHasVisitedForSixWeeksIsDissolved() {
		UUID a = citizen("Ann");
		UUID b = citizen("Ben");
		UUID c = citizen("Cat");
		party(a, b, c);
		everyone.clear();
		for (UUID id : List.of(a, b, c)) {
			Citizens.seen(id, now - 50 * DAY);
		}
		Parties.tick(now);
		assertNull(Parties.of(a));
	}
}
