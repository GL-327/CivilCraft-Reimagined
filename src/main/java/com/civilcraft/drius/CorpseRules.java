package com.civilcraft.drius;

import java.util.Random;
import org.jspecify.annotations.Nullable;

/** The numbers behind the fallen: which chunks hold one, where, and what salvaging gives. Everything is a function of the chunk. */
public final class CorpseRules {
	public static final double FRAGMENT_HOME = 0.10;
	public static final double FRAGMENT_COPY = 0.25;

	/** Where in the chunk a body lies and which way it faces, in degrees. */
	public record Spot(int localX, int localZ, float yaw) {
	}

	public record Salvage(int scrap, boolean fragment) {
	}

	private CorpseRules() {
	}

	private static long mix(long z) {
		z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
		z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
		return z ^ (z >>> 31);
	}

	private static double unit(long h) {
		return (h >>> 11) * 0x1.0p-53;
	}

	private static long seed(int chunkX, int chunkZ) {
		return mix(chunkX * 341_873_128_712L ^ chunkZ * 132_897_987_541L ^ 0x0D81D5L);
	}

	/** The cheap half: a body lies in this chunk if fidelity allows, one chunk in {@code odds}. */
	public static boolean hit(int chunkX, int chunkZ, int odds) {
		return unit(seed(chunkX, chunkZ)) * odds < 1;
	}

	/** The chunk's body, or null. Only where fidelity is under {@code maxFidelity}. */
	public static @Nullable Spot spot(int chunkX, int chunkZ, int fidelity, int odds, int maxFidelity) {
		if (fidelity >= maxFidelity || !hit(chunkX, chunkZ, odds)) {
			return null;
		}
		long h = mix(seed(chunkX, chunkZ) + 1);
		int localX = (int) (unit(h) * 16);
		h = mix(h + 1);
		int localZ = (int) (unit(h) * 16);
		h = mix(h + 1);
		return new Spot(localX, localZ, (float) (unit(h) * 360));
	}

	/** One to three scrap, and a core fragment now and then. */
	public static Salvage salvage(Random random, boolean inCopy) {
		return new Salvage(1 + random.nextInt(3), random.nextDouble() < (inCopy ? FRAGMENT_COPY : FRAGMENT_HOME));
	}

	/** How many bodies a tunnel copy of this depth holds. */
	public static int copyCount(int depth) {
		return switch (depth) {
			case 2 -> 1;
			case 3, 4 -> 2;
			default -> 0;
		};
	}
}
