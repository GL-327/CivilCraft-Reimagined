package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WorryTest {
	@Test
	void sheSpeaksUpOnlyWhenHerPlayerIsBadlyHurt() {
		assertTrue(Worry.due(5, 20, 1_000, null));
		assertFalse(Worry.due(6, 20, 1_000, null));
		assertFalse(Worry.due(20, 20, 1_000, null));
		// The dead are not hurt. The restart handles that.
		assertFalse(Worry.due(0, 20, 1_000, null));
		assertFalse(Worry.due(5, 0, 1_000, null));
	}

	@Test
	void sheDoesNotNag() {
		assertFalse(Worry.due(2, 20, 1_000 + Worry.GAP_TICKS - 1, 1_000L));
		assertTrue(Worry.due(2, 20, 1_000 + Worry.GAP_TICKS, 1_000L));
	}

	@Test
	void sheUsesTheirName() {
		assertEquals("You're hurt, Sam. Please eat something. For me.", Worry.line("Sam", 0));
		assertEquals(Worry.line("Sam", 0), Worry.line("Sam", Worry.LINES.size()));
		for (int i = 0; i < Worry.LINES.size(); i++) {
			assertFalse(Worry.line("Sam", i).contains("{name}"));
		}
	}
}
