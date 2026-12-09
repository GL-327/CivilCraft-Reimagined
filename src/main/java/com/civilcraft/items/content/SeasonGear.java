package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FARMING_FORTUNE;
import static com.civilcraft.stats.Stat.FORAGING_FORTUNE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.HEALTH_REGEN;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.SPEED;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One kit for each turn of the short year. Bloomtide has a scythe and a pouch for the fields, Highsun a bow of scorched glass, Emberfall
 * a gourd for the woods and Deepfrost a felt coat and a cleaver for the cold. Each leans on what its season already raises.
 */
final class SeasonGear {
	static final String FELTCOAT = "feltcoat";
	static final String GOURD = "gourd";

	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};

	private SeasonGear() {
	}

	static void register() {
		Buffs.init();
		feltcoat();
		gourd();
		bloomtide();
		highsun();
		deepfrost();
		ItemTags.file("Seasonal kit | Made on site", FELTCOAT, GOURD, "bloom_scythe", "pollen_pouch", "scorchglass_bow", "hoarfrost_cleaver");
	}

	/** Deepfrost: mining fortune, for the ones who work through the cold. */
	private static void feltcoat() {
		String[] ids = {"feltcoat_helmet", "feltcoat_chestplate", "feltcoat_leggings", "feltcoat_boots"};
		String[] names = {"Feltcoat Cap", "Feltcoat", "Feltcoat Trousers", "Feltcoat Boots"};
		int[][] stats = {{24, 17, 20}, {35, 26, 29}, {29, 21, 23}, {22, 16, 18}};
		int[] wool = {16, 28, 22, 14};
		int[] crystal = {1, 2, 2, 1};
		for (int i = 0; i < ids.length; i++) {
			CustomItem.of(ids[i], names[i], KIND[i], Rarity.RARE)
				.look(Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, 0x8D98A7).worn(FELTCOAT).model(ids[i]))
				.stats(HEALTH, stats[i][0], DEFENSE, stats[i][1], MINING_FORTUNE, stats[i][2])
				.set(FELTCOAT)
				.lore("&7Pressed, not woven. It stays dry in snow and wet in the sun.")
				.tier(2).source(Source.CRAFTED).sell(12_000).register();
			Costs.of(Recipe.shapeless(ids[i], 1), "minecraft:gray_wool", wool[i], "enchanted_string", 2, "rime_crystal", crystal[i])
				.gate("collection", "iron:3").register();
		}
		ArmorSet.of(FELTCOAT, "Feltcoat")
			.bonus(Gear.FULL_SET, "Winter Wool: +20 Defense and +3 Health Regen while you stand on snow or ice.")
			.passive(Gear.FULL_SET, SeasonGear::winterWool)
			.register();
	}

	private static void winterWool(ServerPlayer player) {
		BlockState under = player.getBlockStateOn();
		boolean cold = under.is(Blocks.SNOW_BLOCK) || under.is(Blocks.POWDER_SNOW) || under.is(Blocks.ICE) || under.is(Blocks.PACKED_ICE) || under.is(Blocks.BLUE_ICE);
		Buffs.set(player, "winter_wool", cold, StatMap.of(DEFENSE, 20, HEALTH_REGEN, 3), FELTCOAT);
	}

	/** Emberfall: foraging fortune, and the pumpkins are in. */
	private static void gourd() {
		String[] ids = {"gourd_helmet", "gourd_chestplate", "gourd_leggings", "gourd_boots"};
		String[] names = {"Gourd Mask", "Gourd Rind", "Gourd Skirt", "Gourd Clogs"};
		int[][] stats = {{13, 9, 9}, {19, 13, 13}, {16, 10, 10}, {12, 8, 8}};
		int[] pumpkin = {4, 6, 5, 3};
		for (int i = 0; i < ids.length; i++) {
			CustomItem.of(ids[i], names[i], KIND[i], Rarity.UNCOMMON)
				.look(Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, 0xE2861A).worn(GOURD).model(ids[i]))
				.stats(HEALTH, stats[i][0], DEFENSE, stats[i][1], FORAGING_FORTUNE, stats[i][2])
				.set(GOURD)
				.lore("&7Hollowed in the autumn. The candle inside has not gone out since.")
				.tier(1).source(Source.CRAFTED).sell(1_500).register();
			Costs.of(Recipe.shapeless(ids[i], 1), "enchanted_pumpkin", pumpkin[i], "enchanted_oak", 2, "minecraft:pumpkin_seeds", 8)
				.gate("collection", "pumpkin:3").register();
		}
		ArmorSet.of(GOURD, "Gourd")
			.bonus(Gear.FULL_SET, "Forest Floor: +10 Foraging Fortune and +3 Health Regen while you stand on leaves, grass, podzol or dirt.")
			.passive(Gear.FULL_SET, SeasonGear::forestFloor)
			.register();
	}

	private static void forestFloor(ServerPlayer player) {
		BlockState under = player.getBlockStateOn();
		boolean woods = under.is(BlockTags.LEAVES) || under.is(Blocks.GRASS_BLOCK) || under.is(Blocks.PODZOL) || under.is(Blocks.DIRT);
		Buffs.set(player, "forest_floor", woods, StatMap.of(FORAGING_FORTUNE, 10, HEALTH_REGEN, 3), GOURD);
	}

	private static void bloomtide() {
		CustomItem.of("bloom_scythe", "Bloom Scythe", ItemKind.HOE, Rarity.RARE)
			.look(Look.of(Items.IRON_HOE).model("bloom_scythe"))
			.stats(FARMING_FORTUNE, 45)
			.lore("&7It cuts a row and the row is standing again before you turn.")
			.tier(2).source(Source.CRAFTED).sell(14_000).register();
		Costs.of(Recipe.shapeless("bloom_scythe", 1), "furrow_hoe", 1, "enchanted_wheat", 8, "enchanted_sugar_cane", 4, "thorn_bloom", 2)
			.gate("collection", "wheat:4").register();

		CustomItem.of("pollen_pouch", "Pollen Pouch", ItemKind.RELIC, Rarity.UNCOMMON)
			.look(Look.of(Items.LEATHER).tint(0xE8C547).model("pollen_pouch"))
			.stats(FARMING_FORTUNE, 8, SPEED, 2)
			.lore("&7Yellow to the elbow after one handful. The bees follow you home.")
			.tier(1).source(Source.CRAFTED).sell(2_000).register();
		Costs.of(Recipe.shapeless("pollen_pouch", 1), "minecraft:leather", 4, "minecraft:honeycomb", 4, "enchanted_wheat", 2).register();
	}

	private static void highsun() {
		CustomItem.of("scorchglass_bow", "Scorchglass Bow", ItemKind.BOW, Rarity.EPIC)
			.look(Look.of(Items.BOW).model("scorchglass_bow"))
			.stats(DAMAGE, 200, STRENGTH, 80, CRIT_DAMAGE, 35)
			.lore("&7Poured in the hottest hour. The arrows leave it warm.")
			.tier(3).source(Source.CRAFTED).sell(90_000).register();
		Costs.of(Recipe.shapeless("scorchglass_bow", 1), "scorch_glass", 4, "sandglass_grain", 2, "enchanted_string", 4, "enchanted_gold", 4)
			.gate("collection", "gold:4").register();
	}

	private static void deepfrost() {
		CustomItem.of("hoarfrost_cleaver", "Hoarfrost Cleaver", ItemKind.AXE, Rarity.RARE)
			.look(Look.of(Items.IRON_AXE).model("hoarfrost_cleaver"))
			.stats(DAMAGE, 140, STRENGTH, 60, CRIT_DAMAGE, 20)
			.lore("&7The frost on the edge is thicker each morning. Nobody scrapes it off.")
			.tier(2).source(Source.CRAFTED).sell(15_000).register();
		Costs.of(Recipe.shapeless("hoarfrost_cleaver", 1), "minecraft:blue_ice", 8, "enchanted_iron", 6, "rime_crystal", 4)
			.gate("collection", "iron:4").register();
	}
}
