package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class MovesTest {
	@Test
	void everyMoveTheBriefNamesCanBeAskedFor() {
		assertEquals(List.of("twirl", "hop", "nod", "sway", "stretch", "yawn", "wander", "cross", "home"), List.copyOf(Moves.ALL.keySet()));
		assertNotNull(Moves.of(" Twirl "));
		assertNull(Moves.of("backflip"));
		assertNull(Moves.of(null));
	}

	@Test
	void eachMoveIsOneSheKnows() {
		Moves.ALL.forEach((name, move) -> {
			assertEquals(name, move.direction().move());
			assertEquals(Direction.Place.OUT, move.direction().place());
			// A walk goes through her stage; anything else is a movement of her body.
			assertTrue(Stage.WALKS.contains(name) || Motion.of(name) != Motion.IDLE, name);
			assertTrue(move.lines().size() >= 2, name);
		});
	}

	@Test
	void sheCannotBeWorkedLikeAPuppet() {
		RateLimit limit = new RateLimit(Moves.GAP_MILLIS);
		java.util.UUID sam = new java.util.UUID(0, 1);
		assertTrue(limit.tryAcquire(sam, 0));
		assertEquals(false, limit.tryAcquire(sam, Moves.GAP_MILLIS - 1));
		assertTrue(limit.tryAcquire(sam, Moves.GAP_MILLIS));
		assertNotEquals("", Moves.names());
		assertTrue(Moves.names().endsWith(" and home"));
	}

	@Test
	void aWalkThatGoesNowhereIsNotAnnounced() {
		assertNotNull(Moves.nowhere("home", 0, 60, true));
		assertNull(Moves.nowhere("home", 30, 60, true));
		assertNotNull(Moves.nowhere("cross", 0, 60, false));
		assertNull(Moves.nowhere("cross", 0, 60, true));
		assertNotNull(Moves.nowhere("wander", 0, 0, true));
		assertNull(Moves.nowhere("wander", 0, 60, true));
		assertNull(Moves.nowhere("twirl", 0, 0, false));
		assertNull(Moves.nowhere(null, 0, 0, false));
	}
}
