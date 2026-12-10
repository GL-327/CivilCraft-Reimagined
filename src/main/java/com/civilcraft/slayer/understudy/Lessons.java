package com.civilcraft.slayer.understudy;

import com.civilcraft.stats.damage.Hit;
import org.jspecify.annotations.Nullable;

/**
 * What The Understudy has learned from the damage it takes. Each kind of damage has a study meter. Enough damage of one kind
 * starts a Rescan, and a Rescan that runs its full length raises that kind's rank, which is its resistance. A different kind
 * of damage during the Rescan can break it. This class holds only the numbers, so the fight just feeds it hits and ticks.
 */
public final class Lessons {
	public enum Kind {
		MELEE("melee"), RANGED("ranged"), ABILITY("ability"), OTHER("other");

		private final String label;

		Kind(String label) {
			this.label = label;
		}

		public String label() {
			return label;
		}

		/** Which meter a hit feeds. Anything that is not a weapon or an ability shares one meter. */
		public static Kind of(Hit.Kind kind) {
			return switch (kind) {
				case MELEE -> MELEE;
				case RANGED -> RANGED;
				case ABILITY -> ABILITY;
				default -> OTHER;
			};
		}
	}

	public enum Outcome {
		NONE, STARTED, BROKEN
	}

	/** Share of max health one kind must deal since its last lesson to start a Rescan. */
	public static final double STUDY_SHARE = 0.06;
	/** Share of max health a different kind must deal during a Rescan to break it. */
	public static final double BREAK_SHARE = 0.03;
	/** Share of max health it heals when a lesson lands. */
	public static final double HEAL_SHARE = 0.04;
	public static final int RESCAN_TICKS = 40;
	public static final int MAX_RANK = 4;
	private static final double[] RESISTANCE = {0, 0.40, 0.70, 0.88, 0.97};

	private final double[] meter = new double[Kind.values().length];
	private final int[] rank = new int[Kind.values().length];
	private @Nullable Kind scanning;
	private int scanAge;
	private double rival;

	/** The share of a hit a rank shrugs off: 0, 40, 70, 88 or 97 percent. */
	public static double resistanceAt(int rank) {
		return RESISTANCE[Math.clamp(rank, 0, MAX_RANK)];
	}

	/** Records {@code hp} of damage that really landed. {@code maxHp} is its max health right now. */
	public Outcome dealt(Kind kind, double hp, double maxHp) {
		if (hp <= 0) {
			return Outcome.NONE;
		}
		if (scanning != null) {
			if (kind == scanning) {
				return Outcome.NONE;
			}
			rival += hp;
			if (rival >= BREAK_SHARE * maxHp) {
				meter[scanning.ordinal()] /= 2;
				scanning = null;
				scanAge = 0;
				rival = 0;
				return Outcome.BROKEN;
			}
			return Outcome.NONE;
		}
		if (rank[kind.ordinal()] >= MAX_RANK) {
			return Outcome.NONE;
		}
		meter[kind.ordinal()] += hp;
		if (meter[kind.ordinal()] >= STUDY_SHARE * maxHp) {
			scanning = kind;
			scanAge = 0;
			rival = 0;
			return Outcome.STARTED;
		}
		return Outcome.NONE;
	}

	/** Advances a Rescan by one tick. Returns the kind whose rank just went up, or null. */
	public @Nullable Kind tick() {
		if (scanning == null || ++scanAge < RESCAN_TICKS) {
			return null;
		}
		Kind done = scanning;
		rank[done.ordinal()]++;
		meter[done.ordinal()] = 0;
		scanning = null;
		scanAge = 0;
		return done;
	}

	public int rank(Kind kind) {
		return rank[kind.ordinal()];
	}

	/** The share of a hit of this kind that is shrugged off, 0 to 0.97. */
	public double resistance(Kind kind) {
		return resistanceAt(rank(kind));
	}

	public @Nullable Kind scanning() {
		return scanning;
	}

	/** How far through the current Rescan it is, 0 to 1. */
	public double scanProgress() {
		return scanning == null ? 0 : (double) scanAge / RESCAN_TICKS;
	}

	/** How much of the way to the next Rescan this kind is, 0 to 1. */
	public double meter(Kind kind, double maxHp) {
		return Math.min(1, meter[kind.ordinal()] / (STUDY_SHARE * maxHp));
	}
}
