package com.civilcraft.items.content;

import com.civilcraft.CivilCraft;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.enchant.Enchant;
import com.civilcraft.items.enchant.EnchantBooks;
import com.civilcraft.items.enchant.Enchants;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One grid recipe for every level of every enchant book, laid out from the enchant list. In a copy a book is what the chip
 * lets a player write down once they hold enough of what the copy gave off: a common keystone that belongs to the enchant,
 * then the drops of one family of mobs from the plain to the rare. Level I is written from a blank book. Every level after it
 * binds the book of the level before and adds rarer drops, so the top levels cost the most of the rarest things. No coins.
 */
public final class EnchantBookRecipes {
	private static final String BLANK = "minecraft:book";

	/** One family of drops, plain to rare. */
	enum Theme {
		FIRE("ember_cinder", "scorch_glass", "molten_fin", "wyrm_cinder_heart"),
		FROST("frost_shard", "rime_crystal", "abyssal_ink", "tyrant_heartstone"),
		STORM("spectral_dust", "storm_core", "primal_ichor", "gale_eye"),
		SEA("brine_scale", "abyssal_scale", "abyssal_ink", "mire_heartstone"),
		FERAL("apex_fang", "feral_heart", "primal_ichor", "warlord_heartstone"),
		TOUGH("raider_steel", "thorn_bloom", "withered_heart", "colossus_heartrock"),
		GRAVE("grave_silt", "rot_tusk", "grave_core", "tyrant_heartstone"),
		BROOD("brood_silk", "venom_gland", "brood_core", "weaver_heartstone"),
		MARSHAL("marrow_shard", "marshal_insignia", "ossein_core", "marshal_heartstone"),
		MIRE("mire_gel", "bog_pearl", "mire_core", "mire_heartstone"),
		NULL("null_dust", "phase_lens", "null_core", "riftwalker_heartstone"),
		GILT("gilt_scrap", "warlord_seal", "gilded_core", "warlord_heartstone"),
		DEEP("deep_residue", "sculk_tendon", "deepsworn_core", "colossus_heartrock");

		final String uncommon;
		final String rare;
		final String epic;
		final String legendary;

		Theme(String uncommon, String rare, String epic, String legendary) {
			this.uncommon = uncommon;
			this.rare = rare;
			this.epic = epic;
			this.legendary = legendary;
		}
	}

	/** What an enchant is written with: its drop family and the one common thing no other enchant uses. */
	record Pick(Theme theme, String keystone) {
	}

	record Part(String id, int count) {
	}

	/** One recipe: the book it makes and what it takes. */
	record Spec(String key, List<Part> parts) {
	}

	private static final Map<String, Pick> PICKS = new LinkedHashMap<>();
	/** Keystones for an enchant added later that has no row above, handed out in order so no two share one. */
	private static final List<String> SPARE = List.of("minecraft:amethyst_shard", "minecraft:prismarine_bricks", "minecraft:glowstone",
		"minecraft:copper_ingot", "minecraft:honeycomb", "minecraft:sea_lantern", "minecraft:quartz_block", "minecraft:lodestone");

