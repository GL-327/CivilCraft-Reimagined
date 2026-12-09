package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.HEALTH_REGEN;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.ArmorLook;
import com.civilcraft.items.ArmorSet;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Source;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** What Division 5 made for themselves from what the copy grows: bone, bark, reed, hide, clay and stone. */
final class HandmadeGear {
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};

	private HandmadeGear() {
	}

	static void register() {
		Buffs.init();
		set("bonework", "Bonework", 0xE4DCC2, 0, 70, new String[] {"Cap", "Ribs", "Wraps", "Shoes"},
			"&7Bones that came through clean. Nothing is attached to them.",
			new int[][] {{8, 5, 2}, {12, 8, 3}, {10, 6, 3}, {7, 4, 2}}, STRENGTH,
			new Object[][] {{"minecraft:bone", 20, "minecraft:string", 2}, {"minecraft:bone", 32, "minecraft:string", 4},
				{"minecraft:bone", 28, "minecraft:string", 4}, {"minecraft:bone", 16, "minecraft:string", 2}}, null);
		set("barkhide", "Barkhide", 0x6C4A2A, 0, 70, new String[] {"Hat", "Coat", "Chaps", "Clogs"},
			"&7Peeled in one piece. The tree is still standing.",
			new int[][] {{10, 5, 0}, {15, 8, 0}, {12, 6, 0}, {9, 4, 0}}, null,
			new Object[][] {{"minecraft:oak_log", 12, "minecraft:string", 2}, {"minecraft:oak_log", 20, "minecraft:string", 4},
				{"minecraft:oak_log", 16, "minecraft:string", 4}, {"minecraft:oak_log", 8, "minecraft:string", 2}}, null);
		set("reedweave", "Reedweave", 0xCDB862, 0, 70, new String[] {"Hat", "Jerkin", "Skirt", "Slippers"},
			"&7Woven the day it was cut. The reeds are still green.",
			new int[][] {{9, 3, 2}, {13, 5, 3}, {10, 4, 3}, {8, 3, 2}}, SPEED,
			new Object[][] {{"minecraft:sugar_cane", 24, "minecraft:string", 2}, {"minecraft:sugar_cane", 40, "minecraft:string", 4},
				{"minecraft:sugar_cane", 32, "minecraft:string", 4}, {"minecraft:sugar_cane", 16, "minecraft:string", 2}}, null);
		set("rawhide", "Rawhide", 0x9B6C44, 1, 400, new String[] {"Hood", "Jacket", "Leggings", "Boots"},
			"&7Tanned by hand and not very well. It holds.",
			new int[][] {{13, 8, 3}, {19, 12, 4}, {15, 9, 4}, {11, 7, 3}}, CRIT_DAMAGE,
			new Object[][] {{"minecraft:leather", 6, "enchanted_string", 1}, {"minecraft:leather", 10, "enchanted_string", 2},
				{"minecraft:leather", 8, "enchanted_string", 2}, {"minecraft:leather", 5, "enchanted_string", 1}}, "string:2");
		set("kilnware", "Kilnware", 0xB7613A, 1, 400, new String[] {"Helm", "Cuirass", "Greaves", "Boots"},
			"&7Fired in a pit. The clay rings when you tap it.",
			new int[][] {{12, 11, 0}, {17, 16, 0}, {14, 13, 0}, {11, 9, 0}}, null,
			new Object[][] {{"minecraft:terracotta", 12, "enchanted_coal", 1}, {"minecraft:terracotta", 20, "enchanted_coal", 2},
				{"minecraft:terracotta", 16, "enchanted_coal", 2}, {"minecraft:terracotta", 8, "enchanted_coal", 1}}, "coal:2");
		set("fieldstone", "Fieldstone", 0x8C8F92, 1, 400, new String[] {"Helm", "Cuirass", "Greaves", "Boots"},
			"&7Stacked and not mortared. Nothing has fallen out yet.",
			new int[][] {{14, 10, 0}, {20, 15, 0}, {16, 12, 0}, {12, 9, 0}}, null,
			new Object[][] {{"enchanted_cobblestone", 2, "minecraft:oak_log", 4}, {"enchanted_cobblestone", 4, "minecraft:oak_log", 4},
				{"enchanted_cobblestone", 3, "minecraft:oak_log", 4}, {"enchanted_cobblestone", 2, "minecraft:oak_log", 2}}, "cobblestone:2");

		ArmorSet.of("bonework", "Bonework")
			.bonus(Gear.FULL_SET, "Marrow Hold: +10 Strength while you are below half health.")
			.passive(Gear.FULL_SET, player -> Buffs.set(player, "marrow_hold", player.getHealth() < player.getMaxHealth() / 2, StatMap.of(STRENGTH, 10), "bonework"))
			.register();
		ArmorSet.of("barkhide", "Barkhide")
			.bonus(Gear.FULL_SET, "Rooted: +8 Defense while you stand on dirt, mud, moss or logs.")
			.passive(Gear.FULL_SET, player -> {
				BlockState under = player.getBlockStateOn();
				boolean rooted = under.is(BlockTags.DIRT) || under.is(BlockTags.LOGS) || under.is(Blocks.MOSS_BLOCK) || under.is(Blocks.MUD);
				Buffs.set(player, "rooted", rooted, StatMap.of(DEFENSE, 8), "barkhide");
			})
			.register();
		ArmorSet.of("reedweave", "Reedweave")
			.bonus(Gear.FULL_SET, "Wader: +12 Speed while you are in water or rain.")
			.passive(Gear.FULL_SET, player -> Buffs.set(player, "wader", player.isInWaterOrRain(), StatMap.of(SPEED, 12), "reedweave"))
			.register();
		ArmorSet.of("rawhide", "Rawhide")
			.bonus(Gear.FULL_SET, "Hunter's Gait: +15 Speed and +2 Health Regen while you sprint.")
			.passive(Gear.FULL_SET, player -> Buffs.set(player, "hunters_gait", player.isSprinting(), StatMap.of(SPEED, 15, HEALTH_REGEN, 2), "rawhide"))
			.register();
		ArmorSet.of("kilnware", "Kilnware")
			.bonus(Gear.FULL_SET, "Fired Hard: +12 Defense while you are burning or stand on terracotta.")
			.passive(Gear.FULL_SET, player -> {
				boolean hot = player.isOnFire() || player.getBlockStateOn().is(BlockTags.TERRACOTTA);
				Buffs.set(player, "fired_hard", hot, StatMap.of(DEFENSE, 12), "kilnware");
			})
			.register();
		ArmorSet.of("fieldstone", "Fieldstone")
			.bonus(Gear.FULL_SET, "Foothold: +10 Defense while you stand on stone or cobblestone.")
			.passive(Gear.FULL_SET, player -> {
				BlockState under = player.getBlockStateOn();
				boolean stone = under.is(BlockTags.BASE_STONE_OVERWORLD) || under.is(Blocks.COBBLESTONE) || under.is(Blocks.MOSSY_COBBLESTONE);
				Buffs.set(player, "foothold", stone, StatMap.of(DEFENSE, 10), "fieldstone");
			})
			.register();

		ItemTags.file("Improvised kit | Made on site", "bonework", "barkhide", "reedweave", "rawhide", "kilnware", "fieldstone");
	}

	/** One set of four. Stats are health, defense and one optional extra per piece; the cost is id and total pairs per piece. */
	private static void set(String id, String title, int dye, int tier, long sell, String[] parts, String lore, int[][] stats, Stat extra,
			Object[][] costs, String gate) {
		Rarity rarity = Rarity.COMMON;
		for (int i = 0; i < 4; i++) {
			String piece = id + "_" + new String[] {"helmet", "chestplate", "leggings", "boots"}[i];
			Object[] values = extra == null ? new Object[] {HEALTH, stats[i][0], DEFENSE, stats[i][1]}
				: new Object[] {HEALTH, stats[i][0], DEFENSE, stats[i][1], extra, stats[i][2]};
			CustomItem.of(piece, title + " " + parts[i], KIND[i], rarity)
				.look(Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, dye).worn(id).model(piece))
				.stats(values)
				.set(id)
				.lore(lore)
				.tier(tier).source(Source.CRAFTED).sell(sell).register();
			var recipe = Costs.of(com.civilcraft.items.Recipe.shapeless(piece, 1), costs[i]);
			if (gate != null) {
				recipe.gate("collection", gate);
			}
			recipe.register();
		}
	}
}
