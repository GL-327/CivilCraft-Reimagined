package com.civilcraft.world.travel;

import java.util.OptionalInt;
import java.util.function.IntFunction;

/** Where /top sets a player down in one column. Kept apart from the world so the choice can be tested on a made up column. */
public final class TopColumn {
	/** What a block is to someone standing in or on it. */
	public enum Kind {
		/** Nothing in the way: air, grass, flowers. */
		AIR,
		/** Something to stand on. */
		SOLID,
		/** Solid, but it is a tree and not ground. */
		LEAVES,
		WATER,
		LAVA,
		/** Burns, pricks or sticks, and is not ground either. */
		HAZARD
	}

	private TopColumn() {
	}

	/**
	 * The feet height of the highest spot at or under {@code from} and over {@code floor}, or empty. It is a spot where the body
	 * and the head have air, or where the feet are in the top of water with air over the head, and what is under the feet is solid
	 * ground that is not a tree or is water.
	 */
	public static OptionalInt highest(IntFunction<Kind> column, int from, int floor) {
		for (int feet = from; feet > floor; feet--) {
			if (stands(column, feet)) {
				return OptionalInt.of(feet);
			}
		}
		return OptionalInt.empty();
	}

	/** Whether a player could have their feet in block {@code feet} without drowning, burning or hanging in the air. */
	public static boolean stands(IntFunction<Kind> column, int feet) {
		Kind here = column.apply(feet);
		Kind under = column.apply(feet - 1);
		if (column.apply(feet + 1) != Kind.AIR) {
			return false;
		}
		if (here == Kind.AIR) {
			return under == Kind.SOLID;
		}
		return here == Kind.WATER && (under == Kind.WATER || under == Kind.SOLID);
	}

	/** Seconds still to wait, rounded up, 0 when the cooldown is over. */
	public static int cooldownSeconds(long now, long readyAt) {
		return (int) ((Math.max(0, readyAt - now) + 19) / 20);
	}
}
