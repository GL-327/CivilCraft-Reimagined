package com.civilcraft.economy.shop;

import com.civilcraft.economy.shop.ShopCatalog.Entry;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Recipes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * The least it costs to get an item out of the stores: buy it, or buy what it is made from and make it. The stores
 * never pay more than half of that for a made item, so no recipe turns store goods into a profit however generous its
 * listed sell price is.
 *
 * <p>The game's own recipe book is not open to this code at startup, so the vanilla crafts, smelts and block drops
 * that touch store goods are listed here by hand. The mod's own recipes come from the recipe registry.
 */
final class StoreCosts {
	/** {@code outCount} of {@code out} from the inputs. */
	record Make(String out, int outCount, Map<String, Integer> in) {
	}

	/** The Night Market discount, the cheapest the stores ever sell. */
	static final int BEST_PERMILLE = 900;
	private static final String[] COLOURS = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
		"light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};
	private static final List<Make> VANILLA = new ArrayList<>();

	private static Map<String, Double> cached = Map.of();
	private static Map<String, Make> via = Map.of();
	private static Map<String, List<Make>> byOut = Map.of();
	private static int cachedRecipes = -1;
	private static int cachedItems = -1;

	static {
		for (String wood : new String[] {"oak", "birch", "spruce", "acacia", "dark_oak", "jungle", "cherry", "mangrove", "pale_oak"}) {
			make(wood + "_planks", 4, wood + "_log", 1);
			make("charcoal", 1, wood + "_log", 1);
			make("stick", 4, wood + "_planks", 2);
		}
		// Smelting, the stonecutter and what a block drops when it is broken without Silk Touch.
		make("stone", 1, "cobblestone", 1);
		make("cobblestone", 1, "stone", 1);
		make("smooth_stone", 1, "stone", 1);
		make("stone_bricks", 1, "stone", 1);
		make("cobbled_deepslate", 1, "deepslate", 1);
		make("deepslate", 1, "cobbled_deepslate", 1);
		make("diorite", 2, "cobblestone", 2, "quartz", 2);
		make("andesite", 2, "diorite", 1, "cobblestone", 1);
		make("granite", 1, "diorite", 1, "quartz", 1);
		make("glass", 1, "sand", 1);
		make("glass", 1, "red_sand", 1);
		make("flint", 1, "gravel", 1);
		make("terracotta", 1, "clay", 1);
		make("brick", 1, "clay_ball", 1);
		make("bricks", 1, "brick", 4);
		make("clay", 1, "clay_ball", 4);
		make("clay_ball", 4, "clay", 1);
		make("glowstone", 1, "glowstone_dust", 4);
		make("glowstone_dust", 4, "glowstone", 1);
		for (String colour : COLOURS) {
			make(colour + "_terracotta", 8, "terracotta", 8, colour + "_dye", 1);
			make(colour + "_concrete", 8, "sand", 4, "gravel", 4, colour + "_dye", 1);
			make(colour + "_wool", 1, "white_wool", 1, colour + "_dye", 1);
		}
		make("white_wool", 1, "string", 4);
		// Dyes are not sold, but they are made from things that are.
		make("bone_meal", 3, "bone", 1);
		make("white_dye", 1, "bone_meal", 1);
		make("red_dye", 1, "beetroot", 1);
		make("brown_dye", 1, "cocoa_beans", 1);
		make("blue_dye", 1, "lapis_lazuli", 1);
		make("black_dye", 1, "ink_sac", 1);
		make("green_dye", 1, "cactus", 1);
		make("pink_dye", 2, "red_dye", 1, "white_dye", 1);
		make("gray_dye", 2, "black_dye", 1, "white_dye", 1);
		make("light_gray_dye", 2, "gray_dye", 1, "white_dye", 1);
		make("lime_dye", 2, "green_dye", 1, "white_dye", 1);
		make("cyan_dye", 2, "blue_dye", 1, "green_dye", 1);
		make("purple_dye", 2, "red_dye", 1, "blue_dye", 1);
		make("magenta_dye", 2, "purple_dye", 1, "pink_dye", 1);
		make("light_blue_dye", 2, "blue_dye", 1, "white_dye", 1);
		// Metals and gems both ways, and what iron gear smelts down to.
		for (String[] pair : new String[][] {{"iron_ingot", "iron_block"}, {"gold_ingot", "gold_block"}, {"copper_ingot", "copper_block"},
			{"coal", "coal_block"}, {"redstone", "redstone_block"}, {"lapis_lazuli", "lapis_block"}, {"diamond", "diamond_block"},
			{"emerald", "emerald_block"}, {"wheat", "hay_block"}}) {
			make(pair[1], 1, pair[0], 9);
			make(pair[0], 9, pair[1], 1);
		}
		make("iron_nugget", 9, "iron_ingot", 1);
		make("iron_ingot", 1, "iron_nugget", 9);
		make("gold_nugget", 9, "gold_ingot", 1);
		make("gold_ingot", 1, "gold_nugget", 9);
		make("iron_ingot", 1, "raw_iron", 1);
		make("copper_ingot", 1, "raw_copper", 1);
		make("gold_ingot", 1, "raw_gold", 1);
		make("netherite_scrap", 1, "ancient_debris", 1);
		make("netherite_ingot", 1, "netherite_scrap", 4, "gold_ingot", 4);
		for (String gear : new String[] {"iron_pickaxe", "iron_axe", "iron_shovel", "iron_hoe", "shears"}) {
			make("iron_nugget", 1, gear, 1);
		}
		// Food and farm goods.
		make("bread", 1, "wheat", 3);
		make("baked_potato", 1, "potato", 1);
		make("pumpkin_seeds", 4, "pumpkin", 1);
		make("melon_seeds", 1, "melon_slice", 1);
		make("sugar", 1, "sugar_cane", 1);
		make("paper", 3, "sugar_cane", 3);
		make("golden_carrot", 1, "gold_nugget", 8, "carrot", 1);
		make("leather", 1, "rabbit_hide", 4);
		for (String meat : new String[] {"beef", "porkchop", "mutton", "chicken", "rabbit", "cod", "salmon"}) {
			make("cooked_" + meat, 1, meat, 1);
		}
		// Mob drops and brewing.
		make("blaze_powder", 2, "blaze_rod", 1);
		make("magma_cream", 1, "blaze_powder", 1, "slime_ball", 1);
		make("fermented_spider_eye", 1, "spider_eye", 1, "brown_mushroom", 1, "sugar", 1);
		make("glass_bottle", 3, "glass", 3);
		make("torch", 4, "coal", 1, "stick", 1);
		make("torch", 4, "charcoal", 1, "stick", 1);
		// Crafts that give more pieces than they take, which is where a flat floor price could turn into a loop.
		make("glass_pane", 16, "glass", 6);
		make("iron_bars", 16, "iron_ingot", 6);
		make("rail", 16, "iron_ingot", 6, "stick", 1);
		make("ladder", 3, "stick", 7);
		for (String wood : new String[] {"oak", "birch", "spruce", "acacia", "dark_oak", "jungle", "cherry", "mangrove", "pale_oak"}) {
			make(wood + "_slab", 6, wood + "_planks", 3);
			make(wood + "_stairs", 4, wood + "_planks", 6);
			make(wood + "_fence", 3, wood + "_planks", 4, "stick", 2);
			make(wood + "_button", 1, wood + "_planks", 1);
			make(wood + "_pressure_plate", 1, wood + "_planks", 2);
			make(wood + "_trapdoor", 2, wood + "_planks", 6);
			make(wood + "_door", 3, wood + "_planks", 6);
			make(wood + "_sign", 3, wood + "_planks", 6, "stick", 1);
		}
		for (String rock : new String[] {"cobblestone", "andesite", "diorite", "granite", "cobbled_deepslate", "blackstone", "tuff"}) {
			make(rock + "_slab", 6, rock, 3);
			make(rock + "_stairs", 4, rock, 6);
			make(rock + "_wall", 6, rock, 6);
		}
		make("stone_slab", 6, "stone", 3);
		make("stone_stairs", 4, "stone", 6);
		make("smooth_stone_slab", 6, "smooth_stone", 3);
		make("stone_brick_slab", 6, "stone_bricks", 3);
		make("stone_brick_stairs", 4, "stone_bricks", 6);
		make("stone_brick_wall", 6, "stone_bricks", 6);
		make("brick_slab", 6, "bricks", 3);
		make("brick_stairs", 4, "bricks", 6);
		make("brick_wall", 6, "bricks", 6);
		make("stone_button", 1, "stone", 1);
		make("stone_pressure_plate", 1, "stone", 2);
		make("bone_block", 1, "bone_meal", 9);
	}

