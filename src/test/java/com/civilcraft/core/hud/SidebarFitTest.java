package com.civilcraft.core.hud;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

class SidebarFitTest {
	private static final int C = Sidebar.CORE;
	private static final int D = Sidebar.DETAIL;
	private static final int G = Sidebar.GAP;
	private static final int H = Sidebar.HEADING;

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

	@Test
	void headingsGiveWayAfterDetailsButBeforePlainLines() {
		int[] kinds = {H, C, D, G, H, C, D};
		boolean[] all = {true, true, true, true, true, true, true};
		assertArrayEquals(new boolean[] {true, true, true, false, true, true, false}, Sidebar.fit(kinds, all, 5));
		assertArrayEquals(new boolean[] {true, true, false, false, true, true, false}, Sidebar.fit(kinds, all, 4));
		assertArrayEquals(new boolean[] {true, true, false, false, false, true, false}, Sidebar.fit(kinds, all, 3));
	}

	@Test
	void onlyTheLinesUnderAHeadingAreSetIn() {
		assertEquals(" Purse", Sidebar.indent(C, Component.literal("Purse")).getString());
		assertEquals(" Credit", Sidebar.indent(D, Component.literal("Credit")).getString());
		assertEquals("Research", Sidebar.indent(H, Component.literal("Research")).getString());
	}

	@Test
	void whenOneGapMustGoTheyAllGo() {
		int[] kinds = {H, C, G, H, C, G, H, C};
		boolean[] all = {true, true, true, true, true, true, true, true};
		assertArrayEquals(new boolean[] {true, true, false, true, true, false, true, true}, Sidebar.fit(kinds, all, 7));
		assertArrayEquals(all, Sidebar.fit(kinds, all, 8));
	}
}
