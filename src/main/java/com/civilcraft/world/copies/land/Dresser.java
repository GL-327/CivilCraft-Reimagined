package com.civilcraft.world.copies.land;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Puts things on the ground of one chunk once it and its neighbours have ground: trees, spikes, arches, boulders. Shapes may
 * reach {@link #REACH} blocks past the chunk's edge and no further. Anything bigger belongs in {@link Land#column}.
 */
public final class Dresser {
	public static final int REACH = 15;

	public final WorldGenLevel level;
	public final RandomSource random;
	public final Land land;
	/** The corner of the chunk with the lowest numbers. */
	public final int x0;
	public final int z0;
	private final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();

	public Dresser(WorldGenLevel level, Land land, RandomSource random, int x0, int z0) {
		this.level = level;
		this.land = land;
		this.random = random;
		this.x0 = x0;
		this.z0 = z0;
	}

	/** Runs at a spot in the chunk. {@code y} is the first free block above the ground. */
	@FunctionalInterface
	public interface Spot {
		void at(int x, int y, int z);
	}

	/**
	 * Tries {@code times} random spots in the chunk whose ground is in {@code biome} (or any when it is -1). A fraction in
	 * {@code times} is a chance of one more. Spots under water are passed over.
	 */
	public void scatter(double times, int biome, Spot spot) {
		int count = (int) times + (random.nextDouble() < times - (int) times ? 1 : 0);
		for (int i = 0; i < count; i++) {
			int x = x0 + random.nextInt(16), z = z0 + random.nextInt(16);
			if (biome >= 0 && land.biome(x, z) != biome) {
				continue;
			}
			int y = top(x, z) + 1;
			if (y > level.getMinY() + 1 && level.getFluidState(at.set(x, y, z)).isEmpty()) {
				spot.at(x, y, z);
			}
		}
	}

	/** The top solid block as it was made, before anything was put on it. */
	public int top(int x, int z) {
		return level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
	}

	public boolean reaches(int x, int z) {
		return x >= x0 - REACH && x <= x0 + 15 + REACH && z >= z0 - REACH && z <= z0 + 15 + REACH;
	}

	public BlockState get(int x, int y, int z) {
		return reaches(x, z) ? level.getBlockState(at.set(x, y, z)) : Blk.AIR;
	}

	/** Sets a block wherever it is. */
	public void set(int x, int y, int z, BlockState state) {
		if (reaches(x, z) && y >= level.getMinY() && y <= level.getMaxY()) {
			level.setBlock(at.set(x, y, z), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	/** Sets a block only where there is nothing solid, so leaves never eat a trunk. */
	public void soft(int x, int y, int z, BlockState state) {
		if (reaches(x, z) && y >= level.getMinY() && y <= level.getMaxY() && level.getBlockState(at.set(x, y, z)).canBeReplaced()) {
			level.setBlock(at, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	public void post(int x, int y, int z, int height, BlockState state) {
		for (int i = 0; i < height; i++) {
			set(x, y + i, z, state);
		}
	}

	/** A rounded lump. {@code ragged} from 0 to 1 eats at its skin. */
	public void blob(double cx, double cy, double cz, double rx, double ry, double rz, double ragged, boolean soft, BlockState state) {
		for (int x = (int) Math.floor(cx - rx); x <= Math.ceil(cx + rx); x++) {
			for (int y = (int) Math.floor(cy - ry); y <= Math.ceil(cy + ry); y++) {
				for (int z = (int) Math.floor(cz - rz); z <= Math.ceil(cz + rz); z++) {
					double d = sq((x - cx) / rx) + sq((y - cy) / ry) + sq((z - cz) / rz);
					if (d > 1 || d > 1 - ragged && random.nextDouble() < 0.5) {
						continue;
					}
					if (soft) {
						soft(x, y, z, state);
					} else {
						set(x, y, z, state);
					}
				}
			}
		}
	}

	/** A flat round plate one block thick. */
	public void disc(int cx, int y, int cz, double radius, boolean soft, BlockState state) {
		int r = (int) Math.ceil(radius);
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				if (dx * dx + dz * dz <= radius * radius + 0.4) {
					if (soft) {
						soft(cx + dx, y, cz + dz, state);
					} else {
						set(cx + dx, y, cz + dz, state);
					}
				}
			}
		}
	}

	/** A beam between two points, {@code from} wide at the start and {@code to} at the end. Logs turn to lie along it. */
	public void beam(double x1, double y1, double z1, double x2, double y2, double z2, double from, double to, BlockState state) {
		double dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
		BlockState laid = state;
		if (state.hasProperty(RotatedPillarBlock.AXIS)) {
			double ax = Math.abs(dx), ay = Math.abs(dy), az = Math.abs(dz);
			laid = state.setValue(RotatedPillarBlock.AXIS, ay >= ax && ay >= az ? Direction.Axis.Y : ax >= az ? Direction.Axis.X : Direction.Axis.Z);
		}
		int steps = Math.max(1, (int) Math.ceil(Math.sqrt(dx * dx + dy * dy + dz * dz) * 1.4));
		for (int i = 0; i <= steps; i++) {
			double t = i / (double) steps, r = from + (to - from) * t;
			double x = x1 + dx * t, y = y1 + dy * t, z = z1 + dz * t;
			if (r < 0.8) {
				set((int) Math.round(x), (int) Math.round(y), (int) Math.round(z), laid);
			} else {
				blob(x, y, z, r, r, r, 0, false, laid);
			}
		}
	}

	/** A spike standing on the ground, leaning by {@code leanX} and {@code leanZ} blocks at its tip. */
	public void spike(int x, int y, int z, double radius, int height, double leanX, double leanZ, BlockState state) {
		beam(x, y - 2, z, x + leanX, y + height, z + leanZ, radius, 0.3, state);
	}

	/** A half ring from one foot to the other, {@code span} blocks apart and {@code rise} high. */
	public void arch(int x, int y, int z, double angle, double span, double rise, double thick, BlockState state) {
		double px = 0, py = 0, pz = 0;
		for (int i = 0; i <= 14; i++) {
			double a = Math.PI * i / 14, along = -Math.cos(a) * span / 2;
			double nx = x + Math.cos(angle) * along, nz = z + Math.sin(angle) * along, ny = y - 2 + Math.sin(a) * rise;
			if (i > 0) {
				beam(px, py, pz, nx, ny, nz, thick, thick, state);
			}
			px = nx;
			py = ny;
			pz = nz;
		}
	}

	/** A plain tree: a trunk and a rounded crown. */
	public void tree(int x, int y, int z, int trunk, double crown, BlockState log, BlockState leaves) {
		blob(x, y + trunk, z, crown, crown * 0.8, crown, 0.35, true, leaves);
		post(x, y - 1, z, trunk + 1, log);
	}

	/** A cone of leaves round a tall trunk. */
	public void conifer(int x, int y, int z, int height, double width, BlockState log, BlockState leaves) {
		for (int i = 2; i <= height + 1; i++) {
			double r = width * (1 - (i - 2) / (double) height) * (i % 2 == 0 ? 1 : 0.6);
			disc(x, y + i, z, Math.max(0, r), true, leaves);
		}
		post(x, y - 1, z, height + 1, log);
	}

	/** Hangs a strand from under a block, down to {@code length} blocks. */
	public void hang(int x, int y, int z, int length, BlockState state) {
		for (int i = 0; i < length; i++) {
			if (!get(x, y - i, z).isAir()) {
				return;
			}
			set(x, y - i, z, state);
		}
	}

	/** A patch of ground cover: {@code state} on free spots standing on something solid. */
	public void patch(int x, int y, int z, int spread, int count, BlockState state) {
		for (int i = 0; i < count; i++) {
			int px = x + random.nextInt(spread * 2 + 1) - spread, pz = z + random.nextInt(spread * 2 + 1) - spread;
			if (!reaches(px, pz)) {
				continue;
			}
			int py = top(px, pz) + 1;
			if (Math.abs(py - y) <= 5 && get(px, py, pz).isAir() && get(px, py - 1, pz).isSolid()) {
				set(px, py, pz, state);
			}
		}
	}

	public int range(int from, int to) {
		return from + random.nextInt(to - from + 1);
	}

	public double range(double from, double to) {
		return from + random.nextDouble() * (to - from);
	}

	private static double sq(double v) {
		return v * v;
	}

	private static final class Blk {
		static final BlockState AIR = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
	}
}
