package com.civilcraft.mobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NameplateModeTest {
	@Test
	void cyclesThroughAllThree() {
		assertEquals(NameplateMode.ALWAYS, NameplateMode.CLOSE.next());
		assertEquals(NameplateMode.OFF, NameplateMode.ALWAYS.next());
		assertEquals(NameplateMode.CLOSE, NameplateMode.OFF.next());
	}

	@Test
	void closeUsesSixteenBlocksWithAMargin() {
		assertTrue(NameplateMode.CLOSE.shows(16 * 16, false));
		assertFalse(NameplateMode.CLOSE.shows(17 * 17, false));
		assertTrue(NameplateMode.CLOSE.shows(17 * 17, true));
		assertFalse(NameplateMode.CLOSE.shows(19 * 19, true));
	}

	@Test
	void offNeverShows() {
		assertFalse(NameplateMode.OFF.shows(0, true));
	}
}
