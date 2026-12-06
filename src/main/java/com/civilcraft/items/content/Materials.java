package com.civilcraft.items.content;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Compacted materials. Five slots of 32 raw items make one Enchanted item (160), and 160 Enchanted items make one Refined item.
 * Each compaction unlocks at a collection tier, named by the raw item's key ("iron:2").
 */
final class Materials {
	private Materials() {
	}

	static void register() {
		enchanted("cobblestone", "Enchanted Cobblestone", 320, "minecraft:cobblestone", Items.COBBLESTONE);
		enchanted("coal", "Enchanted Coal", 960, "minecraft:coal", Items.COAL);
		enchanted("iron", "Enchanted Iron", 1_600, "minecraft:iron_ingot", Items.IRON_INGOT,
			"&7Iron packed tight enough to hum.");
		enchanted("gold", "Enchanted Gold", 1_920, "minecraft:gold_ingot", Items.GOLD_INGOT);
		enchanted("diamond", "Enchanted Diamond", 5_120, "minecraft:diamond", Items.DIAMOND,
			"&7A diamond that has seen a great deal of pressure.");
		enchanted("redstone", "Enchanted Redstone", 640, "minecraft:redstone", Items.REDSTONE);
		enchanted("obsidian", "Enchanted Obsidian", 1_920, "minecraft:obsidian", Items.OBSIDIAN);
		enchanted("wheat", "Enchanted Wheat", 960, "minecraft:wheat", Items.WHEAT);
		enchanted("carrot", "Enchanted Carrot", 640, "minecraft:carrot", Items.CARROT);
		enchanted("pumpkin", "Enchanted Pumpkin", 1_600, "minecraft:pumpkin", Items.PUMPKIN);
		enchanted("sugar_cane", "Enchanted Sugar Cane", 800, "minecraft:sugar_cane", Items.SUGAR_CANE);
		enchanted("oak", "Enchanted Oak Log", 1_280, "minecraft:oak_log", Items.OAK_LOG);
		enchanted("spruce", "Enchanted Spruce Log", 1_280, "minecraft:spruce_log", Items.SPRUCE_LOG);
		enchanted("cod", "Enchanted Cod", 1_920, "minecraft:cod", Items.COD);
		enchanted("salmon", "Enchanted Salmon", 2_880, "minecraft:salmon", Items.SALMON);
		enchanted("rotten_flesh", "Enchanted Rotten Flesh", 640, "minecraft:rotten_flesh", Items.ROTTEN_FLESH);
		enchanted("bone", "Enchanted Bone", 960, "minecraft:bone", Items.BONE);
		enchanted("string", "Enchanted String", 960, "minecraft:string", Items.STRING);
		enchanted("slime_ball", "Enchanted Slimeball", 2_400, "minecraft:slime_ball", Items.SLIME_BALL);
		enchanted("ender_pearl", "Enchanted Ender Pearl", 4_000, "minecraft:ender_pearl", Items.ENDER_PEARL);

		refined("iron", "Refined Iron", 256_000, Look.of(Items.IRON_BLOCK).glint());
		refined("gold", "Refined Gold", 307_200, Look.of(Items.GOLD_BLOCK).glint());
		refined("diamond", "Refined Diamond", 819_200, Look.of(Items.DIAMOND_BLOCK).glint());
		refined("redstone", "Refined Redstone", 102_400, Look.of(Items.REDSTONE_BLOCK).glint());
		refined("ender_pearl", "Refined Ender Pearl", 640_000, Look.of(Items.ENDER_EYE).tint(0x3DCFB0).glint());
	}

	private static void enchanted(String key, String name, long sell, String raw, Item base, String... lore) {
		String id = "enchanted_" + key;
		CustomItem.of(id, name, ItemKind.MATERIAL, Rarity.UNCOMMON)
			.look(Look.of(base).glint())
			.lore(lore)
			.source(Source.CRAFTED).sell(sell).register();
		Recipe.shapeless(id, 1).with(raw, 32, 5).gate("collection", key + ":2").register();
	}

	private static void refined(String key, String name, long sell, Look look) {
		String id = "refined_" + key;
		CustomItem.of(id, name, ItemKind.MATERIAL, Rarity.EPIC)
			.look(look)
			.source(Source.CRAFTED).sell(sell).register();
		Recipe.shapeless(id, 1).with("enchanted_" + key, 32, 5).gate("collection", key + ":6").register();
	}
}
