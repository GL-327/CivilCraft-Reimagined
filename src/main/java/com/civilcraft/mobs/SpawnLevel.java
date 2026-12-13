package com.civilcraft.mobs;

import java.util.List;
import net.minecraft.util.RandomSource;

/**
 * Picks a spawning mob's level from the place it spawns in and the file levels of the players near it. The place
 * gives a level and a band (a danger ring, or a copy's depth); the players pull the level toward theirs inside it.
 */
public final class SpawnLevel {
	/** A player near the spawn: their file level and how far away they stand. */
	public record Near(int level, double distance) {
	}

	/** Players further than this from a spawn do not count. Vanilla never spawns a mob further out than this. */
	public static final double RADIUS = 128;
	/** Players within this count in full; past it they count less, down to {@link #EDGE_WEIGHT} at the radius. */
	public static final double FULL_WEIGHT = 32;
	public static final double EDGE_WEIGHT = 0.25;
	/** Share of the strongest player in the target; the rest is the weighted average of everyone near. */
	public static final double TOP_SHARE = 0.6;
	/** How far the players move the level from the place's own: 0 ignores them, 1 uses them alone. */
	public static final double PULL = 0.75;
	/** Random spread either side of the picked level. */
	public static final int SPREAD = 2;
	/** Most mobs in the open spawn at one to this many times the level of the players near them. */
	public static final double COMMON_TIMES = 3;
	/** A rare one spawns at up to this many times it. */
	public static final double RARE_TIMES = 10;
	public static final int MAX_LEVEL = 250;

	private SpawnLevel() {
	}

	/** The level the players near a spawn ask for, or NaN when nobody is near. */
	public static double target(List<Near> near) {
		double top = 0, weighted = 0, weights = 0;
		boolean any = false;
		for (Near player : near) {
			if (player.distance() > RADIUS) {
				continue;
			}
			any = true;
			double weight = weight(player.distance());
			top = Math.max(top, player.level());
			weighted += player.level() * weight;
			weights += weight;
		}
		if (!any) {
			return Double.NaN;
		}
		return TOP_SHARE * top + (1 - TOP_SHARE) * weighted / weights;
	}

	static double weight(double distance) {
		if (distance <= FULL_WEIGHT) {
			return 1;
		}
		double t = Math.min(1, (distance - FULL_WEIGHT) / (RADIUS - FULL_WEIGHT));
		return 1 - t * (1 - EDGE_WEIGHT);
	}

	/**
	 * The level a mob spawns at. {@code place} is the level the place alone would give, {@code min} and {@code max}
	 * the band the place allows and {@code target} what the players ask for (NaN for nobody). The result never
	 * leaves the band.
	 */
	public static int pick(double place, int min, int max, double target, RandomSource random) {
		double level = Double.isNaN(target) ? place : place + PULL * (target - place);
		int rolled = (int) Math.round(level) + random.nextInt(SPREAD * 2 + 1) - SPREAD;
		return Math.clamp(rolled, min, Math.max(min, max));
	}

	/**
	 * The level of a mob spawning in the open. It follows the players near it: usually one to {@link #COMMON_TIMES}
	 * times their level, and with {@code rareChance} anything up to {@link #RARE_TIMES} times it, the high end rarest.
	 * {@code far} runs from 0 at the Capitol to 1 at the frontier: close in the common roll leans to the players' own
	 * level, far out it is even across the band. With nobody near ({@code target} NaN) the place decides.
	 */
	public static int wild(double place, double target, double far, double rareChance, RandomSource random) {
		if (Double.isNaN(target)) {
			return Math.clamp((int) Math.round(place) + random.nextInt(SPREAD * 2 + 1) - SPREAD, 1, MAX_LEVEL);
		}
		double times;
		if (random.nextDouble() < rareChance) {
			double roll = random.nextDouble();
			times = COMMON_TIMES + (RARE_TIMES - COMMON_TIMES) * roll * roll;
		} else {
			times = 1 + (COMMON_TIMES - 1) * Math.pow(random.nextDouble(), 2 - Math.clamp(far, 0, 1));
		}
		return Math.clamp((int) Math.round(Math.max(1, target) * times), 1, MAX_LEVEL);
	}
}