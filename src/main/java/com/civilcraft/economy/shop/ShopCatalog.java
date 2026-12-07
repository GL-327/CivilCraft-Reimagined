package com.civilcraft.economy.shop;

import java.util.ArrayList;
import java.util.List;

/** The server shop's price list. A price of 0 means the shop does not trade that way. */
public final class ShopCatalog {
	public enum Category {
		MINING("Mining", "&7Miner", "shop_mining"),
		FARMING("Farming", "&aFarmer", "shop_farming"),
		FORAGING("Foraging", "&2Forester", "shop_foraging"),
		FISHING("Fishing", "&bFishmonger", "shop_fishing"),
		MOB_DROPS("Mob drops", "&cHunter", "shop_mob_drops"),
		BREWING("Brewing", "&5Alchemist", "shop_brewing"),
		BUILDING("Building", "&6Builder", "shop_building"),
		FOOD("Food", "&eCook", "shop_food"),
		TOOLS("Tools and utility", "&fOutfitter", "shop_tools"),
		STATIONS("Stations", "&dSurveyor", "shop_stations");

		public final String label;
		public final String title;
		public final String stationId;

		Category(String label, String title, String stationId) {
			this.label = label;
			this.title = title;
			this.stationId = stationId;
		}
	}

	/** {@code per} items change hands for each {@code sell} or {@code buy} price. */
	public record Entry(Category category, String id, long sell, long buy, int per) {
	}

	private static final String[] COLOURS = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
		"light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};
	private static final List<Entry> ALL = new ArrayList<>();

	static {
		Category c = Category.MINING;
		add(c, "cobblestone", 2, 8);
		add(c, "deepslate", 1, 4);
		add(c, "stone", 1, 4);
		add(c, "coal", 6, 24);
		add(c, "copper_ingot", 3, 12);
		add(c, "iron_ingot", 10, 40);
		add(c, "gold_ingot", 12, 48);
		add(c, "redstone", 4, 16);
		add(c, "lapis_lazuli", 4, 16);
		add(c, "quartz", 6, 24);
		add(c, "amethyst_shard", 4, 16);
		add(c, "diamond", 32, 160);
		add(c, "emerald", 20, 100);
		add(c, "obsidian", 12, 48);
		add(c, "ancient_debris", 300, 0);

		c = Category.FARMING;
		add(c, "wheat", 6, 24);
		add(c, "carrot", 4, 16);
		add(c, "potato", 4, 16);
		add(c, "beetroot", 4, 16);
		add(c, "pumpkin", 10, 40);
		add(c, "melon_slice", 2, 8);
		add(c, "sugar_cane", 5, 20);
		add(c, "nether_wart", 6, 24);
		add(c, "cocoa_beans", 4, 16);
		add(c, "egg", 3, 12);
		add(c, "feather", 4, 16);
		add(c, "leather", 8, 32);
		colours(c, "wool", 4, 16);
		add(c, "wheat_seeds", 1, 4);
		add(c, "pumpkin_seeds", 2, 8);
		add(c, "melon_seeds", 2, 8);
		add(c, "beetroot_seeds", 1, 4);

		c = Category.FORAGING;
		for (String log : new String[] {"oak", "birch", "spruce", "acacia"}) {
			add(c, log + "_log", 8, 32);
		}
		for (String log : new String[] {"dark_oak", "jungle", "cherry", "mangrove"}) {
			add(c, log + "_log", 9, 36);
		}
		for (String sapling : new String[] {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "cherry"}) {
			add(c, sapling + "_sapling", 1, 10);
		}
		add(c, "mangrove_propagule", 1, 10);
		add(c, "apple", 4, 16);

		c = Category.FISHING;
		add(c, "cod", 12, 48);
		add(c, "salmon", 18, 72);
		add(c, "pufferfish", 20, 80);
		add(c, "tropical_fish", 25, 100);
		add(c, "ink_sac", 8, 32);
		add(c, "glow_ink_sac", 15, 60);
		add(c, "prismarine_shard", 10, 40);
		add(c, "prismarine_crystals", 15, 60);
		add(c, "nautilus_shell", 200, 0);
		add(c, "kelp", 1, 4);

		c = Category.MOB_DROPS;
		add(c, "rotten_flesh", 4, 16);
		add(c, "bone", 6, 24);
		add(c, "string", 6, 24);
		add(c, "spider_eye", 6, 24);
		add(c, "gunpowder", 8, 32);
		add(c, "slime_ball", 15, 60);
		add(c, "ender_pearl", 25, 100);
		add(c, "blaze_rod", 20, 80);
		add(c, "magma_cream", 15, 60);
		add(c, "phantom_membrane", 15, 60);
		add(c, "ghast_tear", 60, 0);

		c = Category.BREWING;
		add(c, "glowstone_dust", 4, 16);
		add(c, "blaze_powder", 10, 40);
		add(c, "fermented_spider_eye", 10, 40);
		add(c, "glass_bottle", 0, 4);

		c = Category.BUILDING;
		add(c, "sand", 1, 4);
		add(c, "gravel", 1, 4);
		add(c, "dirt", 1, 4);
		add(c, "glass", 2, 8);
		add(c, "terracotta", 2, 8);
		colours(c, "terracotta", 2, 8);
		colours(c, "concrete", 2, 8);
		add(c, "stone_bricks", 1, 6);
		add(c, "smooth_stone", 1, 6);
		add(c, "torch", 0, 2);
		add(c, "ladder", 0, 4);

		c = Category.FOOD;
		add(c, "bread", 2, 12);
		add(c, "cooked_beef", 3, 12);
		add(c, "cooked_porkchop", 3, 12);
		add(c, "cooked_mutton", 3, 12);
		add(c, "golden_carrot", 10, 40);
		add(c, "baked_potato", 2, 8);

		c = Category.TOOLS;
		for (String tool : new String[] {"pickaxe", "axe", "shovel", "hoe"}) {
			add(c, "iron_" + tool, 0, 300);
		}
		add(c, "diamond_pickaxe", 0, 1_600);
		add(c, "diamond_axe", 0, 1_600);
		add(c, "shears", 0, 80);
		add(c, "flint_and_steel", 0, 60);
		add(c, "bucket", 0, 120);
		add(c, "fishing_rod", 0, 60);
		add(c, "bow", 0, 150);
		add(c, "crossbow", 0, 250);
		ALL.add(new Entry(c, "minecraft:arrow", 0, 100, 64));
		add(c, "saddle", 0, 800);
		add(c, "name_tag", 0, 1_500);
		add(c, "lead", 0, 150);
		colours(c, "bed", 0, 100);
		add(c, "iron_horse_armor", 0, 600);
		add(c, "oak_boat", 0, 40);

		ALL.add(new Entry(Category.STATIONS, "settlement_cornerstone", 0, 25_000, 1));
	}

	private ShopCatalog() {
	}

	public static List<Entry> all() {
		return ALL;
	}

	public static List<Entry> in(Category category) {
		return ALL.stream().filter(entry -> entry.category() == category).toList();
	}

	public static Entry find(String id) {
		for (Entry entry : ALL) {
			if (entry.id().equals(id)) {
				return entry;
			}
		}
		return null;
	}

	private static void add(Category category, String vanilla, long sell, long buy) {
		ALL.add(new Entry(category, "minecraft:" + vanilla, sell, buy, 1));
	}

	private static void colours(Category category, String suffix, long sell, long buy) {
		for (String colour : COLOURS) {
			add(category, colour + "_" + suffix, sell, buy);
		}
	}
}
