package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HelmTest {
	@Test
	void sheSpeaksOnlyWhenHeLeaves() {
		assertTrue(Helm.gone(true, false));
		assertFalse(Helm.gone(false, false));
		assertFalse(Helm.gone(false, true));
		assertFalse(Helm.gone(true, true));
		// Just after a player joins she does not know whether he was there, so nothing has ended.
		assertFalse(Helm.gone(null, false));
	}

	@Test
	void sheHasSeveralThingsToSayAboutHim() {
		assertTrue(Helm.LINES.size() >= 3);
		for (String line : Helm.LINES) {
			assertFalse(Lines.fill(line, "name", "Sam").contains("{"), line);
		}
		assertTrue(Helm.GAP_TICKS >= 60 * 20);
	}
}
