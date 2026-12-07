package com.civilcraft.items.ability.gather;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

/** An ore and its deepslate variant count as the same kind of ore. */
public final class OreType {
	private static final String DEEPSLATE = "deepslate_";

	private OreType() {
	}

	public static String key(String blockPath) {
		return blockPath.startsWith(DEEPSLATE) ? blockPath.substring(DEEPSLATE.length()) : blockPath;
	}

	public static String key(Block block) {
		return key(BuiltInRegistries.BLOCK.getKey(block).getPath());
	}

	public static Set<Block> family(String key) {
		Set<Block> blocks = new HashSet<>();
		for (String path : List.of(key, DEEPSLATE + key)) {
			BuiltInRegistries.BLOCK.getOptional(Identifier.withDefaultNamespace(path)).ifPresent(blocks::add);
		}
		return blocks;
	}
}
