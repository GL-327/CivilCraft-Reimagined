package com.civilcraft.settlement.scan;

import java.util.List;

/**
 * A room that passed every check, as saved with its chunk. Scores are worked out later from these facts, because a bed
 * or a table that two rooms share is only paid for once and that needs the whole settlement in view.
 *
 * @param key the lowest packed cell inside, the same for every chunk that finds the room
 * @param types distinct block types in its walls that count toward variety
 * @param palette those types sorted and joined, to tell copies of one room apart from real variety
 */
public record Room(long key, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, int volume, int centreY, int types,
		String palette, List<Spot> beds, List<Spot> workstations, List<Spot> containers, List<Spot> decor) {
	/** The footprint (smaller side first) and height, so a room turned a quarter still matches its copy. */
	public String shape() {
		int a = maxX - minX + 1;
		int b = maxZ - minZ + 1;
		return Math.min(a, b) + "x" + Math.max(a, b) + "x" + (maxY - minY + 1);
	}

	public boolean touches(int x, int y, int z) {
		return x >= minX - 1 && x <= maxX + 1 && y >= minY - 1 && y <= maxY + 1 && z >= minZ - 1 && z <= maxZ + 1;
	}
}
