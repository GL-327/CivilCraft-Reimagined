package com.civilcraft.gather;

import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Which blocks are worth gathering, and which part of the gathering skills they belong to. */
public final class GatherBlocks {
	private static final Set<Block> STONE_LIKE = Set.of(Blocks.STONE, Blocks.GRANITE, Blocks.DIORITE, Blocks.ANDESITE,
		Blocks.DEEPSLATE, Blocks.TUFF, Blocks.NETHERRACK, Blocks.OBSIDIAN, Blocks.AMETHYST_CLUSTER);
	private static final Set<Block> LOOSE_ORES = Set.of(Blocks.NETHER_QUARTZ_ORE, Blocks.NETHER_GOLD_ORE, Blocks.ANCIENT_DEBRIS);
	/** Plants whose block exists the moment they are placed, so only a block the player did not place may be farmed. */
	private static final Set<Block> PLACEABLE_FARM = Set.of(Blocks.PUMPKIN, Blocks.MELON, Blocks.SUGAR_CANE, Blocks.CACTUS,
		Blocks.KELP, Blocks.KELP_PLANT);

	/** Longer names first, so dark oak is not mistaken for oak. */
	private static final List<String> WOOD_TYPES = List.of("dark_oak", "pale_oak", "oak", "spruce", "birch", "jungle", "acacia", "cherry", "mangrove", "crimson", "warped");

	private GatherBlocks() {
	}

	/** Plain block lookups come first and the tag checks last, since tags are only needed for what the sets do not know. */
	public static Gathering.@Nullable Kind kindOf(BlockState state) {
		if (STONE_LIKE.contains(state.getBlock())) {
			return Gathering.Kind.MINING;
		}
		if (PLACEABLE_FARM.contains(state.getBlock()) || isAgeCrop(state)) {
			return Gathering.Kind.FARMING;
		}
		if (isOre(state)) {
			return Gathering.Kind.MINING;
		}
		return state.is(BlockTags.LOGS) ? Gathering.Kind.FORAGING : null;
	}

	public static boolean isOre(BlockState state) {
		return LOOSE_ORES.contains(state.getBlock()) || com.civilcraft.world.ore.VoidOres.isSkin(state.getBlock()) || com.civilcraft.world.copies.CopyBlocks.isOre(state.getBlock()) || state.is(ConventionalBlockTags.COAL_ORES) || state.is(ConventionalBlockTags.IRON_ORES) || state.is(ConventionalBlockTags.COPPER_ORES)
			|| state.is(ConventionalBlockTags.GOLD_ORES) || state.is(ConventionalBlockTags.REDSTONE_ORES) || state.is(ConventionalBlockTags.LAPIS_ORES)
			|| state.is(ConventionalBlockTags.DIAMOND_ORES) || state.is(ConventionalBlockTags.EMERALD_ORES);
	}

	/** Crops that grow through ages are counted only when fully grown, and replanting them is the normal loop, so they are never tracked as placed. */
	public static boolean isAgeCrop(BlockState state) {
		Block block = state.getBlock();
		return block instanceof CropBlock || block == Blocks.NETHER_WART || block == Blocks.COCOA || block == Blocks.SWEET_BERRY_BUSH;
	}

	public static boolean mature(BlockState state) {
		Block block = state.getBlock();
		if (block instanceof CropBlock crop) {
			return crop.isMaxAge(state);
		}
		if (block instanceof NetherWartBlock) {
			return state.getValue(NetherWartBlock.AGE) >= NetherWartBlock.MAX_AGE;
		}
		if (block instanceof CocoaBlock) {
			return state.getValue(CocoaBlock.AGE) >= CocoaBlock.MAX_AGE;
		}
		if (block instanceof SweetBerryBushBlock) {
			return state.getValue(SweetBerryBushBlock.AGE) >= SweetBerryBushBlock.MAX_AGE;
		}
		return true;
	}

	/** "oak", "dark_oak", "crimson" and so on for a log, a wood block or a stripped one; empty for anything else. */
	public static String woodType(BlockState state) {
		if (!state.is(BlockTags.LOGS)) {
			return "";
		}
		String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
		for (String type : WOOD_TYPES) {
			if (name.contains(type)) {
				return type;
			}
		}
		return "";
	}

	/** Logs stacked in the column through {@code pos}, which counts as one even though its block is already gone. */
	public static int treeHeight(Level level, BlockPos pos) {
		int height = 1;
		for (BlockPos up = pos.above(); level.getBlockState(up).is(BlockTags.LOGS); up = up.above()) {
			height++;
		}
		for (BlockPos down = pos.below(); level.getBlockState(down).is(BlockTags.LOGS); down = down.below()) {
			height++;
		}
		return height;
	}

	public static boolean tracksPlacement(BlockState state) {
		return kindOf(state) != null && !isAgeCrop(state);
	}
}
