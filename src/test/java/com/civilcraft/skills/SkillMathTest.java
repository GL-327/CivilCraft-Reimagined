package com.civilcraft.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SkillMathTest {
	/** The sample rows of the catalog: level reached, XP for that level, cumulative XP. */
	private static final long[][] CATALOG = {
		{2, 500, 500}, {5, 3_450, 7_400}, {10, 13_150, 51_300}, {15, 28_850, 161_700}, {20, 50_550, 368_600},
		{25, 78_250, 702_000}, {30, 111_950, 1_191_900}, {35, 151_650, 1_868_300}, {40, 197_350, 2_761_200},
		{45, 249_050, 3_900_600}, {50, 306_750, 5_316_500}};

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
		assertEquals(1, SkillMath.levelFor(499.9));
		assertEquals(2, SkillMath.levelFor(500));
		assertEquals(3, SkillMath.levelFor(3_949));
		assertEquals(4, SkillMath.levelFor(3_950));
		assertEquals(5, SkillMath.levelFor(7_400));
		assertEquals(SkillMath.MAX_LEVEL, SkillMath.levelFor(5_316_500));
		assertEquals(SkillMath.MAX_LEVEL, SkillMath.levelFor(99_999_999));
	}

	@Test
	void progressInsideALevel() {
		assertEquals(250, SkillMath.into(750, 2));
		assertEquals(0, SkillMath.into(99_999_999, SkillMath.MAX_LEVEL));
		assertEquals(0, SkillMath.toNext(SkillMath.MAX_LEVEL));
		assertEquals(1_250, SkillMath.toNext(2));
	}
}
