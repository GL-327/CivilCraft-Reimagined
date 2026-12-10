package com.civilcraft.orders;

import com.civilcraft.bestiary.BestiaryFamily;
import com.civilcraft.items.CustomItems;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** The game side of the pool's targets: which gather group a block counts for and what each order shows as its icon. */
final class OrderTargets {
	private OrderTargets() {
	}

	/** The gather group a harvested block counts for, or null. Matches the keys in {@link OrderPool#GATHER}. */
	static @Nullable String gatherKey(BlockState state) {
		if (state.is(BlockTags.LOGS)) {
			return "logs";
		}
		Block block = state.getBlock();
		if (block == Blocks.STONE || block == Blocks.DEEPSLATE || block == Blocks.GRANITE || block == Blocks.DIORITE
			|| block == Blocks.ANDESITE || block == Blocks.TUFF) {
			return "stone";
		}
		if (state.is(ConventionalBlockTags.COAL_ORES)) {
			return "coal";
		}
		if (state.is(ConventionalBlockTags.COPPER_ORES)) {
			return "copper";
		}
		if (state.is(ConventionalBlockTags.IRON_ORES)) {
			return "iron";
		}
		if (state.is(ConventionalBlockTags.REDSTONE_ORES)) {
			return "redstone";
		}
		if (state.is(ConventionalBlockTags.LAPIS_ORES)) {
			return "lapis";
		}
		if (state.is(ConventionalBlockTags.GOLD_ORES)) {
			return "gold";
		}
		if (state.is(ConventionalBlockTags.DIAMOND_ORES)) {
			return "diamond";
		}
		if (block == Blocks.NETHER_QUARTZ_ORE) {
			return "quartz";
		}
		if (block == Blocks.WHEAT) {
			return "wheat";
		}
		if (block == Blocks.CARROTS) {
			return "carrots";
		}
		if (block == Blocks.POTATOES) {
			return "potatoes";
		}
		if (block == Blocks.BEETROOTS) {
			return "beetroots";
		}
		if (block == Blocks.SUGAR_CANE) {
			return "sugar_cane";
		}
		if (block == Blocks.PUMPKIN) {
			return "pumpkin";
		}
		if (block == Blocks.MELON) {
			return "melon";
		}
		if (block == Blocks.COCOA) {
			return "cocoa";
		}
		return block == Blocks.NETHER_WART ? "nether_wart" : null;
	}

	/** The item an order shows in the menu. */
	static ItemStack icon(Order order) {
		return switch (order.kind) {
			case GATHER -> new ItemStack(gatherIcon(order.target));
			case KILL -> new ItemStack(familyIcon(order.target));
			case CRAFT -> CustomItems.exists(order.target) ? CustomItems.resolve(order.target, 1) : new ItemStack(Items.CRAFTING_TABLE);
			case SELL -> new ItemStack(Items.BARREL);
			case DEPTH -> new ItemStack(Items.RECOVERY_COMPASS);
			case FISH -> new ItemStack("treasure".equals(order.target) ? Items.NAUTILUS_SHELL : Items.COD);
		};
	}

	private static Item gatherIcon(String key) {
		return switch (key) {
			case "logs" -> Items.OAK_LOG;
			case "stone" -> Items.COBBLESTONE;
			case "coal" -> Items.COAL;
			case "copper" -> Items.RAW_COPPER;
			case "iron" -> Items.RAW_IRON;
			case "redstone" -> Items.REDSTONE;
			case "lapis" -> Items.LAPIS_LAZULI;
			case "gold" -> Items.RAW_GOLD;
			case "quartz" -> Items.QUARTZ;
			case "diamond" -> Items.DIAMOND;
			case "wheat" -> Items.WHEAT;
			case "carrots" -> Items.CARROT;
			case "potatoes" -> Items.POTATO;
			case "beetroots" -> Items.BEETROOT;
			case "sugar_cane" -> Items.SUGAR_CANE;
			case "pumpkin" -> Items.PUMPKIN;
			case "melon" -> Items.MELON_SLICE;
			case "cocoa" -> Items.COCOA_BEANS;
			case "nether_wart" -> Items.NETHER_WART;
			default -> Items.IRON_PICKAXE;
		};
	}

	private static Item familyIcon(String id) {
		for (BestiaryFamily family : BestiaryFamily.values()) {
			if (family.id().equals(id)) {
				return family.icon;
			}
		}
		return Items.IRON_SWORD;
	}
}
