package com.civilcraft.world.end;

import com.civilcraft.world.boss.Rewards;
import java.util.List;

/**
 * The numbers of the dragon fight and nothing else, so the rules can be held in tests: where the phases start, what the
 * crowd does to health and pace, how many things a phase puts out and what the reward table holds.
 */
public final class DragonRules {
	/** The four phases, by the health fraction they start under, with the bar name and colour for each. */
	public enum Phase {
		PERCH("The Plug: the perch", 1.0, 0xAA55FF),
		LOW_PASS("The Plug: the low pass", 0.70, 0xFF5555),
		MENDING("The Plug: the mending", 0.45, 0x55FFFF),
		UNMAKING("The Plug: the unmaking", 0.25, 0xFFFFFF);

		public final String bar;
		/** The phase begins once health is at or under this fraction. */
		public final double below;
		public final int colour;

		/** The phase alone, for the title on the screen. */
		public String title() {
			String name = bar.substring(bar.indexOf(':') + 2);
			return Character.toUpperCase(name.charAt(0)) + name.substring(1);
		}

		Phase(String bar, double below, int colour) {
			this.bar = bar;
			this.below = below;
			this.colour = colour;
		}
	}

	/** Health fractions at which crystals are drawn again, besides the start of the mending. */
	public static final double REDRAW_AT = 0.35;
	public static final int REDRAWN = 3;
	public static final double BASE_HP = 400_000;
	public static final double HP_PER_EXTRA = 150_000;
	/** Players this close to the fight origin count as fighters. */
	public static final double COUNT_RADIUS = 128;
	public static final double CADENCE_PER_EXTRA = 0.04;
	public static final double CADENCE_FLOOR = 0.6;
	/** Pace factor of the last phase. */
	public static final double UNMAKING_PACE = 0.7;
	public static final int DRAGON_LEVEL = 100;
	public static final int MAX_ADDS = 6;
	/** The island radius of the last phase at its start, and the least it shrinks to. */
	public static final double EDGE_START = 56;
	public static final double EDGE_LEAST = 30;

	public static final Rewards.Table TABLE = new Rewards.Table("plug_scale", new int[] {3, 2, 1}, new double[] {1, 0.9, 0.6},
		new long[] {150_000, 90_000, 40_000}, List.of(
			new Rewards.Rare("plug_heart", 0.08, 0.03), new Rewards.Rare("seal_breaker", 0.04, 0), new Rewards.Rare("plug_seal", 0.06, 0)));

	private DragonRules() {
	}

	/** The phase a health fraction falls in. */
	public static Phase phaseFor(double fraction) {
		Phase found = Phase.PERCH;
		for (Phase phase : Phase.values()) {
			if (fraction <= phase.below) {
				found = phase;
			}
		}
		return found;
	}

	/** Phases only go forward: healing back over a line does not bring the earlier phase back. */
	public static Phase next(Phase current, double fraction) {
		Phase wanted = phaseFor(fraction);
		return wanted.ordinal() > current.ordinal() ? wanted : current;
	}

	/** Max HP for this many fighters, with the config's cap applied by the caller. */
	public static double hp(int fighters) {
		return BASE_HP + HP_PER_EXTRA * (Math.max(1, fighters) - 1);
	}

	/** How much of its usual wait a move keeps: less with a crowd, and again in the last phase. */
	public static double cadence(int fighters, Phase phase) {
		double crowd = Math.max(CADENCE_FLOOR, 1 - CADENCE_PER_EXTRA * (Math.max(1, fighters) - 1));
		return phase == Phase.UNMAKING ? crowd * UNMAKING_PACE : crowd;
	}

	/** How many shards a Shardfall puts down. */
	public static int shards(int fighters, Phase phase) {
		int base = 1 + fighters / 3;
		return phase == Phase.UNMAKING ? base * 2 : base;
	}

	/** Gapwalkers still wanted: none before the low pass, up to the limit with the crowd. */
	public static int addsWanted(int fighters, Phase phase) {
		if (phase.ordinal() < Phase.LOW_PASS.ordinal()) {
			return 0;
		}
		return Math.min(MAX_ADDS, 2 + fighters / 2);
	}

	/** The radius of the standing ground in the unmaking, a block less every few seconds. */
	public static double edge(int seconds) {
		return Math.max(EDGE_LEAST, EDGE_START - seconds / 4.0);
	}
}
