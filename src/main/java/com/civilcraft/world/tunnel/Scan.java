package com.civilcraft.world.tunnel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * A snapshot of blocks in a box, by block id, with no game objects in it so it can be built, degraded and tested
 * anywhere. Coordinates are local: 0 to size-1 on each axis.
 */
public final class Scan {
	/** A station standing in the box. A prop is either a block or a villager with this profession. */
	public record Prop(int x, int y, int z, String label, @Nullable String block, @Nullable String profession, float yaw) {
	}

	public final int sx;
	public final int sy;
	public final int sz;
	/** World y of the bottom layer, so a copy can be built at the same height as the place it was taken from. */
	public final int minY;
	/** The column and ground height of the point the scan was taken around. */
	public final int centreX;
	public final int centreY;
	public final int centreZ;
	public final List<Prop> props;

	final List<String> palette = new ArrayList<>(List.of(Palette.AIR));
	final int[] cells;
	private final Map<String, Integer> index = new HashMap<>(Map.of(Palette.AIR, 0));

	public Scan(int sx, int sy, int sz, int minY, int centreX, int centreY, int centreZ, List<Prop> props) {
		this.sx = sx;
		this.sy = sy;
		this.sz = sz;
		this.minY = minY;
		this.centreX = centreX;
		this.centreY = centreY;
		this.centreZ = centreZ;
		this.props = props;
		this.cells = new int[sx * sy * sz];
	}

	public Scan(int sx, int sy, int sz) {
		this(sx, sy, sz, 0, sx / 2, 0, sz / 2, List.of());
	}

	int at(int x, int y, int z) {
		return (y * sz + z) * sx + x;
	}

	public boolean inside(int x, int y, int z) {
		return x >= 0 && y >= 0 && z >= 0 && x < sx && y < sy && z < sz;
	}

	public String get(int x, int y, int z) {
		return palette.get(cells[at(x, y, z)]);
	}

	public void set(int x, int y, int z, String id) {
		cells[at(x, y, z)] = paletteIndex(id);
	}

	int paletteIndex(String id) {
		Integer found = index.get(id);
		if (found != null) {
			return found;
		}
		palette.add(id);
		index.put(id, palette.size() - 1);
		return palette.size() - 1;
	}

	boolean isAir(int x, int y, int z) {
		return !inside(x, y, z) || cells[at(x, y, z)] == 0;
	}

	/** A copy made worse by one step of the given strength (1 to 4). */
	public Scan degrade(int depth, long seed) {
		return Degrade.pass(this, depth, seed);
	}

	/** Depth 1, then each result degraded again, up to {@code depth}. */
	public Scan degradeTo(int depth, long seed) {
		Scan scan = this;
		for (int step = 1; step <= depth; step++) {
			scan = scan.degrade(step, seed + step);
		}
		return scan;
	}

	public int solid() {
		int count = 0;
		for (int cell : cells) {
			if (cell != 0) {
				count++;
			}
		}
		return count;
	}

	/** How many different blocks the scan is built from, air not counted. */
	public int distinct() {
		Set<Integer> kinds = new HashSet<>();
		for (int cell : cells) {
			if (cell != 0) {
				kinds.add(cell);
			}
		}
		return kinds.size();
	}

	/** Blocks only one block wide from side to side: fences, panes, a single pillar. */
	public int thin() {
		int count = 0;
		for (int y = 0; y < sy; y++) {
			for (int z = 0; z < sz; z++) {
				for (int x = 0; x < sx; x++) {
					if (isAir(x, y, z)) {
						continue;
					}
					if (isAir(x - 1, y, z) && isAir(x + 1, y, z) || isAir(x, y, z - 1) && isAir(x, y, z + 1)) {
						count++;
					}
				}
			}
		}
		return count;
	}
}
