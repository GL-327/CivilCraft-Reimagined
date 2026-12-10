package com.civilcraft.world.tunnel;

/**
 * How far each of the 124 copies has drifted from the original. Everything here is a smooth function of the copy number,
 * so no copy is a sudden step from the one above it. Copy 1 is one step down from the server world.
 */
public final class Depth {
	public static final int COUNT = 124;
	/** The deepest copy the system will open. Past it, it says, the ground could not be crossed. */
	public static final int LAST_OPEN = 100;
	/** Copy 101 is not a worse copy of this world but a copy of another, and the system lets a thick enough file through to it. */
	public static final int HEAVEN = 101;

	public static boolean heaven(int copy) {
		return copy == HEAVEN;
	}
	/** The copies a tunnel run stops at, one for each of its four steps. */
	private static final int[] RUN_STOPS = {25, 50, 75, 100};
	/** How much worse the ground gets at the far edge of a copy compared with its point of entry. */
	private static final double FAR_WEAR = 0.12;
	private static final double FAR_DISTANCE = 8_000;

	private Depth() {
	}

	public static int check(int copy) {
		if (copy < 1 || copy > COUNT) {
			throw new IllegalArgumentException("There is no copy " + copy);
		}
		return copy;
	}

	/** 0 at copy 1, 1 at copy 100, the deepest the system opens. The copies past it are as worn as it gets. */
	public static double wear(int copy) {
		return Math.pow(Math.min(1, (check(copy) - 1) / (double) (LAST_OPEN - 1)), 1.15);
	}

	/** Wear at a distance from the point of entry: a copy holds together best where it came through. */
	public static double wear(int copy, double distance) {
		return Math.min(1, wear(copy) + FAR_WEAR * Math.clamp(distance / FAR_DISTANCE, 0, 1));
	}

	/** In percent, 99 at copy 1 down to 2 at the last. */
	public static int fidelity(int copy) {
		return (int) Math.round(99 - 97 * wear(copy));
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

	/** Wild mob level before jitter: 6 in copy 1, 70 in copy 100. */
	public static double mobLevel(int copy) {
		return 6 + 64 * Math.pow(Math.min(1, (check(copy) - 1) / (double) (LAST_OPEN - 1)), 0.95);
	}

	public static double tierChance(double wear) {
		return 0.03 + 0.32 * wear;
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

	/** What goes wrong with the ground at a given wear. Every field is 0 or close to it at wear 0. */
	public record Faults(
		double stretch, double terraceWeight, double terraceStep,
		double misalignChance, double misalignMax, double repeatChance,
		double strataChance, double strataThickness,
		double floatChance, double floatLift, double floatRadius, double sinkChance, double sinkDepth,
		double paletteChance, double biomeSwapChance, double biomeSmear, double voidChance,
		double seaTilt, double dryChance, double decayChance, double bareChance) {

		public static Faults at(double w) {
			w = Math.clamp(w, 0, 1);
			return new Faults(
				1 + 0.9 * Math.pow(w, 1.4), 0.9 * smoothstep(0.05, 0.75, w), 3 + 9 * w,
				0.004 + 0.2 * Math.pow(w, 1.2), 1 + 11 * w, 0.22 * Math.pow(w, 1.6),
				0.45 * Math.pow(w, 1.3), 2 + 14 * w,
				0.015 + 0.45 * Math.pow(w, 1.2), 5 + 35 * w, 3 + 9 * w, 0.01 + 0.3 * Math.pow(w, 1.3), 3 + 15 * w,
				0.01 + 0.55 * Math.pow(w, 1.1), 0.01 + 0.45 * Math.pow(w, 1.3), 0.5 + 18 * Math.pow(w, 1.2), 0.25 * Math.pow(w, 2.5),
				14 * Math.pow(w, 1.5), 0.35 * w * w, 0.02 + 0.5 * w, 0.3 * w * w);
		}
	}

	static double smoothstep(double from, double to, double x) {
		double t = Math.clamp((x - from) / (to - from), 0, 1);
		return t * t * (3 - 2 * t);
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
