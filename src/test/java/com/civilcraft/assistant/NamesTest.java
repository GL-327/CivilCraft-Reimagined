package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NamesTest {
	@Test
	void aNameKeepsLettersDigitsAndSpacesOnly() {
		assertEquals("Nova", Assistant.cleanName("  Nova  "));
		assertEquals("Big Dawg", Assistant.cleanName("&cBig   Dawg"));
		assertEquals("Mica", Assistant.cleanName("\u00a7lMica"));
		assertEquals("Nova", Assistant.cleanName("&#ff00aaNova"));
		assertEquals("", Assistant.cleanName("[]{}<>"));
		assertEquals("", Assistant.cleanName(null));
		assertTrue(Assistant.cleanName("a very long name that goes on and on").length() <= Assistant.NAME_LENGTH);
	}

	@Test
	void theNewWaysOfSpeakingAreThere() {
		for (String style : new String[] {"tsundere", "thug", "pirate"}) {
			assertNotNull(Personality.find(style), style);
		}
	}

	@Test
	void aWrongCodeOpensNothing() {
		assertFalse(Rest.matches(""));
		assertFalse(Rest.matches("000000"));
		assertFalse(Rest.matches("letmein"));
	}
}