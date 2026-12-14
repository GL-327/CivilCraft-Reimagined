package com.civilcraft.politics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SuccessionTest extends PoliticsFixture {
	@Test
	void aMayorGoneForAMonthIsFollowedByAStewardAndThenByAMember() {
		UUID mayor = citizen("Mayor");
		UUID steward = citizen("Steward");
		UUID member = citizen("Member");
		playHours(member, 500);
		assertNull(Succession.heir(mayor, List.of(steward), List.of(member), now), "the Mayor is here");

		everyone.remove(mayor);
		pass(29 * DAY);
		assertNull(Succession.heir(mayor, List.of(steward), List.of(member), now), "a month is not over");
		pass(2 * DAY);
		assertEquals(steward, Succession.heir(mayor, List.of(steward), List.of(member), now), "a steward comes before someone who played more");
		assertEquals(member, Succession.heir(mayor, List.of(), List.of(member), now));
		assertNull(Succession.heir(mayor, List.of(), List.of(), now), "nobody is left to take over");
	}

	@Test
	void aMayorFromBeforeTheRecordsIsLeftAlone() {
		UUID member = citizen("Member");
		assertNull(Succession.heir(UUID.randomUUID(), List.of(), List.of(member), now));
	}
}
