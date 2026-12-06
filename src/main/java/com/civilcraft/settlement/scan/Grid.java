package com.civilcraft.settlement.scan;

/** The blocks the scanner reads. The game implements it over a level; tests implement it over a small array. */
public interface Grid {
	Cell cell(int x, int y, int z);

	/** Block light, 0 to 15. */
	int light(int x, int y, int z);

	/** The first y above the highest block that stops movement in this column; cells at or above it see the sky. */
	int top(int x, int z);

	int minY();

	/** Passive animals standing in this chunk, as packed cells. */
	default long[] animals(int chunkX, int chunkZ) {
		return new long[0];
	}

	default int animalsAt(int x, int y, int z) {
		return 0;
	}
}
