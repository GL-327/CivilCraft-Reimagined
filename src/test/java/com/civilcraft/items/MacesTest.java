package com.civilcraft.items;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MacesTest {
	@Test
	void aHopAddsNothingAndADropAddsByTheBlockUpToTheMost() {
		assertEquals(0, Maces.bonusPercent(0));
		assertEquals(0, Maces.bonusPercent(1.4));
		assertEquals(1.5 * Maces.PERCENT_A_BLOCK, Maces.bonusPercent(1.5));
		assertEquals(6 * Maces.PERCENT_A_BLOCK, Maces.bonusPercent(6));
		assertEquals(Maces.MOST_FALL * Maces.PERCENT_A_BLOCK, Maces.bonusPercent(40));
	}
}
