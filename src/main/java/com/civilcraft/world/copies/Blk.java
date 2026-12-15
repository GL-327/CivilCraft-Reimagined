package com.civilcraft.world.copies;

import com.civilcraft.CivilCraft;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block states by name, remembered: {@code stone}, {@code oak_log[axis=x]}, or {@code cc:paper_ground} for a block of ours. Our
 * own blocks are only there once the game has registered them, and an unknown name is an error and not a hole in the ground.
 */
public final class Blk {
	private static final Map<String, BlockState> KNOWN = new ConcurrentHashMap<>();

	private Blk() {
	}

	public static BlockState of(String id) {
		return KNOWN.computeIfAbsent(id, name -> {
			String full = name.startsWith("cc:") ? CivilCraft.MOD_ID + ":" + name.substring(3) : name.contains(":") ? name : "minecraft:" + name;
			try {
				return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, full, false).blockState();
			} catch (com.mojang.brigadier.exceptions.CommandSyntaxException error) {
				throw new IllegalArgumentException("No block called " + name, error);
			}
		});
	}

	public static boolean isAir(BlockState state) {
		return state.getBlock() == Blocks.AIR || state.isAir();
	}
}
