package com.civilcraft.research;

import static com.civilcraft.research.ResearchNode.Req.consume;
import static com.civilcraft.research.ResearchNode.Req.scan;
import static com.civilcraft.research.ResearchNode.Req.scanEither;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.enchant.EnchantBooks;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Recipes;
import com.civilcraft.stats.Stat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * The complete Research Tree (4 shared Foundation Trunk nodes splitting into 7 Specialization Branches)
 * plus a deterministic total mapping from every custom CivilCraft item/recipe to its unlocking node.
 */
public final class ResearchTree {
	/** Custom recipes open from the start. There are none: a new player has the vanilla recipes and Field Salvage opens the first custom ones. */
	public static final Set<String> STARTER_ITEMS = Set.of();

	private static final Map<String, ResearchNode> NODES = new LinkedHashMap<>();
	private static final Map<String, String> ITEM_TO_NODE = new LinkedHashMap<>();

	static {
		// ======================== SHARED FOUNDATION TRUNK (1 -> 2 -> 3 -> 4) ========================
		add(new ResearchNode("first_steps", "Field Salvage", ResearchBranch.TRUNK, 1, Items.FLINT,
			"Turn plain site wood, bone and stone into your first real kit.",
			List.of(),
			List.of(consume("minecraft:cobblestone", 16), consume("minecraft:oak_log", 8), consume("minecraft:flint", 4)),
			0, Stat.HEALTH, 10,
			"Leafwrap armor set, Reed Spear, Greenwood Bow, Knotted Staff, Fieldstone Hammer, Makeshift tools & Field Supplies"));

		add(new ResearchNode("pattern_press", "Pattern Pressing", ResearchBranch.TRUNK, 2, Items.POLISHED_ANDESITE,
			"Press local stone, timber and clay into CivilCraft's copy gear patterns.",
			List.of("first_steps"),
			List.of(scan("flint_pick"), consume("minecraft:andesite", 16), consume("minecraft:iron_ingot", 12)),
			500, Stat.DEFENSE, 6,
			"Andesite/Diorite/Granite/Tuff/Calcite/Wood/Snow/Cactus/Hay pattern sets, Bonework/Barkhide/Reedweave & Tier 0 Groundwork gear"));

		add(new ResearchNode("matter_compaction", "Matter Compaction", ResearchBranch.TRUNK, 3, Items.AMETHYST_SHARD,
			"Compress raw stacks into Enchanted Materials and unlock early wild drop crafts.",
			List.of("pattern_press"),
			List.of(scanEither("andesite_pickaxe", "granite_sword"), consume("feral_essence", 16), consume("minecraft:iron_ingot", 24)),
			1_500, Stat.MINING_SPEED, 10,
			"All Enchanted Materials, Tier 1 Handmade/Groundwork sets, Field Waystone, Grappling Hook, Stride Boots, Marrow Spear & Chitin Fang"));

		add(new ResearchNode("branch_nexus", "Specialization Split", ResearchBranch.TRUNK, 4, Items.BEACON,
			"Unlocks all 6 Specialization Branches plus standard Contractor starter kits.",
			List.of("matter_compaction"),
			List.of(scanEither("grappling_hook", "marrow_spear"), consume("enchanted_iron", 2), consume("enchanted_cobblestone", 2)),
			4_000, Stat.STRENGTH, 6,
			"Opens Mining, Combat, Farming, Arcana, Fishing & Exploration branches + Wildstalker, Ironbark, Feral Blade, Ashwood Bow & Chitin Brawler"));

		// ======================== 1. MINING & METALLURGY BRANCH ========================
		add(new ResearchNode("mining_1", "Subsurface Prospecting", ResearchBranch.MINING, 1, Items.IRON_PICKAXE,
			"Extract deeper seams with tempered tools, ore patterns and automated Mining Minions.",
			List.of("branch_nexus"),
			List.of(consume("enchanted_coal", 2), consume("enchanted_iron", 2), consume("minecraft:copper_ingot", 32)),
			4_500, Stat.MINING_SPEED, 15,
			"Tempered Pickaxe, Prospector armor set, Copper/Coal/Redstone/Deepslate/Quartz pattern gear & Mining Minion"));

		add(new ResearchNode("mining_2", "Deep Core Extraction", ResearchBranch.MINING, 2, Items.DIAMOND_PICKAXE,
			"Scale your Tempered Pickaxe into seismic extraction and Refined alloys.",
			List.of("mining_1"),
			List.of(scan("tempered_pickaxe"), consume("enchanted_diamond", 2), consume("enchanted_redstone", 4)),
			15_000, Stat.MINING_FORTUNE, 12,
			"Seismic Pickaxe, Deepdelver armor set, all Refined Materials and Obsidian/Crying Obsidian/Emerald/Sculk pattern gear"));

		add(new ResearchNode("mining_3", "Strata Survey Tech", ResearchBranch.MINING, 3, Items.NETHERITE_PICKAXE,
			"Field survey drills and hardened seam equipment built for deep copy rock.",
			List.of("mining_2"),
			List.of(scan("seismic_pickaxe"), consume("refined_iron", 1), consume("enchanted_obsidian", 4)),
			45_000, Stat.MINING_SPEED, 25,
			"Faultmap Pick, Coring Drill, Laser Drill, void ore refining, Seamwarden & Lampwright sets, Strata Stylus and Ancient Debris/Echo pattern gear"));

		add(new ResearchNode("mining_4", "Sovereign Metallurgy", ResearchBranch.MINING, 4, Items.NETHERITE_INGOT,
			"Mastery over experimental extraction gear and sovereign alloys.",
			List.of("mining_3"),
			List.of(consume("refined_diamond", 1), consume("refined_gold", 1)),
			120_000, Stat.MINING_FORTUNE, 25,
			"Experimental & endgame mining artifacts, Voidstone mining kit and top-tier metallurgy recipes"));

		// ======================== 2. COMBAT & SLAYERS BRANCH ========================
		add(new ResearchNode("combat_1", "Wild Arms & Brawler Craft", ResearchBranch.COMBAT, 1, Items.IRON_SWORD,
			"Forge wild mob drops into heavy spears, bows, mauls and early containment spawners.",
			List.of("branch_nexus"),
			List.of(scanEither("feral_blade", "chitin_fang_dagger"), consume("tainted_marrow", 8), consume("chitin_plate", 8)),
			5_000, Stat.STRENGTH, 8,
			"Cinder Halberd, Frostbite Bow, Blast Maul, Raider Bulwark set, Combat Minion, Zombie/Skeleton/Spider/Slime Spawners & standard Weapons"));

		add(new ResearchNode("combat_2", "Containment & Slayer Forging", ResearchBranch.COMBAT, 2, Items.DIAMOND_SWORD,
			"Turn wild crystals and slayer residue into all seven containment kits and advanced spawners.",
			List.of("combat_1"),
			List.of(scanEither("cinder_halberd", "blast_hammer"), consume("feral_crystal", 4), consume("raider_steel", 8)),
			20_000, Stat.CRIT_DAMAGE, 12,
			"All 7 Slayer armor sets & weapons (and Ascended upgrades), Abyssal Pike, Withered Claymore & Creeper/Enderman/Blaze/Piglin Spawners"));

		add(new ResearchNode("combat_3", "Division & Boss Armaments", ResearchBranch.COMBAT, 3, Items.NETHERITE_AXE,
			"Reclaim Division 13 power frames, boss trophies and heavy prototype launchers.",
			List.of("combat_2"),
			List.of(scanEither("abyssal_trident_spear", "withered_greatsword"), consume("feral_crystal", 8), consume("primal_ichor", 2)),
			60_000, Stat.DEFENSE, 18,
			"Boss Gear (Colossus/Gale/Cinderwake), Division Plate & Drius Helm, Armory/Containment/Field Issue/Salvage gear & HPEBM Mk.I-III"));

		add(new ResearchNode("combat_4", "Apex Containment", ResearchBranch.COMBAT, 4, Items.NETHER_STAR,
			"Beyond-class weaponry, Directorate kits, Deep Copy armaments and endgame relics of war.",
			List.of("combat_3"),
			List.of(consume("withered_heart", 2), consume("primal_ichor", 4), consume("refined_iron", 1)),
			160_000, Stat.FEROCITY, 10,
			"Signature & Chase gear, HPEBM Mk.IV-VI, Deep Copy/Directorate/Charadrius/Understudy/Reatom/Catalogue/Rift/Voidstone combat gear"));

		// The End, after the Nether gear that combat_3 and combat_4 hold: three late nodes that ask for what the End sheds.
		add(new ResearchNode("end_1", "Edge Survey", ResearchBranch.COMBAT, 5, Items.CHORUS_FRUIT,
			"Survey the unpoured ground at the edge of the site and work what it holds: shards, pith and bolts.",
			List.of("combat_4"),
			List.of(scanEither("kiln_cleaver", "soulwick_staff"), consume("hollow_shard", 16), consume("chorus_pith", 16), consume("anchor_bolt", 4)),
			220_000, Stat.HEALTH, 20,
			"Anchorsteel, Chorusgrown set, Chorus Thorn, Seamfinder's Pick, Tether Line & Tether Flask"));

		add(new ResearchNode("end_2", "Anchor Work", ResearchBranch.COMBAT, 6, Items.END_CRYSTAL,
			"Work anchorsteel into the tools that hold things in place, and learn what calls the Voidwright.",
			List.of("end_1"),
			List.of(scan("chorus_thorn"), consume("anchorsteel", 4), consume("seam_glass", 4), consume("hollow_shard", 24)),
			320_000, Stat.DEFENSE, 20,
			"Voidcaller set, Hollow Lantern, Anchor Pike, Anchor Maul & Wright's Summons"));

		add(new ResearchNode("end_3", "Plug Metallurgy", ResearchBranch.COMBAT, 7, Items.DRAGON_HEAD,
			"Work the scales and the heart of the lid. Only the people who broke it can.",
			List.of("end_2"),
			List.of(scanEither("anchor_maul", "hollow_lantern"), consume("plug_scale", 3), consume("wrights_nail", 2), consume("anchorsteel", 8)),
			600_000, Stat.STRENGTH, 15,
			"Plugwarden set, Seal Breaker & Plug Seal"));

		// ======================== 3. FARMING & FORESTRY BRANCH ========================
		add(new ResearchNode("farming_1", "Cultivated Fields", ResearchBranch.FARMING, 1, Items.IRON_HOE,
			"Upgrade into true farming armor, furrow hoes and automated Farming Minions.",
			List.of("branch_nexus"),
			List.of(consume("enchanted_wheat", 2), consume("enchanted_carrot", 2)),
			4_000, Stat.FARMING_FORTUNE, 12,
			"Furrow Hoe, Tiller set, Garden Heart Overalls, Farming Minion & Honeycomb/Honey/Resin/Slime pattern gear"));

		add(new ResearchNode("farming_2", "Bountiful Agronomy", ResearchBranch.FARMING, 2, Items.GOLDEN_HOE,
			"High-yield harvest gear and seasonal botanical armor.",
			List.of("farming_1"),
			List.of(scan("furrow_hoe"), consume("enchanted_pumpkin", 2), consume("enchanted_sugar_cane", 2)),
			16_000, Stat.HEALTH, 25,
			"Bountiful Hoe, Harvestwarden armor set & Seasonal farming gear"));

		add(new ResearchNode("farming_3", "Forestry & Timbercraft", ResearchBranch.FARMING, 3, Items.DIAMOND_AXE,
			"Master canopy foraging, timberfall axes, deep crop lamps and Foraging Minions.",
			List.of("farming_2"),
			List.of(scan("bountiful_hoe"), consume("enchanted_oak", 4), consume("enchanted_spruce", 2)),
			35_000, Stat.FORAGING_FORTUNE, 18,
			"Splitting Axe, Timberfall Axe, Canopy set, Foraging Minion & Deep Gathering tools (Growlamp Hoe, Vault Sickle, Rigline Axe, Resin Adze)"));

		add(new ResearchNode("farming_4", "Eden Biosphere", ResearchBranch.FARMING, 4, Items.GOLDEN_APPLE,
			"Peak agricultural synergy, nature pets and mastery farming/foraging crafts.",
			List.of("farming_3"),
			List.of(scanEither("timberfall_axe", "splitting_axe"), consume("enchanted_wheat", 8), consume("enchanted_oak", 8)),
			85_000, Stat.HEALTH_REGEN, 8,
			"Farming & Foraging Pets and top-tier agricultural/botanical crafts"));

		// ======================== 4. ENCHANTING & ARCANA BRANCH ========================
		add(new ResearchNode("arcana_1", "Runic Fundamentals", ResearchBranch.ARCANA, 1, Items.ENCHANTING_TABLE,
			"Channel spectral dust into mage vestments, storm staves and starter Relics.",
			List.of("branch_nexus"),
			List.of(consume("spectral_dust", 6), consume("minecraft:lapis_lazuli", 48)),
			5_000, Stat.INTELLIGENCE, 25,
			"Stormcaller Staff, Spectral Arcanist mage set, Amethyst/Lapis/Glowstone/Warped pattern gear & early Relics (Whetstone/Apex/Ember/Wayfarer)"));

		add(new ResearchNode("arcana_2", "Rift Channeling", ResearchBranch.ARCANA, 2, Items.ENDER_EYE,
			"Step through open air with Riftstep Blades, Rift staves and deep Relics.",
			List.of("arcana_1"),
			List.of(scan("stormcaller_staff"), consume("void_sinew", 4), consume("enchanted_ender_pearl", 2)),
			22_000, Stat.ABILITY_DAMAGE, 5,
			"Riftstep Blade, Riftbinder Staff, Fidelity Gauge, Abyssal Pearl & Primal Crest charms, Purpur/End Stone/Dragon patterns & mid Relics"));

		add(new ResearchNode("arcana_3", "M.I.C.A & Neural Hardware", ResearchBranch.ARCANA, 3, Items.END_CRYSTAL,
			"Build projection relays, link hardware and high-grade neural artifacts.",
			List.of("arcana_2"),
			List.of(scanEither("riftstep_blade", "fidelity_gauge"), consume("storm_core", 4), consume("refined_redstone", 1)),
			55_000, Stat.INTELLIGENCE, 45,
			"All M.I.C.A Hardware modules, Tunnel Wreckage & Care Package curios, plus high-tier Relics"));

		add(new ResearchNode("arcana_4", "Arcane Mastery", ResearchBranch.ARCANA, 4, Items.ENCHANTED_BOOK,
			"Unlock sovereign relics, arcane pets and the highest tier of enchanting artifacts.",
			List.of("arcana_3"),
			List.of(scan("primal_crest_charm"), consume("refined_ender_pearl", 1)),
			130_000, Stat.ABILITY_DAMAGE, 10,
			"Sovereign & Mythic Relics (Abyssal Heart, Null Astrolabe, Sovereign Seal), Arcane/Combat Pets & remaining arcane gear"));

		// ======================== 5. FISHING & TIDES BRANCH ========================
		add(new ResearchNode("fishing_1", "River & Shore Craft", ResearchBranch.FISHING, 1, Items.FISHING_ROD,
			"Craft riverglass rods, angler gear, prismarine patterns and Fishing Minions.",
			List.of("branch_nexus"),
			List.of(consume("enchanted_cod", 2), consume("enchanted_string", 2)),
			4_000, Stat.FISHING_SPEED, 10,
			"Riverglass Rod, Angler set, Fishing Minion & Prismarine/Sea Lantern pattern gear"));

		add(new ResearchNode("fishing_2", "Deep Current Gear", ResearchBranch.FISHING, 2, Items.HEART_OF_THE_SEA,
			"Tame sea creatures with tidecaller rods, Tidewater gear and glacial patterns.",
			List.of("fishing_1"),
			List.of(scan("riverglass_rod"), consume("frost_shard", 6), consume("abyssal_scale", 4)),
			18_000, Stat.SEA_CREATURE_CHANCE, 3,
			"Tidecaller Rod, Tideborn set, Tidewater gear & Dark Prismarine/Packed Ice/Blue Ice pattern gear"));

		add(new ResearchNode("fishing_3", "Thermal & Abyssal Angler", ResearchBranch.FISHING, 3, Items.MAGMA_CREAM,
			"Fish molten lava and abyssal trenches with survey rods and thermal gear.",
			List.of("fishing_2"),
			List.of(scan("tidecaller_rod"), consume("ember_cinder", 6), consume("enchanted_salmon", 2)),
			45_000, Stat.FISHING_SPEED, 18,
			"Emberline Rod, Magmaweave Rod, Magmaweave armour and Harpoon, Sounding Rod, Tidewheel Rod, Fishing Pets & Magma/Nether Brick/Shroomlight pattern gear"));

		// ======================== 6. EXPLORATION & MOBILITY BRANCH ========================
		add(new ResearchNode("explore_1", "Long-Road Logistics", ResearchBranch.EXPLORATION, 1, Items.ELYTRA,
			"Cross valleys fast with armored Skyglider Cloaks, Hookshots and town kits.",
			List.of("branch_nexus"),
			List.of(scan("stride_boots"), consume("storm_core", 2), consume("minecraft:phantom_membrane", 4)),
			8_000, Stat.SPEED, 10,
			"Skyglider Cloak, Hookshot Launcher, Settlement & Economy crafts and Basalt/Blackstone/Crimson/Red Nether Brick patterns"));

		add(new ResearchNode("explore_2", "Sky & Frontier Mastery", ResearchBranch.EXPLORATION, 2, Items.WIND_CHARGE,
			"Master frontier movement with winged/speed armor sets and travel companions.",
			List.of("explore_1"),
			List.of(scanEither("skyglider_cloak", "hookshot_launcher"), consume("void_sinew", 4), consume("storm_core", 4)),
			35_000, Stat.SPEED, 16,
			"Hermes Shoes, Stormwing, Farwalker, Galecrest, Odd Finds & mobility/exploration Pets"));

		add(new ResearchNode("explore_3", "Copy Transit", ResearchBranch.EXPLORATION, 3, Items.RECOVERY_COMPASS,
			"Read the copies like a map and carry a tunnel in your pocket, at the price of the guards that hold each band.",
			List.of("explore_2", "combat_3"),
			List.of(consume("echo_lattice", 2), consume("stuck_pixel", 8), consume("torn_facet", 8)),
			400_000, Stat.SPEED, 10,
			"The Copy Transit Device: come and go between the copies without a run"));

		// ======================== TUNNEL SALVAGE BRANCH ========================
		// Paid in what any tunnel's waves drop, so a player near one kind of tunnel can finish it.
		add(new ResearchNode("rift_1", "Wave Salvage", ResearchBranch.RIFT, 1, Items.STRING,
			"Sort what a tunnel's waves leave on the ground into things worth keeping.",
			List.of("branch_nexus"),
			List.of(consume("tunnel_lint", 24), consume("rift_shard", 4)),
			6_000, Stat.MAGIC_FIND, 1,
			"Seamless Ring, Hourless Glass, Second Look, Pocket Hearth, Dry Spot & Mended Pocket"));

		add(new ResearchNode("rift_2", "Wrong-Shape Workshop", ResearchBranch.RIFT, 2, Items.IRON_AXE,
			"Build tools round parts that came through the wrong way round.",
			List.of("rift_1"),
			List.of(consume("tunnel_lint", 64), consume("rift_shard", 16)),
			20_000, Stat.STRENGTH, 10,
			"Backfletch Bow, Thornleg Spear, Ringbark Axe, Mirage Dirk, Fourth Tine Rod, Cold Brand & Mossrib Hoe"));

		add(new ResearchNode("rift_3", "Lost Property", ResearchBranch.RIFT, 3, Items.BUNDLE,
			"Pair up the belongings nobody on site is going to claim.",
			List.of("rift_2"),
			List.of(consume("tunnel_lint", 128), consume("rift_shard", 32)),
			45_000, Stat.HEALTH, 25,
			"Matched Pair, Sun and Shade, Tea for None, Door Kit, Fare Home, Long Night Kit & the Lintwoven set"));

		add(new ResearchNode("rift_4", "Low Fidelity Works", ResearchBranch.RIFT, 4, Items.ECHO_SHARD,
			"Work the worst copied parts with what a closed tunnel pays.",
			List.of("rift_3"),
			List.of(consume("tunnel_lint", 192), consume("rift_shard", 64)),
			100_000, Stat.CRIT_DAMAGE, 8,
			"Glass Claw Pick, Far Howl, Gritwind Staff, Two Lefts, Ashtooth Spade, Bubble Pipe & the Lost Property Box"));

		registerExplicitMappings();
	}

