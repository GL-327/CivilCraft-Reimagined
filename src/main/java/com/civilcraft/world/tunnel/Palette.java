package com.civilcraft.world.tunnel;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Which block a block turns into at each depth. Everything works on block ids so it tests without a game running.
 * {@link #plain} is the first step of every copy: it merges close variants and removes anything with stored data.
 */
final class Palette {
	static final String AIR = "minecraft:air";
	static final String WATER = "minecraft:water";
	static final String LAVA = "minecraft:lava";
	static final String STONE = "minecraft:stone";
	static final String DEEPSLATE = "minecraft:deepslate";
	static final String GRASS = "minecraft:grass_block";
	static final String DIRT = "minecraft:dirt";
	static final String SANDSTONE = "minecraft:sandstone";
	static final String PLANKS = "minecraft:oak_planks";
	static final String LOG = "minecraft:oak_log";
	static final String LEAVES = "minecraft:oak_leaves";
	static final String GLASS = "minecraft:glass";
	static final String BRICKS = "minecraft:bricks";
	static final String SNOW = "minecraft:snow_block";
	static final String MAGMA = "minecraft:magma_block";

	private static final List<String> COLOURS = List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink",
		"gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");
	private static final List<String> WOODS = List.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove",
		"cherry", "pale_oak", "bamboo", "crimson", "warped");
	private static final Set<String> NOTHING = Set.of("air", "cave_air", "void_air", "light", "structure_void", "barrier", "moving_piston");
	/** Blocks that hold items, text or state become a wooden block. */
	private static final List<String> STORING_WOOD = List.of("chest", "barrel", "shulker_box", "hopper", "dropper", "dispenser",
		"crafter", "jukebox", "lectern", "bookshelf", "enchanting_table", "note_block", "crafting_table", "loom",
		"cartography_table", "fletching_table", "smithing_table", "composter", "sign", "banner", "decorated_pot", "brewing_stand");
	/** Valuable, powered or special blocks become stone. */
	private static final List<String> SPECIAL_STONE = List.of("furnace", "smoker", "ancient_debris", "spawner", "vault", "beacon",
		"conduit", "anvil", "grindstone", "stonecutter", "bell", "command_block", "structure_block", "jigsaw", "cauldron", "campfire",
		"lodestone", "respawn_anchor", "end_portal", "end_gateway", "sculk_", "observer", "piston", "daylight_detector", "tnt",
		"amethyst_block", "budding_amethyst", "copper", "potted_", "flower_pot", "heavy_core", "dragon_egg", "reinforced_deepslate");
	private static final Set<String> VALUABLE_BLOCKS = Set.of("diamond_block", "emerald_block", "gold_block", "iron_block",
		"netherite_block", "lapis_block", "redstone_block", "raw_iron_block", "raw_gold_block", "coal_block");
	/** Things too thin to survive a scan: they become air. */
	private static final List<String> THIN = List.of("torch", "lantern", "rail", "carpet", "button", "plate", "lever", "tripwire",
		"redstone_wire", "repeater", "comparator", "vine", "short_grass", "tall_grass", "fern", "sapling", "tulip", "dandelion",
		"poppy", "orchid", "allium", "bluet", "cornflower", "lily", "daisy", "rose", "peony", "lilac", "sunflower", "bush",
		"seagrass", "kelp", "sugar_cane", "cobweb", "fire", "lichen", "hanging_roots", "wheat", "carrots", "potatoes", "beetroots",
		"melon_stem", "pumpkin_stem", "cocoa", "ladder", "scaffolding", "candle", "flower", "dripleaf", "string", "chain",
		"iron_bars", "door", "fence", "petals", "frogspawn", "turtle_egg", "sniffer_egg", "pointed_dripstone", "amethyst_cluster",
		"_bud", "nether_sprouts", "roots", "end_rod", "lightning_rod", "skull", "head");
	private static final Set<String> THIN_EXACT = Set.of("bamboo", "bamboo_sapling", "azalea", "flowering_azalea", "dead_bush", "grass", "snow", "nether_wart");

	private static final Map<String, String> L2 = new java.util.HashMap<>();
	private static final Map<String, String> L3 = new java.util.HashMap<>();
	private static final Map<String, String> L4 = new java.util.HashMap<>();

	static {
		L2.put(LOG, PLANKS);
		L2.put(DEEPSLATE, STONE);
		L2.put(SNOW, wool("white"));
		L2.put(BRICKS, wool("red"));
		L2.put(LAVA, MAGMA);
		for (String colour : COLOURS) {
			String group = switch (colour) {
				case "white", "light_gray", "yellow", "lime" -> "white";
				case "gray", "black", "brown" -> "gray";
				case "red", "orange", "magenta", "pink" -> "red";
				default -> "blue";
			};
			L2.put(wool(colour), wool(group));
		}
		L3.put(SANDSTONE, DIRT);
		L3.put(GLASS, STONE);
		L3.put(MAGMA, STONE);
		L3.put(wool("red"), wool("gray"));
		L3.put(wool("blue"), wool("white"));
		L4.put(LEAVES, GRASS);
		L4.put(wool("white"), STONE);
		L4.put(wool("gray"), STONE);
	}

	private Palette() {
	}

	/** The block at this depth, whatever depth the input is from: earlier steps leave an already merged block alone. */
	static String at(String id, int depth) {
		String block = plain(id);
		for (int level = 2; level <= depth; level++) {
			block = (level == 2 ? L2 : level == 3 ? L3 : L4).getOrDefault(block, block);
		}
		return block;
	}

	/** Merges variants and never lets a container, ore, valuable block, bed, spawner or other stateful block through. */
	static String plain(String id) {
		if (!id.startsWith("minecraft:")) {
			return STONE;
		}
		String p = id.substring("minecraft:".length());
		if (NOTHING.contains(p)) {
			return AIR;
		}
		if (p.equals("water") || p.equals("bubble_column")) {
			return WATER;
		}
		if (p.equals("lava")) {
			return LAVA;
		}
		if (p.equals("grass_block")) {
			return GRASS;
		}
		if (p.endsWith("_bed") || contains(STORING_WOOD, p)) {
			return PLANKS;
		}
		if (p.endsWith("_ore") || VALUABLE_BLOCKS.contains(p) || p.startsWith("raw_") || contains(SPECIAL_STONE, p)) {
			return p.startsWith("deepslate_") ? DEEPSLATE : STONE;
		}
		if (p.endsWith("_leaves")) {
			return LEAVES;
		}
		if (p.endsWith("_log") || p.endsWith("_wood") || p.endsWith("_hyphae") || p.startsWith("stripped_") || p.equals("bamboo_block")
			|| (p.endsWith("_stem") && !p.contains("melon") && !p.contains("pumpkin"))) {
			return LOG;
		}
		if (p.contains("glass")) {
			return p.equals("glass") || p.endsWith("glass_pane") || p.endsWith("stained_glass") || p.equals("tinted_glass") ? GLASS : AIR;
		}
		if (THIN_EXACT.contains(p) || contains(THIN, p)) {
			return AIR;
		}
		for (String wood : WOODS) {
			if (p.startsWith(wood + "_") && (p.endsWith("_planks") || p.endsWith("_stairs") || p.endsWith("_slab") || p.endsWith("_mosaic"))) {
				return PLANKS;
			}
		}
		if (p.equals("terracotta")) {
			return wool("brown");
		}
		for (String colour : COLOURS) {
			if (p.startsWith(colour + "_")) {
				String rest = p.substring(colour.length() + 1);
				if (rest.equals("wool") || rest.equals("concrete") || rest.equals("concrete_powder") || rest.equals("terracotta") || rest.equals("glazed_terracotta")) {
					return wool(colour);
				}
			}
		}
		if (p.equals("bricks") || p.startsWith("brick_")) {
			return BRICKS;
		}
		if (p.equals("ice") || p.equals("packed_ice") || p.equals("blue_ice") || p.equals("frosted_ice") || p.equals("snow_block")) {
			return SNOW;
		}
		if (p.equals("moss_block") || p.equals("podzol") || p.equals("mycelium")) {
			return GRASS;
		}
		if (p.contains("deepslate")) {
			return DEEPSLATE;
		}
		if (p.contains("dirt") || p.contains("mud") || p.contains("clay") || p.equals("farmland") || p.startsWith("soul_")) {
			return DIRT;
		}
		if (p.contains("sand")) {
			return SANDSTONE;
		}
		return STONE;
	}

	private static String wool(String colour) {
		return "minecraft:" + colour + "_wool";
	}

	private static boolean contains(List<String> parts, String name) {
		for (String part : parts) {
			if (name.contains(part)) {
				return true;
			}
		}
		return false;
	}
}
