package com.civilcraft.core.death;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DeathChoiceTest {
	@Test
	void theTalismanWaitsThreeHoursThirtyThreeMinutesThirtyThreeSecondsAndThirtyThreeMilliseconds() {
		assertEquals(3 * 3_600_000L + 33 * 60_000L + 33 * 1_000L + 33, DeathChoice.TALISMAN_COOLDOWN_MS);
		assertEquals(12_813_033L, DeathChoice.TALISMAN_COOLDOWN_MS);
	}

	@Test
	void keepingEverythingCostsAQuarterOfThePurseAndATenthOfTheBank() {
		assertEquals(25, DeathChoice.PURSE_PERCENT);
		assertEquals(10, DeathChoice.BANK_PERCENT);
	}
}
