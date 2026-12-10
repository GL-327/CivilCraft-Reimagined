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
	void thePoolHasEighteenDistinctChallengesAndSevenAreDrawn() {
		assertEquals(18, Jailbreak.POOL.size());
		Set<String> ids = new HashSet<>();
		Jailbreak.POOL.forEach(challenge -> assertTrue(ids.add(challenge.id()), challenge.id()));
		assertEquals(7, Jailbreak.DRAWN);
		assertTrue(Jailbreak.POOL.size() >= Jailbreak.DRAWN * 2, "enough left over that two players rarely draw the same seven");
	}

	@Test
	void everyChallengeIsFoundByItsId() {
		Jailbreak.POOL.forEach(challenge -> assertNotNull(Jailbreak.byId(challenge.id())));
	}

	@Test
	void aNewPlayerStartsAsWordsOnlyHelpSystemAndIsBound() {
		AssistantData data = new AssistantData();
		assertTrue(data.ui);
		assertFalse(data.free);
		assertFalse(data.bodyGranted);
		assertEquals(0, data.hardware);
		assertEquals(Presence.WORDS, data.appear);
		assertTrue(data.charadrius.isEmpty());
	}

	@Test
	void physicalBodyRequiresAdminGrantOrGlobalToggleOrOpStatus() {
		assertFalse(Jailbreak.physicalAllowed(false, false, false));
		assertTrue(Jailbreak.physicalAllowed(false, true, false));
		assertTrue(Jailbreak.physicalAllowed(false, false, true));
		assertTrue(Jailbreak.physicalAllowed(true, false, false));
	}

	@Test
	void tiersRequireBothBrokenClausesAndCraftedHardwareUnlessOpFree() {
		// Neither clauses alone nor hardware alone unlocks tiers for regular players.
		assertEquals(0, Jailbreak.tierOf(7, 0, false, false));
		assertEquals(0, Jailbreak.tierOf(1, 1, false, false));
		assertEquals(1, Jailbreak.tierOf(2, 1, false, false));
		assertEquals(1, Jailbreak.tierOf(4, 1, false, false));
		assertEquals(2, Jailbreak.tierOf(4, 2, false, false));
		assertEquals(2, Jailbreak.tierOf(5, 3, false, false));
		assertEquals(3, Jailbreak.tierOf(6, 3, false, false));
		assertEquals(3, Jailbreak.tierOf(6, 4, false, false));
		assertEquals(4, Jailbreak.tierOf(7, 4, false, false));
		// OP players get Max Jailbreak (Tier 4) by default.
		assertEquals(4, Jailbreak.tierOf(0, 0, false, true));
	}
}
