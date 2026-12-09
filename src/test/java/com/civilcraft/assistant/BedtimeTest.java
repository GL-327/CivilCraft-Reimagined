package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class BedtimeTest {
	@Test
	void sheSaysGoodNightWhenHerPlayerLiesDown() {
		assertTrue(Power.bedtime(true, false, false, 1_000, null));
		assertFalse(Power.bedtime(false, false, false, 1_000, null));
		// Already asleep, or already on her way down: nothing more to say.
		assertFalse(Power.bedtime(true, true, false, 1_000, null));
		assertFalse(Power.bedtime(true, false, true, 1_000, null));
	}

	@Test
	void inAndOutOfBedDoesNotEarnAGoodNightEachTime() {
		assertFalse(Power.bedtime(true, false, false, 1_000 + Power.BED_GAP_TICKS - 1, 1_000L));
		assertTrue(Power.bedtime(true, false, false, 1_000 + Power.BED_GAP_TICKS, 1_000L));
	}

	@Test
	void aNightSleptThroughGetsAGoodMorning() {
		assertTrue(Power.morning(Surroundings.hour(0)));
		assertTrue(Power.morning(Surroundings.hour(23_500)));
		assertFalse(Power.morning(Surroundings.hour(14_000)));
		assertFalse(Power.morning(Surroundings.hour(6_000)));
	}

	@Test
	void herLinesAreFilledIn() {
		for (List<String> lines : List.of(Power.BED_LINES, Power.MORNING_LINES, Power.EARLY_LINES)) {
			assertTrue(lines.size() >= 2);
			for (String line : lines) {
				assertFalse(line.replace("{name}", "Sam").contains("{"), line);
			}
		}
	}
}
