package com.civilcraft.echest;

import java.util.ArrayList;
import java.util.List;

/**
 * How many more deaths a backpack's link to its owner's file survives. Each reatomisation spends a charge and a death at
 * another player's hands spends two. With none left the next death breaks the link and the backpack drops. Charges come
 * back one at a time, 15 minutes each, and a charge a player took comes back in half that.
 */
public final class BackpackCharges {
	public static final int MAX = 5;
	public static final long CHARGE_MILLIS = 15L * 60 * 1000;
	public static final int PLAYER_KILL_COST = 2;

	public static class State {
		/** What each spent charge takes to come back, in the order they were spent. */
		public List<Long> owed = new ArrayList<>();
		/** When the first charge in {@link #owed} started coming back. */
		public long since;
	}

	private BackpackCharges() {
	}

	/** Gives back every charge whose time is up. */
	static void settle(State state, long now) {
		while (!state.owed.isEmpty() && now - state.since >= state.owed.getFirst()) {
			state.since += state.owed.removeFirst();
		}
	}

	public static int charges(State state, long now) {
		settle(state, now);
		return MAX - state.owed.size();
	}

	/** Milliseconds until the next charge comes back, or 0 when the backpack is full. */
	public static long nextIn(State state, long now) {
		settle(state, now);
		return state.owed.isEmpty() ? 0 : state.since + state.owed.getFirst() - now;
	}

	/** A death: how many charges it spent, or 0 when there were none left and the backpack drops. */
	public static int die(State state, boolean byPlayer, long now) {
		settle(state, now);
		int left = MAX - state.owed.size();
		if (left <= 0) {
			return 0;
		}
		if (state.owed.isEmpty()) {
			state.since = now;
		}
		int cost = Math.min(left, byPlayer ? PLAYER_KILL_COST : 1);
		for (int i = 0; i < cost; i++) {
			state.owed.add(byPlayer ? CHARGE_MILLIS / 2 : CHARGE_MILLIS);
		}
		return cost;
	}
}
