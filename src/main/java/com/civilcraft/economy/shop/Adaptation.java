package com.civilcraft.economy.shop;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The numbers behind the Adaptation buff. Every five hits taken from one kind of attacker add resistance to that kind, and
 * consecutive hits on one enemy ramp the player's own damage. No world, so the rules can be tested alone.
 */
public final class Adaptation {
	public static final int HITS_PER_STEP = 5;
	public static final double STEP = 0.15;
	public static final double CAP = 0.75;
	public static final double BOSS_CAP = 0.50;
	public static final double RAMP_STEP = 0.06;
	public static final int RAMP_MAX_HITS = 10;
	public static final int RAMP_TICKS = 160;

	private final Map<String, Integer> taken = new HashMap<>();
	private UUID target;
	private int chain;
	private long lastHit;

	/** The share of damage from this kind of attacker that is shrugged off. */
	public double resistance(String kind, boolean boss) {
		return resistanceAfter(taken.getOrDefault(kind, 0), boss);
	}

	static double resistanceAfter(int hits, boolean boss) {
		return Math.min(boss ? BOSS_CAP : CAP, hits / HITS_PER_STEP * STEP);
	}

	/** Counts one hit taken. Returns true when it raised the resistance this kind gets. */
	public boolean took(String kind, boolean boss) {
		int before = taken.getOrDefault(kind, 0);
		taken.put(kind, before + 1);
		return resistanceAfter(before + 1, boss) > resistanceAfter(before, boss);
	}

	/** The bonus the next hit on {@code enemy} gets, 0 to 0.6. */
	public double bonus(UUID enemy, long now) {
		return continuing(enemy, now) ? Math.min(RAMP_MAX_HITS, chain) * RAMP_STEP : 0;
	}

	/** Counts a hit dealt. Returns the bonus the next hit on the same enemy will get. */
	public double dealt(UUID enemy, long now) {
		chain = continuing(enemy, now) ? Math.min(RAMP_MAX_HITS, chain + 1) : 1;
		target = enemy;
		lastHit = now;
		return chain * RAMP_STEP;
	}

	private boolean continuing(UUID enemy, long now) {
		return enemy.equals(target) && now - lastHit <= RAMP_TICKS;
	}
}
