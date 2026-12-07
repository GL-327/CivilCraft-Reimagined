package com.civilcraft.items.relic;

import java.util.List;
import org.jspecify.annotations.Nullable;

/** The relic bag's slot progression: each step needs a total of collection tiers (of 231) and coins. */
public final class Slots {
	public record Step(int slots, int collectionTiers, long cost, int slayerLevel) {
	}

	public static final int START = 3;
	public static final int MAX = 21;

	/** The 21-slot step also asks for a level 6 in any slayer family. */
	private static final List<Step> STEPS = List.of(
		new Step(5, 10, 10_000, 0),
		new Step(7, 25, 40_000, 0),
		new Step(9, 45, 120_000, 0),
		new Step(11, 65, 300_000, 0),
		new Step(13, 90, 750_000, 0),
		new Step(15, 115, 1_500_000, 0),
		new Step(17, 140, 3_000_000, 0),
		new Step(19, 170, 6_000_000, 0),
		new Step(21, 200, 12_000_000, 6));

	private Slots() {
	}

	public static List<Step> steps() {
		return STEPS;
	}

	/** The step that follows a bag of {@code slots} slots, or null for a full bag. */
	public static @Nullable Step next(int slots) {
		for (Step step : STEPS) {
			if (step.slots() > slots) {
				return step;
			}
		}
		return null;
	}

	/** Whether a player with these totals may buy the step. */
	public static boolean unlocked(Step step, int collectionTiers, int bestSlayerLevel) {
		return collectionTiers >= step.collectionTiers() && bestSlayerLevel >= step.slayerLevel();
	}
}
