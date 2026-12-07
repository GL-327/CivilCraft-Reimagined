package com.civilcraft.collections;

import com.civilcraft.skills.Skill;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.item.Item;

/**
 * One collection: which raw items count, the kill-count ladder, and what each tier unlocks. An unlock id is a
 * custom item id, {@code set:<id>} for an armor set, or {@code book:<enchant>:<level>} for an enchant book that is
 * handed over on reaching the tier.
 */
public record Collection(String key, String name, Skill skill, long[] thresholds, Item icon, Set<String> items, Map<Integer, List<String>> unlocks) {
	public static final int MAX_TIER = 7;

	/** 0 to 7: how many thresholds {@code count} has reached. */
	public int tierOf(long count) {
		int tier = 0;
		while (tier < thresholds.length && count >= thresholds[tier]) {
			tier++;
		}
		return tier;
	}

	public long threshold(int tier) {
		return thresholds[tier - 1];
	}

	public List<String> unlocksAt(int tier) {
		return unlocks.getOrDefault(tier, List.of());
	}
}
