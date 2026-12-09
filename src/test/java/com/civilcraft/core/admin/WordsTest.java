package com.civilcraft.core.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.text.Txt;
import java.util.List;
import org.junit.jupiter.api.Test;

class WordsTest {
	@Test
	void anAmpersandStaysAnAmpersand() {
		// Without the guard "&c" turns the rest red and the two characters vanish.
		assertEquals("Salt world", Txt.of("Salt &cworld").getString());
		String shown = Txt.of(Words.plain("Salt &cworld & more &#ff0000")).getString();
		assertEquals("Salt &cworld & more &#ff0000", shown.replace("\u200c", ""));
	}

	@Test
	void plainTextIsLeftAlone() {
		assertEquals("cca coins give GL327 500", Words.plain("cca coins give GL327 500"));
	}

	@Test
	void titleLiftsTheFirstLetter() {
		assertEquals("Settier", Words.title("settier"));
		assertEquals("A", Words.title("a"));
		assertEquals("", Words.title(""));
	}

	@Test
	void tailKeepsTheEnd() {
		assertEquals("cca coins", Words.tail("cca coins", 30));
		assertEquals("...hij", Words.tail("abcdefghij", 6));
		assertEquals(30, Words.tail("cca skills set GL327 mining 12345678", 30).length());
		assertTrue(Words.tail("cca skills set GL327 mining 12345678", 30).endsWith("mining 12345678"));
	}

	@Test
	void wrapBreaksAtSpaces() {
		assertEquals(List.of("one two", "three four", "five"), Words.wrap("one two three four five", 10));
		assertEquals(List.of("short"), Words.wrap("short", 10));
		assertEquals(List.of("exactly ten"), Words.wrap("exactly ten", 11));
	}

	@Test
	void wrapCutsAWordThatIsLongerThanALine() {
		assertEquals(List.of("ab", "cdefg", "hijkl", "mn op"), Words.wrap("ab cdefghijklmn op", 5));
		assertEquals(List.of("abcde", "fghij"), Words.wrap("abcdefghij", 5));
	}

	@Test
	void wrapOfNothingIsOneEmptyLine() {
		assertEquals(List.of(""), Words.wrap("", 10));
	}
}
