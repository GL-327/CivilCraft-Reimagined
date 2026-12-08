package com.civilcraft.world.miscopy;

import com.civilcraft.mobs.Danger;
import java.util.ArrayList;
import java.util.List;

/** The pure numbers behind the miscopy effects. Everything is a function of fidelity, a chunk hash or the Capitol centre. */
public final class MiscopyRules {
	/** One block of a floater, relative to the first. */
	public record Piece(int dx, int dy, int dz) {
	}

	/** A hanging piece of ground: column inside the chunk, height above the surface, its blocks and a slight tilt in degrees. */
	public record Floater(int localX, int localZ, int lift, List<Piece> pieces, float tiltX, float tiltZ) {
	}

	public record Peg(int x, int z, int distance, int fidelity, String compass) {
		public String labelTop() {
			return "&7MFLUX SURVEY";
		}

		public String labelBottom() {
			return "&8" + distance + " m  FIDELITY " + fidelity;
		}
	}

	public static final int[] PEG_DISTANCES = {400, 1_500, 3_000, 6_000};
	private static final String[] COMPASS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
	private static final double[][] DIRECTIONS = {{0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}};
	private static final int[][] PIECE_STEPS = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

	/** Dawn window in clock ticks of the day: a check once a second always lands in it. */
	public static final int DAWN_FROM = 23_060;
	public static final int DAWN_TO = 23_160;

	private MiscopyRules() {
	}

	/** 0 at the Capitol, rising as fidelity falls. */
	public static double wrongness(int fidelity) {
		return Math.clamp((100 - fidelity) / 100.0, 0, 1);
	}

	/** How far a creature's size may stray from 1, either way. */
	public static double scaleSpread(int fidelity, double factor) {
		return wrongness(fidelity) * factor;
	}

	/** {@code unit} runs from -1 to 1. */
	public static double scale(int fidelity, double factor, double unit) {
		return 1 + Math.clamp(unit, -1, 1) * scaleSpread(fidelity, factor);
	}

	public static double watcherChance(int fidelity, double factor) {
		return wrongness(fidelity) * factor;
	}

	public static double floaterChance(int fidelity, double factor) {
		return wrongness(fidelity) * factor;
	}

	private static long mix(long z) {
		z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
		z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
		return z ^ (z >>> 31);
	}

	private static double unit(long h) {
		return (h >>> 11) * 0x1.0p-53;
	}

	/** The chunk's floater, or null. Same chunk and fidelity always give the same answer. */
	public static Floater floater(int chunkX, int chunkZ, int fidelity, double factor) {
		long h = mix(chunkX * 341_873_128_712L ^ chunkZ * 132_897_987_541L ^ 0x5DEECE66DL);
		if (unit(h) >= floaterChance(fidelity, factor)) {
			return null;
		}
		h = mix(h + 1);
		int localX = (int) (unit(h) * 16);
		h = mix(h + 1);
		int localZ = (int) (unit(h) * 16);
		h = mix(h + 1);
		int lift = 3 + (int) (unit(h) * 7);
		h = mix(h + 1);
		int count = 1 + (int) (unit(h) * 3);
		List<Piece> pieces = new ArrayList<>(count);
		pieces.add(new Piece(0, 0, 0));
		int x = 0, z = 0;
		for (int i = 1; i < count; i++) {
			h = mix(h + 1);
			int[] step = PIECE_STEPS[(int) (unit(h) * 4)];
			x += step[0];
			z += step[1];
			pieces.add(new Piece(x, i == 2 && (h & 1) == 0 ? 1 : 0, z));
		}
		h = mix(h + 1);
		float tiltX = (float) (unit(h) * 12 - 6);
		h = mix(h + 1);
		float tiltZ = (float) (unit(h) * 12 - 6);
		return new Floater(localX, localZ, lift, List.copyOf(pieces), tiltX, tiltZ);
	}

	/** The 32 survey pegs around a centre, nearest ring first. */
	public static List<Peg> pegs(int centreX, int centreZ) {
		List<Peg> pegs = new ArrayList<>(PEG_DISTANCES.length * DIRECTIONS.length);
		for (int distance : PEG_DISTANCES) {
			int fidelity = Danger.fidelity(distance);
			for (int i = 0; i < DIRECTIONS.length; i++) {
				double len = Math.hypot(DIRECTIONS[i][0], DIRECTIONS[i][1]);
				int x = centreX + (int) Math.round(distance * DIRECTIONS[i][0] / len);
				int z = centreZ + (int) Math.round(distance * DIRECTIONS[i][1] / len);
				pegs.add(new Peg(x, z, distance, fidelity, COMPASS[i]));
			}
		}
		return pegs;
	}

	/** Shape of the second sunrise as client clock time: up, back under the horizon, up again and into the real time. */
	private static final double[] KNOT_AT = {0, 0.3, 0.55, 1};

	/**
	 * Clock ticks the client is shown {@code tick} ticks into a sunrise that began at clock tick {@code start} and lasts
	 * {@code duration}. It starts at the real time and ends at the real time {@code duration} later.
	 */
	public static long sunriseClock(long start, int duration, int tick) {
		double[] knotValue = {start, start + 1_300, start - 900, start + duration};
		double p = Math.clamp((double) tick / duration, 0, 1);
		for (int i = 1; i < KNOT_AT.length; i++) {
			if (p <= KNOT_AT[i]) {
				double t = (p - KNOT_AT[i - 1]) / (KNOT_AT[i] - KNOT_AT[i - 1]);
				t = t * t * (3 - 2 * t);
				return Math.round(knotValue[i - 1] + t * (knotValue[i] - knotValue[i - 1]));
			}
		}
		return start + duration;
	}

	public static boolean isDawn(long clockTicks) {
		long day = Math.floorMod(clockTicks, 24_000L);
		return day >= DAWN_FROM && day < DAWN_TO;
	}
}
