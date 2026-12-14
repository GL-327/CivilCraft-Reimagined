package com.civilcraft.core.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class WrapTest {
	@Test
	void wrapsAtWordBoundariesWithoutCountingCodes() {
		List<String> lines = Wrap.lines("&7one two &#ff0000three four five", 14);
		assertEquals(List.of("&7one two &#ff0000three", "&#ff0000four five"), lines);
	}

	@Test
	void colourCarriesOntoTheNextLine() {
		List<String> lines = Wrap.lines("&aalpha beta gamma delta", 11);
		assertEquals(List.of("&aalpha beta", "&agamma delta"), lines);
	}

	@Test
	void everyLineStaysWithinTheWidth() {
		String text = "Throw yourself forward on a gust of wind. You take no fall damage from the jump and keep going.";
		for (String line : Wrap.lines("&7" + text)) {
			assertTrue(Wrap.visibleLength(line) <= Wrap.WIDTH, line);
		}
	}

	@Test
	void resetClearsTheCarry() {
		assertEquals(List.of("&cred &rplain", "next"), Wrap.lines("&cred &rplain next", 13));
	}
}
