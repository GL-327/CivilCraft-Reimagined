package com.civilcraft.settlement.scan;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * The scan of one chunk, one column at a time so the caller can spread it over many ticks. Rooms are seeded only from
 * covered space (under a roof or the ground), which is what keeps open fields from costing anything.
 */
public final class Survey {
	/** How far below the top of a column to look for rooms: tall towers and basements, not deep caves. */
	public static final int BAND = 64;

	private static final String PATH = "minecraft:dirt_path";
	private static final String STONE_BRICKS = "minecraft:stone_bricks";
	private static final String GRAVEL = "minecraft:gravel";
	private static final String FARMLAND = "minecraft:farmland";
	private static final String BELL = "minecraft:bell";
	private static final int NIGHT_LIGHT = 8;
	private static final int LEVEL_DIFFERENCE = 2;
	private static final int MAX_PEN = 300;
	private static final int MIN_PEN = 12;
	private static final int MIN_ANIMALS = 4;
	private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

	private final Grid grid;
	private final Claim claim;
	private final RoomFinder finder;
	private final ChunkResult result = new ChunkResult();
	private int reads;
	private boolean incomplete;

	public Survey(Grid grid, Claim claim) {
		this.grid = grid;
		this.claim = claim;
		this.finder = new RoomFinder(grid, claim);
	}

	/** Block reads so far. */
	public int reads() {
		return reads + finder.reads();
	}

	/** True when part of the chunk's surroundings was not loaded; the result is then not worth keeping. */
	public boolean incomplete() {
		return incomplete;
	}

	public void column(int x, int z) {
		if (!claim.contains(x, z)) {
			return;
		}
		int top = grid.top(x, z);
		if (top == Integer.MAX_VALUE) {
			// The chunk went away in the middle of the count.
			incomplete = true;
			return;
		}
		result.columns++;
		if (grid.light(x, top, z) >= NIGHT_LIGHT) {
			result.lit++;
		}
		surface(x, top, z);
		for (int y = top - 1; y >= Math.max(grid.minY(), top - BAND); y--) {
			reads++;
			Cell cell = grid.cell(x, y, z);
			if (cell.kind() == Kind.UNKNOWN) {
				incomplete = true;
				return;
			}
			if (cell.block().equals(BELL)) {
				result.bell = true;
			}
			if (cell.kind().isOpen() && !finder.seen(Cells.pack(x, y, z))) {
				record(finder.find(x, y, z));
			}
		}
	}

	/** Call once after the last column. */
	public ChunkResult finish(int chunkX, int chunkZ) {
		Set<Long> counted = new HashSet<>();
		for (long animal : grid.animals(chunkX, chunkZ)) {
			if (!counted.contains(animal) && claim.contains(Cells.x(animal), Cells.z(animal))) {
				pen(animal, counted);
			}
		}
		return result;
	}

	private void record(RoomFinder.Outcome outcome) {
		if (outcome.incomplete()) {
			incomplete = true;
		} else if (outcome.room() != null) {
			result.rooms.add(outcome.room());
		} else if (outcome.reject() != null) {
			result.rejects.merge(outcome.reject().name(), 1, Integer::sum);
		}
	}

	/**
	 * Road blocks and farmland. A road block must sit on solid ground, so a stone brick roof over a room is no road, and
	 * gravel only counts beside a path, so natural gravel patches do not.
	 */
	private void surface(int x, int top, int z) {
		Cell ground = grid.cell(x, top - 1, z);
		reads += 2;
		if (ground.block().equals(FARMLAND) && grid.cell(x, top, z).feature() == Feature.CROP) {
			result.crops++;
		}
		boolean paved = ground.block().equals(PATH) || ground.block().equals(STONE_BRICKS);
		if (!paved && ground.block().equals(GRAVEL)) {
			for (int[] side : SIDES) {
				int nx = x + side[0];
				int nz = z + side[1];
				paved |= grid.cell(nx, grid.top(nx, nz) - 1, nz).block().equals(PATH);
			}
			reads += 8;
		}
		if (paved && grid.cell(x, top - 2, z).kind() == Kind.SOLID && onTheLevel(x, top, z)) {
			result.roads++;
		}
	}

	/**
	 * Roads lie level with the land beside them. The edge of a stone brick roof stands over solid wall, but drops away
	 * on the outside, which is how it is told from a road. Neighbours that are not loaded give the benefit of the doubt.
	 */
	private boolean onTheLevel(int x, int top, int z) {
		reads += 4;
		for (int[] side : SIDES) {
			int other = grid.top(x + side[0], z + side[1]);
			if (other != Integer.MAX_VALUE && Math.abs(other - top) > LEVEL_DIFFERENCE) {
				return false;
			}
		}
		return true;
	}

	/** A pen is a fenced patch of ground with at least four animals on it; open fields are too big to count. */
	private void pen(long animal, Set<Long> counted) {
		int y = Cells.y(animal);
		Set<Long> region = new HashSet<>();
		ArrayDeque<Long> queue = new ArrayDeque<>();
		region.add(animal);
		queue.add(animal);
		while (!queue.isEmpty()) {
			if (region.size() > MAX_PEN) {
				counted.addAll(region);
				return;
			}
			long at = queue.poll();
			for (int[] side : SIDES) {
				int nx = Cells.x(at) + side[0];
				int nz = Cells.z(at) + side[1];
				long next = Cells.pack(nx, y, nz);
				if (region.contains(next)) {
					continue;
				}
				reads++;
				Kind kind = grid.cell(nx, y, nz).kind();
				if (kind == Kind.UNKNOWN) {
					incomplete = true;
					return;
				}
				if (kind.isOpen() && kind != Kind.FENCE) {
					region.add(next);
					queue.add(next);
				}
			}
		}
		counted.addAll(region);
		int animals = 0;
		long lowest = Long.MAX_VALUE;
		for (long cell : region) {
			animals += grid.animalsAt(Cells.x(cell), y, Cells.z(cell));
			lowest = Math.min(lowest, cell);
		}
		if (region.size() >= MIN_PEN && animals >= MIN_ANIMALS) {
			result.pens.add(lowest);
		}
	}
}
