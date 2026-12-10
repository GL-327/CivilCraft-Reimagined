package com.civilcraft.economy.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class AdaptationTest {
	private static final UUID A = UUID.randomUUID();
	private static final UUID B = UUID.randomUUID();

	@Test
	void everyFifthHitFromOneKindAddsFifteenPercent() {
		Adaptation adaptation = new Adaptation();
		for (int i = 1; i <= 4; i++) {
			assertFalse(adaptation.took("Zombie", false));
		}
		assertTrue(adaptation.took("Zombie", false));
		assertEquals(0.15, adaptation.resistance("Zombie", false), 1e-9);
		for (int i = 6; i <= 9; i++) {
			assertFalse(adaptation.took("Zombie", false));
		}
		assertTrue(adaptation.took("Zombie", false));
		assertEquals(0.30, adaptation.resistance("Zombie", false), 1e-9);
	}

	@Test
	void kindsAreCountedApart() {
		Adaptation adaptation = new Adaptation();
		for (int i = 0; i < 5; i++) {
			adaptation.took("Zombie", false);
		}
		assertEquals(0, adaptation.resistance("Spider", false), 1e-9);
	}

	@Test
	void resistanceStopsAtSeventyFivePercent() {
		Adaptation adaptation = new Adaptation();
		int steps = 0;
		for (int i = 0; i < 200; i++) {
			if (adaptation.took("Zombie", false)) {
				steps++;
			}
		}
		assertEquals(5, steps);
		assertEquals(0.75, adaptation.resistance("Zombie", false), 1e-9);
	}

	@Test
	void bossesAreCappedAtFiftyPercent() {
		Adaptation adaptation = new Adaptation();
		int steps = 0;
		for (int i = 0; i < 200; i++) {
			if (adaptation.took("The Grave Tyrant", true)) {
				steps++;
			}
		}
		assertEquals(4, steps);
		assertEquals(0.50, adaptation.resistance("The Grave Tyrant", true), 1e-9);
		assertEquals(0.75, adaptation.resistance("The Grave Tyrant", false), 1e-9);
	}

	@Test
	void damageRampsSixPercentAHitUpToSixty() {
		Adaptation adaptation = new Adaptation();
		assertEquals(0, adaptation.bonus(A, 0), 1e-9);
		assertEquals(0.06, adaptation.dealt(A, 0), 1e-9);
		assertEquals(0.06, adaptation.bonus(A, 1), 1e-9);
		double last = 0;
		for (int i = 1; i < 30; i++) {
			last = adaptation.dealt(A, i);
		}
		assertEquals(0.60, last, 1e-9);
		assertEquals(0.60, adaptation.bonus(A, 30), 1e-9);
	}

	@Test
	void theRampDropsAfterEightSeconds() {
		Adaptation adaptation = new Adaptation();
		adaptation.dealt(A, 0);
		adaptation.dealt(A, 10);
		assertEquals(0.12, adaptation.bonus(A, 10 + Adaptation.RAMP_TICKS), 1e-9);
		assertEquals(0, adaptation.bonus(A, 11 + Adaptation.RAMP_TICKS), 1e-9);
		assertEquals(0.06, adaptation.dealt(A, 11 + Adaptation.RAMP_TICKS), 1e-9);
	}

	@Test
	void theRampDropsWhenTheTargetChanges() {
		Adaptation adaptation = new Adaptation();
		adaptation.dealt(A, 0);
		adaptation.dealt(A, 5);
		assertEquals(0, adaptation.bonus(B, 6), 1e-9);
		assertEquals(0.06, adaptation.dealt(B, 6), 1e-9);
		assertEquals(0, adaptation.bonus(A, 7), 1e-9);
	}
}
