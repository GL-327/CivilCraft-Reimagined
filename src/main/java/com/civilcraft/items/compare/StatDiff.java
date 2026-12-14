package com.civilcraft.items.compare;

import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The stat by stat difference between two items. Pure arithmetic, so it can be tested without a game. */
public final class StatDiff {
	/** Which item wins a row. */
	public enum Side {
		LEFT,
		RIGHT,
		SAME
	}

	/** Two values closer than this count as equal. */
	private static final double EPSILON = 0.0005;

	/** One stat with its value on each item. More of any stat is better. */
	public record Row(Stat stat, double left, double right) {
		/** What the right item has over the left one. */
		public double delta() {
			return right - left;
		}

		public Side better() {
			if (Math.abs(delta()) < EPSILON) {
				return Side.SAME;
			}
			return delta() > 0 ? Side.RIGHT : Side.LEFT;
		}
	}

	private StatDiff() {
	}

	/** A row for every stat that either item has, in the order the stats are declared. */
	public static List<Row> rows(StatMap left, StatMap right) {
		List<Row> rows = new ArrayList<>();
		for (Stat stat : Stat.values()) {
			double a = left.get(stat);
			double b = right.get(stat);
			if (a != 0 || b != 0) {
				rows.add(new Row(stat, a, b));
			}
		}
		return rows;
	}

	/** How many rows the side wins. */
	public static int wins(List<Row> rows, Side side) {
		int count = 0;
		for (Row row : rows) {
			if (row.better() == side) {
				count++;
			}
		}
		return count;
	}

	/** One number for how strong a set of stats is, to put items in order. Chance and percent stats count more per point. */
	public static double power(StatMap stats) {
		double[] total = new double[1];
		stats.forEach((stat, value) -> total[0] += value * weight(stat));
		return total[0];
	}

	private static double weight(Stat stat) {
		if (stat.percent()) {
			return 3;
		}
		return switch (stat) {
			case HEALTH, SPEED -> 0.5;
			default -> 1;
		};
	}

	/** "1200", "12.5" or "-3": whole numbers without a decimal point. */
	public static String number(double value) {
		if (Math.abs(value - Math.rint(value)) < EPSILON) {
			return String.format(Locale.ROOT, "%d", (long) Math.rint(value));
		}
		return String.format(Locale.ROOT, "%.1f", value);
	}

	/** A value of a stat as a player reads it: "45%" for percent stats. */
	public static String value(Stat stat, double value) {
		return number(value) + (stat.percent() ? "%" : "");
	}

	/** "+15", "-3.5" or "0". */
	public static String signed(double delta) {
		if (Math.abs(delta) < EPSILON) {
			return "0";
		}
		return (delta > 0 ? "+" : "") + number(delta);
	}
}
