package com.civilcraft.core.gui;

/**
 * Where icons go so that a light gray pane always sits between two of them. Rows count from 0 at the top, so a
 * menu's icons start on row 1, under the top bar.
 */
public final class Layout {
	/** The most icons one row takes. */
	public static final int PER_ROW = 5;

	private Layout() {
	}

	/** Slots for up to five icons centred in one row: one in the middle, two either side of it, five edge to edge. */
	public static int[] row(int row, int count) {
		int n = Math.clamp(count, 0, PER_ROW);
		int[] slots = new int[n];
		for (int i = 0; i < n; i++) {
			slots[i] = row * 9 + 5 - n + i * 2;
		}
		return slots;
	}

	/** Slots for {@code count} icons from {@code firstRow} down. Rows carry an even share and each is centred: seven icons are four over three. */
	public static int[] grid(int firstRow, int count) {
		return grid(firstRow, count, 1);
	}

	/** As {@link #grid(int, int)}, with {@code step} rows from one row of icons to the next: 2 leaves a row of panes between. */
	public static int[] grid(int firstRow, int count, int step) {
		int rows = rows(count);
		int perRow = (count + rows - 1) / rows;
		int[] slots = new int[Math.max(0, count)];
		int at = 0;
		for (int r = 0; at < count; r++) {
			for (int slot : row(firstRow + r * step, Math.min(perRow, count - at))) {
				slots[at++] = slot;
			}
		}
		return slots;
	}

	/** How many rows {@code count} icons need. */
	public static int rows(int count) {
		return Math.max(1, (count + PER_ROW - 1) / PER_ROW);
	}

	/** How tall a menu is that shows {@code count} icons between its two bars. */
	public static int height(int count) {
		return Math.min(rows(count), 4) + 2;
	}

	/** The slot of entry {@code index} in a list that fills its rows from the left, starting on {@code firstRow}. */
	public static int list(int firstRow, int index) {
		return (firstRow + index / PER_ROW) * 9 + index % PER_ROW * 2;
	}
}