	private StoreCosts() {
	}

	private static void make(String out, int outCount, Object... in) {
		Map<String, Integer> inputs = new LinkedHashMap<>();
		for (int i = 0; i < in.length; i += 2) {
			inputs.merge(vanilla((String) in[i]), (Integer) in[i + 1], Integer::sum);
		}
		VANILLA.add(new Make(vanilla(out), outCount, inputs));
	}

	private static String vanilla(String name) {
		return name.contains(":") ? name : "minecraft:" + name;
	}

	static List<Make> vanilla() {
		return VANILLA;
	}

	/** The vanilla makes and every recipe of the mod, altar upgrades left out since they keep the item they change. */
	static List<Make> all() {
		List<Make> all = new ArrayList<>(VANILLA);
		for (Recipe recipe : Recipes.all()) {
			if (recipe.isUpgrade()) {
				continue;
			}
			Map<String, Integer> inputs = new LinkedHashMap<>();
			for (Recipe.Ingredient ingredient : recipe.ingredients()) {
				inputs.merge(ingredient.id(), ingredient.count(), Integer::sum);
			}
			all.add(new Make(recipe.result(), recipe.resultCount(), inputs));
		}
		return all;
	}

	/** Each item's least cost from the stores, worked out again whenever the recipe or item registry has changed. */
	static synchronized Map<String, Double> cheapest() {
		int recipes = Recipes.all().size();
		int items = CustomItems.all().size();
		if (recipes != cachedRecipes || items != cachedItems) {
			Map<String, Make> how = new HashMap<>();
			List<Make> everything = all();
			cached = walk(everything, how);
			Map<String, List<Make>> index = new HashMap<>();
			for (Make make : everything) {
				index.computeIfAbsent(make.out(), key -> new ArrayList<>()).add(make);
			}
			byOut = index;
			via = how;
			cachedRecipes = recipes;
			cachedItems = items;
		}
		return cached;
	}

