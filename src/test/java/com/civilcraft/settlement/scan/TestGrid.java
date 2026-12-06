package com.civilcraft.settlement.scan;

import java.util.HashMap;
import java.util.Map;

/** A small hand-built world for scanner tests. Ground fills y 0 to 3, so open ground is at y 4; outside the box it carries on as it is at the edge. */
class TestGrid implements Grid {
	static final int GROUND = 3;
	static final int FLOOR = GROUND + 1;
	static final Cell STONE = Cell.solid("minecraft:stone");
	static final Cell PLANKS = Cell.solid("minecraft:oak_planks");
	static final Cell BRICKS = Cell.solid("minecraft:stone_bricks");
	static final Cell SPRUCE = Cell.solid("minecraft:spruce_planks");
	static final Cell GLASS = Cell.solid("minecraft:glass");
	static final Cell DIRT = Cell.solid("minecraft:dirt");
	static final Cell DOOR = Cell.of(Kind.PASSAGE, "minecraft:oak_door");

	private final int width;
	private final int depth;
	private final int height;
	private final Map<Long, Cell> cells = new HashMap<>();
	int lightLevel = 15;
	long[] animals = new long[0];
	Map<Long, Integer> animalAt = new HashMap<>();

	TestGrid(int width, int depth, int height) {
		this.width = width;
		this.depth = depth;
		this.height = height;
		fill(0, 0, 0, width - 1, GROUND, depth - 1, STONE);
	}

	void set(int x, int y, int z, Cell cell) {
		cells.put(Cells.pack(x, y, z), cell);
	}

	void fill(int x0, int y0, int z0, int x1, int y1, int z1, Cell cell) {
		for (int x = x0; x <= x1; x++) {
			for (int y = y0; y <= y1; y++) {
				for (int z = z0; z <= z1; z++) {
					set(x, y, z, cell);
				}
			}
		}
	}

	/** A closed box: walls on the edge of a w by d footprint, {@code h} blocks of air inside, and a roof on top; the top row of the walls is roof material. Door in the middle of the low-z wall. */
	void house(int x, int z, int w, int d, int h, Cell walls, Cell roof) {
		fill(x, FLOOR, z, x + w - 1, FLOOR + h - 2, z + d - 1, walls);
		fill(x, FLOOR + h - 1, z, x + w - 1, FLOOR + h - 1, z + d - 1, roof);
		fill(x + 1, FLOOR, z + 1, x + w - 2, FLOOR + h - 1, z + d - 2, Cell.AIR);
		fill(x, FLOOR + h, z, x + w - 1, FLOOR + h, z + d - 1, roof);
		set(x + w / 2, FLOOR, z, DOOR);
		set(x + w / 2, FLOOR + 1, z, DOOR);
	}

	@Override
	public Cell cell(int x, int y, int z) {
		if (y < 0) {
			return STONE;
		}
		Cell cell = cells.get(Cells.pack(Math.clamp(x, 0, width - 1), Math.min(y, height), Math.clamp(z, 0, depth - 1)));
		return cell != null ? cell : Cell.AIR;
	}

	@Override
	public int light(int x, int y, int z) {
		return lightLevel;
	}

	@Override
	public int top(int x, int z) {
		for (int y = height; y >= 0; y--) {
			Kind kind = cell(x, y, z).kind();
			if (kind == Kind.SOLID || kind == Kind.PASSAGE || kind == Kind.FENCE || kind == Kind.FLUID) {
				return y + 1;
			}
		}
		return 0;
	}

	@Override
	public int minY() {
		return 0;
	}

	@Override
	public long[] animals(int chunkX, int chunkZ) {
		return animals;
	}

	@Override
	public int animalsAt(int x, int y, int z) {
		return animalAt.getOrDefault(Cells.pack(x, y, z), 0);
	}

	/** Scans every column and returns the chunk's result. */
	ChunkResult survey(Claim claim) {
		Survey survey = new Survey(this, claim);
		for (int x = 0; x < width; x++) {
			for (int z = 0; z < depth; z++) {
				survey.column(x, z);
			}
		}
		return survey.finish(0, 0);
	}
}
