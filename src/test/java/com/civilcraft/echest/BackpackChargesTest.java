package com.civilcraft.echest;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BackpackChargesTest {
	private static final long M = BackpackCharges.CHARGE_MILLIS;

	@Test
	void eachDeathSpendsOneUntilNoneAreLeftThenTheBackpackDrops() {
		BackpackCharges.State state = new BackpackCharges.State();
		for (int i = 0; i < BackpackCharges.MAX; i++) {
			assertEquals(1, BackpackCharges.die(state, false, 0));
		}
		assertEquals(0, BackpackCharges.charges(state, 0));
		assertEquals(0, BackpackCharges.die(state, false, 0));
	}

	@Test
	void chargesComeBackOneAtATime() {
		BackpackCharges.State state = new BackpackCharges.State();
		BackpackCharges.die(state, false, 0);
		BackpackCharges.die(state, false, 0);
		assertEquals(3, BackpackCharges.charges(state, M - 1));
		assertEquals(4, BackpackCharges.charges(state, M));
		assertEquals(M, BackpackCharges.nextIn(state, M));
		assertEquals(5, BackpackCharges.charges(state, 2 * M));
		assertEquals(0, BackpackCharges.nextIn(state, 2 * M));
	}

	@Test
	void aPlayerKillSpendsTwoThatComeBackTwiceAsFast() {
		BackpackCharges.State state = new BackpackCharges.State();
		assertEquals(2, BackpackCharges.die(state, true, 0));
		assertEquals(3, BackpackCharges.charges(state, 0));
		assertEquals(4, BackpackCharges.charges(state, M / 2));
		assertEquals(5, BackpackCharges.charges(state, M));
	}

	@Test
	void aPlayerKillWithOneChargeLeftSpendsOnlyThatOne() {
		BackpackCharges.State state = new BackpackCharges.State();
		for (int i = 0; i < BackpackCharges.MAX - 1; i++) {
			BackpackCharges.die(state, false, 0);
		}
		assertEquals(1, BackpackCharges.die(state, true, 0));
		assertEquals(0, BackpackCharges.charges(state, 0));
	}

	@Test
	void aFullBackpackStartsItsClockAtTheDeath() {
		BackpackCharges.State state = new BackpackCharges.State();
		BackpackCharges.die(state, false, 10 * M);
		assertEquals(4, BackpackCharges.charges(state, 11 * M - 1));
		assertEquals(5, BackpackCharges.charges(state, 11 * M));
	}
}
