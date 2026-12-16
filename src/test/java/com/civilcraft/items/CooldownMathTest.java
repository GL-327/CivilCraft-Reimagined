package com.civilcraft.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CooldownMathTest {
	@Test
	void eachFragmentTakesATenthAndTheyCompound() {
		assertEquals(1, CooldownMath.fragmentFactor(0), 1e-9);
		assertEquals(0.9, CooldownMath.fragmentFactor(1), 1e-9);
		assertEquals(0.81, CooldownMath.fragmentFactor(2), 1e-9);
		assertEquals(1, CooldownMath.fragmentFactor(-3), 1e-9);
	}

	@Test
	void aCooldownWithFragmentsIsRoundedToWholeSeconds() {
		assertEquals(600, CooldownMath.withFragments(600, 0));
		assertEquals(540, CooldownMath.withFragments(600, 1), "30 s becomes 27 s");
		assertEquals(480, CooldownMath.withFragments(600, 2), "24.3 s rounds to 24 s");
		assertEquals(100, CooldownMath.withFragments(100, 1), "90 ticks is 4.5 s, which rounds to 5 s");
	}

	@Test
	void aCooldownNeverDropsBelowASecondOrToNothing() {
		assertEquals(20, CooldownMath.withFragments(20, 30));
		assertEquals(20, CooldownMath.withFragments(400, 40));
		assertEquals(1, CooldownMath.withFragments(5, 40));
		assertEquals(0, CooldownMath.withFragments(0, 3));
		for (int ticks = 1; ticks < 2_000; ticks += 7) {
			int after = CooldownMath.withFragments(ticks, 5);
			assertTrue(after >= 1 && after <= Math.max(ticks, 20), ticks + " became " + after);
		}
	}

	@Test
	void aNewCooldownTakesEveryFactorAndLastsAtLeastATick() {
		assertEquals(200, CooldownMath.cast(200, 1));
		assertEquals(194, CooldownMath.cast(200, 0.97));
		assertEquals(1, CooldownMath.cast(1, 0.5));
		assertEquals(1, CooldownMath.cast(20, 0));
		assertEquals(0, CooldownMath.cast(0, 0.5));
	}

	@Test
	void shorterByAPercentIsAFactor() {
		assertEquals(0.97, CooldownMath.factorFor(3), 1e-9);
		assertEquals(1, CooldownMath.factorFor(0), 1e-9);
		assertEquals(0, CooldownMath.factorFor(150), 1e-9);
		assertEquals(1, CooldownMath.factorFor(-5), 1e-9);
	}
}
