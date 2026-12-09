package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FISHING_SPEED;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.SEA_CREATURE_CHANCE;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.ArmorLook;
import com.civilcraft.items.ArmorSet;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.StatMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * What a fisher makes or keeps. A coat of sea cactus, two rods built on the odder catches, a knife, a tin of bait and two lights for
 * the water. The things that come up on a line are not quite the fish they were meant to be, and these are made from them.
 */
final class TidewaterGear {
	static final String SPINECOAT = "spinecoat";

	private static final int CACTUS_GREEN = 0x5C9A3E;
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};

	private TidewaterGear() {
	}

	static void register() {
		Buffs.init();
		spinecoat();
		rods();
		kit();
		ItemTags.file("Waterside kit | Made on site", SPINECOAT, "wrackline_rod", "deadwater_rod", "gutting_knife", "bait_tin", "brine_flask", "wrack_lantern");
	}

	private static void spinecoat() {
		String[] ids = {"spinecoat_helmet", "spinecoat_chestplate", "spinecoat_leggings", "spinecoat_boots"};
		String[] names = {"Spinecoat Cap", "Spinecoat Jerkin", "Spinecoat Waders", "Spinecoat Boots"};
		int[][] stats = {{12, 11, 3, 1}, {17, 16, 5, 1}, {14, 13, 4, 1}, {11, 10, 3, 1}};
		int[] cactus = {12, 20, 16, 10};
		int[] fish = {2, 3, 2, 1};
		for (int i = 0; i < ids.length; i++) {
			CustomItem.of(ids[i], names[i], KIND[i], Rarity.UNCOMMON)
				.look(Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, CACTUS_GREEN).worn(SPINECOAT).model(ids[i]))
				.stats(HEALTH, stats[i][0], DEFENSE, stats[i][1], FISHING_SPEED, stats[i][2], SEA_CREATURE_CHANCE, stats[i][3])
				.set(SPINECOAT)
				.lore("&7Cut from a cactus that grew under the pier. It still thinks it is dry.")
				.tier(1).source(Source.CRAFTED).sell(1_500).register();
			Costs.of(Recipe.shapeless(ids[i], 1), "minecraft:cactus", cactus[i], "minecraft:pufferfish", fish[i], "enchanted_string", 1)
				.gate("collection", "cod:3").register();
		}
		ArmorSet.of(SPINECOAT, "Spinecoat")
			.bonus(Gear.FULL_SET, "Barbs: +20 Defense while you stand in water or in the rain.")
			.passive(Gear.FULL_SET, TidewaterGear::barbs)
			.register();
	}

	/** Runs once a second while the whole set is worn. */
	private static void barbs(ServerPlayer player) {
		Buffs.set(player, "barbs", player.isInWaterOrRain(), StatMap.of(DEFENSE, 20), SPINECOAT);
	}

	private static void rods() {
		CustomItem.of("wrackline_rod", "Wrackline Rod", ItemKind.FISHING_ROD, Rarity.RARE)
			.look(Look.of(Items.FISHING_ROD).model("wrackline_rod"))
			.stats(FISHING_SPEED, 40, SEA_CREATURE_CHANCE, 5, DAMAGE, 90, STRENGTH, 30)
			.lore("&7Whatever washed up on the line is wound into the grip. It does not drip.")
			.tier(3).source(Source.CRAFTED).sell(60_000).register();
		Costs.of(Recipe.shapeless("wrackline_rod", 1), "riverglass_rod", 1, "wrack_pearl", 4, "brine_scale", 32, "enchanted_salmon", 4)
			.gate("collection", "brine_scale:4").register();

		CustomItem.of("deadwater_rod", "Deadwater Rod", ItemKind.FISHING_ROD, Rarity.LEGENDARY)
			.look(Look.of(Items.FISHING_ROD).model("deadwater_rod"))
			.stats(FISHING_SPEED, 80, SEA_CREATURE_CHANCE, 12, DAMAGE, 300, STRENGTH, 120)
			.lore("&7The line goes down and comes up dry. Something is on it anyway.")
			.tier(4).source(Source.CRAFTED).sell(600_000).register();
		Costs.of(Recipe.shapeless("deadwater_rod", 1), "magmaweave_rod", 1, "abyssal_ink", 4, "wrack_pearl", 8, "bog_pearl", 2)
			.gate("collection", "magma_scale:5").register();
	}

	private static void kit() {
		CustomItem.of("gutting_knife", "Gutting Knife", ItemKind.DAGGER, Rarity.RARE)
			.look(Look.of(Items.IRON_SWORD).model("gutting_knife"))
			.stats(DAMAGE, 90, CRIT_CHANCE, 8, CRIT_DAMAGE, 25)
			.lore("&7It opens a fish cleanly. The fish are sometimes the same on the inside.")
			.tier(2).source(Source.CRAFTED).sell(12_000).register();
		Costs.of(Recipe.shapeless("gutting_knife", 1), "minecraft:iron_ingot", 4, "brine_scale", 16, "enchanted_cod", 4, "minecraft:stick", 1)
			.gate("collection", "brine_scale:4").register();

		relic("bait_tin", "Bait Tin", Rarity.COMMON, Items.IRON_NUGGET, 0, 500, "&7The worms are quiet. The fish take them anyway.", FISHING_SPEED, 3);
		Costs.of(Recipe.shapeless("bait_tin", 1), "minecraft:iron_ingot", 2, "minecraft:dirt", 8, "enchanted_cod", 1).register();

		relic("brine_flask", "Brine Flask", Rarity.RARE, Items.GLASS_BOTTLE, 2, 9_000, "&7Salt water from a sea nobody has found. Keep the cork in.", SEA_CREATURE_CHANCE, 1, HEALTH, 10);
		Costs.of(Recipe.shapeless("brine_flask", 1), "minecraft:glass_bottle", 1, "brine_scale", 16, "enchanted_cod", 2)
			.gate("collection", "brine_scale:3").register();

		relic("wrack_lantern", "Wrack Lantern", Rarity.EPIC, Items.HEART_OF_THE_SEA, 3, 40_000, "&7It burns under water. The fish come to see what it is.", FISHING_SPEED, 10, SEA_CREATURE_CHANCE, 2);
		Costs.of(Recipe.shapeless("wrack_lantern", 1), "wrack_pearl", 2, "enchanted_salmon", 4, "minecraft:copper_ingot", 6)
			.gate("collection", "brine_scale:4").register();
	}

	private static void relic(String id, String name, Rarity rarity, Item base, int tier, long sell, String lore, Object... stats) {
		CustomItem.of(id, name, ItemKind.RELIC, rarity)
			.look(Look.of(base).model(id))
			.stats(stats)
			.lore(lore)
			.tier(tier).source(Source.CRAFTED).sell(sell).register();
	}
}
