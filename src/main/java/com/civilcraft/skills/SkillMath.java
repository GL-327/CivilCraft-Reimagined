package com.civilcraft.skills;

/** The XP curve. Level 1 is where everyone starts; {@code need(L)} is the XP from level L to L+1. */
public final class SkillMath {
	public static final int MAX_LEVEL = 50;
	/** The levels that bring a perk choice, as {@code Perk.MILESTONES} has them. Plain numbers, so reading them loads nothing else. */
	public static final int[] PERK_LEVELS = {5, 10, 15, 20, 25, 30, 35, 40, 45, 50};

	private static final double[] TOTAL = new double[MAX_LEVEL + 1];

	static {
		for (int level = 1; level < MAX_LEVEL; level++) {
			TOTAL[level + 1] = TOTAL[level] + need(level);
		}
	}

	private SkillMath() {
	}

	/** True when going from one level to another passes a level that brings a perk choice, the one arrived at included. */
	public static boolean perkBetween(int from, int to) {
		for (int level : PERK_LEVELS) {
			if (level > from && level <= to) {
				return true;
			}
		}
		return false;
	}

	public static long need(int level) {
		// Eased by about 15 percent from the first curve, so every level comes a little sooner.
		return Math.round((102.0 * level * level + 323.0 * level) / 50) * 50;
	}

	/** Total XP a player must have earned to be at {@code level}. */
	public static double total(int level) {
		return TOTAL[Math.clamp(level, 1, MAX_LEVEL)];
	}

	public static int levelFor(double xp) {
		int level = 1;
		while (level < MAX_LEVEL && xp >= TOTAL[level + 1]) {
			level++;
		}
		return level;
	}

	/** XP earned inside the current level; 0 at the maximum. */
	public static double into(double xp, int level) {
		return level >= MAX_LEVEL ? 0 : xp - TOTAL[level];
	}

	/** XP needed to finish the current level; 0 at the maximum. */
	public static long toNext(int level) {
		return level >= MAX_LEVEL ? 0 : need(level);
	}
}