	private ResearchTree() {
	}

	/** Things made in a copy that need no research: refining its ore, which its tunnel asks for, and whatever the system has no name for. */
	private static final Set<String> FREE = new HashSet<>();

	/** Whether this is made without research on purpose. */
	public static boolean isFree(String itemId) {
		return FREE.contains(itemId);
	}

	public static void free(String... itemIds) {
		FREE.addAll(List.of(itemIds));
	}

	/**
	 * Adds one step of the copies' branch, once the copies have said what they hold. {@code asks} is ids and counts of ore to
	 * have come by and {@code opens} what can be made after it.
	 */
	public static void addCopies(String id, String name, int tier, Item icon, String tagline, long coins, Stat stat, double amount, String unlocks, List<String> opens,
			Object... asks) {
		List<ResearchNode.Req> reqs = new ArrayList<>();
		for (int i = 0; i < asks.length; i += 2) {
			reqs.add(consume((String) asks[i], (Integer) asks[i + 1]));
		}
		add(new ResearchNode(id, name, ResearchBranch.COPIES, tier, icon, tagline, List.of(tier == 1 ? "branch_nexus" : "copies_" + (tier - 1)), reqs, coins, stat, amount, unlocks));
		map(id, opens.toArray(String[]::new));
	}

	private static void add(ResearchNode node) {
		NODES.put(node.id(), node);
	}

