package com.civilcraft.settlement;

import com.civilcraft.core.config.Config;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import com.civilcraft.politics.Taxes;

/**
 * The midnight cycle: pay upkeep from the settlement's treasury, bring in a day of Trade Goods, and apply what unpaid
 * upkeep costs. The consequences follow the catalog: day 1 citizens stop working, day 3 the claim opens up, every seventh
 * day the tier drops, and at the lowest tier a further week dissolves the claim.
 */
public final class Upkeep {
	public enum Ending {
		NONE, LAPSED, UNPAID
	}

	/** What the day did, for announcements. */
	public record Result(boolean paid, long charged, boolean produced, boolean tierDropped, Ending ending) {
	}

	public static final int PRODUCTION_MINUTES = 30;
	public static final int WEAKENED_AFTER = 3;
	public static final int DROP_EVERY = 7;
	public static final int DISSOLVE_AFTER = 14;
	/** Two failed day scans in a row take a tier away. */
	public static final int FAILED_SCANS_TO_DROP = 2;

	private Upkeep() {
	}

	public static long landTax(int tier) {
		return Taxes.landDue(tier);
	}

	/** Upkeep plus land tax, per day. */
	public static long due(Settlement settlement) {
		return Tiers.of(settlement.tier).upkeep() + landTax(settlement.tier);
	}

	/** Runs the cycle for the day that has just ended. {@code today} is the new epoch day. */
	public static Result runDay(Settlement settlement, long today, long nowMillis) {
		boolean active = settlement.activityDay != today && settlement.minutes.values().stream().anyMatch(minutes -> minutes >= PRODUCTION_MINUTES);
		settlement.minutes.clear();
		settlement.activityDay = today;
		settlement.lastDay = today;

		boolean paid = pay(settlement);
		boolean produced = false;
		if (paid) {
			settlement.unpaidDays = 0;
		} else {
			settlement.unpaidDays++;
		}
		if (settlement.producing() && active) {
			int weavers = Job.WEAVER.total(Citizens.count(settlement.citizens, Job.WEAVER));
			double before = settlement.goods;
			settlement.goods = Citizens.produce(before, settlement.tier, settlement.citizens.size(), weavers);
			produced = settlement.goods > before;
		}

		if (settlement.members.size() < 2 && nowMillis - settlement.foundedAt >= Config.get().settlementLapseDays * 86_400_000L) {
			return new Result(paid, paid ? due(settlement) : 0, produced, false, Ending.LAPSED);
		}
		boolean dropped = false;
		if (settlement.unpaidDays > 0 && settlement.unpaidDays % DROP_EVERY == 0) {
			if (settlement.tier > 1) {
				settlement.tier--;
				dropped = true;
			} else if (settlement.unpaidDays >= DISSOLVE_AFTER) {
				return new Result(false, 0, produced, false, Ending.UNPAID);
			}
		}
		dropped |= failedScan(settlement);
		return new Result(paid, paid ? due(settlement) : 0, produced, dropped, Ending.NONE);
	}

	/**
	 * Called with each day's cycle: a settlement whose appeal sits under its tier's threshold fails the day's scan, and the
	 * second failure in a row takes the tier away. A tier is never lost to one bad scan, such as a room torn down for rebuilding.
	 */
	static boolean failedScan(Settlement settlement) {
		if (settlement.appeal == null || settlement.tier <= 1 || settlement.appeal.total() >= Tiers.of(settlement.tier).appeal()) {
			settlement.failedScans = 0;
			return false;
		}
		if (++settlement.failedScans < FAILED_SCANS_TO_DROP) {
			return false;
		}
		settlement.failedScans = 0;
		settlement.tier--;
		return true;
	}

	/** Pays any overdue day as soon as the treasury can cover it, so topping up ends the penalties at once. */
	public static boolean settleOverdue(Settlement settlement) {
		if (settlement.unpaidDays == 0 || !pay(settlement)) {
			return false;
		}
		settlement.unpaidDays = 0;
		return true;
	}

	private static boolean pay(Settlement settlement) {
		Treasury treasury = Treasury.account(settlement.treasuryId());
		long tax = landTax(settlement.tier);
		long upkeep = Tiers.of(settlement.tier).upkeep();
		if (treasury.balance() < upkeep + tax) {
			return false;
		}
		treasury.take(upkeep, Reason.UPKEEP, "Upkeep of " + settlement.name);
		if (tax > 0) {
			treasury.transferTo(Treasury.national(), tax, Reason.TAX, "Land tax of " + settlement.name);
		}
		return true;
	}
}
