package com.civilcraft.core.gui;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LayoutTest {
	@Test
	void aRowIsCentredWithAGapBetweenIcons() {
		assertArrayEquals(new int[] {13}, Layout.row(1, 1));
		assertArrayEquals(new int[] {12, 14}, Layout.row(1, 2));
		assertArrayEquals(new int[] {11, 13, 15}, Layout.row(1, 3));
		assertArrayEquals(new int[] {10, 12, 14, 16}, Layout.row(1, 4));
		assertArrayEquals(new int[] {9, 11, 13, 15, 17}, Layout.row(1, 5));
		assertEquals(5, Layout.row(1, 9).length);
		assertEquals(0, Layout.row(1, 0).length);
	}

	@Test
	void aGridSharesItsIconsEvenlyOverTheRows() {
		assertArrayEquals(new int[] {10, 12, 14, 16, 20, 22, 24}, Layout.grid(1, 7));
		assertArrayEquals(new int[] {10, 12, 14, 16, 29, 31, 33}, Layout.grid(1, 7, 2));
		assertArrayEquals(new int[] {9, 11, 13, 15, 17, 19, 21, 23, 25}, Layout.grid(1, 9));
		assertEquals(0, Layout.grid(1, 0).length);
	}

	@Test
	void noTwoIconsEverTouchSideBySide() {
		for (int count = 1; count <= 4 * Layout.PER_ROW; count++) {
			Set<Integer> used = new HashSet<>();
			for (int slot : Layout.grid(1, count)) {
				assertTrue(used.add(slot), "slot used twice for " + count);
			}
			assertEquals(count, used.size());
			for (int slot : used) {
				boolean sameRowNeighbour = slot % 9 != 8 && used.contains(slot + 1);
				assertTrue(!sameRowNeighbour, "slots " + slot + " and " + (slot + 1) + " touch for " + count);
			}
			assertTrue(used.stream().allMatch(slot -> slot >= 9 && slot < 45), "an icon left the middle rows for " + count);
		}
	}

	@Test
	void aListFillsRowsFromTheLeftOnEvenColumns() {
		assertEquals(9, Layout.list(1, 0));
		assertEquals(17, Layout.list(1, 4));
		assertEquals(18, Layout.list(1, 5));
		assertEquals(44, Layout.list(1, 19));
	}

	@Test
	void aMenuIsAsTallAsItsIconsNeed() {
		assertEquals(3, Layout.height(0));
		assertEquals(3, Layout.height(5));
		assertEquals(4, Layout.height(6));
		assertEquals(6, Layout.height(20));
		assertEquals(6, Layout.height(99));
	}
}
