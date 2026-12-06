package com.civilcraft.settlement.scan;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * Can a player walk from inside a room to open ground? Moves are what a player can do without building: step up one
 * block, drop up to three, never climb or swim. Defeats rooms sealed in rock or sky, and rooms on stilts.
 */
final class Reach {
	enum Result {
		OK, UNREACHABLE, FLOATING, INCOMPLETE
	}

	private static final int MAX_VISITED = 2500;
	/** A few open cells are a pit or a doorstep; open ground is more than that. */
	private static final int MIN_OUTSIDE = 4;
	private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
	private static final int[] DY = {0, 1, -1, -2, -3};

	private final Grid grid;
	private boolean unknown;

	Reach(Grid grid) {
		this.grid = grid;
	}

	Result from(int sx, int sy, int sz, Set<Long> inside) {
		unknown = false;
		Set<Long> seen = new HashSet<>();
		ArrayDeque<long[]> queue = new ArrayDeque<>();
		queue.add(new long[]{sx, sy, sz});
		seen.add(Cells.pack(sx, sy, sz));
		int outside = 0;
		boolean grounded = false;
		while (!queue.isEmpty() && seen.size() <= MAX_VISITED) {
			long[] at = queue.poll();
			int x = (int) at[0];
			int y = (int) at[1];
			int z = (int) at[2];
			if (!inside.contains(Cells.pack(x, y, z)) && y + 1 >= grid.top(x, z)) {
				outside++;
				grounded |= onGround(x, y, z);
				if (outside >= MIN_OUTSIDE && grounded) {
					return Result.OK;
				}
			}
			for (int[] step : STEPS) {
				for (int dy : DY) {
					int nx = x + step[0];
					int nz = z + step[1];
					int ny = y + dy;
					if (!canMove(x, y, z, nx, ny, nz, dy) || !seen.add(Cells.pack(nx, ny, nz))) {
						continue;
					}
					queue.add(new long[]{nx, ny, nz});
					break;
				}
			}
		}
		if (unknown) {
			return Result.INCOMPLETE;
		}
		return outside == 0 ? Result.UNREACHABLE : Result.FLOATING;
	}

	/** Open, with a block to stand on, and headroom. */
	boolean standable(int x, int y, int z) {
		return passable(x, y, z) && passable(x, y + 1, z) && cell(x, y - 1, z).supports();
	}

	private boolean canMove(int x, int y, int z, int nx, int ny, int nz, int dy) {
		if (!standable(nx, ny, nz)) {
			return false;
		}
		if (dy > 0) {
			// Jumping up needs room above the starting block, and to come down onto the step.
			return passable(x, y + 2, z) && passable(nx, ny + 1, nz);
		}
		// Walking off an edge: the space beside you at your own height must be open too.
		return dy == 0 || passable(nx, y, nz) && passable(nx, y + 1, nz);
	}

	private boolean passable(int x, int y, int z) {
		return cell(x, y, z).passable();
	}

	private Cell cell(int x, int y, int z) {
		Cell cell = grid.cell(x, y, z);
		unknown |= cell.kind() == Kind.UNKNOWN;
		return cell;
	}

	/**
	 * Solid ground four deep, over a mass of it rather than a thin pillar. A room on a column of cobblestone reaches
	 * open sky and nothing else, and would pass as reachable without this.
	 */
	private boolean onGround(int x, int y, int z) {
		for (int depth = 1; depth <= 4; depth++) {
			if (cell(x, y - depth, z).kind() != Kind.SOLID) {
				return false;
			}
		}
		int solid = 0;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (cell(x + dx, y - 4, z + dz).kind() == Kind.SOLID) {
					solid++;
				}
			}
		}
		return solid >= 7;
	}
}
