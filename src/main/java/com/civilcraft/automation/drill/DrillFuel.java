package com.civilcraft.automation.drill;

import java.util.Map;
import org.jspecify.annotations.Nullable;

/** What a Laser Drill burns to run on past its emitter's own charge, and for how many seconds one item lasts. */
public final class DrillFuel {
	private static final Map<String, Integer> SECONDS = Map.of(
		"minecraft:coal", 120,
		"minecraft:charcoal", 120,
		"minecraft:coal_block", 1200,
		"minecraft:blaze_powder", 180,
		"minecraft:blaze_rod", 400,
		"pure_sulphine", 2400);

	private DrillFuel() {
	}

	/** Ticks one item burns, or 0 for anything that is not fuel. */
	public static int burnTicks(@Nullable String itemId) {
		Integer seconds = itemId == null ? null : SECONDS.get(itemId);
		return seconds == null ? 0 : seconds * 20;
	}

	public static Iterable<String> ids() {
		return SECONDS.keySet();
	}
}
