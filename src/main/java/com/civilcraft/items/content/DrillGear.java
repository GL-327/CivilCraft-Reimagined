package com.civilcraft.items.content;

import com.civilcraft.automation.drill.Nodes;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Station;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * The rigs beside the Laser Drill and the nodes that tune them. The scrap rigs are built from what any camp has lying about; the
 * Quarrier and the Siphon are contractor issue like the Drill. The machines themselves live in {@code automation.drill}.
 */
final class DrillGear {
	private DrillGear() {
	}

	static void register() {
		rig("scrap_drill", "Scrap Drill", Rarity.UNCOMMON, Items.IRON_PICKAXE, 1, 6_000,
			"&7A crew's first rig, soldered from spare parts.", "&7Bores a narrow tunnel the way it faces.",
			"&7It needs no HPEBM, only fuel. It is slow.");
		Costs.of(Recipe.shapeless("scrap_drill", 1), "minecraft:iron_ingot", 8, "minecraft:copper_ingot", 8, "minecraft:redstone", 16,
			"minecraft:furnace", 1).register();
		rig("scrap_quarrier", "Scrap Quarrier", Rarity.UNCOMMON, Items.IRON_SHOVEL, 1, 7_000,
			"&7Spare parts and a hopper, pointed at the ground.", "&7Digs a small square pit in front of it.",
			"&7It needs no HPEBM, only fuel. It is slow.");
		Costs.of(Recipe.shapeless("scrap_quarrier", 1), "minecraft:iron_ingot", 12, "minecraft:copper_ingot", 12, "minecraft:redstone", 16,
			"minecraft:hopper", 1).register();

		rig("laser_quarrier", "Laser Quarrier", Rarity.LEGENDARY, Items.HEAVY_CORE, 3, 380_000,
			"&7Place it beside the ground you want gone and give it an HPEBM.", "&7It opens a square pit in front of it, layer by layer,",
			"&7and keeps every ore. The beam sets its size and depth.");
		Costs.of(Recipe.shapeless("laser_quarrier", 1), "coring_drill", 1, "pure_kerrite", 10, "pure_vantite", 5, "refined_iron", 2,
			"enchanted_redstone", 48, "enchanted_obsidian", 8).station(Station.ALTAR).gate("collection", "elements:4").register();
		rig("seam_siphon", "Seam Siphon", Rarity.LEGENDARY, Items.CONDUIT, 3, 420_000,
			"&7Reads the rock round it and draws out only the ore,", "&7leaving plain stone in its place. The ground stays whole.",
			"&7Slower than a drill. The beam sets how far it reads.");
		Costs.of(Recipe.shapeless("seam_siphon", 1), "pure_orrel", 6, "pure_lumenite", 4, "refined_redstone", 1, "enchanted_diamond", 8,
			"enchanted_ender_pearl", 8).station(Station.ALTAR).gate("collection", "elements:4").register();
		ItemTags.file("Contractor issue | Extraction detail", "laser_quarrier", "seam_siphon");
		ItemTags.file("Field build | Spare parts", "scrap_drill", "scrap_quarrier");

		Map<String, Item> looks = Map.ofEntries(
			Map.entry("drill_node_overclock", Items.CLOCK),
			Map.entry("drill_node_fortune_1", Items.EMERALD),
			Map.entry("drill_node_fortune_2", Items.EMERALD),
			Map.entry("drill_node_fortune_3", Items.EMERALD),
			Map.entry("drill_node_fortune_4", Items.EMERALD),
			Map.entry("drill_node_smelting", Items.BLAZE_POWDER),
			Map.entry("drill_node_silk", Items.PHANTOM_MEMBRANE),
			Map.entry("drill_node_range", Items.SPYGLASS),
			Map.entry("drill_node_breadth", Items.PISTON),
			Map.entry("drill_node_thrift", Items.GLOWSTONE_DUST),
			Map.entry("drill_node_insight", Items.EXPERIENCE_BOTTLE),
			Map.entry("drill_node_doubling", Items.ECHO_SHARD));
		Map<String, Rarity> rarity = Map.of("drill_node_fortune_2", Rarity.EPIC, "drill_node_fortune_3", Rarity.LEGENDARY,
			"drill_node_fortune_4", Rarity.MYTHIC, "drill_node_doubling", Rarity.LEGENDARY, "drill_node_overclock", Rarity.EPIC);
		for (Nodes.Node node : Nodes.all()) {
			CustomItem.of(node.id(), node.name(), ItemKind.MATERIAL, rarity.getOrDefault(node.id(), Rarity.RARE))
				.look(Look.of(looks.getOrDefault(node.id(), Items.REDSTONE)).glint())
				.lore("&7Drill node: " + node.does() + ".", node.most() > 1 ? "&7Up to " + node.most() + " count in one rig." : "&7Only one counts in a rig.",
					"&8Sits in a socket of a drill, quarrier or siphon.")
				.source(Source.CRAFTED).sell(20_000).register();
		}
		node("drill_node_overclock", "enchanted_redstone", 32, "enchanted_gold", 8, "minecraft:clock", 1);
		node("drill_node_fortune_1", "enchanted_gold", 16, "enchanted_diamond", 2, "minecraft:lapis_block", 4);
		node("drill_node_fortune_2", "drill_node_fortune_1", 1, "enchanted_diamond", 16, "pure_kerrite", 4);
		node("drill_node_fortune_3", "drill_node_fortune_2", 1, "refined_diamond", 1, "pure_orrel", 4);
		node("drill_node_fortune_4", "drill_node_fortune_3", 1, "refined_diamond", 4, "pure_nullium", 4);
		node("drill_node_smelting", "enchanted_coal", 32, "minecraft:blast_furnace", 1, "minecraft:blaze_rod", 8);
		node("drill_node_silk", "enchanted_string", 32, "enchanted_slime_ball", 8, "minecraft:amethyst_shard", 16);
		node("drill_node_range", "enchanted_redstone", 32, "minecraft:spyglass", 1, "enchanted_ender_pearl", 8);
		node("drill_node_breadth", "enchanted_iron", 48, "minecraft:piston", 8, "enchanted_obsidian", 4);
		node("drill_node_thrift", "enchanted_coal", 48, "pure_sulphine", 4);
		node("drill_node_insight", "minecraft:experience_bottle", 16, "minecraft:lapis_block", 16, "enchanted_gold", 8);
		node("drill_node_doubling", "enchanted_diamond", 8, "pure_quarkite", 4, "refined_gold", 1);
		java.util.List<String> nodes = new java.util.ArrayList<>();
		Nodes.all().forEach(node -> nodes.add(node.id()));
		ItemTags.file("Rig node | Field tuning", nodes.toArray(String[]::new));
	}

	private static void rig(String id, String name, Rarity rarity, Item look, int tier, long sell, String... lore) {
		CustomItem.of(id, name, ItemKind.STATION, rarity)
			.look(Look.of(look).glint())
			.lore(lore)
			.tier(tier).sell(sell).register();
	}

	private static void node(String id, Object... idAndTotal) {
		Costs.of(Recipe.shapeless(id, 1), idAndTotal).register();
	}
}
