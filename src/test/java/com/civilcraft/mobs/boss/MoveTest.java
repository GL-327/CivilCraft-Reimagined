package com.civilcraft.mobs.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class MoveTest {
	@Test
	void timingsAreGivenInSeconds() {
		Move move = Move.of("Test", (fight, target, windup) -> {
		}).cooldown(8).windup(1.4).recovery(0.5);
		assertEquals(160, move.cooldownTicks());
		assertEquals(28, move.windupTicks());
		assertEquals(10, move.recoveryTicks());
	}

	@Test
	void undodgeableWindupsAreRejected() {
		Move move = Move.of("Too fast", (fight, target, windup) -> {
		});
		assertThrows(IllegalArgumentException.class, () -> move.windup(0.5));
		assertEquals(Move.MIN_WINDUP_TICKS, move.windup(0.8).windupTicks());
	}
}
