package com.civilcraft.world.tunnel.device;

/**
 * When the device may be used. A short warm-up that any damage breaks, a lock after taking damage and a cooldown after each
 * trip, so it is a way to get about and not a way to leave a fight. Times are server ticks; -1 means it never happened.
 */
public final class Timing {
	public static final int WARMUP_TICKS = 100;
	public static final int COOLDOWN_TICKS = 20 * 45;
	public static final int COMBAT_TICKS = 20 * 8;
	public static final long NEVER = -1;

	private Timing() {
	}

	/** Whether the player was hurt too recently to start. */
	public static boolean inCombat(long now, long lastHurt) {
		return lastHurt != NEVER && now - lastHurt < COMBAT_TICKS;
	}

	/** Ticks left of the cooldown from the last trip, 0 when it is over. */
	public static long cooldownLeft(long now, long lastTrip) {
		return lastTrip == NEVER ? 0 : Math.max(0, lastTrip + COOLDOWN_TICKS - now);
	}

	/** A warm-up that began at {@code started} is broken by any damage after it. */
	public static boolean interrupted(long started, long lastHurt) {
		return lastHurt != NEVER && lastHurt >= started;
	}

	public static boolean warmedUp(long now, long started) {
		return now - started >= WARMUP_TICKS;
	}

	/** Whole seconds, rounded up, for a message. */
	public static int seconds(long ticks) {
		return (int) ((Math.max(0, ticks) + 19) / 20);
	}

	/** The reason the device will not start now, or null when it will. */
	public static String refusal(long now, long lastHurt, long lastTrip) {
		if (inCombat(now, lastHurt)) {
			return "You were hurt a moment ago. Wait " + seconds(lastHurt + COMBAT_TICKS - now) + "s.";
		}
		long left = cooldownLeft(now, lastTrip);
		return left > 0 ? "The device is still settling. Wait " + seconds(left) + "s." : null;
	}
}
