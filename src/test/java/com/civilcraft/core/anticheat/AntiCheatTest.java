package com.civilcraft.core.anticheat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AntiCheatTest {
	@Test
	void tunnellingIsNotXray() {
		// A long strip mine: a handful of diamonds in a thousand blocks.
		assertFalse(AntiCheat.suspicious(1_000, 18));
		// A lucky cave early on is too small a sample to say anything.
		assertFalse(AntiCheat.suspicious(60, 14));
		assertFalse(AntiCheat.suspicious(400, 11));
	}

	@Test
	void walkingFromOreToOreIs() {
		assertTrue(AntiCheat.suspicious(200, 40));
		assertTrue(AntiCheat.suspicious(AntiCheat.XRAY_SAMPLE, AntiCheat.XRAY_SAMPLE * AntiCheat.XRAY_SHARE + 1));
	}
}