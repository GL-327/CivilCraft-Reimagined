package com.civilcraft.settlement.scan;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Finds rooms by flood fill from a starting cell. Every cell the fill touches is remembered, so a chunk's worth of
 * seeds costs about as much as the covered space in it, however many seeds land in the same room.
 */
public final class RoomFinder {
	/** The answer for one seed. At most one of the fields is set; all empty means the space is open or too big to be a room. */
	public record Outcome(Room room, Reject reject, boolean incomplete) {
		static final Outcome OPEN = new Outcome(null, null, false);
		static final Outcome INCOMPLETE = new Outcome(null, null, true);
	}

	private static final int[][] FACES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

	private final Grid grid;
	private final Claim claim;
	private final Reach reach;
	private final Set<Long> visited = new HashSet<>();
	private int reads;

	public RoomFinder(Grid grid, Claim claim) {
		this.grid = grid;
		this.claim = claim;
		this.reach = new Reach(grid);
	}

	public boolean seen(long cell) {
		return visited.contains(cell);
	}

	/** Block reads made so far, for the scan budget. */
	public int reads() {
		return reads;
	}

	public Outcome find(int sx, int sy, int sz) {
		Map<Long, Cell> inside = new HashMap<>();
		Map<Long, Cell> walls = new HashMap<>();
		ArrayDeque<Long> queue = new ArrayDeque<>();
		long start = Cells.pack(sx, sy, sz);
		inside.put(start, grid.cell(sx, sy, sz));
		queue.add(start);
		boolean beyondClaim = false;
		while (!queue.isEmpty()) {
			long at = queue.poll();
			int x = Cells.x(at);
			int y = Cells.y(at);
			int z = Cells.z(at);
			// Touching a cell an earlier fill gave up on means this is the same open space; rooms are closed, so they never meet one.
			if (y >= grid.top(x, z) || inside.size() > RoomRules.MAX_VOLUME || at != start && visited.contains(at)) {
				visited.addAll(inside.keySet());
				return Outcome.OPEN;
			}
			beyondClaim |= !claim.contains(x, z);
			for (int[] face : FACES) {
				int nx = x + face[0];
				int ny = y + face[1];
				int nz = z + face[2];
				long next = Cells.pack(nx, ny, nz);
				if (inside.containsKey(next) || walls.containsKey(next)) {
					continue;
				}
				reads++;
				Cell cell = grid.cell(nx, ny, nz);
				if (cell.kind() == Kind.UNKNOWN) {
					visited.addAll(inside.keySet());
					return Outcome.INCOMPLETE;
				}
				if (cell.kind().isOpen()) {
					inside.put(next, cell);
					queue.add(next);
				} else {
					walls.put(next, cell);
				}
			}
		}
		visited.addAll(inside.keySet());
		return judge(inside, walls, beyondClaim);
	}

