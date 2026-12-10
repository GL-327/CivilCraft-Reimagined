package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PresenceTest {
	@Test
	void atFullSizeNothingMoves() {
		assertEquals(37, Stage.screenX(37, 1));
		assertEquals(Stage.MIRROR, Stage.screenX(Stage.MIRROR, 1));
		assertEquals("mica", Stage.sized("mica", 100));
		assertEquals("mica_left_s75", Stage.sized("mica_left", 75));
	}

	@Test
	void smallerSheKeepsTheSameGapFromTheHotbarOnBothSides() {
		for (double scale : new double[] {0.75, 0.5}) {
			int tile = (int) Math.round(Stage.TILE * scale);
			// Her usual spot: her left edge just clear of the hotbar, as at full size.
			assertEquals(0, Stage.screenX(0, scale));
			// Her spot across the hotbar: her right edge as far left of the middle as her left edge is right of it.
			int left = Stage.OFFSET + Stage.screenX(Stage.MIRROR, scale);
			assertEquals(-Stage.OFFSET, left + tile);
			// Walking across, she moves steadily from one to the other.
			int halfway = Stage.screenX(Stage.MIRROR / 2, scale);
			assertTrue(halfway < 0 && halfway > Stage.screenX(Stage.MIRROR, scale));
			// Wandering out on either side covers less ground, as she is smaller.
			assertEquals((int) Math.round(40 * scale), Stage.screenX(40, scale));
		}
	}

	@Test
	void aNewPlayerStartsInWordsOnlyModeAtFullSize() {
		AssistantData data = new AssistantData();
		assertEquals(Presence.WORDS, data.appear);
		assertEquals(100, data.size);
		assertTrue(data.jiggle);
		assertTrue(data.chatty);
		assertFalse(data.bodyGranted);
		assertTrue(Presence.SIZES.contains(data.size));
	}
}
