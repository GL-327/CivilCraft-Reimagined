package com.civilcraft.core.hud;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import org.junit.jupiter.api.Test;

class SidebarFitTest {
	private static final int C = Sidebar.CORE;
	private static final int D = Sidebar.DETAIL;
	private static final int G = Sidebar.GAP;

	@Test
	void aGapNeedsLinesOnBothSides() {
		int[] kinds = {G, C, G, G, C, G};
		boolean[] all = {true, true, true, true, true, true};
		assertArrayEquals(new boolean[] {false, true, true, false, true, false}, Sidebar.fit(kinds, all, 15));
	}

	@Test
	void aGapBesideAHiddenLineGoesToo() {
		int[] kinds = {C, G, C};
		assertArrayEquals(new boolean[] {true, false, false}, Sidebar.fit(kinds, new boolean[] {true, true, false}, 15));
	}

	@Test
	void pastTheLimitGapsGoFirstThenDetailsThenTheRestFromTheBottom() {
		int[] kinds = {C, G, C, D, D, C};
		boolean[] all = {true, true, true, true, true, true};
		assertArrayEquals(new boolean[] {true, false, true, true, true, true}, Sidebar.fit(kinds, all, 5));
		assertArrayEquals(new boolean[] {true, false, true, true, false, true}, Sidebar.fit(kinds, all, 4));
		assertArrayEquals(new boolean[] {true, false, true, false, false, false}, Sidebar.fit(kinds, all, 2));
	}
}