package com.civilcraft.collections;

import static com.civilcraft.skills.Skill.COMBAT;
import static com.civilcraft.skills.Skill.FARMING;
import static com.civilcraft.skills.Skill.FISHING;
import static com.civilcraft.skills.Skill.FORAGING;
import static com.civilcraft.skills.Skill.MINING;

import com.civilcraft.skills.Skill;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/** The 33 collections. Keys are the ones recipe gates use ({@code "iron:3"}). */
public final class CollectionTable {
	private static final long[] BULK = {100, 500, 2_500, 10_000, 30_000, 75_000, 150_000};
	private static final long[] STANDARD = {50, 250, 1_000, 5_000, 15_000, 40_000, 80_000};
	private static final long[] SCARCE = {25, 100, 500, 2_000, 6_000, 15_000, 35_000};
	private static final long[] CREATURE = {10, 50, 150, 400, 1_000, 2_500, 6_000};

	private static final Map<String, Collection> BY_KEY = new LinkedHashMap<>();
	private static final Map<String, Collection> BY_ITEM = new HashMap<>();

	static {
		// Mining
		add("cobblestone", "Cobblestone", MINING, BULK, Items.COBBLESTONE, "minecraft:cobblestone minecraft:cobbled_deepslate",
			"1:enchanted_cobblestone 3:whetstone_charm");
		add("coal", "Coal", MINING, STANDARD, Items.COAL, "minecraft:coal",
			"1:enchanted_coal 3:set:prospector 5:miners_lantern");
		add("iron", "Iron Ingot", MINING, STANDARD, Items.IRON_INGOT, "minecraft:raw_iron minecraft:iron_ingot",
			"1:enchanted_iron 3:tempered_pickaxe 4:set:ironbark 5:iron_knuckle 6:refined_iron 7:the_gavel");
		add("gold", "Gold Ingot", MINING, STANDARD, Items.GOLD_INGOT, "minecraft:raw_gold minecraft:gold_ingot",
			"1:enchanted_gold 5:coin_clip 6:refined_gold");
		add("diamond", "Diamond", MINING, SCARCE, Items.DIAMOND, "minecraft:diamond",
			"1:enchanted_diamond 4:seismic_pickaxe 6:refined_diamond 7:daniels_pickaxe");
		add("redstone", "Redstone", MINING, BULK, Items.REDSTONE, "minecraft:redstone",
			"1:enchanted_redstone 4:hpebm_mk1 5:hpebm_mk2 5:wayfarers_compass 6:refined_redstone 6:hpebm_mk3 7:hpebm_mk4");
		add("lapis", "Lapis Lazuli", MINING, BULK, Items.LAPIS_LAZULI, "minecraft:lapis_lazuli", "");
		add("quartz", "Nether Quartz", MINING, STANDARD, Items.QUARTZ, "minecraft:quartz", "");
		add("obsidian", "Obsidian", MINING, STANDARD, Items.OBSIDIAN, "minecraft:obsidian",
			"1:enchanted_obsidian 4:set:deepdelver 5:colossus_pebble 6:set:colossus");
		add("elements", "Void Ore", MINING, CREATURE, Items.AMETHYST_SHARD,
			"raw_kerrite raw_sulphine raw_vantite raw_orrel raw_lumenite raw_marrowstone raw_quarkite raw_nullium",
			"2:pure_kerrite 2:pure_sulphine 2:kerrite_locket 2:sulphine_cage 3:pure_vantite 3:pure_orrel 3:vantite_whetstone 3:orrel_fork 4:pure_lumenite 4:pure_marrowstone 4:lumenite_lens 4:marrowstone_feather 4:laser_drill 5:pure_quarkite 5:pure_nullium 5:quarkite_seed 5:nullium_hollow");
		// Farming
		add("wheat", "Wheat", FARMING, BULK, Items.WHEAT, "minecraft:wheat",
			"1:enchanted_wheat 3:furrow_hoe 4:seed_pouch 6:book:bumper_crop:4 7:garden_heart_overalls");
		add("carrot", "Carrot", FARMING, BULK, Items.CARROT, "minecraft:carrot",
			"1:enchanted_carrot 3:set:tiller 5:set:harvestwarden");
		add("potato", "Potato", FARMING, BULK, Items.POTATO, "minecraft:potato", "");
		add("pumpkin", "Pumpkin", FARMING, STANDARD, Items.PUMPKIN, "minecraft:pumpkin",
			"1:enchanted_pumpkin 5:bountiful_hoe 6:book:bumper_crop:5");
		add("melon", "Melon Slice", FARMING, BULK, Items.MELON_SLICE, "minecraft:melon_slice", "");
		add("sugar_cane", "Sugar Cane", FARMING, BULK, Items.SUGAR_CANE, "minecraft:sugar_cane",
			"1:enchanted_sugar_cane 7:hermes_shoes");
		add("nether_wart", "Nether Wart", FARMING, STANDARD, Items.NETHER_WART, "minecraft:nether_wart", "");
		// Foraging
		add("oak", "Oak Log", FORAGING, STANDARD, Items.OAK_LOG, "minecraft:oak_log",
			"1:enchanted_oak 3:splitting_axe 4:oak_ward 7:harveys_stick");
		add("spruce", "Spruce Log", FORAGING, STANDARD, Items.SPRUCE_LOG, "minecraft:spruce_log",
			"1:enchanted_spruce 4:sap_vial 5:timberfall_axe");
		add("birch", "Birch Log", FORAGING, STANDARD, Items.BIRCH_LOG, "minecraft:birch_log", "");
		add("dark_oak", "Dark Oak Log", FORAGING, STANDARD, Items.DARK_OAK_LOG, "minecraft:dark_oak_log", "5:set:canopy");
		// Fishing
		add("cod", "Cod", FISHING, STANDARD, Items.COD, "minecraft:cod",
			"1:enchanted_cod 3:riverglass_rod 5:painted_bobber");
		add("salmon", "Salmon", FISHING, STANDARD, Items.SALMON, "minecraft:salmon",
			"1:enchanted_salmon 3:set:angler");
		add("ink_sac", "Ink Sac", FISHING, STANDARD, Items.INK_SAC, "minecraft:ink_sac", "");
		add("brine_scale", "Brine Scale", FISHING, CREATURE, Items.PRISMARINE_SHARD, "brine_scale",
			"4:tidecaller_rod 5:set:tideborn 6:tidal_locket");
		add("magma_scale", "Magma Scale", FISHING, CREATURE, Items.MAGMA_CREAM, "magma_scale",
			"4:ember_locket 5:magmaweave_rod");
		// Combat
		add("rotten_flesh", "Rotten Flesh", COMBAT, BULK, Items.ROTTEN_FLESH, "minecraft:rotten_flesh",
			"1:enchanted_rotten_flesh");
		add("bone", "Bone", COMBAT, STANDARD, Items.BONE, "minecraft:bone",
			"1:enchanted_bone 3:ashwood_bow 5:grudge_fang");
		add("string", "String", COMBAT, STANDARD, Items.STRING, "minecraft:string",
			"1:enchanted_string 5:galecrest_plume 6:galeshear_bow");
		add("slime_ball", "Slimeball", COMBAT, STANDARD, Items.SLIME_BALL, "minecraft:slime_ball",
			"1:enchanted_slime_ball");
		add("ender_pearl", "Ender Pearl", COMBAT, SCARCE, Items.ENDER_PEARL, "minecraft:ender_pearl",
			"1:enchanted_ender_pearl 6:refined_ender_pearl 6:ender_phase_helmet");
		add("blaze_rod", "Blaze Rod", COMBAT, STANDARD, Items.BLAZE_ROD, "minecraft:blaze_rod",
			"4:emberline_rod 6:wyrmscale_amulet");
		add("feral_essence", "Feral Essence", COMBAT, CREATURE, Items.GLOW_INK_SAC, "feral_essence",
			"2:feral_blade 3:set:wildstalker 4:feral_tooth");
		add("rift_shard", "Rift Shard", COMBAT, CREATURE, Items.AMETHYST_SHARD, "rift_shard",
			"3:rift_lodestar 4:riftbinder_staff");
	}

