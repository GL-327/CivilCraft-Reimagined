package com.civilcraft.politics;

import static com.civilcraft.politics.Government.DAY;

import com.civilcraft.economy.Coins;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import com.civilcraft.politics.State.Decision;
import com.civilcraft.politics.State.RateWindow;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Tax rates and the one call other features make when money changes hands. Everything collected goes to the National Treasury. */
public final class Taxes {
	/**
	 * Rates are stored in basis points (200 = 2%); land tax is in coins per tier per day. The Chair may move a rate
	 * by {@code weekly} per week, inside {@code min}..{@code max}; a dictator may go to 1.5x the maximum.
	 */
	public enum Kind {
		SALES("Sales tax", 200, 0, 600, 100),
		SHOP_SELL("Shop sell tax", 300, 0, 1000, 200),
		WEALTH("Wealth tax", 20, 0, 100, 20),
		LAND("Land tax", 100, 0, 400, 50),
		REWARD("Reward tax", 0, 0, 1000, 200),
		CARAVAN("Caravan toll", 200, 0, 800, 200);

		public final String label;
		final int def;
		final int min;
		final int max;
		final int weekly;

		Kind(String label, int def, int min, int max, int weekly) {
			this.label = label;
			this.def = def;
			this.min = min;
			this.max = max;
			this.weekly = weekly;
		}

		public boolean isFlat() {
			return this == LAND;
		}

		/** The highest value the person ruling may set. */
		int ceiling(boolean dictator) {
			return dictator ? max * 3 / 2 : max;
		}

		public String format(int value) {
			if (isFlat()) {
				return value + " coins";
			}
			String text = value % 100 == 0 ? Integer.toString(value / 100) : String.format("%.2f", value / 100.0).replaceAll("0+$", "");
			return text + "%";
		}
	}

	private static final long WEEK = 7 * DAY;

	private Taxes() {
	}

	/** The rate in force: what the Chair or Dictator set, or the default while nobody holds the Chair. */
	public static int rate(Kind kind) {
		UUID ruler = Government.ruler();
		if (ruler == null) {
			return kind.def;
		}
		return Math.min(stored(kind), kind.ceiling(Government.isDictator(ruler)));
	}

	static int stored(Kind kind) {
		return Government.state().rates.getOrDefault(kind.name(), kind.def);
	}

	/** Tax due on a sale of {@code gross} by or to {@code payer}, rounded up so rounding never favours the payer. */
	public static long amount(UUID payer, long gross, Kind kind) {
		if (kind.isFlat()) {
			throw new IllegalArgumentException("Land tax is per claim, use landDue");
		}
		if (gross <= 0) {
			return 0;
		}
		int bp = rate(kind);
		if (kind == Kind.SALES) {
			bp -= (int) Math.round(Parties.percent(payer, PartyPerk.MERCHANTS_UNION) * 100);
		}
		return ceilDiv(gross * Math.max(0, bp), 10_000);
	}

	/**
	 * Takes the tax on a sale out of the player's purse into the Treasury and returns how much was taken. Call it
	 * after the sale proceeds have reached the purse; a purse that cannot cover it pays what it holds.
	 */
	public static long onSale(UUID payer, long gross, Kind kind) {
		long due = Math.min(amount(payer, gross, kind), Coins.purse(payer));
		if (due <= 0 || !Treasury.national().collectFrom(payer, due, Reason.TAX, kind.label)) {
			return 0;
		}
		return due;
	}

	/** Land tax for one settlement claim of the given tier, per day. */
	public static long landDue(int tier) {
		return (long) rate(Kind.LAND) * Math.max(1, tier);
	}

	/** Changes a rate. Only whoever rules may; the Chair stays inside the bounds and the weekly limit. Null on success. */
	static @Nullable String set(UUID actor, Kind kind, int value, long now) {
		if (!actor.equals(Government.ruler())) {
			return "Only the Chair or the Dictator sets taxes.";
		}
		boolean dictator = Government.isDictator(actor);
		if (value < kind.min || value > kind.ceiling(dictator)) {
			return kind.label + " must stay between " + kind.format(kind.min) + " and " + kind.format(kind.ceiling(dictator)) + ".";
		}
		State s = Government.state();
		int current = Math.min(stored(kind), kind.ceiling(dictator));
		RateWindow window = s.windows.computeIfAbsent(kind.name(), key -> new RateWindow());
		long windowStart = window.start;
		int windowBase = window.base;
		if (!dictator) {
			if (now - window.start >= WEEK) {
				window.start = now;
				window.base = current;
			}
			if (Math.abs(value - window.base) > kind.weekly) {
				return kind.label + " can move " + kind.format(kind.weekly) + " a week; it may be " + kind.format(Math.max(kind.min, window.base - kind.weekly))
					+ " to " + kind.format(Math.min(kind.max, window.base + kind.weekly)) + " until the week ends.";
			}
		}
		s.rates.put(kind.name(), value);
		if (!dictator) {
			Decision decision = Decisions.add(Decision.Kind.TAX, actor, kind.label + " " + kind.format(current) + " to " + kind.format(value), now);
			decision.key = kind.name();
			decision.before = current;
			decision.windowStart = windowStart;
			decision.amount = windowBase;
		}
		Government.save();
		ActLog.announce("Site budget updated: " + kind.label + " set to " + kind.format(value) + ". Authorised: " + Citizens.name(actor) + ".");
		return null;
	}

	static void revert(Decision decision) {
		State s = Government.state();
		s.rates.put(decision.key, (int) decision.before);
		RateWindow window = s.windows.computeIfAbsent(decision.key, key -> new RateWindow());
		window.start = decision.windowStart;
		window.base = (int) decision.amount;
		Government.save();
	}

	private static long ceilDiv(long a, long b) {
		return Math.floorDiv(a + b - 1, b);
	}
}
