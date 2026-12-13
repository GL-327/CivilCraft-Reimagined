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
			new int[][] {{12, 9, 4}, {18, 13, 6}, {15, 11, 5}, {11, 8, 3}}, STRENGTH,
			new Object[][] {{"minecraft:bone", 20, "minecraft:string", 2}, {"minecraft:bone", 32, "minecraft:string", 4},
				{"minecraft:bone", 28, "minecraft:string", 4}, {"minecraft:bone", 16, "minecraft:string", 2}}, null);
		set("barkhide", "Barkhide", 0x6C4A2A, 0, 70, new String[] {"Hat", "Coat", "Chaps", "Clogs"},
			"&7Peeled in one piece. The tree is still standing.",
			new int[][] {{15, 10, 0}, {22, 15, 0}, {18, 12, 0}, {14, 9, 0}}, null,
			new Object[][] {{"minecraft:oak_log", 12, "minecraft:string", 2}, {"minecraft:oak_log", 20, "minecraft:string", 4},
				{"minecraft:oak_log", 16, "minecraft:string", 4}, {"minecraft:oak_log", 8, "minecraft:string", 2}}, null);
		set("reedweave", "Reedweave", 0xCDB862, 0, 70, new String[] {"Hat", "Jerkin", "Skirt", "Slippers"},
			"&7Woven the day it was cut. The reeds are still green.",
			new int[][] {{13, 7, 4}, {19, 10, 5}, {15, 8, 5}, {12, 6, 3}}, SPEED,
			new Object[][] {{"minecraft:sugar_cane", 24, "minecraft:string", 2}, {"minecraft:sugar_cane", 40, "minecraft:string", 4},
				{"minecraft:sugar_cane", 32, "minecraft:string", 4}, {"minecraft:sugar_cane", 16, "minecraft:string", 2}}, null);
		set("rawhide", "Rawhide", 0x9B6C44, 1, 400, new String[] {"Hood", "Jacket", "Leggings", "Boots"},
			"&7Tanned by hand and not very well. It holds.",
			new int[][] {{20, 14, 5}, {28, 20, 7}, {23, 16, 6}, {17, 12, 5}}, CRIT_DAMAGE,
			new Object[][] {{"minecraft:leather", 6, "enchanted_string", 1}, {"minecraft:leather", 10, "enchanted_string", 2},
				{"minecraft:leather", 8, "enchanted_string", 2}, {"minecraft:leather", 5, "enchanted_string", 1}}, "string:2");
		set("kilnware", "Kilnware", 0xB7613A, 1, 400, new String[] {"Helm", "Cuirass", "Greaves", "Boots"},
			"&7Fired in a pit. The clay rings when you tap it.",
			new int[][] {{19, 18, 0}, {26, 25, 0}, {22, 21, 0}, {17, 15, 0}}, null,
			new Object[][] {{"minecraft:terracotta", 12, "enchanted_coal", 1}, {"minecraft:terracotta", 20, "enchanted_coal", 2},
				{"minecraft:terracotta", 16, "enchanted_coal", 2}, {"minecraft:terracotta", 8, "enchanted_coal", 1}}, "coal:2");
		set("fieldstone", "Fieldstone", 0x8C8F92, 1, 400, new String[] {"Helm", "Cuirass", "Greaves", "Boots"},
			"&7Stacked and not mortared. Nothing has fallen out yet.",
			new int[][] {{22, 17, 0}, {30, 24, 0}, {25, 20, 0}, {19, 15, 0}}, null,
			new Object[][] {{"enchanted_cobblestone", 2, "minecraft:oak_log", 4}, {"enchanted_cobblestone", 4, "minecraft:oak_log", 4},
				{"enchanted_cobblestone", 3, "minecraft:oak_log", 4}, {"enchanted_cobblestone", 2, "minecraft:oak_log", 2}}, "cobblestone:2");

		ArmorSet.of("bonework", "Bonework")
			.bonus(Gear.FULL_SET, "Marrow Hold: +18 Strength & +8 Ferocity while below 60% health.")
			.passive(Gear.FULL_SET, player -> Buffs.set(player, "marrow_hold", player.getHealth() < player.getMaxHealth() * 0.6f,
				StatMap.of(STRENGTH, 18, com.civilcraft.stats.Stat.FEROCITY, 8), "bonework"))
			.register();
		ArmorSet.of("barkhide", "Barkhide")
			.bonus(Gear.FULL_SET, "Rooted: +16 Defense & +5 Health Regen while standing on dirt, mud, moss or logs.")
			.passive(Gear.FULL_SET, player -> {
				BlockState under = player.getBlockStateOn();
				boolean rooted = under.is(BlockTags.DIRT) || under.is(BlockTags.LOGS) || under.is(Blocks.MOSS_BLOCK) || under.is(Blocks.MUD);
				Buffs.set(player, "rooted", rooted, StatMap.of(DEFENSE, 16, HEALTH_REGEN, 5), "barkhide");
			})
			.register();
		ArmorSet.of("reedweave", "Reedweave")
			.bonus(Gear.FULL_SET, "Wader: +20 Speed & Water Grace while in water or rain.")
			.passive(Gear.FULL_SET, player -> {
				boolean wet = player.isInWaterOrRain();
				Buffs.set(player, "wader", wet, StatMap.of(SPEED, 20), "reedweave");
				if (player.isInWater()) {
					player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DOLPHINS_GRACE, 60, 0, true, false, false));
				}
			})
			.register();
		ArmorSet.of("rawhide", "Rawhide")
			.bonus(Gear.FULL_SET, "Hunter's Gait: +22 Speed, +10 Crit Damage & +5 Health Regen while sprinting.")
			.passive(Gear.FULL_SET, player -> Buffs.set(player, "hunters_gait", player.isSprinting(),
				StatMap.of(SPEED, 22, CRIT_DAMAGE, 10, HEALTH_REGEN, 5), "rawhide"))
			.register();
		ArmorSet.of("kilnware", "Kilnware")
			.bonus(Gear.FULL_SET, "Fired Hard: +22 Defense & brief Fire Resistance while burning or on terracotta.")
			.passive(Gear.FULL_SET, player -> {
				boolean hot = player.isOnFire() || player.getBlockStateOn().is(BlockTags.TERRACOTTA);
				Buffs.set(player, "fired_hard", hot, StatMap.of(DEFENSE, 22), "kilnware");
				if (hot) {
					player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 80, 0, true, false, false));
				}
			})
			.register();
		ArmorSet.of("fieldstone", "Fieldstone")
			.bonus(Gear.FULL_SET, "Foothold: +18 Defense & +24 Health while standing on stone or cobblestone.")
			.passive(Gear.FULL_SET, player -> {
				BlockState under = player.getBlockStateOn();
				boolean stone = under.is(BlockTags.BASE_STONE_OVERWORLD) || under.is(Blocks.COBBLESTONE) || under.is(Blocks.MOSSY_COBBLESTONE);
				Buffs.set(player, "foothold", stone, StatMap.of(DEFENSE, 18, HEALTH, 24), "fieldstone");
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
