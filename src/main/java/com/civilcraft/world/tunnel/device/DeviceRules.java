package com.civilcraft.world.tunnel.device;

import com.civilcraft.world.tunnel.Depth;

/**
 * Which copies the transit device opens. The copies are grouped in four bands that end at the stops a tunnel run uses. A
 * guard waits in the last copy of each band. Everyone starts with band 1; the next band opens for the player who beats the
 * guard at the edge of the band before it. Copy 101 is not a copy of this world and the device does not go there.
 */
public final class DeviceRules {
	public static final int BANDS = Depth.runStops();

	private DeviceRules() {
	}

	/** The last copy of a band, where its guard waits. */
	public static int edge(int band) {
		return Depth.runStop(band);
	}

	/** The first copy of a band. */
	public static int first(int band) {
		return band == 1 ? 1 : edge(band - 1) + 1;
	}

	/** Which band a copy is in, from 1 to {@link #BANDS}. */
	public static int bandOf(int copy) {
		for (int band = 1; band <= BANDS; band++) {
			if (Depth.check(copy) <= edge(band)) {
				return band;
			}
		}
		throw new IllegalArgumentException("Copy " + copy + " is past the last band");
	}

	/** How many bands a player has open, having beaten {@code guards} of the guards in order. */
	public static int openBands(int guards) {
		return Math.clamp(guards + 1, 1, BANDS);
	}

	/** The deepest copy the device takes a player to. */
	public static int limit(int guards) {
		return edge(openBands(guards));
	}

	public static boolean mayGo(int copy, int guards) {
		return copy >= 1 && copy <= limit(guards);
	}

	/** The band whose guard stands in {@code copy} for a player who has beaten {@code guards}, or 0 when none does. */
	public static int guardHere(int copy, int guards) {
		if (guards >= BANDS || guards < 0) {
			return 0;
		}
		return copy == edge(guards + 1) ? guards + 1 : 0;
	}

	/** What to tell a player the device will not take to {@code copy}, or null when it will. */
	public static String refusal(int copy, int guards) {
		if (copy < 1 || copy > Depth.LAST_OPEN) {
			return "The device has no reading for copy " + copy + ".";
		}
		if (mayGo(copy, guards)) {
			return null;
		}
		return "Copy " + copy + " is closed to you. Beat the guard at copy " + edge(openBands(guards)) + " first.";
	}
}
