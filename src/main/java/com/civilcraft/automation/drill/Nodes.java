package com.civilcraft.automation.drill;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * Drill nodes: MFLUX's field crews slotted these into a rig to tune it for the rock in front of it. A rig holds four. Some stack
 * (Overclock, Range, Thrift), some only count once and the best one wins (Fortune), and Silk overrules Fortune and Smelting,
 * because a seam lifted whole cannot also be crushed or melted.
 */
public final class Nodes {
	public static final int SLOTS = 4;

	/** One node item and what it does. {@code most} is how many of it count. */
	public record Node(String id, String name, String does, int most) {
	}

	private static final Map<String, Node> ALL = new LinkedHashMap<>();

	static {
		add("drill_node_overclock", "Overclock Node", "+75% cutting rate", 4);
		add("drill_node_fortune_1", "Fortune Node I", "ore drops as with Fortune I", 1);
		add("drill_node_fortune_2", "Fortune Node II", "ore drops as with Fortune II", 1);
		add("drill_node_fortune_3", "Fortune Node III", "ore drops as with Fortune III", 1);
		add("drill_node_fortune_4", "Fortune Node IV", "ore drops as with Fortune IV", 1);
		add("drill_node_smelting", "Smelting Node", "raw ore comes out smelted", 1);
		add("drill_node_silk", "Silk Node", "ore comes out as the block itself", 1);
		add("drill_node_range", "Range Node", "+50% reach or depth or radius", 4);
		add("drill_node_breadth", "Breadth Node", "+2 to the width and height of the cut", 2);
		add("drill_node_thrift", "Thrift Node", "fuel lasts twice as long, again for each", 3);
		add("drill_node_insight", "Insight Node", "the owner earns Mining XP for every ore", 1);
		add("drill_node_doubling", "Doubling Node", "a 25% chance every ore pays out twice", 2);
	}

	private Nodes() {
	}

	private static void add(String id, String name, String does, int most) {
		ALL.put(id, new Node(id, name, does, most));
	}

	public static @Nullable Node of(@Nullable String id) {
		return id == null ? null : ALL.get(id);
	}

	public static Iterable<Node> all() {
		return ALL.values();
	}

	/** What a set of nodes adds up to. */
	public record Effect(int overclock, int fortune, boolean smelting, boolean silk, int range, int breadth, int thrift, boolean insight,
		int doubling) {
		public static final Effect NONE = new Effect(0, 0, false, false, 0, 0, 0, false, 0);

		public double rateFactor() {
			return 1 + 0.75 * overclock;
		}

		public double rangeFactor() {
			return 1 + 0.5 * range;
		}

		/** Fuel burn and charge drain are divided by this. */
		public int thriftFactor() {
			return 1 << thrift;
		}

		/** Silk overrules the two that change what an ore turns into. */
		public int fortuneLevel() {
			return silk ? 0 : fortune;
		}

		public boolean smelts() {
			return smelting && !silk;
		}

		public double doublingChance() {
			return 0.25 * doubling;
		}
	}

	/** Adds up the node ids in a rig's node slots. Unknown ids and nodes past their limit count for nothing. */
	public static Effect effect(List<String> ids) {
		Map<String, Integer> counts = new LinkedHashMap<>();
		for (String id : ids) {
			Node node = of(id);
			if (node != null) {
				counts.merge(id, 1, Integer::sum);
			}
		}
		int fortune = 0;
		for (int level = 4; level >= 1 && fortune == 0; level--) {
			if (counts.containsKey("drill_node_fortune_" + level)) {
				fortune = level;
			}
		}
		return new Effect(count(counts, "drill_node_overclock"), fortune, counts.containsKey("drill_node_smelting"),
			counts.containsKey("drill_node_silk"), count(counts, "drill_node_range"), count(counts, "drill_node_breadth"),
			count(counts, "drill_node_thrift"), counts.containsKey("drill_node_insight"), count(counts, "drill_node_doubling"));
	}

	private static int count(Map<String, Integer> counts, String id) {
		return Math.min(counts.getOrDefault(id, 0), ALL.get(id).most());
	}

	/** The extra drops vanilla Fortune gives an ore: the count times one plus a roll of 0 to the level, weighted to nothing. */
	public static int fortuneMultiplier(int level, double roll) {
		if (level <= 0) {
			return 1;
		}
		int bonus = Math.max(0, (int) Math.floor(roll * (level + 2)) - 1);
		return 1 + bonus;
	}
}
