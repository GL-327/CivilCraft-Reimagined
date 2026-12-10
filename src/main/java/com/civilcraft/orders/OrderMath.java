package com.civilcraft.orders;

import java.util.List;

/** Pay, fees and the text progress bar. Free of Minecraft types so it can be tested on its own. */
public final class OrderMath {
	/** Each day in a row past the first adds this much to the day bonus. */
	public static final double STREAK_STEP = 0.25;
	/** Days in a row past the first that still raise the bonus: five days in a row doubles it. */
	public static final int STREAK_STEPS = 4;
	/** The day bonus is this share of what the three orders paid, before the streak. */
	public static final double DAY_BONUS_SHARE = 0.5;

	public static final String DONE_COLOUR = "&#9ccf6a";
	public static final String BAR_COLOUR = "&#e0a458";
	private static final String EMPTY_COLOUR = "&8";
	private static final char CELL = '■';

	private OrderMath() {
	}

	/** Coins for one order: more for a thicker file and for a harder job. Rounded to tens. */
	public static long coins(int fileLevel, double weight) {
		return roundTen((180 + 30.0 * Math.max(1, fileLevel)) * Math.max(0, weight));
	}

	/** Skill XP for one order, before the player's own XP perks. Rounded to tens. */
	public static int xp(int fileLevel, double weight) {
		return (int) roundTen((200 + 15.0 * Math.max(1, fileLevel)) * Math.max(0, weight));
	}

	/** What swapping an order costs. */
	public static long swapFee(int fileLevel) {
		return roundTen(80 + 20.0 * Math.max(1, fileLevel));
	}

	/** 1 with no streak, rising by {@link #STREAK_STEP} a day to twice as much. */
	public static double streakMultiplier(int streak) {
		return 1 + STREAK_STEP * Math.clamp(streak - 1, 0, STREAK_STEPS);
	}

	/** The bonus for finishing every order of a day on day {@code streak} of a run. */
	public static long dayBonus(List<Order> orders, int streak) {
		long total = 0;
		for (Order order : orders) {
			total += order.coins;
		}
		return roundTen(total * DAY_BONUS_SHARE * streakMultiplier(streak));
	}

	/** Whole percent done, rounded down so 99.6% never reads as 100. */
	public static int percent(int have, int need) {
		if (need <= 0) {
			return 100;
		}
		return (int) Math.clamp(Math.max(0, have) * 100L / need, 0, 100);
	}

	/** A bar of {@code width} cells in colour codes: filled cells in the order colour, the rest dark. */
	public static String bar(int have, int need, int width) {
		int cells = Math.max(1, width);
		int filled = need <= 0 ? cells : (int) Math.clamp(Math.max(0, have) * (long) cells / need, 0, cells);
		String colour = filled == cells ? DONE_COLOUR : BAR_COLOUR;
		return colour + String.valueOf(CELL).repeat(filled) + EMPTY_COLOUR + String.valueOf(CELL).repeat(cells - filled);
	}

	static long roundTen(double value) {
		return Math.max(0, Math.round(value / 10) * 10);
	}
}