	private static void map(String nodeId, String... itemIds) {
		for (String id : itemIds) {
			ITEM_TO_NODE.put(id, nodeId);
		}
	}

	private static void mapPattern(String nodeId, String... materials) {
		String[] suffixes = {"_helmet", "_chestplate", "_leggings", "_boots", "_sword", "_axe", "_pickaxe", "_shovel", "_hoe"};
		for (String mat : materials) {
			for (String s : suffixes) {
				ITEM_TO_NODE.put(mat + s, nodeId);
			}
		}
	}

	private static void mapArmorSet(String nodeId, String... prefixes) {
		String[] suffixes = {"_helmet", "_chestplate", "_leggings", "_boots"};
		for (String p : prefixes) {
			for (String s : suffixes) {
				ITEM_TO_NODE.put(p + s, nodeId);
			}
		}
	}

	private static void registerExplicitMappings() {
		// Trunk 1: Field Salvage
		mapArmorSet("first_steps", "leafwrap");
		map("first_steps", "flint_knife", "flint_pick", "bone_club", "field_bread");
		map("first_steps", "reed_spear", "greenwood_bow", "fieldstone_hammer", "knotted_staff",
			"flint_hatchet", "jawbone_hoe", "reed_pole", "bark_scoop",
			"moss_poultice", "grit_salve", "pine_tea", "seam_candle", "glow_jar", "breathing_reed", "down_pouch");

		// Trunk 2: Pattern Pressing
		mapPattern("pattern_press", "andesite", "diorite", "granite", "tuff", "calcite",
			"terracotta", "mud", "bone", "hay", "kelp", "cactus", "pumpkin", "snow", "cherry", "bamboo", "mangrove", "pale_oak");
		mapArmorSet("pattern_press", "bonework", "barkhide", "reedweave", "dunecut", "snowpack", "mossback", "sporecap", "thatchwork");
		map("pattern_press", "sporecap_mace", "dune_scimitar", "moss_maul", "icicle_shiv", "floe_bow", "dune_spade", "drift_shovel", "moss_hatchet", "thatchers_hook");

		// Trunk 3: Matter Compaction
		mapArmorSet("matter_compaction", "rawhide", "kilnware", "fieldstone", "kettleplate", "blackglass", "dripspike", "chime");
		map("matter_compaction", "blackglass_edge", "chime_blade", "kettle_axe", "dripstone_point", "copperline_bow",
			"kettle_pick", "blackglass_pick", "kettle_hatchet", "kettle_hoe",
			"field_waystone", "grappling_hook", "stride_boots", "marrow_spear", "chitin_fang_dagger");

		// Trunk 4: Specialization Split
		mapArmorSet("branch_nexus", "wildstalker", "ironbark", "chitin");
		map("branch_nexus", "feral_blade", "wildstalker_crossbow", "ironbark_mace", "ashwood_bow", "settlement_cornerstone");

		// Mining 1..4
		mapArmorSet("mining_1", "prospector");
		mapPattern("mining_1", "copper", "coal", "redstone", "deepslate", "quartz");
		map("mining_1", "tempered_pickaxe", "mining_minion");

		mapArmorSet("mining_2", "deepdelver");
		mapPattern("mining_2", "obsidian", "crying_obsidian", "emerald", "sculk", "gilded_blackstone");
		map("mining_2", "seismic_pickaxe");

		mapArmorSet("mining_3", "seamwarden", "lampwright");
		mapPattern("mining_3", "ancient_debris", "echo");
		map("mining_3", "faultmap_pick", "coring_drill", "strata_stylus", "laser_drill", "laser_quarrier", "seam_siphon");
		// Each void element refines, and makes its relic, from the node that reaches its depth: the shallow four first.
		map("mining_1", "raw_kerrite", "pure_kerrite", "kerrite_locket", "raw_sulphine", "pure_sulphine", "sulphine_cage",
			"raw_vantite", "pure_vantite", "vantite_whetstone", "raw_orrel", "pure_orrel", "orrel_fork");
		map("mining_2", "raw_lumenite", "pure_lumenite", "lumenite_lens", "raw_marrowstone", "pure_marrowstone", "marrowstone_feather");
		map("mining_3", "raw_quarkite", "pure_quarkite", "quarkite_seed", "raw_nullium", "pure_nullium", "nullium_hollow");

		map("mining_4", "daniels_pickaxe");

		// Combat 1..4
		mapArmorSet("combat_1", "raider");
		map("combat_1", "gourd_pike");
		map("combat_1", "cinder_halberd", "frostbite_bow", "blast_hammer", "combat_minion",
			"mob_spawner_zombie", "mob_spawner_skeleton", "mob_spawner_spider", "mob_spawner_slime");

		mapArmorSet("combat_2", "gravecaller", "broodsilk", "ossuary", "bogmantle", "nullweave", "warplate", "echoplate");
		map("combat_2", "grave_cleaver", "brood_fang", "marshal_longbow", "mire_scepter", "rift_katana", "warlord_halberd", "deepsworn_glaive",
			"abyssal_trident_spear", "withered_greatsword",
			"mob_spawner_creeper", "mob_spawner_enderman", "mob_spawner_blaze", "mob_spawner_piglin");

		mapArmorSet("combat_3", "colossus", "division_plate", "redoubt", "vane", "crewseal");
		map("combat_3", "soulwick_censer", "warp_javelin");
		map("combat_3", "galeshear_bow", "gale_staff", "cinderwake_greatsword", "drius_helm",
			"hpebm_mk1", "hpebm_mk2", "hpebm_mk3");

		mapArmorSet("end_1", "chorusgrown");
		map("end_1", "anchorsteel", "chorus_thorn", "seamfinders_pick", "tether_line", "tether_flask");
		mapArmorSet("end_2", "voidcaller");
		map("end_2", "hollow_lantern", "anchor_pike", "anchor_maul", "wrights_summons");
		mapArmorSet("end_3", "plugwarden");
		map("end_3", "seal_breaker", "plug_seal");

		map("combat_4", "hpebm_mk4", "hpebm_mk5", "ultra_overclocked_hpebm", "sovereign_edge", "abyssal_longbow",
			"the_gavel", "harveys_stick", "ender_phase_helmet", "venomous_dagger", "voidwalkers_crown");

		// Farming 1..4
		mapArmorSet("farming_1", "tiller", "garden_heart_overalls");
		mapPattern("farming_1", "honeycomb", "honey", "resin", "slime");
		map("farming_1", "furrow_hoe", "farming_minion");

		mapArmorSet("farming_2", "harvestwarden");
		map("farming_2", "bountiful_hoe");

		mapArmorSet("farming_3", "canopy");
		map("farming_3", "splitting_axe", "timberfall_axe", "foraging_minion",
			"growlamp_hoe", "vault_sickle", "rigline_axe", "resin_adze");

		// Arcana 1..4
		mapArmorSet("arcana_1", "spectral");
		mapPattern("arcana_1", "amethyst", "lapis", "glowstone", "warped");
		map("arcana_1", "stormcaller_staff", "whetstone_charm", "apex_tooth_charm", "ember_heart_charm", "wayfarer_charm");

		mapPattern("arcana_2", "purpur", "end_stone", "dragon");
		map("arcana_2", "riftstep_blade", "riftbinder_staff", "fidelity_gauge", "abyssal_pearl_charm", "primal_crest_charm");

		map("arcana_3", "mica_relay", "mica_projector", "mica_emitter", "mica_unbind_core");
		map("arcana_4", "abyssal_heart", "null_astrolabe", "sovereign_seal");

		// Fishing 1..3
		mapArmorSet("fishing_1", "angler");
		mapPattern("fishing_1", "prismarine", "sea_lantern");
		map("fishing_1", "riverglass_rod", "fishing_minion");

		mapArmorSet("fishing_2", "tideborn");
		mapPattern("fishing_2", "dark_prismarine", "packed_ice", "blue_ice");
		map("fishing_2", "tidecaller_rod");

		mapPattern("fishing_3", "magma", "nether_brick", "shroomlight");
		mapArmorSet("fishing_3", "magmaweave");
		map("fishing_3", "emberline_rod", "magmaweave_rod", "magmaweave_harpoon", "sounding_rod", "tidewheel_rod");

		// Exploration 1..2
		mapPattern("explore_1", "basalt", "blackstone", "crimson", "red_nether_brick");
		map("explore_1", "skyglider_cloak", "hookshot_launcher", "trade_goods");

		mapArmorSet("explore_2", "stormwing", "farwalker", "galecrest", "cinderscale");
		map("explore_2", "hermes_shoes");
		map("explore_3", "tunnel_device");

		// Vanilla iron armour is a long way ahead of anything pressed from stone or bark, so the chip holds it back until
		// the node that teaches working iron in bulk. These are the ids of its gear profiles (VanillaGear), and it is the
		// only vanilla gear the tree holds back.
		map("matter_compaction", "vanilla_iron_helmet", "vanilla_iron_chestplate", "vanilla_iron_leggings", "vanilla_iron_boots");

		// Tunnel Salvage: everything built from what a tunnel's waves drop
		map("rift_1", "seamless_ring", "hourless_glass", "second_look", "pocket_hearth", "dry_spot", "mended_pocket");
		map("rift_2", "backfletch_bow", "thornleg_spear", "ringbark_axe", "mirage_dirk", "fourth_tine_rod", "cold_brand", "mossrib_hoe");
		mapArmorSet("rift_3", "lintwoven");
		map("rift_3", "matched_pair", "sun_and_shade", "tea_for_none", "door_kit", "fare_home", "long_night_kit");
		map("rift_4", "glass_claw_pick", "far_howl", "gritwind_staff", "two_lefts", "ashtooth_spade", "bubble_pipe", "lost_property_box");
	}

