package com.civilcraft.level;

/**
 * The file level formula, free of Minecraft types. Points come from what a player already does and every
 * {@link #POINTS_PER_LEVEL} points is one level. A fresh file is level 1 and a full one is about 82.
 */
public final class LevelMath {
	/** Points for each skill level above 1. Seven skills to 50 give 343. */
	public static final int PER_SKILL_LEVEL = 1;
	/** Points for each collection tier. 33 collections of seven tiers give 231. */
	public static final int PER_COLLECTION_TIER = 1;
	/** Points for each bestiary tier. 14 families of seven tiers give 98. */
	public static final int PER_BESTIARY_TIER = 1;
	/** Points for each slayer level, worth more as each one takes a boss. Seven slayers to 7 give 147. */
	public static final int PER_SLAYER_LEVEL = 3;
	public static final int POINTS_PER_LEVEL = 10;

	/** Points from each source; the level follows from their sum. */
	public record Breakdown(int skills, int collections, int bestiary, int slayer) {
		public int total() {
			return skills + collections + bestiary + slayer;
		}

		public int level() {
			return levelFor(total());
		}

		/** Points still needed for the next level. */
		public int toNext() {
			return pointsFor(level() + 1) - total();
		}
	}

	private LevelMath() {
	}

	/** {@code skillLevels} counts only the levels above 1 in each skill, so a fresh file scores 0. */
	public static Breakdown breakdown(int skillLevels, int collectionTiers, int bestiaryTiers, int slayerLevels) {
		return new Breakdown(Math.max(0, skillLevels) * PER_SKILL_LEVEL, Math.max(0, collectionTiers) * PER_COLLECTION_TIER,
			Math.max(0, bestiaryTiers) * PER_BESTIARY_TIER, Math.max(0, slayerLevels) * PER_SLAYER_LEVEL);
	}

	public static int levelFor(int points) {
		return 1 + Math.max(0, points) / POINTS_PER_LEVEL;
	}

	/** Points a file needs to be at {@code level}. */
	public static int pointsFor(int level) {
		return Math.max(0, level - 1) * POINTS_PER_LEVEL;
	}
}
