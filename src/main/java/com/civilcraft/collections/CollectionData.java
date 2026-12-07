package com.civilcraft.collections;

import java.util.HashMap;
import java.util.Map;

/** One player's raw item counts per collection key. Tiers are worked out from these, never stored. */
public final class CollectionData {
	public Map<String, Long> counts = new HashMap<>();
}
