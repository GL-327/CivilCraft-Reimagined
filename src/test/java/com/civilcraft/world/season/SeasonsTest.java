package com.civilcraft.world.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.stats.Stat;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class SeasonsTest {
	private static long day(String date) {
		return LocalDate.parse(date).toEpochDay();
	}

	@Test
	void seasonsTurnOnMondaysEverySevenDays() {
		// 2026-01-05 is a Monday.
		long start = day("2026-01-05");
		Season first = Seasons.at(start, 7, 0);
		assertEquals(first, Seasons.at(start + 6, 7, 0));
		assertEquals(first.next(), Seasons.at(start + 7, 7, 0));
		assertEquals(first, Seasons.at(start + 28, 7, 0));
		assertEquals(start, Seasons.startOf(start + 5, 7));
		assertEquals(start - 7, Seasons.startOf(start - 1, 7));
	}

	@Test
	void everyMondayStartsAPeriod() {
		long monday = day("2026-03-02");
		assertEquals(monday, Seasons.startOf(monday, 7));
		assertEquals(monday, Seasons.startOf(monday + 6, 7));
	}

	@Test
	void settingASeasonShiftsTheCycle() {
		long today = day("2026-06-17");
		for (Season wanted : Season.values()) {
			int shift = Seasons.shiftFor(wanted, today, 7);
			assertEquals(wanted, Seasons.at(today, 7, shift));
			assertEquals(wanted.next(), Seasons.at(today + 7, 7, shift));
		}
	}

	@Test
	void aFakeClockDrivesTheCurrentDay() {
		java.time.Instant at = LocalDate.parse("2026-01-05").atStartOfDay(java.time.ZoneId.of("UTC")).toInstant();
		Seasons.clock = java.time.Clock.fixed(at, java.time.ZoneId.of("UTC"));
		try {
			assertEquals(Seasons.at(day("2026-01-05"), 7, 0), Seasons.at(java.time.LocalDate.now(Seasons.clock).toEpochDay(), 7, 0));
		} finally {
			Seasons.clock = java.time.Clock.systemDefaultZone();
		}
	}

	@Test
	void gatheringStatsMatchTheCatalog() {
		assertEquals(Stat.FARMING_FORTUNE, Season.BLOOMTIDE.stat);
		assertEquals(Stat.FISHING_SPEED, Season.HIGHSUN.stat);
		assertEquals(Stat.FORAGING_FORTUNE, Season.EMBERFALL.stat);
		assertEquals(Stat.MINING_FORTUNE, Season.DEEPFROST.stat);
		for (Season season : Season.values()) {
			assertEquals(15, season.fortune);
		}
		assertEquals(1, Season.HIGHSUN.extra(Stat.SEA_CREATURE_CHANCE));
		assertEquals(0, Season.BLOOMTIDE.extra(Stat.SEA_CREATURE_CHANCE));
	}

	@Test
	void creaturesAndWorldEffects() {
		assertEquals(0.05, Season.EMBERFALL.tierBonus());
		assertEquals(0, Season.DEEPFROST.tierBonus());
		assertTrue(Season.BLOOMTIDE.breedsDouble());
		assertTrue(Season.HIGHSUN.drainsDesertHunger());
		assertTrue(Season.DEEPFROST.snows());
		assertEquals(2, Season.BLOOMTIDE.riftWeight("thornwild"));
		assertEquals(1, Season.BLOOMTIDE.riftWeight("gloomfen"));
		assertEquals(2, Season.HIGHSUN.riftWeight("tidewrack"));
		assertEquals(2, Season.HIGHSUN.riftWeight("scorchland"));
		assertEquals(2, Season.EMBERFALL.riftWeight("gloomfen"));
		assertEquals(2, Season.DEEPFROST.riftWeight("rimefrost"));
		assertEquals(120, Season.EMBERFALL.huntMinutes);
		assertEquals(90, Season.BLOOMTIDE.huntMinutes);
	}

	@Test
	void cropsGrowByTheSeason() {
		assertEquals(1.25, Season.BLOOMTIDE.growth(false, false));
		assertEquals(1, Season.BLOOMTIDE.growth(false, true));
		assertEquals(1.25, Season.EMBERFALL.growth(false, true));
		assertEquals(1, Season.EMBERFALL.growth(false, false));
		assertEquals(0.75, Season.DEEPFROST.growth(false, false));
		assertEquals(1, Season.DEEPFROST.growth(true, false));
		assertEquals(1, Season.HIGHSUN.growth(false, false));
	}

	@Test
	void pricesDriftByTheSeason() {
		assertEquals(0.9, Season.BLOOMTIDE.price("enchanted_wheat"));
		assertEquals(1, Season.BLOOMTIDE.price("enchanted_iron"));
		assertEquals(0.9, Season.HIGHSUN.price("enchanted_cod"));
		assertEquals(0.9, Season.EMBERFALL.price("enchanted_oak"));
		assertEquals(1.1, Season.EMBERFALL.price("grave_silt"));
		assertEquals(0.9, Season.DEEPFROST.price("enchanted_diamond"));
		assertEquals(1.1, Season.DEEPFROST.price("enchanted_wheat"));
		assertFalse(Season.DEEPFROST.price("rift_shard") != 1);
	}
}
