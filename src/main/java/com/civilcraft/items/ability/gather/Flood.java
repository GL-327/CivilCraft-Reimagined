package com.civilcraft.items.ability.gather;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;

/** Finds the blocks connected to a spot (corners count, as branches and ore veins touch diagonally). */
public final class Flood {
	private Flood() {
	}

	/** Up to {@code limit} positions that match, nearest first, reached through other matching positions. {@code start} itself is not included. */
	public static List<BlockPos> connected(BlockPos start, int limit, Predicate<BlockPos> matches) {
		List<BlockPos> found = new ArrayList<>();
		Set<BlockPos> seen = new HashSet<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		seen.add(start);
		queue.add(start);
		while (!queue.isEmpty() && found.size() < limit) {
			BlockPos at = queue.poll();
			for (int dy = -1; dy <= 1 && found.size() < limit; dy++) {
				for (int dx = -1; dx <= 1 && found.size() < limit; dx++) {
					for (int dz = -1; dz <= 1 && found.size() < limit; dz++) {
						BlockPos next = at.offset(dx, dy, dz);
						if (seen.add(next) && matches.test(next)) {
							found.add(next);
							queue.add(next);
						}
					}
				}
			}
		}
		return found;
	}
}
