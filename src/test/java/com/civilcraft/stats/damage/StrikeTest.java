package com.civilcraft.stats.damage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StrikeTest {
	private static final double EPS = 1e-9;

	@Test
	void bonusesStackInTheDesignOrder() {
		// (base + flat) * factor * (1 + percent/100) * multipliers
		Strike strike = new Strike(null, null, Hit.Kind.MELEE, false, 35, 1.5);
		assertEquals(52.5, strike.result(), EPS);
		strike.addFlat(5);
		assertEquals(60, strike.result(), EPS);
		strike.addPercent(10);
		strike.addPercent(10);
		assertEquals(72, strike.result(), EPS);
		strike.multiply(1.5);
		strike.multiply(0.5);
		assertEquals(54, strike.result(), EPS);
	}

	@Test
	void reductionsNeverGoNegative() {
		Strike strike = new Strike(null, null, Hit.Kind.MOB, false, 100, 1);
		strike.addPercent(-250);
		assertEquals(0, strike.result(), EPS);
		Strike flat = new Strike(null, null, Hit.Kind.MOB, false, 10, 1);
		flat.addFlat(-50);
		assertEquals(0, flat.result(), EPS);
	}

	@Test
	void aBlockKeepsTheFullHitForVanillaToJudge() {
		Strike strike = new Strike(null, null, Hit.Kind.MOB, false, 40, 1);
		assertTrue(strike.absorb(0, () -> { }));
		assertEquals(0, strike.result(), EPS);
		assertEquals(40, strike.unabsorbed(), EPS);
		assertTrue(strike.absorbedBy() != null);
	}

	@Test
	void aPartialBlockLetsItsShareThrough() {
		Strike strike = new Strike(null, null, Hit.Kind.MOB, false, 40, 1);
		strike.absorb(0.25, () -> { });
		assertEquals(10, strike.result(), EPS);
	}

	@Test
	void onlyOneBlockClaimsAHit() {
		Strike strike = new Strike(null, null, Hit.Kind.MOB, false, 40, 1);
		assertTrue(strike.absorb(0, () -> { }));
		assertFalse(strike.absorb(0, () -> { }));
	}

	@Test
	void aHitAlreadyCutToNothingIsNotWorthBlocking() {
		Strike strike = new Strike(null, null, Hit.Kind.MOB, false, 40, 1);
		strike.multiply(0);
		assertFalse(strike.dealsDamage());
		assertFalse(strike.absorb(0, () -> { }));
		assertEquals(null, strike.absorbedBy());
	}

	@Test
	void aLaterCutDoesNotHideTheBlock() {
		Strike strike = new Strike(null, null, Hit.Kind.MOB, false, 40, 1);
		strike.absorb(0, () -> { });
		strike.multiply(0);
		assertFalse(strike.dealsDamage());
	}
}
