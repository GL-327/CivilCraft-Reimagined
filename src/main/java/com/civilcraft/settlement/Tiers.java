package com.civilcraft.settlement;

import java.util.List;

/** The settlement tier table: what appeal each tier needs and what it grants. */
public final class Tiers {
	public record Tier(int level, String name, int appeal, int radius, int citizens, long upkeep, List<String> stations, String unlocks) {
	}

	public static final List<Tier> ALL = List.of(
		new Tier(1, "Camp", 0, 24, 2, 1_000, List.of("town_board"), "Town Board, citizens"),
		new Tier(2, "Hamlet", 250, 32, 4, 3_000, List.of(), "caravans, wars as a target, PvE sieges"),
		new Tier(3, "Village", 600, 48, 8, 8_000, List.of("reforge_anvil", "settlement_banker"), "Reforge Anvil and Banker in town, wars as an attacker"),
		new Tier(4, "Town", 1_100, 64, 12, 15_000, List.of("settlement_slayer_altar"), "Bounty Altar, a caravan tortoise reward"),
		new Tier(5, "Borough", 1_800, 80, 16, 25_000, List.of(), "a fifth caravan llama"),
		new Tier(6, "City", 2_700, 96, 20, 40_000, List.of("market_stall"), "a market stall selling the settlement's Trade Goods"));

	public static final int MAX = ALL.size();

	private Tiers() {
	}

	public static Tier of(int level) {
		return ALL.get(Math.clamp(level, 1, MAX) - 1);
	}

	/** The highest tier whose appeal is met. */
	public static int forAppeal(int appeal) {
		int reached = 1;
		for (Tier tier : ALL) {
			if (appeal >= tier.appeal()) {
				reached = tier.level();
			}
		}
		return reached;
	}

	/** Whether a settlement of this tier may place that station type. */
	public static boolean mayPlace(int level, String stationId) {
		return ALL.stream().anyMatch(tier -> tier.level() <= level && tier.stations().contains(stationId));
	}

	/** Trade Goods one citizen makes in a day. */
	public static int goodsPerCitizen(int level) {
		return level >= 5 ? 5 : level >= 3 ? 4 : 3;
	}
}
