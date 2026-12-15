package com.civilcraft.world.tunnel;

/**
 * How far each copy has drifted from the original, as the odd creatures, thin spots and trophies read it. The server world is
 * copy 1 and the last is copy 124. A copy people can visit says its own fidelity; anything between two of them is read from
 * the nearest.
 */
public final class Depth {
	public static final int COUNT = 124;
	/** The deepest copy a tunnel leads to. */
	public static final int LAST_OPEN = COUNT;
	/** The world between 103 and 104 that nobody counted, written as ten times its number so it fits with the others. */
	public static final int HEAVEN = 1_035;

	public static boolean heaven(int copy) {
		return copy == HEAVEN;
	}
	/** The copies a tunnel run stops at, one for each of its four steps. */
	private static final int[] RUN_STOPS = {31, 62, 93, 124};
	/** How much worse the ground gets at the far edge of a copy compared with its point of entry. */
	private static final double FAR_WEAR = 0.12;
	private static final double FAR_DISTANCE = 8_000;

	private Depth() {
	}

	public static int check(int copy) {
		if (copy == HEAVEN) {
			return 103;
		}
		if (copy < 1 || copy > COUNT) {
			throw new IllegalArgumentException("There is no copy " + copy);
		}
		return copy;
	}

	/** 0 in the server world, 1 in copy 124. It climbs fast at first, as fidelity falls. */
	public static double wear(int copy) {
		return Math.pow((check(copy) - 1) / (double) (COUNT - 1), 0.6);
	}

	/** Wear at a distance from the point of entry: a copy holds together best where it came through. */
	public static double wear(int copy, double distance) {
		return Math.min(1, wear(copy) + FAR_WEAR * Math.clamp(distance / FAR_DISTANCE, 0, 1));
	}

	/** In percent. 100 in the server world, nothing left by copy 13 and below nothing after that. */
	public static int fidelity(int copy) {
		return copy <= 1 ? 100 : nearest(copy).fidelity;
	}

	/** The copy people can visit that is nearest above or at this number. */
	private static com.civilcraft.world.copies.Copy nearest(int copy) {
		com.civilcraft.world.copies.Copy found = com.civilcraft.world.copies.Copies.first();
		for (com.civilcraft.world.copies.Copy each : com.civilcraft.world.copies.Copies.all()) {
			if (copy == HEAVEN ? each.uncounted() : !each.uncounted() && Integer.parseInt(each.number) <= copy) {
				found = each;
			}
		}
		return found;
	}

	public static int runStop(int stage) {
		if (stage < 1 || stage > RUN_STOPS.length) {
			throw new IllegalArgumentException("A run has no step " + stage);
		}
		return RUN_STOPS[stage - 1];
	}

	public static int runStops() {
		return RUN_STOPS.length;
	}

	/** Wild mob level before jitter. */
	public static double mobLevel(int copy) {
		return copy <= 1 ? 6 : nearest(copy).mobLevel();
	}

	public static double tierChance(double wear) {
		return 0.03 + 0.47 * wear;
	}

	public static int maxTier(double wear, int highest) {
		return Math.clamp(1 + (int) Math.round((highest - 1) * Math.pow(wear, 0.9)), 1, highest);
	}

	/** How many odd traits a mob may carry: about one small one in copy 1, four or five in the last. */
	public static double oddness(double wear) {
		return 0.85 + 3.6 * Math.pow(wear, 1.1);
	}

	/** The spread of wrong sizes: a mob's scale is 1 plus or minus up to this. */
	public static double sizeSpread(double wear) {
		return 0.06 + 0.64 * wear;
	}

	/** The odd things a mob can come through with, mildest first. */
	public enum Trait {
		SIZE, HELD, BABY, SILENT, PACE, HEAD, SPRING, FLOAT, STUTTER, RIDER, BLINK, ECHO, HOLLOW, BURNING
	}

	/**
	 * Which traits one mob carries, as bits by {@link Trait#ordinal}. The count is {@link #oddness} rounded by the hash and
	 * the traits are drawn from the mildest few, reaching further down the list the more worn the copy is.
	 */
	public static int traits(long hash, double wear) {
		int count = (int) Math.floor(oddness(wear) + unit(hash));
		int reach = Math.min(Trait.values().length, 3 + (int) Math.round(wear * (Trait.values().length - 3)));
		int traits = 0;
		for (int i = 0; i < count; i++) {
			traits |= 1 << (int) (unit(mix(hash + i + 1)) * reach);
		}
		return traits;
	}

	// Hashing and value noise. Pure functions of their inputs, so a copy comes out the same every time it is made.

	public static long mix(long z) {
		z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
		z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
		return z ^ (z >>> 31);
	}

	public static long hash(long seed, long a, long b, long c) {
		return mix(mix(mix(seed + a * 0x9E3779B97F4A7C15L) + b * 0xC2B2AE3D27D4EB4FL) + c * 0x165667B19E3779F9L);
	}

	/** 0 inclusive to 1 exclusive. */
	public static double unit(long hash) {
		return (hash >>> 11) * 0x1.0p-53;
	}

	/** Smooth noise from 0 to 1 with features about {@code cell} wide. */
	public static double noise(long seed, double x, double z, double cell) {
		double fx = x / cell, fz = z / cell;
		long ix = (long) Math.floor(fx), iz = (long) Math.floor(fz);
		double tx = fx - ix, tz = fz - iz;
		tx = tx * tx * (3 - 2 * tx);
		tz = tz * tz * (3 - 2 * tz);
		double a = unit(hash(seed, ix, iz, 0)), b = unit(hash(seed, ix + 1, iz, 0));
		double c = unit(hash(seed, ix, iz + 1, 0)), d = unit(hash(seed, ix + 1, iz + 1, 0));
		return (a + (b - a) * tx) + ((c + (d - c) * tx) - (a + (b - a) * tx)) * tz;
	}
}