	public static Collection<ResearchNode> all() {
		return Collections.unmodifiableCollection(NODES.values());
	}

	public static @Nullable ResearchNode get(String id) {
		return NODES.get(id);
	}

	public static List<ResearchNode> byBranch(ResearchBranch branch) {
		List<ResearchNode> out = new ArrayList<>();
		for (ResearchNode node : NODES.values()) {
			if (node.branch() == branch) {
				out.add(node);
			}
		}
		return out;
	}

	/**
	 * Resolves the exact Research Node that unlocks {@code recipe}, or {@code null} ONLY for the 4 day-one starter items.
	 * Every single custom recipe in CivilCraft is guaranteed to resolve cleanly to a real node.
	 */
	public static @Nullable ResearchNode nodeFor(Recipe recipe) {
		String id = recipe.isUpgrade() && recipe.base() != null ? recipe.base() : recipe.result();
		return nodeForItem(id);
	}

	/** The node that lists this item by name (a {@code map} call), or null. Unlike {@link #nodeForItem} it never guesses from kind or tier. */
	public static @Nullable ResearchNode nodeListing(String itemId) {
		String listed = ITEM_TO_NODE.get(CustomItems.canonical(itemId));
		return listed == null ? null : NODES.get(listed);
	}

	public static @Nullable ResearchNode nodeForItem(String itemId) {
		String canonical = CustomItems.canonical(itemId);
		if (canonical.startsWith("minecraft:") || STARTER_ITEMS.contains(canonical) || FREE.contains(canonical)) {
			return null;
		}
		String explicit = ITEM_TO_NODE.get(canonical);
		if (explicit != null) {
			return NODES.get(explicit);
		}
		// A book is made once the player has the arcana that matches its level.
		EnchantBooks.Contents book = EnchantBooks.isKey(canonical) ? EnchantBooks.parse(canonical) : null;
		if (book != null) {
			return NODES.get(book.level() <= 2 ? "arcana_1" : "arcana_" + (book.level() - 1));
		}
		if (canonical.startsWith("enchanted_")) {
			return NODES.get("matter_compaction");
		}
		if (canonical.startsWith("refined_")) {
			return NODES.get("mining_2");
		}
		if (canonical.startsWith("mob_spawner_")) {
			return NODES.get("combat_2");
		}
		if (canonical.endsWith("_minion")) {
			return NODES.get("mining_1");
		}
		CustomItem item = CustomItems.find(canonical);
		if (item == null) {
			return NODES.get("branch_nexus");
		}
		// Smart deterministic fallback by item kind, rarity and tier so 100% of custom recipes map cleanly.
		ItemKind kind = item.kind();
		int tier = item.tier();
		if (kind == ItemKind.PICKAXE || kind == ItemKind.SHOVEL) {
			return NODES.get(tier <= 1 ? "mining_1" : tier == 2 ? "mining_2" : tier == 3 ? "mining_3" : "mining_4");
		}
		if (kind == ItemKind.HOE) {
			return NODES.get(tier <= 1 ? "farming_1" : tier == 2 ? "farming_2" : "farming_3");
		}
		if (kind == ItemKind.TOOL_AXE) {
			return NODES.get(tier <= 1 ? "farming_2" : "farming_3");
		}
		if (kind == ItemKind.FISHING_ROD) {
			return NODES.get(tier <= 1 ? "fishing_1" : tier == 2 ? "fishing_2" : "fishing_3");
		}
		if (kind == ItemKind.STAFF) {
			return NODES.get(tier <= 1 ? "arcana_1" : tier == 2 ? "arcana_2" : tier == 3 ? "arcana_3" : "arcana_4");
		}
		if (kind == ItemKind.RELIC) {
			return NODES.get(switch (item.rarity()) {
				case COMMON, UNCOMMON -> "arcana_1";
				case RARE -> "arcana_2";
				case EPIC -> "arcana_3";
				default -> "arcana_4";
			});
		}
		if (kind == ItemKind.PET) {
			String low = canonical.toLowerCase(java.util.Locale.ROOT);
			if (low.contains("fish") || low.contains("otter") || low.contains("crab") || low.contains("squid") || low.contains("dolphin")) {
				return NODES.get("fishing_3");
			}
			if (low.contains("farm") || low.contains("cow") || low.contains("bee") || low.contains("rabbit") || low.contains("fox") || low.contains("owl")) {
				return NODES.get("farming_4");
			}
			if (low.contains("mole") || low.contains("golem") || low.contains("armadillo") || low.contains("bat")) {
				return NODES.get("mining_4");
			}
			if (low.contains("horse") || low.contains("camel") || low.contains("parrot") || low.contains("strider")) {
				return NODES.get("explore_2");
			}
			return NODES.get("arcana_4");
		}
		if (kind == ItemKind.CONSUMABLE) {
			return NODES.get(tier == 0 ? "first_steps" : tier == 1 ? "matter_compaction" : "arcana_3");
		}
		if (kind == ItemKind.STATION || kind == ItemKind.MATERIAL) {
			return NODES.get(tier == 0 ? "matter_compaction" : tier == 1 ? "explore_1" : tier == 2 ? "combat_3" : "arcana_3");
		}
		// Remaining weapons and armor sets (Armory, Tidewater, Season, Rift, DeepCopy, Signature, Chase, etc.)
		String low = canonical.toLowerCase(java.util.Locale.ROOT);
		if (low.contains("tide") || low.contains("brine") || low.contains("kelp") || low.contains("wrack") || low.contains("coral") || low.contains("anchor")) {
			return NODES.get("fishing_2");
		}
		if (low.contains("spring") || low.contains("summer") || low.contains("autumn") || low.contains("winter") || low.contains("season") || low.contains("harvest") || low.contains("bloom")) {
			return NODES.get("farming_2");
		}
		if (low.contains("ribbon") || low.contains("postmark") || low.contains("lullaby") || low.contains("bowknot") || low.contains("elsewhere") || low.contains("kind_note") || low.contains("unpicking")) {
			return NODES.get("arcana_3");
		}
		if (tier <= 0) {
			return NODES.get("pattern_press");
		}
		if (tier == 1) {
			return NODES.get("combat_1");
		}
		if (tier == 2) {
			return NODES.get("combat_2");
		}
		if (tier == 3) {
			return NODES.get("combat_3");
		}
		return NODES.get("combat_4");
	}

