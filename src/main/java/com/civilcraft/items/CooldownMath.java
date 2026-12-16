package com.civilcraft.items;

/** The arithmetic of ability cooldowns in ticks, shared by new casts and by what shortens one that is already running. */
public final class CooldownMath {
	/** What each copy fragment taken in leaves of every cooldown: a tenth off what is left, so fragments compound. */
	public static final double FRAGMENT_FACTOR = 0.9;

	private CooldownMath() {
	}

	/** A fresh cooldown of {@code ticks} with every multiplier applied: at least 1 tick, since a cast always costs something. */
	public static int cast(int ticks, double factor) {
		return ticks <= 0 ? 0 : Math.max(1, (int) Math.round(ticks * Math.max(0, factor)));
	}

	/** What is left of every cooldown after {@code spent} fragments have been taken in. */
	public static double fragmentFactor(int spent) {
		return Math.pow(FRAGMENT_FACTOR, Math.max(0, spent));
	}

	/**
	 * A cooldown of {@code ticks} after {@code spent} fragments, rounded to the nearest whole second. One that was a second or
	 * more never drops below a second, and one shorter than a second keeps at least a tick.
	 */
	public static int withFragments(int ticks, int spent) {
		if (spent <= 0 || ticks <= 0) {
			return ticks;
		}
		double scaled = ticks * fragmentFactor(spent);
		if (ticks < 20) {
			return Math.max(1, (int) Math.round(scaled));
		}
		return Math.max(20, (int) Math.round(scaled / 20) * 20);
	}

	/** The multiplier for a cooldown that is {@code percent} shorter. */
	public static double factorFor(double percent) {
		return Math.clamp(1 - percent / 100, 0, 1);
	}
}
