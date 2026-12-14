package com.civilcraft.automation.drill;

import java.util.function.IntSupplier;

/**
 * What keeps a Laser Drill running. Fuel burns for as long as it is lit and runs the drill without touching the emitter. With
 * no fuel the drill lives on the emitter's own charge, a short burst that the mark sets; once it is spent the drill waits until a
 * quarter of the charge has come back, which takes a few times the length of the burst, and then runs again.
 */
public final class Power {
	/** Charge units drawn each tick the emitter runs alone. */
	public static final int DRAW = 5;
	/** Charge units that come back each tick the emitter is not being drawn on. */
	public static final int RECHARGE = 1;
	/** The share of a full charge that must be back before a spent emitter runs again. */
	public static final double RESUME = 0.25;

	public enum Source {
		FUEL, CHARGE, NONE
	}

	/** What is saved with the drill. */
	public static final class State {
		/** Ticks left on the fuel that is lit. */
		public int burn;
		/** Emitter charge in units. Starts above any capacity and is brought down to it on first use, so a new drill is full. */
		public int charge = Integer.MAX_VALUE;
		public boolean spent;
	}

	private Power() {
	}

	public static int capacity(DrillMark mark) {
		return mark.burstSeconds() * 20 * DRAW;
	}

	/**
	 * One tick of running. {@code fuel} is asked for a new item only when nothing is burning and the drill wants power; it
	 * returns the ticks that item burns, or 0 when there is none.
	 */
	public static Source step(State state, DrillMark mark, IntSupplier fuel) {
		int cap = capacity(mark);
		state.charge = Math.min(state.charge, cap);
		if (state.burn > 0) {
			state.burn--;
			recharge(state, cap);
			return Source.FUEL;
		}
		int ticks = fuel.getAsInt();
		if (ticks > 0) {
			state.burn = ticks - 1;
			recharge(state, cap);
			return Source.FUEL;
		}
		if (!state.spent && state.charge >= DRAW) {
			state.charge -= DRAW;
			if (state.charge < DRAW) {
				state.spent = true;
			}
			return Source.CHARGE;
		}
		recharge(state, cap);
		return Source.NONE;
	}

	/** A tick with the drill not cutting: the emitter charges and fuel that is lit waits instead of burning away. */
	public static void idle(State state, DrillMark mark) {
		int cap = capacity(mark);
		state.charge = Math.min(state.charge, cap);
		recharge(state, cap);
	}

	private static void recharge(State state, int cap) {
		state.charge = Math.min(cap, state.charge + RECHARGE);
		if (state.spent && state.charge >= cap * RESUME) {
			state.spent = false;
		}
	}
}
