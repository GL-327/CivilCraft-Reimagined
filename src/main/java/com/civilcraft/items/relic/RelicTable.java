package com.civilcraft.items.relic;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FEROCITY;
import static com.civilcraft.stats.Stat.FARMING_FORTUNE;
import static com.civilcraft.stats.Stat.FISHING_SPEED;
import static com.civilcraft.stats.Stat.FORAGING_FORTUNE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.MAGIC_FIND;
import static com.civilcraft.stats.Stat.SEA_CREATURE_CHANCE;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.Rarity;
import com.civilcraft.items.Station;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** The 30 relics of the catalog. Stats are the always-on numbers; the effect text covers what the effect code adds on top. */
public final class RelicTable {
	private static final Object[] NONE = {};
	private static final List<Relic> ALL = new ArrayList<>();

	static {
		common();
		uncommon();
		rare();
		epic();
		legendary();
		mythic();
		sovereign();
	}

	private RelicTable() {
	}

	public static List<Relic> all() {
		return ALL;
	}

	private static void common() {
		add("whetstone_charm", "Whetstone Charm", Rarity.COMMON, Items.FLINT, -1, new Object[] {STRENGTH, 2}, "",
			new Object[] {"enchanted_cobblestone", 4}, "collection", "cobblestone:3");
		add("oak_ward", "Oak Ward", Rarity.COMMON, Items.OAK_SAPLING, -1, new Object[] {HEALTH, 4}, "",
			new Object[] {"enchanted_oak", 2}, "collection", "oak:4");
	}

	private static void uncommon() {
		add("iron_knuckle", "Iron Knuckle", Rarity.UNCOMMON, Items.IRON_NUGGET, -1, new Object[] {STRENGTH, 1, CRIT_DAMAGE, 4}, "",
			new Object[] {"enchanted_iron", 4}, "collection", "iron:5");
		add("feral_tooth", "Feral Tooth", Rarity.UNCOMMON, Items.BONE, 0xE0533A, NONE, "+5% damage to tiered mobs.",
			new Object[] {"feral_essence", 256, "feral_heart", 1}, "collection", "feral_essence:4");
		add("miners_lantern", "Miner's Lantern", Rarity.UNCOMMON, Items.LANTERN, -1, NONE,
			"+10 Mining Fortune below Y 0. A small lantern follows you underground.",
			new Object[] {"enchanted_coal", 8, "enchanted_iron", 2}, "collection", "coal:5");
		add("seed_pouch", "Seed Pouch", Rarity.UNCOMMON, Items.WHEAT_SEEDS, -1, new Object[] {FARMING_FORTUNE, 8}, "",
			new Object[] {"enchanted_wheat", 8}, "collection", "wheat:4");
		add("sap_vial", "Sap Vial", Rarity.UNCOMMON, Items.HONEY_BOTTLE, -1, new Object[] {FORAGING_FORTUNE, 8}, "",
			new Object[] {"enchanted_spruce", 8}, "collection", "spruce:4");
		add("painted_bobber", "Painted Bobber", Rarity.UNCOMMON, Items.TROPICAL_FISH, -1, new Object[] {SEA_CREATURE_CHANCE, 1, FISHING_SPEED, 5}, "",
			new Object[] {"enchanted_cod", 8}, "collection", "cod:5");
	}

	private static void rare() {
		add("wayfarers_compass", "Wayfarer's Compass", Rarity.RARE, Items.COMPASS, -1, new Object[] {SPEED, 5}, "",
			new Object[] {"enchanted_redstone", 16, "enchanted_iron", 4}, "collection", "redstone:5");
		add("gravewax_seal", "Gravewax Seal", Rarity.RARE, Items.HONEYCOMB, 0x5B4A3A, NONE, "-8% damage taken from undead.",
			new Object[] {"rot_tusk", 2, "grave_silt", 32}, "slayer", "zombie:2");
		add("silk_spool", "Silk Spool", Rarity.RARE, Items.STRING, -1, new Object[] {CRIT_CHANCE, 3}, "",
			new Object[] {"brood_silk", 48, "venom_gland", 1}, "slayer", "spider:2");
		add("marrow_flute", "Marrow Flute", Rarity.RARE, Items.BONE, -1, NONE, "+8% arrow damage.",
			new Object[] {"marrow_shard", 48, "marshal_insignia", 1}, "slayer", "skeleton:2");
		add("bog_jar", "Bog Jar", Rarity.RARE, Items.POTION, 0x4F7A3A, new Object[] {INTELLIGENCE, 14}, "",
			new Object[] {"mire_gel", 48, "bog_pearl", 1}, "slayer", "slime:2");
		add("coin_clip", "Coin Clip", Rarity.RARE, Items.GOLD_NUGGET, -1, NONE,
			"+5% coins from mob kills. Your death Credit Note takes 20% of the purse instead of 25%.",
			new Object[] {"enchanted_gold", 16}, "collection", "gold:5");
		add("rift_lodestar", "Rift Lodestar", Rarity.RARE, Items.RECOVERY_COMPASS, -1, NONE,
			"+10% incursion close rewards. Sneak for 1 s to see a faint beam toward the nearest active incursion within 500 blocks.",
			new Object[] {"rift_shard", 128}, "collection", "rift_shard:3");
	}

