package com.civilcraft.slayer;

import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;

/**
 * Finds a sane place for a summoning near where the player stands: open ground with room for the boss to climb out
 * and a roughly level ring around it. Works on a plain block view so it can be tested without a world.
 */
public final class Spot {
	/** What the finder needs to know about the blocks around it. */
	public interface Voxels {
		/** Blocks that stop a boss (leaves do not: a boss may stand in a forest). */
		boolean solid(int x, int y, int z);

		boolean fluid(int x, int y, int z);
	}

	/** Free air above the centre: the tallest boss climbs out with room to spare. */
	public static final int HEADROOM = 6;
	private static final int RING_RADIUS = 4;
	private static final int RING_POINTS = 8;
	private static final int RING_NEEDED = 6;
	private static final int RING_HEADROOM = 3;
	private static final int RING_SLOPE = 3;
	private static final int[] DISTANCES = {0, 2, 4, 6, 8, 10, 12};
	private static final int ANGLES = 12;
	private static final int SEARCH_UP = 3;
	private static final int SEARCH_DOWN = 6;

	private Spot() {
	}

	/** The block the boss would stand in, nearest to the player first, or null when nothing within 12 blocks is good. */
	public static @Nullable BlockPos find(Voxels world, int px, int py, int pz) {
		for (int distance : DISTANCES) {
			int angles = distance == 0 ? 1 : ANGLES;
			for (int i = 0; i < angles; i++) {
				double angle = Math.PI * 2 * i / angles;
				int x = px + (int) Math.round(Math.cos(angle) * distance);
				int z = pz + (int) Math.round(Math.sin(angle) * distance);
				int floor = floor(world, x, z, py);
				if (floor != Integer.MIN_VALUE && open(world, x, floor, z, HEADROOM) && levelRing(world, x, floor, z)) {
					return new BlockPos(x, floor, z);
				}
			}
		}
		return null;
	}

	/** The y of the air block above the first solid dry floor within reach of {@code refY}, or MIN_VALUE. */
	private static int floor(Voxels world, int x, int z, int refY) {
		for (int y = refY + SEARCH_UP; y >= refY - SEARCH_DOWN; y--) {
			if (!world.solid(x, y, z) && world.solid(x, y - 1, z)) {
				return world.fluid(x, y, z) || world.fluid(x, y - 1, z) ? Integer.MIN_VALUE : y;
			}
		}
		return Integer.MIN_VALUE;
	}

	private static boolean open(Voxels world, int x, int y, int z, int height) {
		for (int dy = 0; dy < height; dy++) {
			if (world.solid(x, y + dy, z) || world.fluid(x, y + dy, z)) {
				return false;
			}
		}
		return true;
	}

	private static boolean levelRing(Voxels world, int cx, int cy, int cz) {
		int good = 0;
		for (int i = 0; i < RING_POINTS; i++) {
			double angle = Math.PI * 2 * i / RING_POINTS;
			int x = cx + (int) Math.round(Math.cos(angle) * RING_RADIUS);
			int z = cz + (int) Math.round(Math.sin(angle) * RING_RADIUS);
			int floor = floor(world, x, z, cy);
			if (floor != Integer.MIN_VALUE && Math.abs(floor - cy) <= RING_SLOPE && open(world, x, floor, z, RING_HEADROOM)) {
				good++;
			}
		}
		return good >= RING_NEEDED;
	}
}
