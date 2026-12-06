package com.civilcraft.mobs.boss;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class MovesTest {
	@Test
	void everyReadyMoveIsTelegraphedLongEnough() {
		List<Move> moves = List.of(
			Moves.slam("a", 5, 100), Moves.nova("b", 3, 9, 100), Moves.charge("c", 12, 3, 100),
			Moves.breath("d", 70, 10, 100), Moves.barrage("e", 3, 2.5, 100), Moves.volley("f", 3, 1.5, 20, 100),
			Moves.leap("h", 4, 100), Moves.teleportStrike("i", 3, 100), Moves.tether("j", 16, 50, 1.5),
			Moves.pool("k", 3, 5, 40), Moves.charge("l", 12, 2, 100, 2, 1.5),
			Moves.tether("m", 20, 50, 1.6, com.civilcraft.vfx.Tether.Options.cord(0xFFFFFF)));
		for (Move move : moves) {
			assertTrue(move.windupTicks() >= Move.MIN_WINDUP_TICKS, move.name());
			assertTrue(move.cooldownTicks() > move.windupTicks(), move.name());
		}
	}
}
