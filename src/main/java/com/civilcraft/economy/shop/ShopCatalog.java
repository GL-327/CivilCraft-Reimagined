package com.civilcraft.economy.shop;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * The site stores' price list. A price of 0 means the stores do not trade that way.
 *
 * <p>The rules every row keeps, checked by the price tests: the stores sell only a short list of basics, and always for
 * at least four times what they pay for the same item. What they pay for anything made from bought goods is below
 * what those goods cost, so no craft, smelt or block break turns a purchase into a profit. A compressed block pays
 * exactly what its parts pay, and an enchanted material pays what its 160 raw items pay. Plain blocks are only ever
 * bought. The enchanted materials are the bulk goods, and the shop opens them one player at a time ({@link ItemDiscovery}).
 */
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

		/** The word for commands: "mob_drops". */
		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** {@code per} items change hands for each {@code sell} or {@code buy} price. */
	public record Entry(Category category, String id, long sell, long buy, int per) {
		public boolean sold() {
			return buy > 0;
		}

		public boolean bought() {
			return sell > 0;
		}
	}

	private static final String[] COLOURS = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
		"light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};
	private static final List<Entry> ALL = new ArrayList<>();
	private static final Map<String, Entry> BY_ID = new HashMap<>();
	/** Blocks that are only their parts pressed together: they count toward the parts' daily limit. */
	private static final Map<String, Shop.Raw> PACKED = new HashMap<>();
	/** Plain building blocks. The stores take them but never hand one over, whatever else says they could. */
	private static final Set<String> BLOCKS = new HashSet<>();

	static {
		Category c = Category.MINING;
		block(c, "cobblestone", 2);
		// Stone breaks into cobblestone, so it never costs less than cobblestone does.
		block(c, "stone", 2);
		block(c, "deepslate", 1);
		bought(c, "cobbled_deepslate", 1);
		for (String rock : new String[] {"andesite", "diorite", "granite", "tuff", "calcite", "netherrack", "blackstone", "basalt"}) {
			bought(c, rock, 1);
		}
		bought(c, "end_stone", 2);
		both(c, "coal", 6, 24);
		both(c, "copper_ingot", 3, 12);
		both(c, "iron_ingot", 10, 40);
		both(c, "gold_ingot", 12, 48);
		both(c, "redstone", 4, 16);
		both(c, "lapis_lazuli", 4, 16);
		bought(c, "raw_copper", 2);
		bought(c, "raw_iron", 8);
		bought(c, "raw_gold", 10);
		bought(c, "iron_nugget", 1);
		bought(c, "gold_nugget", 1);
		packed(c, "coal_block", "coal", 9);
		packed(c, "copper_block", "copper_ingot", 9);
		packed(c, "iron_block", "iron_ingot", 9);
		packed(c, "gold_block", "gold_ingot", 9);
		packed(c, "redstone_block", "redstone", 9);
		packed(c, "lapis_block", "lapis_lazuli", 9);
		bought(c, "quartz", 6);
		bought(c, "amethyst_shard", 4);
		bought(c, "flint", 2);
		bought(c, "obsidian", 12);
		bought(c, "diamond", 32);
		packed(c, "diamond_block", "diamond", 9);
		bought(c, "emerald", 20);
		packed(c, "emerald_block", "emerald", 9);
		bought(c, "ancient_debris", 300);
		bought(c, "netherite_scrap", 300);
		bought(c, "netherite_ingot", 1_200);

		c = Category.FARMING;
		both(c, "wheat", 6, 24);
		both(c, "wheat_seeds", 1, 4);
		packed(c, "hay_block", "wheat", 9);
		both(c, "carrot", 4, 16);
		both(c, "potato", 4, 16);
		both(c, "beetroot", 4, 16);
		both(c, "beetroot_seeds", 1, 4);
		bought(c, "pumpkin", 10);
		both(c, "pumpkin_seeds", 2, 8);
		bought(c, "melon_slice", 2);
		both(c, "melon_seeds", 2, 8);
		both(c, "sugar_cane", 5, 20);
		bought(c, "sugar", 4);
		bought(c, "paper", 4);
		both(c, "cocoa_beans", 4, 16);
		both(c, "nether_wart", 6, 24);
		bought(c, "cactus", 2);
		bought(c, "sweet_berries", 2);
		bought(c, "glow_berries", 2);
		both(c, "egg", 3, 12);
		both(c, "feather", 4, 16);
		both(c, "leather", 8, 32);
		block(c, "white_wool", 4);
		for (String colour : COLOURS) {
			if (!colour.equals("white")) {
				bought(c, colour + "_wool", 4);
			}
		}

		c = Category.FORAGING;
		for (String wood : new String[] {"oak", "birch", "spruce", "acacia"}) {
			block(c, wood + "_log", 8);
		}
		for (String wood : new String[] {"dark_oak", "jungle", "cherry", "mangrove"}) {
			block(c, wood + "_log", 9);
		}
		bought(c, "pale_oak_log", 9);
		for (String wood : new String[] {"oak", "birch", "spruce", "acacia", "dark_oak", "jungle", "cherry", "mangrove", "pale_oak"}) {
			bought(c, wood + "_planks", 2);
		}
		bought(c, "stick", 1);
		bought(c, "charcoal", 6);
		bought(c, "bamboo", 1);
		for (String sapling : new String[] {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "cherry"}) {
			both(c, sapling + "_sapling", 1, 10);
		}
		both(c, "mangrove_propagule", 1, 10);
		both(c, "apple", 4, 16);

		c = Category.FISHING;
		bought(c, "cod", 12);
		bought(c, "cooked_cod", 12);
		bought(c, "salmon", 18);
		bought(c, "cooked_salmon", 18);
		bought(c, "pufferfish", 20);
		bought(c, "tropical_fish", 25);
		bought(c, "ink_sac", 8);
		bought(c, "glow_ink_sac", 15);
		bought(c, "prismarine_shard", 10);
		bought(c, "prismarine_crystals", 15);
		bought(c, "nautilus_shell", 200);
		bought(c, "kelp", 1);
		bought(c, "lily_pad", 1);

		c = Category.MOB_DROPS;
		bought(c, "rotten_flesh", 4);
		both(c, "bone", 6, 24);
		both(c, "string", 6, 24);
		bought(c, "spider_eye", 6);
		both(c, "gunpowder", 8, 32);
		bought(c, "slime_ball", 15);
		bought(c, "ender_pearl", 25);
		bought(c, "blaze_rod", 20);
		bought(c, "magma_cream", 15);
		bought(c, "phantom_membrane", 15);
		bought(c, "ghast_tear", 60);
		bought(c, "rabbit_hide", 2);
		bought(c, "rabbit_foot", 20);
		bought(c, "shulker_shell", 100);

		c = Category.BREWING;
		bought(c, "glowstone_dust", 4);
		packed(c, "glowstone", "glowstone_dust", 4);
		bought(c, "blaze_powder", 10);
		bought(c, "fermented_spider_eye", 10);
		sold(c, "glass_bottle", 4);

		c = Category.BUILDING;
		block(c, "dirt", 1);
		block(c, "sand", 1);
		bought(c, "red_sand", 1);
		block(c, "gravel", 1);
		block(c, "glass", 2);
		block(c, "stone_bricks", 1);
		block(c, "smooth_stone", 1);
		bought(c, "clay_ball", 2);
		packed(c, "clay", "clay_ball", 4);
		bought(c, "brick", 2);
		packed(c, "bricks", "brick", 4);
		bought(c, "soul_sand", 2);
		block(c, "terracotta", 2);
		for (String colour : COLOURS) {
			bought(c, colour + "_terracotta", 2);
		}
		for (String colour : COLOURS) {
			bought(c, colour + "_concrete", 2);
		}
		sold(c, "torch", 2);
		sold(c, "ladder", 4);

		c = Category.FOOD;
		both(c, "bread", 2, 12);
		both(c, "baked_potato", 2, 8);
		both(c, "cooked_beef", 3, 12);
		both(c, "cooked_porkchop", 3, 12);
		both(c, "cooked_mutton", 3, 12);
		both(c, "cooked_chicken", 2, 8);
		bought(c, "beef", 3);
		bought(c, "porkchop", 3);
		bought(c, "mutton", 2);
		bought(c, "chicken", 2);
		bought(c, "rabbit", 2);
		bought(c, "cooked_rabbit", 2);
		bought(c, "golden_carrot", 10);

		c = Category.TOOLS;
		sold(c, "shears", 80);
		sold(c, "flint_and_steel", 60);
		sold(c, "bucket", 120);
		sold(c, "fishing_rod", 60);
		sold(c, "bow", 150);
		sold(c, "crossbow", 250);
		put(new Entry(c, "minecraft:arrow", 0, 100, 64));
		sold(c, "lead", 150);
		sold(c, "saddle", 800);
		sold(c, "name_tag", 1_500);
		sold(c, "white_bed", 100);
		sold(c, "oak_boat", 40);

		put(new Entry(Category.STATIONS, "settlement_cornerstone", 0, 25_000, 1));
	}

	private ShopCatalog() {
	}

	public static List<Entry> all() {
		return ALL;
	}

	public static List<Entry> in(Category category) {
		return ALL.stream().filter(entry -> entry.category() == category).toList();
	}

	/** True for the plain blocks the stores buy but never sell. */
	public static boolean isBlock(String id) {
		return BLOCKS.contains(id);
	}

	public static @Nullable Entry find(String id) {
		return BY_ID.get(id);
	}

	/** The parts a packed block stands for, such as nine iron ingots for a block of iron. */
	static Shop.@Nullable Raw packed(String id) {
		return PACKED.get(id);
	}

	public static @Nullable Category category(String key) {
		for (Category category : Category.values()) {
			if (category.key().equals(key)) {
				return category;
			}
		}
		return null;
	}

	/** The stores sell it and buy it back. */
	private static void both(Category category, String vanilla, long sell, long buy) {
		put(new Entry(category, "minecraft:" + vanilla, sell, buy, 1));
	}

	/** A plain block: the stores buy it and never sell it. Enchanted materials are the way to buy bulk. */
	private static void block(Category category, String vanilla, long sell) {
		bought(category, vanilla, sell);
		BLOCKS.add("minecraft:" + vanilla);
	}

	/** The stores buy it but do not sell it. */
	private static void bought(Category category, String vanilla, long sell) {
		put(new Entry(category, "minecraft:" + vanilla, sell, 0, 1));
	}

	/** The stores sell it but do not buy it. */
	private static void sold(Category category, String vanilla, long buy) {
		put(new Entry(category, "minecraft:" + vanilla, 0, buy, 1));
	}

	/** A block of nine (or four) parts: it pays what its parts pay and counts toward their daily limit. */
	private static void packed(Category category, String block, String part, int parts) {
		Entry inner = BY_ID.get("minecraft:" + part);
		bought(category, block, inner.sell() * parts);
		PACKED.put("minecraft:" + block, new Shop.Raw(inner.id(), parts));
		BLOCKS.add("minecraft:" + block);
	}

	private static void put(Entry entry) {
		if (BY_ID.putIfAbsent(entry.id(), entry) != null) {
			throw new IllegalStateException("Duplicate shop entry " + entry.id());
		}
		ALL.add(entry);
	}
}
