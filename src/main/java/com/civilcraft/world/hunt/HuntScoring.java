package com.civilcraft.world.hunt;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The Great Hunt's arithmetic: what a kill is worth, how a ranking turns into tokens and coins, and what a clue gives away. */
public final class HuntScoring {
	public record Place(UUID player, double points, int rank) {
	}

	/** Below this a hunter earns no placement reward, so one lucky kill cannot take the first prize on a quiet night. */
	public static final double MIN_POINTS = 100;
	public static final int NEMESIS_POINTS_PER_RANK = 300;
	public static final int RIFT_GUARDIAN_POINTS_PER_TIER = 100;
	public static final double TIER_CHANCE_BONUS = 0.10;

	private static final double[] RING_MULTIPLIER = {0, 1, 1.5, 2, 3};
	private static final int[] TOKENS = {12, 10, 8, 6, 6, 4, 4, 4, 4, 4};
	private static final int OTHER_TOKENS = 2;
	private static final long[] COINS = {100_000, 60_000, 40_000, 15_000, 15_000, 15_000, 15_000, 15_000, 15_000, 15_000};
	public static final int LAST_CLUE = 4;

	private HuntScoring() {
	}

	/** Ring I to IV pay 1, 1.5, 2 and 3 times; the calm lands pay nothing because nothing tiered lives there. */
	public static double ringMultiplier(int ring) {
		return ring >= 1 && ring < RING_MULTIPLIER.length ? RING_MULTIPLIER[ring] : 0;
	}

	/** A tiered mob (tier 1 to 10) killed in {@code ring}. */
	public static double tieredKill(int tier, int ring) {
		return tier * ringMultiplier(ring);
	}

	public static double nemesis(int rank) {
		return NEMESIS_POINTS_PER_RANK * rank;
	}

	public static double riftGuardian(int riftTier) {
		return RIFT_GUARDIAN_POINTS_PER_TIER * riftTier;
	}

	/** {@code relicPercent} from the Hunter's Band. */
	public static double withRelic(double points, double relicPercent) {
		return points * (1 + relicPercent / 100);
	}

	/** Each player's cut of {@code points}, by damage share. */
	public static Map<UUID, Double> split(double points, Map<UUID, Double> shares) {
		Map<UUID, Double> cuts = new LinkedHashMap<>();
		shares.forEach((id, share) -> cuts.put(id, points * share));
		return cuts;
	}

	/** Most points first; equal points keep the order of the ids so a tie is never a coin toss. */
	public static List<Place> ranking(Map<UUID, Double> points) {
		List<Map.Entry<UUID, Double>> sorted = new ArrayList<>(points.entrySet());
		sorted.sort(Map.Entry.<UUID, Double>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()));
		List<Place> places = new ArrayList<>();
		for (int i = 0; i < sorted.size(); i++) {
			places.add(new Place(sorted.get(i).getKey(), sorted.get(i).getValue(), i + 1));
		}
		return places;
	}

	/** Hunt tokens for a finishing place (1 is first): 12, 10, 8, 6, 6, then 4 down to tenth, then 2 for anyone else with 100 points. */
	public static int tokens(int rank, double points) {
		if (points < MIN_POINTS) {
			return 0;
		}
		return rank <= TOKENS.length ? TOKENS[rank - 1] : OTHER_TOKENS;
	}

	/** Coins for a finishing place: 100,000, 60,000, 40,000, then 15,000 down to tenth. */
	public static long coins(int rank, double points) {
		return points >= MIN_POINTS && rank <= COINS.length ? COINS[rank - 1] : 0;
	}

	/**
	 * What a clue gives away at {@code stage} (0 to {@link #LAST_CLUE}): the ring, then a heading and rough distance from spawn,
	 * then coordinates to the nearest 250, then 100, then the exact spot.
	 */
	public static String clue(int stage, String ringName, int dx, int dz, String heading, int x, int z) {
		int s = Math.clamp(stage, 0, LAST_CLUE);
		double distance = Math.hypot(dx, dz);
		return switch (s) {
			case 0 -> "somewhere in " + ringName;
			case 1 -> heading + " of spawn, about " + Math.round(distance / 500) * 500 + " blocks out";
			case 2 -> "near X " + round(x, 250) + ", Z " + round(z, 250);
			case 3 -> "near X " + round(x, 100) + ", Z " + round(z, 100);
			default -> "at X " + x + ", Z " + z;
		};
	}

	private static int round(int value, int step) {
		return Math.round((float) value / step) * step;
	}
}
