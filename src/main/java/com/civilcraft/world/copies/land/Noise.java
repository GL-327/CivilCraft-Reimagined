package com.civilcraft.world.copies.land;

/** Noise and scatter for the copies' ground. Every answer is a pure function of position and seed, so a place is made the same way each time. */
public final class Noise {
	private static final double[][] GRADIENTS = new double[16][2];

	static {
		for (int i = 0; i < GRADIENTS.length; i++) {
			GRADIENTS[i][0] = Math.cos(Math.PI * 2 * i / GRADIENTS.length);
			GRADIENTS[i][1] = Math.sin(Math.PI * 2 * i / GRADIENTS.length);
		}
	}

	private Noise() {
	}

	/** The jittered point nearest a spot: its own hash, where it is, how far off it is and how much nearer it is than the next one. */
	public record Cell(long id, double x, double z, double distance, double edge) {
		/** 0 to 1, fixed for this cell. Different salts give different numbers. */
		public double roll(int salt) {
			return unit(mix(id + salt * 0x9E3779B97F4A7C15L));
		}
	}

	public static long mix(long z) {
		z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
		z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
		return z ^ (z >>> 31);
	}

	public static long hash(long seed, long a, long b) {
		return mix(mix(seed + a * 0x9E3779B97F4A7C15L) + b * 0xC2B2AE3D27D4EB4FL);
	}

	public static long hash(long seed, long a, long b, long c) {
		return mix(hash(seed, a, b) + c * 0x165667B19E3779F9L);
	}

	/** 0 inclusive to 1 exclusive. */
	public static double unit(long hash) {
		return (hash >>> 11) * 0x1.0p-53;
	}

	private static double fade(double t) {
		return t * t * t * (t * (t * 6 - 15) + 10);
	}

	private static double grad(long hash, double x, double z) {
		double[] g = GRADIENTS[(int) (hash >>> 60)];
		return g[0] * x + g[1] * z;
	}

	/** Smooth noise from about -1 to 1 whose features are about {@code size} blocks wide. */
	public static double at(long seed, double x, double z, double size) {
		double fx = x / size, fz = z / size;
		long ix = (long) Math.floor(fx), iz = (long) Math.floor(fz);
		double dx = fx - ix, dz = fz - iz, u = fade(dx), v = fade(dz);
		double a = grad(hash(seed, ix, iz), dx, dz), b = grad(hash(seed, ix + 1, iz), dx - 1, dz);
		double c = grad(hash(seed, ix, iz + 1), dx, dz - 1), d = grad(hash(seed, ix + 1, iz + 1), dx - 1, dz - 1);
		return 1.45 * ((a + (b - a) * u) + ((c + (d - c) * u) - (a + (b - a) * u)) * v);
	}

	/** The same in three dimensions. Slower, so ask it at every fourth block and blend where that will do. */
	public static double at(long seed, double x, double y, double z, double size) {
		double fy = y / size;
		long iy = (long) Math.floor(fy);
		double v = fade(fy - iy);
		// Two sheets of flat noise slid against each other and blended up the column: cheap, and smooth in every direction.
		double low = at(seed + iy * 7919, x + iy * 31.7, z - iy * 17.3, size), high = at(seed + (iy + 1) * 7919, x + (iy + 1) * 31.7, z - (iy + 1) * 17.3, size);
		return low + (high - low) * v;
	}

	/** Layers of noise, each half the size and half the strength of the one before. About -1 to 1. */
	public static double layers(long seed, double x, double z, double size, int count) {
		double sum = 0, weight = 1, total = 0;
		for (int i = 0; i < count; i++) {
			sum += weight * at(seed + i * 101, x, z, size);
			total += weight;
			size /= 2;
			weight /= 2;
		}
		return sum / total;
	}

	/** 1 along the crest of a ridge, falling to 0 between two. */
	public static double ridge(long seed, double x, double z, double size) {
		double n = 1 - Math.min(1, Math.abs(at(seed, x, z, size)) * 2);
		return n * n;
	}

	/** Splits the world into cells about {@code size} wide, each round one jittered point. */
	public static Cell cell(long seed, double x, double z, double size) {
		long ix = (long) Math.floor(x / size), iz = (long) Math.floor(z / size);
		double best = Double.MAX_VALUE, next = Double.MAX_VALUE, bx = 0, bz = 0;
		long id = 0;
		for (long i = ix - 1; i <= ix + 1; i++) {
			for (long j = iz - 1; j <= iz + 1; j++) {
				long h = hash(seed, i, j);
				double px = (i + 0.15 + 0.7 * unit(h)) * size, pz = (j + 0.15 + 0.7 * unit(mix(h + 1))) * size;
				double d = (px - x) * (px - x) + (pz - z) * (pz - z);
				if (d < best) {
					next = best;
					best = d;
					bx = px;
					bz = pz;
					id = h;
				} else if (d < next) {
					next = d;
				}
			}
		}
		double near = Math.sqrt(best);
		return new Cell(id, bx, bz, near, Math.sqrt(next) - near);
	}

	/** 0 below {@code from}, 1 above {@code to} and a smooth climb between. */
	public static double step(double from, double to, double x) {
		double t = Math.clamp((x - from) / (to - from), 0, 1);
		return t * t * (3 - 2 * t);
	}

	public static double mix(double a, double b, double t) {
		return a + (b - a) * t;
	}
}
