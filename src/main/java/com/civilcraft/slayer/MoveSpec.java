package com.civilcraft.slayer;

import com.civilcraft.mobs.boss.Move;

/**
 * One row of a boss's move table: the wind-up in ticks, the share of a matched player's HP one hit takes and the
 * cooldown. Fights build their moves from these rows, so the table is the single place a number lives and a test can
 * hold it against the catalog.
 */
public record MoveSpec(String name, int windupTicks, double percent, double cooldownSeconds) {
	public MoveSpec {
		if (windupTicks < Move.MIN_WINDUP_TICKS) {
			throw new IllegalArgumentException(name + ": a wind-up under 16 ticks cannot be dodged");
		}
	}

	public double raw(Gear gear) {
		return gear.raw(percent);
	}

	/** Gives {@code move} this row's wind-up and cooldown. */
	public Move tune(Move move) {
		return move.windup(windupTicks / 20.0).cooldown(cooldownSeconds);
	}

	/** A custom move with this row's name, wind-up and cooldown. */
	public Move move(Move.Action action) {
		return tune(Move.of(name, action));
	}
}