	private Outcome judge(Map<Long, Cell> inside, Map<Long, Cell> walls, boolean beyondClaim) {
		if (beyondClaim || walls.keySet().stream().anyMatch(wall -> !claim.contains(Cells.x(wall), Cells.z(wall)))) {
			return reject(Reject.EDGE);
		}
		int space = 0;
		long key = Long.MAX_VALUE;
		int minX = Integer.MAX_VALUE;
		int minY = Integer.MAX_VALUE;
		int minZ = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int maxY = Integer.MIN_VALUE;
		int maxZ = Integer.MIN_VALUE;
		double sumX = 0;
		double sumZ = 0;
		for (long cell : inside.keySet()) {
			int x = Cells.x(cell);
			int y = Cells.y(cell);
			int z = Cells.z(cell);
			Kind kind = inside.get(cell).kind();
			if (kind == Kind.AIR || kind == Kind.OPEN) {
				space++;
			}
			key = Math.min(key, cell);
			minX = Math.min(minX, x);
			minY = Math.min(minY, y);
			minZ = Math.min(minZ, z);
			maxX = Math.max(maxX, x);
			maxY = Math.max(maxY, y);
			maxZ = Math.max(maxZ, z);
			sumX += x;
			sumZ += z;
		}
		if (space < RoomRules.MIN_AIR) {
			return reject(Reject.TOO_SMALL);
		}

		long centre = centre(inside.keySet(), sumX / inside.size(), sumZ / inside.size());
		if (centre == Long.MIN_VALUE) {
			return reject(Reject.CRAMPED);
		}
		int floorColumns = floorColumns(inside.keySet());
		if (floorColumns < RoomRules.MIN_FLOOR) {
			return reject(Reject.CRAMPED);
		}
		if (walls.values().stream().noneMatch(cell -> cell.kind() == Kind.PASSAGE)) {
			return reject(Reject.NO_DOOR);
		}
		int cx = Cells.x(centre);
		int cy = Cells.y(centre);
		int cz = Cells.z(centre);
		if (grid.light(cx, cy, cz) < RoomRules.MIN_LIGHT) {
			return reject(Reject.DARK);
		}

		Map<String, Integer> wallBlocks = new HashMap<>();
		Map<String, Integer> varietyBlocks = new HashMap<>();
		for (Cell wall : walls.values()) {
			wallBlocks.merge(wall.block(), 1, Integer::sum);
			if (wall.feature() != Feature.WORKSTATION && wall.feature() != Feature.CONTAINER) {
				varietyBlocks.merge(wall.block(), 1, Integer::sum);
			}
		}
		Reject shell = RoomRules.shell(wallBlocks, walls.size());
		if (shell != null) {
			return reject(shell);
		}

		Reach.Result way = reach.from(cx, cy, cz, inside.keySet());
		if (way == Reach.Result.INCOMPLETE) {
			return Outcome.INCOMPLETE;
		}
		if (way != Reach.Result.OK) {
			return reject(way == Reach.Result.FLOATING ? Reject.FLOATING : Reject.UNREACHABLE);
		}

		Set<String> types = RoomRules.variety(varietyBlocks, walls.size());
		List<Spot> beds = new ArrayList<>();
		List<Spot> workstations = new ArrayList<>();
		List<Spot> containers = new ArrayList<>();
		List<Spot> decor = new ArrayList<>();
		for (Map.Entry<Long, Cell> cell : inside.entrySet()) {
			collect(cell.getKey(), cell.getValue(), beds, workstations, containers, decor);
		}
		for (Map.Entry<Long, Cell> wall : walls.entrySet()) {
			collect(wall.getKey(), wall.getValue(), beds, workstations, containers, decor);
		}
		Room room = new Room(key, minX, minY, minZ, maxX, maxY, maxZ, space, cy, types.size(), String.join("|", types),
			beds, workstations, containers, decor);
		return new Outcome(room, null, false);
	}

	/** The standable cell nearest the middle of the room, or {@link Long#MIN_VALUE} when there is none. */
	private long centre(Set<Long> inside, double middleX, double middleZ) {
		long best = Long.MIN_VALUE;
		double bestDistance = Double.MAX_VALUE;
		for (long cell : inside) {
			int x = Cells.x(cell);
			int y = Cells.y(cell);
			int z = Cells.z(cell);
			if (!reach.standable(x, y, z)) {
				continue;
			}
			double distance = (x - middleX) * (x - middleX) + (z - middleZ) * (z - middleZ);
			if (distance < bestDistance || distance == bestDistance && cell < best) {
				best = cell;
				bestDistance = distance;
			}
		}
		return best;
	}

	private int floorColumns(Set<Long> inside) {
		Set<Long> columns = new HashSet<>();
		for (long cell : inside) {
			if (reach.standable(Cells.x(cell), Cells.y(cell), Cells.z(cell))) {
				columns.add(Cells.pack(Cells.x(cell), 0, Cells.z(cell)));
			}
		}
		return columns.size();
	}

	private static void collect(long pos, Cell cell, List<Spot> beds, List<Spot> workstations, List<Spot> containers, List<Spot> decor) {
		Spot spot = new Spot(pos, cell.block());
		switch (cell.feature()) {
			case BED -> beds.add(spot);
			case WORKSTATION -> workstations.add(spot);
			case CONTAINER -> containers.add(spot);
			case DECORATION -> decor.add(spot);
			default -> {
			}
		}
	}

	private static Outcome reject(Reject reason) {
		return new Outcome(null, reason, false);
	}
}