	private static void epic() {
		add("hunters_band", "Hunter's Band", Rarity.EPIC, Items.RABBIT_HIDE, -1, new Object[] {STRENGTH, 4, CRIT_DAMAGE, 4}, "+5% Great Hunt points.",
			NONE, null, null);
		add("grudge_fang", "Grudge Fang", Rarity.EPIC, Items.BONE, 0x8B0000, NONE,
			"+15% damage to Nemesis mobs. Any Nemesis within 48 blocks shows a red sky beam.",
			new Object[] {"nemesis_sigil", 3, "enchanted_bone", 16}, "collection", "bone:5");
		add("tidal_locket", "Tidal Locket", Rarity.EPIC, Items.NAUTILUS_SHELL, -1, new Object[] {SEA_CREATURE_CHANCE, 2, FISHING_SPEED, 10}, "",
			new Object[] {"brine_scale", 128, "abyssal_ink", 2}, "collection", "brine_scale:6");
		add("ember_locket", "Ember Locket", Rarity.EPIC, Items.FIRE_CHARGE, -1, NONE, "Immune to fire ticks. Lava and fire damage -30%.",
			new Object[] {"magma_scale", 128, "molten_fin", 1}, "collection", "magma_scale:4");
		add("phase_prism", "Phase Prism", Rarity.EPIC, Items.AMETHYST_SHARD, 0x9C6BFF, new Object[] {INTELLIGENCE, 15, ABILITY_DAMAGE, 1}, "",
			new Object[] {"phase_lens", 4, "null_dust", 64}, "slayer", "enderman:2");
		add("gilded_signet", "Gilded Signet", Rarity.EPIC, Items.GOLD_INGOT, -1, new Object[] {FEROCITY, 4, STRENGTH, 3}, "",
			new Object[] {"warlord_seal", 3, "gilt_scrap", 64}, "slayer", "piglin:2");
	}

	private static void legendary() {
		add("colossus_pebble", "Colossus Pebble", Rarity.LEGENDARY, Items.COBBLESTONE, -1, new Object[] {DEFENSE, 16, HEALTH, 10},
			"A hit over 30% of your max HP is reduced by 10% (30 s cooldown).",
			new Object[] {"colossus_heartrock", 3, "enchanted_cobblestone", 64}, "collection", "obsidian:5");
		add("galecrest_plume", "Galecrest Plume", Rarity.LEGENDARY, Items.FEATHER, 0xCFF3FF, new Object[] {SPEED, 8, CRIT_DAMAGE, 5}, "",
			new Object[] {"gale_eye", 3, "minecraft:feather", 64}, "collection", "string:5");
		add("wyrmscale_amulet", "Wyrmscale Amulet", Rarity.LEGENDARY, Items.MAGMA_CREAM, -1, new Object[] {STRENGTH, 10, CRIT_DAMAGE, 8},
			"Hits have a 5% chance to ignite the target for 3 s (5% of the hit per 0.5 s).",
			new Object[] {"wyrm_cinder_heart", 2, "magma_scale", 64}, "collection", "blaze_rod:6");
		add("almanac_of_seasons", "Almanac of Seasons", Rarity.LEGENDARY, Items.BOOK, -1, NONE,
			"+15 of the current season's favoured fortune stat and +5% XP in that season's activity.",
			NONE, null, null);
	}

	private static void mythic() {
		add("echoing_bell", "Echoing Bell", Rarity.MYTHIC, Items.BELL, -1, new Object[] {HEALTH, 20, DEFENSE, 12, STRENGTH, 6},
			"When hurt, a sonic ping makes invisible mobs within 16 blocks glow for 5 s (20 s cooldown).",
			new Object[] {"sculk_tendon", 6, "deepsworn_core", 1}, "slayer", "warden:2");
		add("null_astrolabe", "Null Astrolabe", Rarity.MYTHIC, Items.CLOCK, 0x4A1A7A, new Object[] {INTELLIGENCE, 30, ABILITY_DAMAGE, 3}, "",
			new Object[] {"null_core", 4, "phase_lens", 8}, "slayer", "enderman:4");
		add("tithe_crown", "Tithe Crown", Rarity.MYTHIC, Items.GOLD_NUGGET, 0xF2B705, new Object[] {FEROCITY, 6, STRENGTH, 8, MAGIC_FIND, 1}, "",
			new Object[] {"gilded_core", 4, "warlord_seal", 8}, "slayer", "piglin:4");
	}

	private static void sovereign() {
		add("sovereign_seal", "Sovereign Seal", Rarity.SOVEREIGN, Items.SUNFLOWER, -1, new Object[] {STRENGTH, 20, CRIT_DAMAGE, 15, CRIT_CHANCE, 5},
			"Your crits on bosses fill a gold ring. Every 20th boss crit deals +100%.",
			new Object[] {"runic_keystone", 1, "warlord_heartstone", 2, "refined_gold", 2}, "slayer", "piglin:6", Station.ALTAR);
		add("abyssal_heart", "Abyssal Heart", Rarity.SOVEREIGN, Items.HEART_OF_THE_SEA, 0x12082A, new Object[] {HEALTH, 40, DEFENSE, 25},
			"A lethal hit instead wraps you in a 2 s black-water bubble and heals 25% max HP (60 s cooldown).",
			new Object[] {"runic_keystone", 1, "deepsworn_heartstone", 1, "abyssal_ink", 64}, "slayer", "warden:4", Station.ALTAR);
	}

	private static void add(String id, String name, Rarity rarity, Item look, int tint, Object[] stats, String effect, Object[] cost,
		String gateType, String gate) {
		add(id, name, rarity, look, tint, stats, effect, cost, gateType, gate, null);
	}

	private static void add(String id, String name, Rarity rarity, Item look, int tint, Object[] stats, String effect, Object[] cost,
		String gateType, String gate, Station station) {
		ALL.add(new Relic(id, name, rarity, look, tint, stats, effect, cost, station, gateType, gate));
	}
}