	static {
		pick("ember_edge", Theme.FIRE, "blaze_rod");
		pick("frostbite", Theme.FROST, "packed_ice");
		pick("thunderclap", Theme.STORM, "lightning_rod");
		pick("executioner", Theme.GRAVE, "wither_rose");
		pick("giants_bane", Theme.TOUGH, "dragon_breath");
		pick("leeching", Theme.MIRE, "slime_ball");
		pick("crescent", Theme.NULL, "phantom_membrane");
		pick("seeker", Theme.BROOD, "ender_eye");
		pick("splinter", Theme.MARSHAL, "flint");
		pick("snare", Theme.BROOD, "string");
		pick("brambleguard", Theme.TOUGH, "cactus");
		pick("second_wind", Theme.GRAVE, "golden_apple");
		pick("quickstep", Theme.NULL, "sugar");
		pick("aegis_pulse", Theme.TOUGH, "armadillo_scute");
		pick("grudgekeeper", Theme.TOUGH, "bone_block");
		pick("smelters_touch", Theme.FIRE, "coal_block");
		pick("tether", Theme.NULL, "lead");
		pick("bumper_crop", Theme.GILT, "hay_block");
		pick("treasure_lure", Theme.SEA, "nautilus_shell");

		pick("sharpness", Theme.FERAL, "iron_nugget");
		pick("smite", Theme.GRAVE, "bone");
		pick("bane_of_arthropods", Theme.BROOD, "spider_eye");
		pick("power", Theme.MARSHAL, "arrow");
		pick("protection", Theme.TOUGH, "iron_ingot");
		pick("fire_protection", Theme.FIRE, "magma_cream");
		pick("blast_protection", Theme.FIRE, "gunpowder");
		pick("projectile_protection", Theme.MARSHAL, "leather");
		pick("efficiency", Theme.DEEP, "redstone");
		pick("fortune", Theme.GILT, "emerald");
		pick("looting", Theme.GILT, "lapis_lazuli");
		pick("luck_of_the_sea", Theme.SEA, "cod");
		pick("lure", Theme.SEA, "tropical_fish");
		pick("feather_falling", Theme.NULL, "feather");
		pick("unbreaking", Theme.DEEP, "obsidian");
		pick("mending", Theme.DEEP, "experience_bottle");
		pick("silk_touch", Theme.DEEP, "cobweb");
		pick("respiration", Theme.SEA, "pufferfish");
		pick("aqua_affinity", Theme.SEA, "prismarine_crystals");
		pick("depth_strider", Theme.SEA, "prismarine_shard");
		pick("frost_walker", Theme.FROST, "blue_ice");
		pick("soul_speed", Theme.NULL, "soul_sand");
		pick("swift_sneak", Theme.NULL, "sculk");
		pick("thorns", Theme.TOUGH, "pointed_dripstone");
		pick("fire_aspect", Theme.FIRE, "blaze_powder");
		pick("knockback", Theme.NULL, "piston");
		pick("sweeping_edge", Theme.MARSHAL, "copper_ingot");
		pick("infinity", Theme.NULL, "ender_pearl");
		pick("flame", Theme.FIRE, "fire_charge");
		pick("punch", Theme.MARSHAL, "slime_block");
		pick("multishot", Theme.BROOD, "spectral_arrow");
		pick("piercing", Theme.MARSHAL, "gold_nugget");
		pick("quick_charge", Theme.NULL, "glowstone_dust");
		pick("lunge", Theme.NULL, "breeze_rod");
		pick("density", Theme.DEEP, "iron_block");
		pick("breach", Theme.DEEP, "netherite_scrap");
		pick("wind_burst", Theme.STORM, "wind_charge");
		pick("impaling", Theme.SEA, "sea_pickle");
		pick("loyalty", Theme.NULL, "name_tag");
		pick("riptide", Theme.SEA, "heart_of_the_sea");
		pick("channeling", Theme.STORM, "amethyst_shard");

		pick("serrated", Theme.FERAL, "beetroot");
		pick("steady_draw", Theme.MARSHAL, "target");
		pick("rummage", Theme.GILT, "chest");
		pick("rootdeep", Theme.DEEP, "mangrove_roots");
		pick("quarryman", Theme.DEEP, "cobbled_deepslate");
		pick("bulwark", Theme.TOUGH, "iron_bars");
		pick("fleetfoot", Theme.NULL, "rabbit_foot");
		pick("vigor", Theme.TOUGH, "glistering_melon_slice");
		pick("honed", Theme.FERAL, "quartz");
		pick("sure_hand", Theme.MARSHAL, "redstone_torch");
		pick("tidecaller", Theme.SEA, "ink_sac");
		pick("scholars_mark", Theme.NULL, "paper");
		pick("warrant", Theme.MARSHAL, "clock");
		pick("wellspring", Theme.NULL, "lapis_block");
		pick("prospector", Theme.GILT, "raw_copper");
		pick("fieldhand", Theme.GILT, "carrot");
		pick("wayfarer", Theme.NULL, "compass");
		pick("deep_cast", Theme.SEA, "magma_block");
		pick("steadfast", Theme.TOUGH, "crying_obsidian");
		pick("heft", Theme.DEEP, "anvil");
		pick("long_shot", Theme.MARSHAL, "chorus_fruit");
		pick("undertow", Theme.SEA, "kelp");
		pick("pearl_diver", Theme.SEA, "sea_lantern");
		pick("kelpweave", Theme.SEA, "dried_kelp_block");
		pick("sunken_luck", Theme.SEA, "glow_ink_sac");
		pick("tidebound", Theme.SEA, "sponge");
		pick("shellback", Theme.TOUGH, "turtle_scute");
		pick("conduit", Theme.NULL, "end_rod");
		pick("overcharge", Theme.STORM, "redstone_block");
		pick("fidelity", Theme.NULL, "echo_shard");
		pick("thick_file", Theme.GILT, "bookshelf");
		pick("hunters_tally", Theme.MARSHAL, "skeleton_skull");
		pick("echo_edge", Theme.NULL, "sculk_sensor");
	}

