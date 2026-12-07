package com.civilcraft.items.pet;

import org.jspecify.annotations.Nullable;

/** The pet level curve and stat scaling, free of Minecraft types. */
public final class PetMath {
	public static final int MAX_LEVEL = 100;
	/** Share of the XP earned in a pet's role skill, and of every other skill, that the active pet gains. */
	public static final double ROLE_SHARE = 0.30;
	public static final double OTHER_SHARE = 0.05;
	/** Pet XP for every Trade Good a caravan the owner escorts delivers. */
	public static final int XP_PER_TRADE_GOOD = 10;

	private static final long[] CUMULATIVE = new long[MAX_LEVEL + 1];

	static {
		for (int level = 1; level < MAX_LEVEL; level++) {
			CUMULATIVE[level + 1] = CUMULATIVE[level] + toNext(level);
		}
	}

	private PetMath() {
	}

	/** XP from level {@code level} to the next: 14 x level^1.6, rounded to the nearest 10. */
	public static long toNext(int level) {
		return Math.round(14 * Math.pow(level, 1.6) / 10) * 10;
	}

	/** Total XP a pet has when it reaches {@code level}. */
	public static long xpFor(int level) {
		return CUMULATIVE[Math.clamp(level, 1, MAX_LEVEL)];
	}

	public static int level(long xp) {
		int level = 1;
		while (level < MAX_LEVEL && xp >= CUMULATIVE[level + 1]) {
			level++;
		}
		return level;
	}

	/** Pet XP earned from {@code gained} skill XP: 30% in the role skill, 5% in any other. */
	public static double xpFrom(double gained, boolean roleSkill) {
		return gained * (roleSkill ? ROLE_SHARE : OTHER_SHARE);
	}

	/** One stat at a level, from its values at levels 1, 25, 50 and 100, linear in between, rounded and never below 1. */
	public static int stat(int level, int at1, int at25, int at50, int at100) {
		int clamped = Math.clamp(level, 1, MAX_LEVEL);
		double value;
		if (clamped <= 25) {
			value = lerp(at1, at25, clamped, 1, 25);
		} else if (clamped <= 50) {
			value = lerp(at25, at50, clamped, 25, 50);
		} else {
			value = lerp(at50, at100, clamped, 50, 100);
		}
		return (int) Math.max(1, Math.round(value));
	}

	/** The perk tier a level has reached: 0 below 25, then 1 at 25, 2 at 50 and 3 at 100. */
	public static int perkTier(int level) {
		return level >= 100 ? 3 : level >= 50 ? 2 : level >= 25 ? 1 : 0;
	}

	public static @Nullable Integer nextPerkLevel(int level) {
		return level < 25 ? Integer.valueOf(25) : level < 50 ? Integer.valueOf(50) : level < 100 ? Integer.valueOf(100) : null;
	}

	private static double lerp(int from, int to, int at, int start, int end) {
		return from + (to - from) * (double) (at - start) / (end - start);
	}
}