	private CollectionTable() {
	}

	private static void add(String key, String name, Skill skill, long[] thresholds, Item icon, String itemIds, String unlockList) {
		Map<Integer, List<String>> unlocks = new HashMap<>();
		for (String token : unlockList.split(" ")) {
			if (!token.isEmpty()) {
				int colon = token.indexOf(':');
				unlocks.computeIfAbsent(Integer.parseInt(token.substring(0, colon)), tier -> new ArrayList<>()).add(token.substring(colon + 1));
			}
		}
		Collection collection = new Collection(key, name, skill, thresholds, icon, Set.of(itemIds.split(" ")), unlocks);
		BY_KEY.put(key, collection);
		for (String id : collection.items()) {
			BY_ITEM.put(id, collection);
		}
	}

	public static List<Collection> all() {
		return List.copyOf(BY_KEY.values());
	}

	public static List<Collection> of(Skill skill) {
		return BY_KEY.values().stream().filter(c -> c.skill() == skill).toList();
	}

	public static @Nullable Collection byKey(String key) {
		return BY_KEY.get(key);
	}

	/** The collection a raw item counts toward: a vanilla id in full ({@code minecraft:coal}) or a custom id. */
	public static @Nullable Collection byItem(String itemId) {
		return BY_ITEM.get(itemId);
	}
}