	/** All craftable CustomItems whose recipes unlock from {@code nodeId}. */
	public static List<CustomItem> unlocksFor(String nodeId) {
		return unlocksByNode().getOrDefault(nodeId, List.of());
	}

	private static Map<String, List<CustomItem>> unlocks = Map.of();
	private static int unlocksItems = -1;
	private static int unlocksRecipes = -1;

	/**
	 * Every node's craftable items, worked out in one pass over the recipes and one over the items and then kept. A menu
	 * asks this for every node it draws, and asking the recipes about each item each time made the tree slow to open.
	 * Items and recipes are registered at start-up, so their counts say whether what is kept still holds.
	 */
	private static synchronized Map<String, List<CustomItem>> unlocksByNode() {
		int items = CustomItems.all().size();
		int recipes = Recipes.all().size();
		if (items != unlocksItems || recipes != unlocksRecipes) {
			Set<String> made = new HashSet<>();
			for (Recipe recipe : Recipes.all()) {
				if (!recipe.isUpgrade()) {
					made.add(recipe.result());
				}
				if (recipe.base() != null) {
					made.add(recipe.base());
				}
			}
			Map<String, List<CustomItem>> byNode = new HashMap<>();
			for (CustomItem item : CustomItems.all()) {
				ResearchNode node = made.contains(CustomItems.canonical(item.id())) ? nodeForItem(item.id()) : null;
				if (node != null) {
					byNode.computeIfAbsent(node.id(), id -> new ArrayList<>()).add(item);
				}
			}
			byNode.replaceAll((id, list) -> List.copyOf(list));
			unlocks = byNode;
			unlocksItems = items;
			unlocksRecipes = recipes;
		}
		return unlocks;
	}
}
