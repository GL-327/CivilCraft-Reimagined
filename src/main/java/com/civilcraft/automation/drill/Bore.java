package com.civilcraft.automation.drill;

import java.util.ArrayList;
import java.util.List;

/**
 * The shape of the tunnel a drill cuts: {@code reach} slices in a row, each {@code width} across and {@code height} up, starting
 * one block in front of the drill. The width is odd so the tunnel is centred on the drill. Cells are numbered slice by slice,
 * bottom row first, so a cursor can be saved and picked up again.
 */
public final class Bore {
	/** A cell's place as steps forward, across (to the drill's right) and up from the drill's own block. */
	public record Offset(int depth, int across, int up) {
	}

	private final int width;
	private final int height;
	private final int reach;

	public Bore(int width, int height, int reach) {
		if (width < 1 || width % 2 == 0 || height < 1 || reach < 1) {
			throw new IllegalArgumentException("A bore needs an odd width and a height and reach of at least 1");
		}
		this.width = width;
		this.height = height;
		this.reach = reach;
	}

	public static Bore of(DrillMark mark) {
		return new Bore(mark.width(), mark.height(), mark.reach());
	}

	public int slice() {
		return width * height;
	}

	public int total() {
		return slice() * reach;
	}

	public int reach() {
		return reach;
	}

	/** The cell with this number. */
	public Offset cell(int index) {
		if (index < 0 || index >= total()) {
			throw new IndexOutOfBoundsException("No cell " + index);
		}
		int inSlice = index % slice();
		return new Offset(index / slice() + 1, inSlice % width - width / 2, inSlice / width);
	}

	/** The blocks that touch the tunnel's walls, floor and ceiling at one slice. Corners are left out: they only touch an edge. */
	public List<Offset> walls(int depth) {
		int half = width / 2;
		List<Offset> out = new ArrayList<>(2 * (width + height));
		for (int up = 0; up < height; up++) {
			out.add(new Offset(depth, -half - 1, up));
			out.add(new Offset(depth, half + 1, up));
		}
		for (int across = -half; across <= half; across++) {
			out.add(new Offset(depth, across, -1));
			out.add(new Offset(depth, across, height));
		}
		return out;
	}

	/**
	 * The world position of a cell for a drill at ({@code ox}, {@code oy}, {@code oz}) facing the horizontal step
	 * ({@code fx}, {@code fz}). Across runs to the right of the way it faces.
	 */
	public static int[] place(int fx, int fz, int ox, int oy, int oz, Offset cell) {
		return new int[] {ox + fx * cell.depth() - fz * cell.across(), oy + cell.up(), oz + fz * cell.depth() + fx * cell.across()};
	}
}
