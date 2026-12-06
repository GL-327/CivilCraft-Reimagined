package com.civilcraft.slayer;

/** Slayer levels per family from cumulative slayer XP. */
public final class Levels {
	public static final int MAX = 7;

	private static final long[] XP = {50, 250, 1_000, 3_000, 8_000, 20_000, 50_000};

	private Levels() {
	}

	public static int forXp(long xp) {
		int level = 0;
		while (level < MAX && xp >= XP[level]) {
			level++;
		}
		return level;
	}

	/** Cumulative XP needed to reach {@code level} (0 for level 0). */
	public static long xpFor(int level) {
		return level <= 0 ? 0 : XP[Math.min(level, MAX) - 1];
	}

	/** XP still missing for the next level, or 0 at the top. */
	public static long toNext(long xp) {
		int level = forXp(xp);
		return level >= MAX ? 0 : XP[level] - xp;
	}
}
