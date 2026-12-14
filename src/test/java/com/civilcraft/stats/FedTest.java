package com.civilcraft.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FedTest {
	@Test
	void healthRegenAddsToTheBaseHealing() {
		assertEquals(0, Fed.bonusPerSecond(1000, 0));
		assertEquals(0, Fed.bonusPerSecond(1000, -20));
		// 100 Health Regen doubles the base: 1.25% of max health a second on top.
		assertEquals(12.5, Fed.bonusPerSecond(1000, 100), 1e-9);
		assertEquals(3.125, Fed.bonusPerSecond(500, 50), 1e-9);
	}

	@Test
	void aHealIsAShareOfMaxHealthWithAFloor() {
		assertEquals(600, Fed.healAmount(1000, 0.60, false), 1e-9);
		assertEquals(58, Fed.healAmount(1000, 0.058, false), 1e-9);
		assertEquals(2, Fed.healAmount(20, 0.01, false), 1e-9);
	}

	@Test
	void theTooltipWordFollowsTheSizeOfTheHeal() {
		assertEquals("light heal", Fed.healWord(0.06));
		assertEquals("solid heal", Fed.healWord(0.25));
		assertEquals("strong heal", Fed.healWord(0.60));
	}
}
