package com.civilcraft.items.mastery;

/**
 * The one rule that keeps mastery from being farmed. {@link #multiplier} turns what is known about a kill into a share
 * of the experience it would have paid: 1 for a fair fight, a sliver for a grinder. The spawner rule itself is not
 * written here: the caller asks the skills code ({@code XpSources.farmed}) so both systems agree on what a farmed mob is.
 */
public final class KillScore {
	/** A mob from a spawner block, a mod spawner, or one that lost most of its health to the world. */
	public static final double FARMED_SHARE = 0.05;
	/** A mob that stood still for its whole life. */
	public static final double IDLE_SHARE = 0.2;
	/** A mob that never turned on anyone. */
	public static final double UNPROVOKED_SHARE = 0.3;
	/** Each repeat of the same kind inside the window is worth this much of the one before. */
	public static final double REPEAT_DECAY = 0.8;
	public static final double REPEAT_FLOOR = 0.1;
	public static final long WINDOW_TICKS = 10 * 60 * 20;
	/** Kills this close to each other count as the same spot. */
	public static final double CROWD_RADIUS = 6;
	public static final double CROWD_DECAY = 0.85;
	public static final double CROWD_FLOOR = 0.15;
	/** A kill must keep at least this share for its kind to count as a new one. */
	public static final double COUNTS_AS_NEW = 0.5;

	private KillScore() {
	}

	/**
	 * @param farmed the mob came from a spawner or lost most of its health to the world
	 * @param idle it never moved from where it was first hit
	 * @param unprovoked it never targeted anyone
	 * @param sameKindInWindow kills of this kind by this player in the last 10 minutes
	 * @param killsNearby kills by this player within {@link #CROWD_RADIUS} blocks in the last 10 minutes
	 */
	public record Context(boolean farmed, boolean idle, boolean unprovoked, int sameKindInWindow, int killsNearby) {
	}

	public static double multiplier(Context c) {
		double m = 1;
		if (c.farmed()) {
			m *= FARMED_SHARE;
		}
		if (c.idle()) {
			m *= IDLE_SHARE;
		}
		if (c.unprovoked()) {
			m *= UNPROVOKED_SHARE;
		}
		m *= Math.max(REPEAT_FLOOR, Math.pow(REPEAT_DECAY, Math.max(0, c.sameKindInWindow())));
		m *= Math.max(CROWD_FLOOR, Math.pow(CROWD_DECAY, Math.max(0, c.killsNearby())));
		return m;
	}
}
