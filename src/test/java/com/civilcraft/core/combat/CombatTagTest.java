package com.civilcraft.core.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CombatTagTest {
	private final Map<UUID, Long> until = new HashMap<>();
	private final UUID player = UUID.randomUUID();

	@Test
	void aHitStartsFifteenSeconds() {
		assertTrue(CombatTag.start(until, player, 1000));
		assertEquals(300, CombatTag.left(until, player, 1000));
		assertEquals(15, CombatTag.seconds(CombatTag.left(until, player, 1000)));
	}

	@Test
	void theTimeRunsOutAndRoundsUp() {
		CombatTag.start(until, player, 0);
		assertEquals(1, CombatTag.seconds(CombatTag.left(until, player, 299)));
		assertEquals(14, CombatTag.seconds(CombatTag.left(until, player, 21)));
		assertEquals(0, CombatTag.left(until, player, 300));
		assertEquals(0, CombatTag.left(until, player, 5000));
	}

	@Test
	void everyNewHitRestartsItAndOnlyTheFirstIsNews() {
		assertTrue(CombatTag.start(until, player, 0));
		assertFalse(CombatTag.start(until, player, 200));
		assertEquals(300, CombatTag.left(until, player, 200));
		// Once it has run out, the next hit is a new fight.
		assertTrue(CombatTag.start(until, player, 900));
	}

	@Test
	void expiryTakesOutOnlyThoseWhoseTimeIsUp() {
		UUID late = UUID.randomUUID();
		CombatTag.start(until, player, 0);
		CombatTag.start(until, late, 100);
		assertEquals(List.of(player), CombatTag.expire(until, 300));
		assertEquals(0, CombatTag.left(until, player, 300));
		assertEquals(100, CombatTag.left(until, late, 300));
		assertEquals(List.of(late), CombatTag.expire(until, 400));
		assertTrue(until.isEmpty());
	}

	@Test
	void someoneNeverHitIsNotInCombat() {
		assertEquals(0, CombatTag.left(until, player, 10));
		assertEquals(0, CombatTag.seconds(0));
	}
}
