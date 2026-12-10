package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class JailbreakTest {
	@Test
	void thePoolHasFifteenDistinctChallengesAndFiveAreDrawn() {
		assertEquals(15, Jailbreak.POOL.size());
		Set<String> ids = new HashSet<>();
		Jailbreak.POOL.forEach(challenge -> assertTrue(ids.add(challenge.id()), challenge.id()));
		assertEquals(5, Jailbreak.DRAWN);
		assertTrue(Jailbreak.POOL.size() >= Jailbreak.DRAWN * 2, "enough left over that two players rarely draw the same five");
	}

	@Test
	void everyChallengeIsFoundByItsId() {
		Jailbreak.POOL.forEach(challenge -> assertNotNull(Jailbreak.byId(challenge.id())));
	}

	@Test
	void aNewPlayerHasTheDisplayOnAndIsStillBound() {
		AssistantData data = new AssistantData();
		assertTrue(data.ui);
		assertFalse(data.free);
		assertTrue(data.charadrius.isEmpty());
	}
}
