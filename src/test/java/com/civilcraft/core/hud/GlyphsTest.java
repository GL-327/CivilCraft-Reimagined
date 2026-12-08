package com.civilcraft.core.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GlyphsTest {
	@Test
	void numbersAreExact() {
		// These change every moment on the line over the hotbar, so they are the ones that must be right.
		assertEquals(42, Glyphs.width("100/100"));
		assertEquals(26, Glyphs.width("1,250"));
		assertEquals(Glyphs.width("99") + 6, Glyphs.width("100"));
	}

	@Test
	void narrowLettersAndSpacesAreNarrow() {
		assertEquals(12, Glyphs.width("   "));
		assertEquals(6, Glyphs.width("it"));
		assertEquals(0, Glyphs.width(""));
		assertEquals(18, Glyphs.width("abc"));
	}

	@Test
	void aSymbolFromTheFallbackFontIsAGuessThatNeverChanges() {
		assertEquals(Glyphs.width("❤"), Glyphs.width("❈"));
		assertEquals(Glyphs.width("❤ 1") + 6, Glyphs.width("❤ 12"));
	}
}
