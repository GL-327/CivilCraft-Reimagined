package com.civilcraft.economy.bank;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** The arithmetic of the daily interest payout, free of any game state. */
final class Interest {
	private Interest() {
	}

	/** One day's interest: a seventh of the weekly rate on the balance up to the tier's earning cap, rounded down. */
	static long due(long bank, long cap, double weeklyRate) {
		return (long) Math.floor(Math.min(bank, cap) * weeklyRate / 7);
	}

	/** Everyone gets the same fraction when the treasury cannot cover the total; the sum never exceeds {@code available}. */
	static Map<UUID, Long> scale(Map<UUID, Long> due, long available) {
		long total = due.values().stream().mapToLong(Long::longValue).sum();
		Map<UUID, Long> paid = new LinkedHashMap<>();
		long left = Math.max(0, available);
		for (Map.Entry<UUID, Long> entry : due.entrySet()) {
			long share = total <= available ? entry.getValue() : (long) Math.floor((double) entry.getValue() * available / total);
			share = Math.min(share, left);
			left -= share;
			paid.put(entry.getKey(), share);
		}
		return paid;
	}
}
