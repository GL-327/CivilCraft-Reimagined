package com.civilcraft.world.drift;

/**
 * How a scan of the ground goes wrong at a given fidelity, from 100 (the original, untouched) down to 0. The same model shapes
 * the copies and the far reaches of the server world. Every answer is a pure function of position, seed and fidelity, so a
 * place comes out the same each time it is made.
 *
 * <p>What it does, mildest first as fidelity falls: hills and valleys grow taller and deeper around sea level and a slow
 * ridge field is laid over them, smeared along one direction like a scan dragged sideways; heights snap to steps as if they
 * were stored with too few bits; rows of the fault fields are sheared sideways; strips of a chunk are copied twice; whole
 * chunks sit a little high or low; then slabs of ground lift clear and, at the very bottom, holes go through to the void.
 */
public final class Drift {
	/** Fidelity at and above which nothing at all changes. */
	public static final double UNTOUCHED = 96;
	/** Slabs are found at most one per cell of this many blocks and reach this far from their centre. */
	static final int SLAB_CELL = 48;
	static final int SLAB_REACH = 16;
	/** Rows this many blocks deep are sheared together. */
	static final int SHEAR_ROW = 12;
	/** The ridge field: a broad layer and a finer one, in blocks. */
	static final double RIDGE_WIDE = 150;
	static final double RIDGE_FINE = 52;
	/** The direction of the smear turns slowly over this many blocks. */
	static final double SMEAR_TURN = 900;
	/** Room left under the build limit and over the floor of the world, where heights are squeezed instead of cut off. */
	static final double SOFT_TOP = 48;
	static final double SOFT_BOTTOM = 32;

	private final long seed;

	public Drift(long seed) {
		this.seed = seed;
	}

	/** Fidelity at a spot, in percent. */
	@FunctionalInterface
	public interface Field {
		double at(int x, int z);
	}

	/**
	 * How hard each fault bites. Every field is 0 at fidelity {@link #UNTOUCHED} and above, and none of them ever gets
	 * smaller as fidelity falls.
	 */
	public record Strength(double relief, double ridge, double terrace, double step, double smear, double shear, double strips,
		double misalign, double misalignMax, double slabs, double lift, double holes) {

		public static Strength at(double fidelity) {
			double u = wear(fidelity);
			return new Strength(
				2.6 * Math.pow(u, 1.6), 72 * Math.pow(u, 1.3), smoothstep(0.03, 0.35, u), 15 * u, 5 * Math.pow(u, 1.2),
				36 * smoothstep(0.15, 0.8, u), 0.4 * smoothstep(0.22, 0.9, u),
				0.35 * smoothstep(0.3, 1, u), 16 * u, 0.55 * smoothstep(0.5, 1, u), 48 * u,
				0.2 * smoothstep(0.8, 1, u));
		}

		public boolean none() {
			return relief == 0 && ridge == 0;
		}
	}

	/** 0 at {@link #UNTOUCHED} and above, 1 at fidelity 0. */
	public static double wear(double fidelity) {
		return Math.clamp((UNTOUCHED - fidelity) / UNTOUCHED, 0, 1);
	}

	/**
	 * The height the surface at ({@code x}, {@code z}) should end at, given where it is now. {@code floor} and {@code ceiling}
	 * are the lowest and highest a surface may sit; heights are squeezed softly towards them instead of cut.
	 */
	public double target(double fidelity, int x, int z, int surface, int sea, int floor, int ceiling) {
		Strength s = Strength.at(fidelity);
		if (s.none()) {
			return surface;
		}
		// The fault fields are read through a smeared and sheared lens, so their features streak and tear like a bad scan.
		double angle = noise(seed ^ 21, x, z, SMEAR_TURN) * Math.PI * 2;
		double cos = Math.cos(angle), sin = Math.sin(angle);
		double along = (x * cos + z * sin) / (1 + s.smear());
		double across = -x * sin + z * cos;
		long row = Math.floorDiv(z, SHEAR_ROW);
		long rowHash = hash(seed, row, 0, 22);
		if (unit(rowHash) < 0.5) {
			along += (unit(mix(rowHash)) * 2 - 1) * s.shear();
		}
		double ridges = 0.65 * ridged(seed ^ 23, along, across, RIDGE_WIDE) + 0.35 * ridged(seed ^ 24, along, across, RIDGE_FINE);
		double t = surface + (surface - sea) * s.relief() + s.ridge() * (ridges * 2 - 1);
		if (s.terrace() > 0) {
			double step = 1 + s.step();
			double stepped = sea + Math.floor((t - sea) / step) * step;
			t += (stepped - t) * s.terrace();
		}
		double squeezed = squeeze(t, floor, ceiling);
		return t + (squeezed - t) * Math.min(1, wear(fidelity) * 10);
	}

	/** Heights past the soft margins are squeezed towards the limit, never past it. */
	static double squeeze(double t, int floor, int ceiling) {
		double top = ceiling - SOFT_TOP;
		if (t > top) {
			return top + SOFT_TOP * Math.tanh((t - top) / SOFT_TOP);
		}
		double bottom = floor + SOFT_BOTTOM;
		if (t < bottom) {
			return bottom - SOFT_BOTTOM * Math.tanh((bottom - t) / SOFT_BOTTOM);
		}
		return t;
	}

