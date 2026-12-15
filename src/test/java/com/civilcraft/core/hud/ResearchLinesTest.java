package com.civilcraft.core.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import org.junit.jupiter.api.Test;

class ResearchLinesTest {
	private static final List<String> MISSING = List.of("&c\u2718 &f3&7/64 &fCobblestone from the quarry", "&c\u2718 &f0&7/12 &fPolished Andesite &8(kept)",
		"&c\u2718 &f1&7/2 &fIron Ingot", "&c\u2718 &61,250 coins");

	@Test
	void everyLineFitsTheSidebarWidth() {
		ResearchLines.State state = new ResearchLines.State(12, 87, "Civil Engineering Works", "&6", 3, 11, "Reinforced Concrete Foundations", false, MISSING);
		List<String> lines = ResearchLines.render(state);
		assertEquals(3, lines.size());
		for (String line : lines) {
			assertTrue(ResearchLines.visible(line) <= ResearchLines.MAX_WIDTH, line + " is " + ResearchLines.visible(line) + " wide");
		}
		assertTrue(lines.get(2).endsWith("+3"), lines.get(2));
	}

	@Test
	void aFinishedTreeShowsOnlyTheCount() {
		assertEquals(List.of("&b&lResearch &f87&7/&f87"), ResearchLines.render(new ResearchLines.State(87, 87, "", "", 0, 0, null, false, List.of())));
	}

	@Test
	void trimKeepsColourCodesAndEndsInADot() {
		assertEquals("&aabcd.", ResearchLines.trim("&aabcdefgh", 5));
		assertEquals("&aabc", ResearchLines.trim("&aabc", 5));
		assertEquals(3, ResearchLines.visible("&#ff00aaabc"));
	}
}
