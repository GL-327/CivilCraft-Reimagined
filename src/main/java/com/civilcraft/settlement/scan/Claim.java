package com.civilcraft.settlement.scan;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The circle around a Cornerstone that a settlement owns, at every height. */
public record Claim(int x, int z, int radius) {
	public boolean contains(int blockX, int blockZ) {
		long dx = blockX - x;
		long dz = blockZ - z;
		return dx * dx + dz * dz <= (long) radius * radius;
	}

	/** Whether any part of the chunk is inside the circle: the nearest point of its square to the centre decides. */
	public boolean touches(int chunkX, int chunkZ) {
		return contains(Math.clamp(x, chunkX << 4, (chunkX << 4) + 15), Math.clamp(z, chunkZ << 4, (chunkZ << 4) + 15));
	}

	/** Every chunk the circle touches, nearest to the centre first. */
	public List<Long> chunks() {
		List<Long> found = new ArrayList<>();
		for (int cx = (x - radius) >> 4; cx <= (x + radius) >> 4; cx++) {
			for (int cz = (z - radius) >> 4; cz <= (z + radius) >> 4; cz++) {
				if (touches(cx, cz)) {
					found.add(Cells.chunk(cx, cz));
				}
			}
		}
		found.sort(Comparator.comparingLong(this::distanceSquared));
		return found;
	}

	private long distanceSquared(long chunk) {
		long dx = ((long) Cells.chunkX(chunk) << 4) + 8 - x;
		long dz = ((long) Cells.chunkZ(chunk) << 4) + 8 - z;
		return dx * dx + dz * dz;
	}
}
