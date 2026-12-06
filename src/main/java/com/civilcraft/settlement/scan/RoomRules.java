package com.civilcraft.settlement.scan;

import java.util.Map;
import java.util.Set;

/**
 * The anti-cheese checks on the walls and size of a closed space. Appeal pays for building, so each rule closes one way
 * of getting it without building: boxes of free blocks, closets, patchwork walls, rooms nobody can enter.
 * The checks that need the whole settlement (copies, shared furniture) live in {@link Appeal}.
 */
public final class RoomRules {
	public static final int MIN_AIR = 12;
	public static final int MAX_VOLUME = 400;
	public static final int MIN_FLOOR = 6;
	public static final int MIN_LIGHT = 8;

	private static final double MAJORITY = 0.5;
	/** A block must make up this share of the walls (and at least two blocks) to count as a type. */
	private static final double MIN_SHARE = 0.04;
	private static final int MAX_TYPES = 12;

	private static final Set<String> TRIVIAL = Set.of(
		"minecraft:dirt", "minecraft:coarse_dirt", "minecraft:rooted_dirt", "minecraft:grass_block", "minecraft:podzol",
		"minecraft:mycelium", "minecraft:mud", "minecraft:sand", "minecraft:red_sand", "minecraft:gravel",
		"minecraft:netherrack", "minecraft:soul_sand", "minecraft:moss_block", "minecraft:clay");

	private RoomRules() {
	}

	/** Blocks anyone can dig up by the hundred. They hold a wall up but never make it varied. */
	public static boolean isTrivial(String block) {
		return TRIVIAL.contains(block) || block.endsWith("_leaves");
	}

	/**
	 * Defeats the dirt box and the single-material box: a wall of one block over half, or of free blocks over half,
	 * is a shelter and not a building. Two free blocks together are caught by the second rule.
	 */
	public static Reject shell(Map<String, Integer> wallBlocks, int walls) {
		int trivial = 0;
		for (Map.Entry<String, Integer> entry : wallBlocks.entrySet()) {
			if (entry.getValue() > walls * MAJORITY) {
				return Reject.MONOTONE;
			}
			if (isTrivial(entry.getKey())) {
				trivial += entry.getValue();
			}
		}
		return trivial > walls * MAJORITY ? Reject.CHEAP_SHELL : null;
	}

	/**
	 * Distinct block types in the walls, at most 12. Defeats patchwork: sprinkling one block each of twelve types would
	 * otherwise score the full variety, so a type must be a real share of the wall. Free blocks never count.
	 */
	public static Set<String> variety(Map<String, Integer> wallBlocks, int walls) {
		int needed = Math.max(2, (int) Math.ceil(walls * MIN_SHARE));
		return wallBlocks.entrySet().stream()
			.filter(entry -> !isTrivial(entry.getKey()) && entry.getValue() >= needed)
			.map(Map.Entry::getKey)
			.sorted()
			.limit(MAX_TYPES)
			.collect(java.util.stream.Collectors.toCollection(java.util.TreeSet::new));
	}
}
