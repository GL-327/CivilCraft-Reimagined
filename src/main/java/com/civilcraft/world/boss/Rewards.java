package com.civilcraft.world.boss;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.DoubleSupplier;

/**
 * Who gets what from a world boss: the participation tier from damage share and mechanic actions, and the roll for
 * one participant's items and coins. Pure arithmetic, so the rules are held against the catalog in tests.
 */
public final class Rewards {
	/** {@code tier1} and {@code tier2} are the chances for a participant of that tier; tier 3 never rolls rare drops. */
	public record Rare(String item, double tier1, double tier2) {
	}

	/** Per tier (index 0 is tier 1): how many trophies, the chance they drop at all, and the coins. */
	public record Table(String trophy, int[] trophies, double[] trophyChance, long[] coins, List<Rare> rares) {
	}

	/** What one participant earned; {@code items} maps an item id to its count. */
	public record Outcome(int tier, long coins, Map<String, Integer> items) {
	}

	/** Every mechanic action (weak point broken, totem grounded, vent closed) counts as this much damage. */
	public static final double ACTION_CREDIT = 0.02;
	public static final double TIER_ONE_SHARE = 0.12;
	public static final double TIER_TWO_SHARE = 0.04;
	public static final double TIER_THREE_SHARE = 0.005;
	public static final int TOP_RANKS = 3;
	public static final double TROPHY_BONUS_CHANCE = 0.25;

	private static final int BASE_PARTICIPANTS = 1;
	private static final double BASE_HP = 150_000;
	private static final double HP_PER_EXTRA = 100_000;

	private Rewards() {
	}

	/** Boss max HP for this many participants (already capped by the caller's maximum). */
	public static double hp(int participants) {
		return BASE_HP + HP_PER_EXTRA * (Math.max(BASE_PARTICIPANTS, participants) - BASE_PARTICIPANTS);
	}

	public static double adjusted(double damageShare, int actions) {
		return damageShare + ACTION_CREDIT * actions;
	}

	/** Participation tier 1 to 3 for every player who earned one. Players are ranked by adjusted share. */
	public static Map<UUID, Integer> tiers(Map<UUID, Double> damageShares, Map<UUID, Integer> actions) {
		Map<UUID, Double> adjusted = new HashMap<>();
		damageShares.forEach((id, share) -> adjusted.put(id, adjusted(share, actions.getOrDefault(id, 0))));
		actions.forEach((id, count) -> adjusted.putIfAbsent(id, adjusted(0, count)));
		List<UUID> ranked = adjusted.entrySet().stream()
			.sorted(Map.Entry.<UUID, Double>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
			.map(Map.Entry::getKey).toList();
		Map<UUID, Integer> tiers = new LinkedHashMap<>();
		for (int rank = 0; rank < ranked.size(); rank++) {
			UUID id = ranked.get(rank);
			int tier = tier(adjusted.get(id), actions.getOrDefault(id, 0), rank < TOP_RANKS);
			if (tier > 0) {
				tiers.put(id, tier);
			}
		}
		return tiers;
	}

	/** 0 when the player did nothing worth a reward. {@code topThree} is whether they are among the best three. */
	public static int tier(double adjustedShare, int actions, boolean topThree) {
		boolean contributed = adjustedShare > 0 || actions > 0;
		if (contributed && (topThree || adjustedShare >= TIER_ONE_SHARE)) {
			return 1;
		}
		if (adjustedShare >= TIER_TWO_SHARE) {
			return 2;
		}
		return adjustedShare >= TIER_THREE_SHARE || actions >= 1 ? 3 : 0;
	}

	/**
	 * One participant's roll. Rare drops are scaled by Magic Find and by {@code rareBonusPercent} (an Omen Raven);
	 * every tier has a {@link #TROPHY_BONUS_CHANCE} of one extra trophy, also scaled by Magic Find.
	 */
	public static Outcome roll(Table table, int tier, double magicFind, double rareBonusPercent, DoubleSupplier random) {
		int index = tier - 1;
		Map<String, Integer> items = new LinkedHashMap<>();
		int trophies = random.getAsDouble() < table.trophyChance()[index] ? table.trophies()[index] : 0;
		if (random.getAsDouble() < Math.min(1, TROPHY_BONUS_CHANCE * (1 + magicFind / 100))) {
			trophies++;
		}
		if (trophies > 0) {
			items.put(table.trophy(), trophies);
		}
		for (Rare rare : table.rares()) {
			double chance = tier == 1 ? rare.tier1() : tier == 2 ? rare.tier2() : 0;
			if (chance > 0 && random.getAsDouble() < Math.min(1, chance * (1 + magicFind / 100) * (1 + rareBonusPercent / 100))) {
				items.merge(rare.item(), 1, Integer::sum);
			}
		}
		return new Outcome(tier, table.coins()[index], items);
	}
}
