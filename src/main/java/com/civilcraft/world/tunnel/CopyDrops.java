package com.civilcraft.world.tunnel;

import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * Which trophies the creatures of the copies drop. Each material has a band of copies and a need: the odd trait or the rank the
 * creature must have. Inside its band the chance rises smoothly from a quarter of its peak at the first copy to the peak at the
 * last. Outside it nothing drops. The peaks are sized for about 240 kills an hour of the kind that carries the need, so an hour
 * at the deep end of a band pays about one piece of gear.
 */
public final class CopyDrops {
	/** What a creature has to be before a material can drop from it. */
	public enum Need {
		WRONG_SIZE("mobs of the wrong size"),
		FROZEN_FRAME("mobs that freeze on one frame"),
		FOREIGN_RIDER("mobs carrying a rider that does not belong"),
		SHORT_BLINK("mobs that blink a few steps over"),
		BLOCK_HEAD("mobs with a block for a head"),
		TIERED("tiered mobs"),
		RUN_BOSS("the keeper at the end of a tunnel run");

		private final String text;

		Need(String text) {
			this.text = text;
		}
	}

	/** {@code deep} is the chance per qualifying kill at copy {@code to}; {@code announced} drops also get the rare drop line. */
	public record Band(String item, int from, int to, Need need, double deep, boolean announced) {
		public Band {
			if (from < 1 || to < from || deep <= 0 || deep > 1) {
				throw new IllegalArgumentException("Bad drop band for " + item);
			}
		}

		public boolean covers(int copy) {
			return copy >= from && copy <= to;
		}

		/** One plain sentence for the item's tooltip and page. */
		public String where() {
			String copies = from == to ? "copy " + from : "copies " + from + " to " + to;
			return "Drops in " + copies + " from " + need.text + ".";
		}
	}

	private static final double SHALLOW_SHARE = 0.25;

	public static final Band WRONG_PELT = new Band("wrong_pelt", 20, 60, Need.WRONG_SIZE, 0.19, false);
	public static final Band STAIR_ANTLER = new Band("stair_antler", 40, 90, Need.FROZEN_FRAME, 0.18, false);
	public static final Band DOOR_SHELL = new Band("door_shell", 60, 100, Need.FOREIGN_RIDER, 0.15, false);
	public static final Band SAME_FEATHER = new Band("same_feather", 70, 110, Need.SHORT_BLINK, 0.12, false);
	public static final Band BLOCKJAW = new Band("blockjaw", 90, 124, Need.BLOCK_HEAD, 0.14, true);
	public static final Band STUCK_PIXEL = new Band("stuck_pixel", 110, 124, Need.TIERED, 0.12, true);
	public static final Band TORN_FACET = new Band("torn_facet", 110, 124, Need.TIERED, 0.12, true);
	/** The keeper stands in copy 124 only. A fight takes a team a good while, so this is a few runs a piece. */
	public static final Band ECHO_LATTICE = new Band("echo_lattice", 124, 124, Need.RUN_BOSS, 0.25, true);

	public static final List<Band> ALL = List.of(WRONG_PELT, STAIR_ANTLER, DOOR_SHELL, SAME_FEATHER, BLOCKJAW, STUCK_PIXEL, TORN_FACET, ECHO_LATTICE);

	private CopyDrops() {
	}

	/** The band that drops {@code item}, or null. */
	public static @Nullable Band of(String item) {
		for (Band band : ALL) {
			if (band.item().equals(item)) {
				return band;
			}
		}
		return null;
	}

	/** The chance of one drop from a kill in {@code copy} by a creature that has {@code has}; 0 outside the band or without the need. */
	public static double chance(Band band, int copy, Set<Need> has) {
		if (!band.covers(copy) || !has.contains(band.need())) {
			return 0;
		}
		return atDepth(band, copy);
	}

	/** The chance inside the band whatever the creature is. */
	static double atDepth(Band band, int copy) {
		double t = band.to() == band.from() ? 1 : (copy - band.from()) / (double) (band.to() - band.from());
		double eased = t * t * (3 - 2 * t);
		return band.deep() * (SHALLOW_SHARE + (1 - SHALLOW_SHARE) * eased);
	}
}
