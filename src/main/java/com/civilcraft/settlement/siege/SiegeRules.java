package com.civilcraft.settlement.siege;

import java.util.List;
import org.jspecify.annotations.Nullable;

/** The numbers of a PvE siege: when it comes, how big each wave is, who finishes it, when it is lost and what it pays. */
public final class SiegeRules {
	public enum Finale {
		NONE, CAPTAIN, WARLORD, WARLORD_AND_RAM
	}

	public enum Roll {
		NONE, START, POSTPONE
	}

	/** {@code lowTier} and {@code highTier} are mob tiers (0 is an ordinary mob, 4 Elite); {@code finaleTier} is the tier of the finale boss. */
	public record Table(int settlementTier, int waves, int perWave, int lowTier, int highTier, Finale finale, int finaleTier, long bank, int essence, int goods) {
	}

	public static final List<Table> TABLES = List.of(
		new Table(2, 3, 10, 0, 1, Finale.NONE, 0, 40_000, 100, 0),
		new Table(3, 4, 14, 1, 2, Finale.CAPTAIN, 4, 90_000, 150, 0),
		new Table(4, 5, 18, 2, 3, Finale.CAPTAIN, 5, 160_000, 200, 10),
		new Table(5, 6, 22, 3, 4, Finale.WARLORD, 6, 250_000, 300, 15),
		new Table(6, 7, 26, 4, 5, Finale.WARLORD_AND_RAM, 6, 360_000, 400, 20));

	public static final int MIN_TIER = 2;
	public static final int MIN_MEMBERS_ONLINE = 2;
	public static final int SPAWN_POINTS = 3;
	/** The siege is lost when this many monsters, in total, have reached the Cornerstone. */
	public static final int FAIL_AT = 10;
	public static final double REACH = 3;
	public static final int FAIL_PRODUCTION_DAYS = 2;
	public static final int FAIL_BANK_PERCENT = 5;
	public static final int FAIL_APPEAL_PERCENT = -10;
	public static final int FAIL_APPEAL_DAYS = 3;
	/** The next wave comes when this share of the last one is down. */
	private static final double CLEARED_SHARE = 0.75;

	private SiegeRules() {
	}

	public static @Nullable Table table(int settlementTier) {
		return settlementTier < MIN_TIER ? null : TABLES.get(Math.min(settlementTier, 6) - MIN_TIER);
	}

	/**
	 * The nightly decision for one settlement. {@code roll} is a random number in [0, 1); a siege that was postponed or
	 * forced comes without rolling. With fewer than two members online it waits for the next night.
	 */
	public static Roll nightly(double roll, int oneIn, boolean carriedOver, int membersOnline) {
		boolean due = carriedOver || roll < 1.0 / Math.max(1, oneIn);
		if (!due) {
			return Roll.NONE;
		}
		return membersOnline >= MIN_MEMBERS_ONLINE ? Roll.START : Roll.POSTPONE;
	}

	/** Later waves lean toward the tougher tier of the mix. */
	public static int mobTier(Table table, int wave, double roll) {
		double chanceHigh = wave / (double) (table.waves() + 1);
		return roll < chanceHigh ? table.highTier() : table.lowTier();
	}

	/** Whether the next wave may start: most of this one is dead, or it has been too long. */
	public static boolean nextWaveReady(int alive, int perWave, int secondsSinceSpawned) {
		return alive <= perWave * (1 - CLEARED_SHARE) || secondsSinceSpawned >= 120;
	}

	public static boolean reached(double dx, double dy, double dz) {
		return dx * dx + dy * dy + dz * dz <= REACH * REACH;
	}

	public static boolean lost(int breaches) {
		return breaches >= FAIL_AT;
	}

	/** A point on the claim edge, a little inside it, at an angle in radians. The three spawn points are a third of a turn apart. */
	public static double[] edgePoint(double centerX, double centerZ, int claimRadius, double baseAngle, int point, int inset) {
		double angle = baseAngle + point * 2 * Math.PI / SPAWN_POINTS;
		double radius = Math.max(4, claimRadius - inset);
		return new double[] {centerX + Math.cos(angle) * radius, centerZ + Math.sin(angle) * radius};
	}

	public static long bankReward(Table table, double multiplier) {
		return Math.round(table.bank() * multiplier);
	}

	public static int essenceReward(Table table, double multiplier) {
		return (int) Math.round(table.essence() * multiplier);
	}

	public static long failureLoss(long balance) {
		return Math.max(0, balance) * FAIL_BANK_PERCENT / 100;
	}
}
