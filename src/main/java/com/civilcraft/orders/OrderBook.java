package com.civilcraft.orders;

import java.util.ArrayList;
import java.util.List;

/** A player's work orders, saved with their profile. Days are counted by {@link OrderClock#day}. */
public final class OrderBook {
	/** The day the current orders were posted for; -1 before the first post. */
	public long day = -1;
	public List<Order> orders = new ArrayList<>();
	/** Whether today's one swap has been used. */
	public boolean swapped;
	/** Whether today's full day bonus has gone out. */
	public boolean bonusPaid;
	/** Full days in a row, ending on {@link #lastFullDay}. */
	public int streak;
	public long lastFullDay = -1;
	public int bestStreak;
	public long finished;
	public long earned;

	/** Whether the orders on the book belong to a day before {@code today}. */
	public boolean stale(long today) {
		return day != today;
	}

	/** Replaces the book with a fresh day's orders. The streak is kept: it only breaks when a day is missed. */
	public void post(long today, List<Order> fresh) {
		day = today;
		orders = new ArrayList<>(fresh);
		swapped = false;
		bonusPaid = false;
	}

	public int doneCount() {
		int done = 0;
		for (Order order : orders) {
			if (order.done()) {
				done++;
			}
		}
		return done;
	}

	public boolean allPaid() {
		if (orders.isEmpty()) {
			return false;
		}
		for (Order order : orders) {
			if (!order.paid) {
				return false;
			}
		}
		return true;
	}

	/** The streak as it stands today: still alive if yesterday or today was a full day, otherwise broken. */
	public int streak(long today) {
		return lastFullDay >= today - 1 ? streak : 0;
	}

	/**
	 * Signs off a full day once every order is paid. True once a day only, which is what keeps the day bonus from
	 * going out twice. Moves the streak on by one, or starts it again after a missed day.
	 */
	public boolean claimDay(long today) {
		if (bonusPaid || day != today || !allPaid()) {
			return false;
		}
		bonusPaid = true;
		if (lastFullDay != today) {
			streak = lastFullDay == today - 1 ? streak + 1 : 1;
			lastFullDay = today;
		}
		bestStreak = Math.max(bestStreak, streak);
		return true;
	}

	/** The unfinished order closest to done, by share of the work; on a tie the one with less left. Null when all are done. */
	public Order closest() {
		Order best = null;
		for (Order order : orders) {
			if (order.done()) {
				continue;
			}
			if (best == null || order.fraction() > best.fraction()
				|| order.fraction() == best.fraction() && order.left() < best.left()) {
				best = order;
			}
		}
		return best;
	}
}
