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
	void nearIsTheDefaultAndShowsWithinTwentyFiveBlocks() {
		assertEquals(NameplateMode.CLOSE, new Nameplates.Prefs().mode);
		assertTrue(NameplateMode.CLOSE.shows(25 * 25));
		assertTrue(NameplateMode.CLOSE.shows(0));
	}

	@Test
	void hidesAsSoonAsItLeavesTheRange() {
		assertFalse(NameplateMode.CLOSE.shows(25.01 * 25.01));
		assertFalse(NameplateMode.CLOSE.shows(26 * 26));
		assertTrue(NameplateMode.ALWAYS.shows(64 * 64));
		assertFalse(NameplateMode.ALWAYS.shows(64.5 * 64.5));
	}

	@Test
	void offNeverShows() {
		assertFalse(NameplateMode.OFF.shows(0));
	}
}
