package com.civilcraft.core.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import org.junit.jupiter.api.Test;

class LoreTest {
	@Test
	void wrapsAtSpacesAndKeepsEveryWord() {
		String text = "Each node opens more of the custom recipes and needs the node before it and some resources.";
		List<String> lines = Lore.wrap("&7", text);
		assertTrue(lines.size() > 1);
		StringBuilder joined = new StringBuilder();
		for (String line : lines) {
			assertTrue(line.startsWith("&7"));
			assertTrue(line.length() - 2 <= Lore.WIDTH, line);
			joined.append(joined.length() > 0 ? " " : "").append(line.substring(2));
		}
		assertEquals(text, joined.toString());
	}

	@Test
	void aWordLongerThanALineStaysWhole() {
		assertEquals(List.of("&7a", "&7bbbbbbbbbbbb", "&7c"), Lore.wrap("&7", "a bbbbbbbbbbbb c", 5));
	}

	@Test
	void cutsToTheLinesAskedForAndSaysThereWasMore() {
		List<String> lines = Lore.wrap("&8", "one two three four five six", 8, 2);
		assertEquals(List.of("&8one two", "&8three..."), lines);
		assertEquals(List.of("&8one two"), Lore.wrap("&8", "one two", 8, 2));
	}

	@Test
	void emptyTextIsNoLines() {
		assertEquals(List.of(), Lore.wrap("&7", "   "));
	}

	@Test
	void squaresLightWhatIsDone() {
		assertEquals("&b\u25A0&b\u25A0&8\u25A0 &f2&7/3", Lore.squares(2, 3, "&b"));
	}
}