	/** A whole chunk sitting high or low, as if one tile of the scan was laid down out of line. 0 for most chunks. */
	public int misalign(double fidelity, int chunkX, int chunkZ) {
		Strength s = Strength.at(fidelity);
		long h = hash(seed, chunkX, chunkZ, 24);
		if (unit(h) >= s.misalign()) {
			return 0;
		}
		return (int) Math.round((unit(mix(h)) * 2 - 1) * s.misalignMax());
	}

	/**
	 * A strip of columns copied twice: within one chunk, columns {@code from} to {@code from + width - 1} on the given axis
	 * are replaced by the {@code width} columns just before them.
	 */
	public record Strip(boolean alongX, int from, int width) {
	}

	/** The repeated strip in a chunk, or null. Both copies sit inside the chunk, so it never reaches into a neighbour. */
	public Strip strip(double fidelity, int chunkX, int chunkZ) {
		Strength s = Strength.at(fidelity);
		long h = hash(seed, chunkX, chunkZ, 25);
		if (unit(h) >= s.strips()) {
			return null;
		}
		int width = 2 + (int) (unit(mix(h + 1)) * 4);
		int from = width + (int) (unit(mix(h + 2)) * (16 - 2 * width + 1));
		return new Strip((mix(h + 3) & 1) == 0, from, width);
	}

	/** A slab of ground lifted clear: its top {@code thickness} blocks hang {@code lift} blocks higher. */
	public record Slab(int lift, int thickness) {
	}

	/** The lifted slab over a column, or null. A slab's size and lift are fixed by the fidelity at its centre. */
	public Slab slab(Field field, int x, int z) {
		int fromX = Math.floorDiv(x - SLAB_REACH, SLAB_CELL), toX = Math.floorDiv(x + SLAB_REACH, SLAB_CELL);
		int fromZ = Math.floorDiv(z - SLAB_REACH, SLAB_CELL), toZ = Math.floorDiv(z + SLAB_REACH, SLAB_CELL);
		for (int cx = fromX; cx <= toX; cx++) {
			for (int cz = fromZ; cz <= toZ; cz++) {
				long h = hash(seed, cx, cz, 26);
				int px = cx * SLAB_CELL + 12 + (int) (unit(mix(h + 1)) * (SLAB_CELL - 24));
				int pz = cz * SLAB_CELL + 12 + (int) (unit(mix(h + 2)) * (SLAB_CELL - 24));
				double fidelity = field.at(px, pz);
				Strength s = Strength.at(fidelity);
				if (unit(h) >= s.slabs()) {
					continue;
				}
				double radius = Math.min(SLAB_REACH - 2, 4 + 11 * wear(fidelity) * (0.6 + 0.4 * unit(mix(h + 3))));
				double edge = radius + (noise(seed ^ 27, x, z, 3) - 0.5) * 3;
				double dx = x - px, dz = z - pz;
				if (dx * dx + dz * dz <= edge * edge) {
					int lift = Math.max(1, (int) Math.round(s.lift() * (0.5 + 0.5 * unit(mix(h + 4)))));
					return new Slab(lift, 3 + (int) (radius * 0.6));
				}
			}
		}
		return null;
	}

	/** Whether the column is missing altogether, leaving a hole through to the void. Only at the very lowest fidelity. */
	public boolean hole(double fidelity, int x, int z) {
		double holes = Strength.at(fidelity).holes();
		return holes > 0 && noise(seed ^ 28, x, z, 20) < holes;
	}

	/** 1 along a ridge line, falling to 0 between them. */
	private static double ridged(long seed, double x, double z, double cell) {
		return 1 - Math.abs(2 * noise(seed, x, z, cell) - 1);
	}

	static double smoothstep(double from, double to, double x) {
		double t = Math.clamp((x - from) / (to - from), 0, 1);
		return t * t * (3 - 2 * t);
	}

	// Hashing and value noise, pure functions of their inputs.

	static long mix(long z) {
		z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
		z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
		return z ^ (z >>> 31);
	}

	static long hash(long seed, long a, long b, long c) {
		return mix(mix(mix(seed + a * 0x9E3779B97F4A7C15L) + b * 0xC2B2AE3D27D4EB4FL) + c * 0x165667B19E3779F9L);
	}

	/** 0 inclusive to 1 exclusive. */
	static double unit(long hash) {
		return (hash >>> 11) * 0x1.0p-53;
	}

	/** Smooth noise from 0 to 1 with features about {@code cell} wide. */
	static double noise(long seed, double x, double z, double cell) {
		double fx = x / cell, fz = z / cell;
		long ix = (long) Math.floor(fx), iz = (long) Math.floor(fz);
		double tx = fx - ix, tz = fz - iz;
		tx = tx * tx * (3 - 2 * tx);
		tz = tz * tz * (3 - 2 * tz);
		double a = unit(hash(seed, ix, iz, 0)), b = unit(hash(seed, ix + 1, iz, 0));
		double c = unit(hash(seed, ix, iz + 1, 0)), d = unit(hash(seed, ix + 1, iz + 1, 0));
		double top = a + (b - a) * tx;
		return top + ((c + (d - c) * tx) - top) * tz;
	}
}
