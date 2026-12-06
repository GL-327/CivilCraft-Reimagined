package com.civilcraft.mobs.boss;

import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;

/**
 * One boss attack. When picked, {@link Action#start} lays out its telegraph and schedules its effect to land
 * {@code windup} ticks later; the boss holds still for the wind-up and stays out of the AI's hands for the
 * recovery after it. Times are given in seconds. Use the ready-made shapes in {@link Moves}, or write an action.
 */
public final class Move {
	/** Telegraphs must be on screen this long before anything lands. */
	public static final int MIN_WINDUP_TICKS = 16;

	@FunctionalInterface
	public interface Action {
		void start(BossFight fight, LivingEntity target, int windup);
	}

	private final String name;
	private final Action action;
	private int cooldown = 200;
	private int windup = 24;
	private int recovery = 10;
	private double minRange;
	private double maxRange = 32;
	private int phase = 1;
	private double weight = 1;
	private Predicate<BossFight> condition = fight -> true;

	private Move(String name, Action action) {
		this.name = name;
		this.action = action;
	}

	public static Move of(String name, Action action) {
		return new Move(name, action);
	}

	public Move cooldown(double seconds) {
		this.cooldown = ticks(seconds);
		return this;
	}

	public Move windup(double seconds) {
		int ticks = ticks(seconds);
		if (ticks < MIN_WINDUP_TICKS) {
			throw new IllegalArgumentException(name + ": a wind-up under 0.8 s cannot be dodged");
		}
		this.windup = ticks;
		return this;
	}

	/** Time after the hit lands before the boss moves or picks another attack (dashes and leaps play out here). */
	public Move recovery(double seconds) {
		this.recovery = ticks(seconds);
		return this;
	}

	/** Only picked while the target is this far from the boss. */
	public Move range(double min, double max) {
		this.minRange = min;
		this.maxRange = max;
		return this;
	}

	/** Only picked from this phase on (phases start at 1). */
	public Move fromPhase(int firstPhase) {
		this.phase = firstPhase;
		return this;
	}

	/** Relative chance among the moves that are ready. */
	public Move weight(double relative) {
		this.weight = relative;
		return this;
	}

	public Move when(Predicate<BossFight> extraCondition) {
		this.condition = extraCondition;
		return this;
	}

	public String name() {
		return name;
	}

	public int cooldownTicks() {
		return cooldown;
	}

	public int windupTicks() {
		return windup;
	}

	int recoveryTicks() {
		return recovery;
	}

	double weight() {
		return weight;
	}

	boolean usable(BossFight fight, double distance) {
		return fight.phase() >= phase && distance >= minRange && distance <= maxRange && condition.test(fight);
	}

	void start(BossFight fight, LivingEntity target) {
		action.start(fight, target, windup);
	}

	private static int ticks(double seconds) {
		return (int) Math.round(seconds * 20);
	}
}