	private EnchantBookRecipes() {
	}

	private static void pick(String id, Theme theme, String keystone) {
		PICKS.put(id, new Pick(theme, "minecraft:" + keystone));
	}

	/** Registers every recipe. Runs after every item exists, so a drop that was renamed is dropped from the list rather than crashing start-up. */
	public static void register() {
		for (Spec spec : specs()) {
			if (spec.parts().stream().allMatch(part -> CustomItems.exists(part.id()))) {
				Recipe recipe = Recipe.shapeless(spec.key(), 1);
				spec.parts().forEach(part -> recipe.with(part.id(), clamp(part)));
				recipe.register();
			} else {
				CivilCraft.LOGGER.warn("No recipe for {}: an ingredient does not exist", spec.key());
			}
		}
	}

	/** Vanilla ingredients here that stack to 16; the rest stack to 64. */
	private static final java.util.Set<String> SIXTEEN = java.util.Set.of("minecraft:ender_pearl", "minecraft:egg", "minecraft:snowball",
		"minecraft:honey_bottle", "minecraft:armor_stand");

	/**
	 * A slot cannot hold more than a stack of the item. Worked out without making the item: this runs at start-up, before the
	 * game can build a stack.
	 */
	private static int clamp(Part part) {
		CustomItem item = CustomItems.find(part.id());
		int most = item != null ? item.kind().defaultStackSize() : SIXTEEN.contains(part.id()) ? 16 : 64;
		return Math.min(part.count(), most);
	}

	/** Every recipe, enchant by enchant and level by level. */
	static List<Spec> specs() {
		List<Spec> out = new ArrayList<>();
		int spare = 0;
		for (Enchant enchant : Enchants.all()) {
			Pick pick = PICKS.get(enchant.id());
			if (pick == null) {
				if (spare >= SPARE.size()) {
					CivilCraft.LOGGER.warn("No book recipe for {}: add a row to EnchantBookRecipes", enchant.id());
					continue;
				}
				pick = new Pick(themeFor(enchant), SPARE.get(spare++));
			}
			for (int level = 1; level <= enchant.max(); level++) {
				out.add(new Spec(EnchantBooks.key(enchant.id(), level), parts(enchant, pick, level)));
			}
		}
		return out;
	}

	private static Theme themeFor(Enchant enchant) {
		return switch (enchant.origin()) {
			case CUSTOM, VANILLA, TABLE -> Theme.FERAL;
			case TRADE -> Theme.GILT;
			case FISHING -> Theme.SEA;
			case BOOK -> Theme.NULL;
		};
	}

	/** How dear an enchant is to write: 1 for a plain one up to 3 for the ones only the Librarian's special stock holds. */
	static int weight(Enchant enchant) {
		int weight = switch (enchant.origin()) {
			case VANILLA, TABLE -> 1;
			case CUSTOM, TRADE, FISHING -> 2;
			case BOOK -> 3;
		};
		return enchant.max() == 1 ? Math.min(3, weight + 1) : weight;
	}

	static List<Part> parts(Enchant enchant, Pick pick, int level) {
		int t = weight(enchant);
		Theme theme = pick.theme();
		List<Part> parts = new ArrayList<>();
		if (enchant.max() == 1) {
			parts.add(new Part(BLANK, 1));
			parts.add(new Part(pick.keystone(), 8 * t));
			parts.add(new Part(theme.uncommon, Math.min(64, 16 * t)));
			parts.add(new Part(theme.rare, 2 * t + 2));
			parts.add(new Part(theme.epic, t));
			return parts;
		}
		parts.add(new Part(level == 1 ? BLANK : EnchantBooks.key(enchant.id(), level - 1), 1));
		switch (level) {
			case 1 -> {
				parts.add(new Part(pick.keystone(), 4 * t));
				parts.add(new Part(theme.uncommon, 8 * t));
			}
			case 2 -> {
				parts.add(new Part(pick.keystone(), 8 * t));
				parts.add(new Part(theme.uncommon, 16 * t));
			}
			case 3 -> {
				parts.add(new Part(theme.uncommon, Math.min(64, 12 * t + 16)));
				parts.add(new Part(theme.rare, 2 * t + 2));
			}
			case 4 -> {
				parts.add(new Part(theme.rare, 4 * t + 4));
				parts.add(new Part(theme.epic, t + 1));
			}
			default -> {
				parts.add(new Part(theme.epic, 2 * t + 2));
				parts.add(new Part(theme.legendary, t));
			}
		}
		return parts;
	}
}