	/** Every way to make an item, vanilla and the mod's own. */
	static synchronized List<Make> makes(String out) {
		cheapest();
		return byOut.getOrDefault(out, List.of());
	}

	/** The make behind an item's least cost, or null when it is cheapest to buy or cannot be had. */
	static synchronized @Nullable Make via(String id) {
		cheapest();
		return via.get(id);
	}

	static @Nullable Double cost(String id) {
		return cheapest().get(id);
	}

	/** The most the stores pay for one of a made item: half its least cost, or no limit when store goods cannot make it. */
	static long ceiling(String id) {
		Double cost = cost(id);
		return cost == null ? Long.MAX_VALUE : (long) Math.floor(cost / 2);
	}

	/** Relaxes every make until no cost falls further; costs only fall, so it settles. */
	private static Map<String, Double> walk(List<Make> makes, Map<String, Make> how) {
		Map<String, Double> cost = new HashMap<>();
		for (Entry entry : ShopCatalog.all()) {
			if (entry.sold()) {
				cost.put(entry.id(), Shop.buyCost(entry.buy(), 1, BEST_PERMILLE) / (double) entry.per());
			}
		}
		boolean changed = true;
		for (int pass = 0; changed && pass < 200; pass++) {
			changed = false;
			for (Make make : makes) {
				double total = 0;
				for (Map.Entry<String, Integer> input : make.in().entrySet()) {
					Double each = cost.get(input.getKey());
					if (each == null) {
						total = Double.NaN;
						break;
					}
					total += each * input.getValue();
				}
				if (Double.isNaN(total) || make.outCount() <= 0) {
					continue;
				}
				double each = total / make.outCount();
				if (each < cost.getOrDefault(make.out(), Double.MAX_VALUE) - 1e-9) {
					cost.put(make.out(), each);
					how.put(make.out(), make);
					changed = true;
				}
			}
		}
		return cost;
	}
}
