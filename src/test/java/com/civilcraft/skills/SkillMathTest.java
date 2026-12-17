package com.civilcraft.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SkillMathTest {
	/** The sample rows of the catalog: level reached, XP for that level, cumulative XP. */
	private static final long[][] CATALOG = {
		{2, 450, 450}, {5, 2_900, 6_300}, {10, 11_150, 43_550}, {15, 24_500, 137_400}, {20, 42_950, 313_250},
		{25, 66_500, 596_600}, {30, 95_150, 1_013_050}, {35, 128_900, 1_588_050}, {40, 167_750, 2_347_000},
		{45, 211_700, 3_315_500}, {50, 260_750, 4_519_050}};

	@Test
	void curveMatchesTheCatalogSamples() {
		for (long[] row : CATALOG) {
			int level = (int) row[0];
			assertEquals(row[1], SkillMath.need(level - 1), "XP for level " + level);
			assertEquals(row[2], SkillMath.total(level), "cumulative XP for level " + level);
		}
	}

	@Test
	void levelForFindsTheLevelOnEitherSideOfAThreshold() {
		assertEquals(1, SkillMath.levelFor(0));
		assertEquals(1, SkillMath.levelFor(449.9));
		assertEquals(2, SkillMath.levelFor(450));
		assertEquals(3, SkillMath.levelFor(3_399));
		assertEquals(4, SkillMath.levelFor(3_400));
		assertEquals(5, SkillMath.levelFor(6_300));
		assertEquals(SkillMath.MAX_LEVEL, SkillMath.levelFor(4_519_050));
		assertEquals(SkillMath.MAX_LEVEL, SkillMath.levelFor(99_999_999));
	}

	@Test
	void progressInsideALevel() {
		assertEquals(300, SkillMath.into(750, 2));
		assertEquals(0, SkillMath.into(99_999_999, SkillMath.MAX_LEVEL));
		assertEquals(0, SkillMath.toNext(SkillMath.MAX_LEVEL));
		assertEquals(1_050, SkillMath.toNext(2));
	}
}
