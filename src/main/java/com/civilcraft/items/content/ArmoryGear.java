package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.ATTACK_SPEED;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.FARMING_FORTUNE;
import static com.civilcraft.stats.Stat.FISHING_SPEED;
import static com.civilcraft.stats.Stat.FORAGING_FORTUNE;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_SPEED;
import static com.civilcraft.stats.Stat.SEA_CREATURE_CHANCE;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.RareRolls;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Plain working gear that fills the gaps between the early and the late weapons and tools. */
final class ArmoryGear {
	private ArmoryGear() {
	}

	static void register() {
		craft("ditch_spade", "Ditch Spade", ItemKind.SHOVEL, Rarity.UNCOMMON, Items.IRON_SHOVEL, "&7The handle is worn smooth. Nobody here dug anything before.", 1, 2_500,
			new Object[] {MINING_SPEED, 50, MINING_FORTUNE, 12}, "iron:3", "enchanted_iron", 2, "minecraft:stick", 2);
		craft("boot_knife", "Boot Knife", ItemKind.DAGGER, Rarity.UNCOMMON, Items.IRON_SWORD, "&7It was in the boot when the boot came through.", 1, 3_000,
			new Object[] {DAMAGE, 55, CRIT_CHANCE, 8, CRIT_DAMAGE, 20, ATTACK_SPEED, 10}, "iron:3", "enchanted_iron", 2, "minecraft:string", 4, "minecraft:leather", 2);

		craft("reaping_hook", "Reaping Hook", ItemKind.HOE, Rarity.RARE, Items.IRON_HOE, "&7The curve is older than the field it cuts.", 2, 12_000,
			new Object[] {FARMING_FORTUNE, 55}, "wheat:3", "enchanted_wheat", 6, "enchanted_iron", 4, "minecraft:stick", 2);
		craft("briarhook", "Briarhook", ItemKind.STAFF, Rarity.RARE, Items.STICK, "&7It grew this shape. Nobody has cut it.", 2, 11_000,
			new Object[] {DAMAGE, 30, INTELLIGENCE, 85}, "spruce:5", "enchanted_spruce", 6, "enchanted_bone", 4, "minecraft:vine", 8);
		craft("hedgerow_bow", "Hedgerow Bow", ItemKind.BOW, Rarity.RARE, Items.BOW, "&7Strung from a hedge. The hedge did not mind.", 2, 12_000,
			new Object[] {DAMAGE, 100, STRENGTH, 40, CRIT_DAMAGE, 20}, "spruce:5", "enchanted_spruce", 6, "enchanted_oak", 4, "enchanted_string", 4);

		craft("heartwood_axe", "Heartwood Axe", ItemKind.TOOL_AXE, Rarity.EPIC, Items.DIAMOND_AXE, "&7The head is wood. It has never needed sharpening.", 3, 70_000,
			new Object[] {FORAGING_FORTUNE, 100, MINING_SPEED, 150}, "oak:7", "enchanted_oak", 24, "enchanted_spruce", 24, "enchanted_iron", 6);
		craft("ridgebreaker", "Ridgebreaker", ItemKind.AXE, Rarity.EPIC, Items.STONE_AXE, "&7Made for a ridge that is no longer there.", 3, 60_000,
			new Object[] {DAMAGE, 210, STRENGTH, 90, CRIT_DAMAGE, 25}, "iron:4", "enchanted_cobblestone", 32, "enchanted_iron", 8, "enchanted_obsidian", 4).attackSpeed(0.8);
		craft("quarry_spade", "Quarry Spade", ItemKind.SHOVEL, Rarity.EPIC, Items.DIAMOND_SHOVEL, "&7It was pitted when it was found. The pits are the right size.", 3, 55_000,
			new Object[] {MINING_SPEED, 190, MINING_FORTUNE, 80}, "diamond:4", "enchanted_cobblestone", 32, "enchanted_iron", 8, "enchanted_diamond", 2);

		craft("threshing_hoe", "Threshing Hoe", ItemKind.HOE, Rarity.LEGENDARY, Items.NETHERITE_HOE, "&7There is still grain in the flail end.", 4, 400_000,
			new Object[] {FARMING_FORTUNE, 150}, "wheat:7", "enchanted_wheat", 32, "enchanted_pumpkin", 16, "enchanted_gold", 8);
		craft("gloomcap_staff", "Gloomcap Staff", ItemKind.STAFF, Rarity.LEGENDARY, Items.STICK, "&7The cap gives off a little light when you stand still.", 4, 450_000,
			new Object[] {DAMAGE, 90, INTELLIGENCE, 210, ABILITY_DAMAGE, 4}, null, "gloom_spore", 16, "enchanted_obsidian", 8, "enchanted_redstone", 8);
		craft("longdrift_rod", "Longdrift Rod", ItemKind.FISHING_ROD, Rarity.LEGENDARY, Items.FISHING_ROD, "&7The line pays out further than the spool holds.", 4, 600_000,
			new Object[] {FISHING_SPEED, 80, SEA_CREATURE_CHANCE, 11, DAMAGE, 300, STRENGTH, 120}, "cod:3", "enchanted_salmon", 32, "enchanted_cod", 32, "enchanted_diamond", 4);

		craft("rootsplitter", "Rootsplitter", ItemKind.TOOL_AXE, Rarity.LEGENDARY, Items.NETHERITE_AXE, "&7It finds the grain on the first stroke.", 5, 2_000_000,
			new Object[] {FORAGING_FORTUNE, 170, MINING_SPEED, 260}, "oak:7", "enchanted_oak", 64, "enchanted_spruce", 32, "refined_iron", 2);

		drop("sexton_dirk", "Sexton's Dirk", ItemKind.DAGGER, Items.IRON_SWORD, "&7Sharpened on a headstone. The name was worn off.", 4, 500_000,
			new Object[] {DAMAGE, 200, STRENGTH, 90, CRIT_CHANCE, 8, CRIT_DAMAGE, 40, ATTACK_SPEED, 25});
		RareRolls.find("sexton_dirk", 6, Family.SKELETON, 0.004);
		drop("deepcut_spade", "Deepcut Spade", ItemKind.SHOVEL, Items.NETHERITE_SHOVEL, "&7The blade comes back clean from any depth.", 5, 3_000_000,
			new Object[] {MINING_SPEED, 320, MINING_FORTUNE, 150});
		RareRolls.find("deepcut_spade", 8, Family.WARDEN, 0.003);

		ItemTags.file("Retained tooling | Held in store", "ditch_spade", "boot_knife", "reaping_hook", "briarhook", "hedgerow_bow", "heartwood_axe", "ridgebreaker",
			"quarry_spade", "threshing_hoe", "gloomcap_staff", "longdrift_rod", "rootsplitter", "sexton_dirk", "deepcut_spade");
	}

	/** One crafted item. The cost is id and total pairs; the gate is a collection such as "iron:3", or null. */
	private static CustomItem craft(String id, String name, ItemKind kind, Rarity rarity, Item base, String lore, int tier, long sell, Object[] stats, String gate,
			Object... cost) {
		CustomItem item = CustomItem.of(id, name, kind, rarity)
			.look(Look.of(base).model(id))
			.stats(stats)
			.lore(lore)
			.tier(tier).source(Source.CRAFTED).sell(sell).register();
		Recipe recipe = Costs.of(Recipe.shapeless(id, 1), cost);
		if (gate != null) {
			recipe.gate("collection", gate);
		}
		recipe.register();
		return item;
	}

	private static void drop(String id, String name, ItemKind kind, Item base, String lore, int tier, long sell, Object[] stats) {
		CustomItem.of(id, name, kind, Rarity.LEGENDARY)
			.look(Look.of(base).model(id))
			.stats(stats)
			.lore(lore)
			.tier(tier).source(Source.MOB_DROP).sell(sell).register();
	}
}
