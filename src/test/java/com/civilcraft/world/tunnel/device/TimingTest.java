package com.civilcraft.world.tunnel.device;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TimingTest {
	@Test
	void freshPlayerMayStart() {
		assertNull(Timing.refusal(10_000, Timing.NEVER, Timing.NEVER));
	}

	@Test
	void beingHurtLocksTheDeviceForAWhile() {
		assertTrue(Timing.inCombat(1000, 900));
		assertNotNull(Timing.refusal(1000, 900, Timing.NEVER));
		assertFalse(Timing.inCombat(1000, 1000 - Timing.COMBAT_TICKS));
		assertNull(Timing.refusal(1000 + Timing.COMBAT_TICKS, 1000, Timing.NEVER));
	}

	@Test
	void aTripStartsACooldown() {
		assertEquals(Timing.COOLDOWN_TICKS, Timing.cooldownLeft(500, 500));
		assertEquals(0, Timing.cooldownLeft(500 + Timing.COOLDOWN_TICKS, 500));
		assertEquals(0, Timing.cooldownLeft(500, Timing.NEVER));
		assertNotNull(Timing.refusal(600, Timing.NEVER, 500));
		assertNull(Timing.refusal(500 + Timing.COOLDOWN_TICKS, Timing.NEVER, 500));
	}

	@Test
	void damageDuringTheWarmupBreaksIt() {
		assertTrue(Timing.interrupted(100, 150));
		assertTrue(Timing.interrupted(100, 100));
		assertFalse(Timing.interrupted(100, 99));
		assertFalse(Timing.interrupted(100, Timing.NEVER));
	}

	@Test
	void warmupLengthAndSeconds() {
		assertFalse(Timing.warmedUp(100 + Timing.WARMUP_TICKS - 1, 100));
		assertTrue(Timing.warmedUp(100 + Timing.WARMUP_TICKS, 100));
		assertEquals(5, Timing.seconds(Timing.WARMUP_TICKS));
		assertEquals(1, Timing.seconds(1));
		assertEquals(0, Timing.seconds(-4));
	}

	@Test
	void theWarmupIsShorterThanTheCombatLock() {
		assertTrue(Timing.WARMUP_TICKS < Timing.COMBAT_TICKS);
		assertTrue(Timing.COOLDOWN_TICKS > Timing.WARMUP_TICKS);
	}
}
