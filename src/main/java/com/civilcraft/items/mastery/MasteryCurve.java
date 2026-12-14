package com.civilcraft.items.mastery;

/** The level curve of weapon mastery: 25 levels, each dearer than the last. All the numbers live here. */
public final class MasteryCurve {
	public static final int MAX_LEVEL = 25;
	/** Total experience for level n is {@code SCALE * n^POWER}: level 5 is 4 thousand, level 25 about 178 thousand. */
	static final double SCALE = 150;
	static final double POWER = 2.2;
	/** Damage bonus per level, in percent, for the weapon type only. */
	public static final double DAMAGE_PERCENT_PER_LEVEL = 1;
	public static final int MILESTONE_EVERY = 5;

	private MasteryCurve() {
	}

	/** Total experience needed to be at {@code level}. */
	public static double totalFor(int level) {
		return level <= 0 ? 0 : Math.round(SCALE * Math.pow(Math.min(level, MAX_LEVEL), POWER));
	}

	public static int levelFor(double xp) {
		int level = 0;
		while (level < MAX_LEVEL && xp >= totalFor(level + 1)) {
			level++;
		}
		return level;
	}

	/** How many of levels 5, 10, 15, 20 and 25 are reached. */
	public static int milestones(int level) {
		return Math.min(level, MAX_LEVEL) / MILESTONE_EVERY;
	}

	/** 0 to 1 through the current level, 1 at the top. */
	public static double progress(double xp) {
		int level = levelFor(xp);
		if (level >= MAX_LEVEL) {
			return 1;
		}
		double low = totalFor(level);
		return (xp - low) / (totalFor(level + 1) - low);
	}
}
