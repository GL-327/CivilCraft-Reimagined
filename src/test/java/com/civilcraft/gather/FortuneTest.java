package com.civilcraft.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FortuneTest {
	@Test
	void noFortuneChangesNothing() {
		assertEquals(3, Fortune.scale(3, 0, 0.99));
	}

	@Test
	void wholeMultipliersAreExact() {
		assertEquals(6, Fortune.scale(3, 100, 0.99));
		assertEquals(9, Fortune.scale(3, 200, 0));
	}

	@Test
	void theFractionalPartIsRolled() {
		// 150 fortune on 3 items is 7.5.
		assertEquals(8, Fortune.scale(3, 150, 0.49));
		assertEquals(7, Fortune.scale(3, 150, 0.5));
		assertEquals(7, Fortune.scale(3, 150, 0.99));
	}

	@Test
	void theAverageFollowsTheMultiplier() {
		int total = 0;
		int rolls = 10_000;
		for (int i = 0; i < rolls; i++) {
			total += Fortune.scale(1, 35, (i + 0.5) / rolls);
		}
		assertEquals(1.35, total / (double) rolls, 0.001);
	}

	@Test
	void pastAHundredADropCanTripleAndPastTwoHundredQuadruple() {
		// 150 fortune is two and a half times: double on a high roll, triple on a low one.
		assertEquals(3, Fortune.scale(1, 150, 0.4));
		assertEquals(2, Fortune.scale(1, 150, 0.6));
		assertEquals(4, Fortune.scale(1, 250, 0.4));
		assertEquals(3, Fortune.scale(1, 250, 0.6));
		assertEquals(5, Fortune.scale(1, 400, 0.99));
	}
}