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
		enchanted("cobblestone", "Enchanted Cobblestone", 320, "minecraft:cobblestone", Items.FLINT);
		enchanted("coal", "Enchanted Coal", 960, "minecraft:coal", Items.COAL);
		enchanted("iron", "Enchanted Iron", 1_600, "minecraft:iron_ingot", Items.IRON_INGOT,
			"&7Iron packed tight enough to hum.");
		enchanted("gold", "Enchanted Gold", 1_920, "minecraft:gold_ingot", Items.GOLD_INGOT);
		enchanted("diamond", "Enchanted Diamond", 5_120, "minecraft:diamond", Items.DIAMOND,
			"&7A diamond that has seen a great deal of pressure.");
		enchanted("redstone", "Enchanted Redstone", 640, "minecraft:redstone", Items.BRICK);
		enchanted("obsidian", "Enchanted Obsidian", 1_920, "minecraft:obsidian", Items.NETHERITE_SCRAP);
		enchanted("wheat", "Enchanted Wheat", 960, "minecraft:wheat", Items.WHEAT);
		enchanted("carrot", "Enchanted Carrot", 640, "minecraft:carrot", Items.GOLDEN_CARROT);
		enchanted("pumpkin", "Enchanted Pumpkin", 1_600, "minecraft:pumpkin", Items.PUMPKIN_PIE);
		enchanted("sugar_cane", "Enchanted Sugar Cane", 800, "minecraft:sugar_cane", Items.SUGAR);
		enchanted("oak", "Enchanted Oak Log", 1_280, "minecraft:oak_log", Items.STICK);
		enchanted("spruce", "Enchanted Spruce Log", 1_280, "minecraft:spruce_log", Items.STICK);
		enchanted("cod", "Enchanted Cod", 1_920, "minecraft:cod", Items.COD);
		enchanted("salmon", "Enchanted Salmon", 2_880, "minecraft:salmon", Items.SALMON);
		enchanted("rotten_flesh", "Enchanted Rotten Flesh", 640, "minecraft:rotten_flesh", Items.ROTTEN_FLESH);
		enchanted("bone", "Enchanted Bone", 960, "minecraft:bone", Items.BONE);
		enchanted("string", "Enchanted String", 960, "minecraft:string", Items.LEAD);
		enchanted("slime_ball", "Enchanted Slimeball", 2_400, "minecraft:slime_ball", Items.SLIME_BALL);
		enchanted("ender_pearl", "Enchanted Ender Pearl", 2_000, "minecraft:ender_pearl", Items.ENDER_PEARL, 16);

		refined("iron", "Refined Iron", 256_000, Items.IRON_INGOT);
		refined("gold", "Refined Gold", 307_200, Items.GOLD_INGOT);
		refined("diamond", "Refined Diamond", 819_200, Items.DIAMOND);
		refined("redstone", "Refined Redstone", 102_400, Items.BRICK);
		refined("ender_pearl", "Refined Ender Pearl", 320_000, Items.ENDER_EYE);
	}

	private static void enchanted(String key, String name, long sell, String raw, Item base, String... lore) {
		enchanted(key, name, sell, raw, base, 32, lore);
	}

	private static void enchanted(String key, String name, long sell, String raw, Item base, int perSlot, String... lore) {
		String id = "enchanted_" + key;
		CustomItem.of(id, name, ItemKind.MATERIAL, Rarity.UNCOMMON)
			.look(Look.of(base).model("flat/" + id).glint())
			.lore(lore)
			.source(Source.CRAFTED).sell(sell).register();
		// The first tier of the collection, which anyone with a stack and a half of the raw item has. It used to be the second:
		// that took 250 to 500 gathered on top of the Matter Compaction node, while the node after it asks for these.
		Recipe.shapeless(id, 1).with(raw, perSlot, 5).gate("collection", key + ":1").register();
	}

	private static void refined(String key, String name, long sell, Item base) {
		String id = "refined_" + key;
		CustomItem.of(id, name, ItemKind.MATERIAL, Rarity.EPIC)
			.look(Look.of(base).model("flat/" + id).glint())
			.source(Source.CRAFTED).sell(sell).register();
		Recipe.shapeless(id, 1).with("enchanted_" + key, 32, 5).gate("collection", key + ":6").register();
	}
}
