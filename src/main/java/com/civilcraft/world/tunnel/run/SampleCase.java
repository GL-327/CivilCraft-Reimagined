package com.civilcraft.world.tunnel.run;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;

/**
 * What a team has collected: hazard pay in coins and tunnel residue in rift materials. Kills and the keeper add to it,
 * more at every depth, and it is paid out when the team leaves.
 */
final class SampleCase {
	/** What a payout holds; item counts are whole numbers. */
	record Payout(long coins, Map<String, Integer> items) {
		boolean isEmpty() {
			return coins == 0 && items.isEmpty();
		}

		/** "2,500 coins, 3 Rift Shard and 1 Gloom Spore". Joined the plain way, with no comma before the last. */
		String describe(Function<String, String> itemName) {
			List<String> parts = new ArrayList<>();
			if (coins > 0) {
				parts.add(String.format("%,d", coins) + " coins");
			}
			items.forEach((id, count) -> parts.add(count + " " + itemName.apply(id)));
			if (parts.isEmpty()) {
				return "nothing";
			}
			if (parts.size() == 1) {
				return parts.getFirst();
			}
			return String.join(", ", parts.subList(0, parts.size() - 1)) + " and " + parts.getLast();
		}
	}

	static final String SHARD = "rift_shard";
	static final List<String> RESIDUE = List.of("rime_crystal", "thorn_bloom", "sandglass_grain", "wrack_pearl", "scorch_glass", "gloom_spore");
	static final double WINDOW_SHARE = 0.75;
	static final double DEATH_SHARE = 0.5;
	static final double END_BONUS = 1.5;

	private static final long KILL_PAY = 150;
	private static final long KEEPER_PAY = 4_000;
	private static final double KILL_RESIDUE_CHANCE = 0.4;
	private static final double SHARD_ODDS = 0.5;
	private static final int KEEPER_SHARDS = 12;
	private static final int KEEPER_RESIDUE = 4;

	private double coins;
	private final Map<String, Double> items = new LinkedHashMap<>();

	/** Adds to the case, times the depth's multiplier. Amounts are kept fractional and rounded down when paid. */
	void add(int depth, double baseCoins, Map<String, Double> baseItems) {
		double multiplier = Depths.multiplier(depth);
		coins += baseCoins * multiplier;
		baseItems.forEach((id, count) -> items.merge(id, count * multiplier, Double::sum));
	}

	/** One bad copy recontained: pay, and now and then a piece of residue. */
	void addKill(int depth, Random random) {
		Map<String, Double> found = Map.of();
		if (random.nextDouble() < KILL_RESIDUE_CHANCE) {
			found = Map.of(random.nextDouble() < SHARD_ODDS ? SHARD : RESIDUE.get(random.nextInt(RESIDUE.size())), 1.0);
		}
		add(depth, KILL_PAY, found);
	}

	/** The keeper falls: a large payment, shards and two kinds of residue. */
	void addKeeper(int depth, Random random) {
		Map<String, Double> found = new LinkedHashMap<>();
		found.put(SHARD, (double) KEEPER_SHARDS);
		for (int i = 0; i < 2; i++) {
			found.merge(RESIDUE.get(random.nextInt(RESIDUE.size())), (double) KEEPER_RESIDUE, Double::sum);
		}
		add(depth, KEEPER_PAY, found);
	}

	long coins() {
		return (long) Math.floor(coins);
	}

	Map<String, Integer> items() {
		return whole(items, 1);
	}

	int itemCount() {
		return items().values().stream().mapToInt(Integer::intValue).sum();
	}

	/** What each of {@code members} gets if the case is split evenly. Nothing is taken out of the case. */
	Payout split(int members) {
		return new Payout((long) Math.floor(coins / members), whole(items, members));
	}

	/** The whole case in one part for each member: an even share, with the pieces that do not divide handed out one by one. */
	List<Payout> deal(int members) {
		Payout even = split(members);
		List<Map<String, Integer>> parts = new ArrayList<>();
		for (int i = 0; i < members; i++) {
			parts.add(new LinkedHashMap<>(even.items()));
		}
		int next = 0;
		for (Map.Entry<String, Integer> held : items().entrySet()) {
			for (int left = held.getValue() - even.items().getOrDefault(held.getKey(), 0) * members; left > 0; left--) {
				parts.get(next++ % members).merge(held.getKey(), 1, Integer::sum);
			}
		}
		return parts.stream().map(part -> new Payout(even.coins(), part)).toList();
	}

	/**
	 * A member leaves early with {@code fraction} of an even share. That much is taken out of the case, so the rest of the
	 * share stays in it for whoever is left.
	 */
	Payout leave(int members, double fraction) {
		long paidCoins = (long) Math.floor(coins / members * fraction);
		Map<String, Integer> paidItems = whole(items, members / fraction);
		coins -= paidCoins;
		paidItems.forEach((id, count) -> items.merge(id, -(double) count, Double::sum));
		return new Payout(paidCoins, paidItems);
	}

	/** Keeps {@code factor} of everything: the window closing keeps 75%, the last tunnel adds a bonus. */
	void scale(double factor) {
		coins *= factor;
		items.replaceAll((id, count) -> count * factor);
	}

	private static Map<String, Integer> whole(Map<String, Double> amounts, double divisor) {
		Map<String, Integer> out = new LinkedHashMap<>();
		amounts.forEach((id, count) -> {
			int each = (int) Math.floor(count / divisor + 1e-9);
			if (each > 0) {
				out.put(id, each);
			}
		});
		return out;
	}
}
