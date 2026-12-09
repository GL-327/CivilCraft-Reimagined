package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FEROCITY;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.HEALTH_REGEN;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * More containment gear for the seven specimens: a weapon and a relic for each, made from that family's drop materials and gated on
 * its slayer level. The kit for CRD-001 is the lightest and the kit for CRD-006 the heaviest. It is built to recontain the specimen,
 * which the copy rebuilds, so every contract needs it again.
 */
final class ContainmentGear {
	private ContainmentGear() {
	}

	static void register() {
		zombie();
		slime();
		spider();
		skeleton();
		enderman();
		piglin();
		warden();
	}

	private static void zombie() {
		weapon("plot_hammer", "Plot Hammer", ItemKind.AXE, Rarity.UNCOMMON, Items.STONE_AXE, 1, 8_000,
			"&7It fills in the hole the specimen climbed out of. The hole is always there again.",
			new Object[] {DAMAGE, 75, STRENGTH, 30, CRIT_DAMAGE, 10},
			new Object[] {"grave_silt", 48, "rot_tusk", 2, "enchanted_rotten_flesh", 4}, "zombie:1").attackSpeed(0.9);
		relic("plot_marker", "Plot Marker", Rarity.UNCOMMON, Items.IRON_NUGGET, 1, 3_000,
			"&7The number on it is the same number as last time.",
			new Object[] {HEALTH_REGEN, 2, DEFENSE, 3},
			new Object[] {"grave_silt", 32, "rot_tusk", 1}, "zombie:1");
		ItemTags.file("CRD-001 | Recontainment kit", "plot_hammer", "plot_marker");
	}

	private static void slime() {
		weapon("sump_gaff", "Sump Gaff", ItemKind.SWORD, Rarity.UNCOMMON, Items.STONE_SWORD, 1, 8_000,
			"&7For holding it down until it is a puddle. It is a puddle for a while.",
			new Object[] {DAMAGE, 70, STRENGTH, 25, CRIT_CHANCE, 6, CRIT_DAMAGE, 10},
			new Object[] {"mire_gel", 48, "bog_pearl", 2, "enchanted_slime_ball", 4}, "slime:1");
		relic("specimen_jar", "Specimen Jar", Rarity.UNCOMMON, Items.HONEY_BOTTLE, 1, 3_000,
			"&7The label is in a neat hand. The contents do not match it.",
			new Object[] {HEALTH, 4, INTELLIGENCE, 8},
			new Object[] {"mire_gel", 32, "bog_pearl", 1}, "slime:1");
		ItemTags.file("CRD-004 | Recontainment kit", "sump_gaff", "specimen_jar");
	}

	private static void spider() {
		weapon("drawthread_bow", "Drawthread Bow", ItemKind.BOW, Rarity.RARE, Items.BOW, 2, 45_000,
			"&7The thread runs out and finds the same web every time.",
			new Object[] {DAMAGE, 135, STRENGTH, 55, CRIT_CHANCE, 8, CRIT_DAMAGE, 20},
			new Object[] {"brood_silk", 64, "venom_gland", 3, "enchanted_string", 6}, "spider:2");
		relic("cocoon_pin", "Cocoon Pin", Rarity.RARE, Items.FERMENTED_SPIDER_EYE, 2, 15_000,
			"&7Holds a cocoon shut. Something inside is still working.",
			new Object[] {SPEED, 3, CRIT_DAMAGE, 5},
			new Object[] {"brood_silk", 48, "venom_gland", 2}, "spider:2");
		ItemTags.file("CRD-002 | Recontainment kit", "drawthread_bow", "cocoon_pin");
	}

	private static void skeleton() {
		weapon("rib_shiv", "Rib Shiv", ItemKind.DAGGER, Rarity.RARE, Items.IRON_SWORD, 2, 45_000,
			"&7Taken from a ribcage that had a count. It was one short.",
			new Object[] {DAMAGE, 110, STRENGTH, 50, CRIT_CHANCE, 8, CRIT_DAMAGE, 22},
			new Object[] {"marrow_shard", 64, "marshal_insignia", 3, "enchanted_bone", 6}, "skeleton:2");
		relic("muster_roll", "Muster Roll", Rarity.RARE, Items.PAPER, 2, 15_000,
			"&7Every name on it answers when read. Nobody remembers the signing.",
			new Object[] {STRENGTH, 3, DEFENSE, 3},
			new Object[] {"marrow_shard", 48, "marshal_insignia", 2}, "skeleton:2");
		ItemTags.file("CRD-003 | Recontainment kit", "rib_shiv", "muster_roll");
	}

	private static void enderman() {
		weapon("anchor_staff", "Anchor Staff", ItemKind.STAFF, Rarity.EPIC, Items.BLAZE_ROD, 3, 300_000,
			"&7It fixes one point in the room so the specimen cannot step out of it.",
			new Object[] {DAMAGE, 90, INTELLIGENCE, 230},
			new Object[] {"null_dust", 80, "phase_lens", 5, "enchanted_ender_pearl", 12}, "enderman:3");
		relic("fixing_lens", "Fixing Lens", Rarity.EPIC, Items.SPYGLASS, 3, 90_000,
			"&7Look through it and the specimen stays where it is looking.",
			new Object[] {INTELLIGENCE, 18, CRIT_DAMAGE, 6},
			new Object[] {"null_dust", 48, "phase_lens", 4}, "enderman:3");
		ItemTags.file("CRD-005 | Recontainment kit", "anchor_staff", "fixing_lens");
	}

	private static void piglin() {
		weapon("collectors_sabre", "Collector's Sabre", ItemKind.SWORD, Rarity.EPIC, Items.GOLDEN_SWORD, 3, 300_000,
			"&7A notice of debt with an edge on it.",
			new Object[] {DAMAGE, 250, STRENGTH, 105, CRIT_DAMAGE, 30, FEROCITY, 6},
			new Object[] {"gilt_scrap", 80, "warlord_seal", 5, "enchanted_gold", 16}, "piglin:3");
		relic("tithe_ledger", "Tithe Ledger", Rarity.EPIC, Items.BOOK, 3, 90_000,
			"&7The entries run to the bottom of the page and begin again.",
			new Object[] {STRENGTH, 4, FEROCITY, 2},
			new Object[] {"gilt_scrap", 48, "warlord_seal", 4}, "piglin:3");
		ItemTags.file("CRD-007 | Recontainment kit", "collectors_sabre", "tithe_ledger");
	}

	private static void warden() {
		weapon("hush_maul", "Hush Maul", ItemKind.AXE, Rarity.LEGENDARY, Items.NETHERITE_AXE, 4, 1_800_000,
			"&7It makes no sound on the swing and none on the hit.",
			new Object[] {DAMAGE, 420, STRENGTH, 175, CRIT_DAMAGE, 45},
			new Object[] {"deep_residue", 96, "sculk_tendon", 8, "enchanted_obsidian", 8, "refined_diamond", 1}, "warden:4").attackSpeed(0.8);
		relic("tuning_fork", "Tuning Fork", Rarity.LEGENDARY, Items.ECHO_SHARD, 4, 600_000,
			"&7Strike it and the dark goes quiet for a moment.",
			new Object[] {HEALTH, 20, DEFENSE, 10},
			new Object[] {"deep_residue", 64, "sculk_tendon", 6, "refined_diamond", 1}, "warden:4");
		ItemTags.file("CRD-006 | Recontainment kit", "hush_maul", "tuning_fork");
	}

	/** A weapon or tool for one specimen. The gate is the slayer level in that family. */
	private static CustomItem weapon(String id, String name, ItemKind kind, Rarity rarity, Item base, int tier, long sell, String lore,
		Object[] stats, Object[] cost, String gate) {
		CustomItem item = CustomItem.of(id, name, kind, rarity)
			.look(Look.of(base).model(id))
			.stats(stats)
			.lore(lore)
			.tier(tier).source(Source.CRAFTED).sell(sell).register();
		Costs.of(Recipe.shapeless(id, 1), cost).gate("slayer", gate).register();
		return item;
	}

	/** A relic is any item of that kind: the relic bag counts its stats. */
	private static void relic(String id, String name, Rarity rarity, Item base, int tier, long sell, String lore, Object[] stats, Object[] cost, String gate) {
		CustomItem.of(id, name, ItemKind.RELIC, rarity)
			.look(Look.of(base).model(id))
			.stats(stats)
			.lore(lore)
			.stack(1)
			.tier(tier).source(Source.CRAFTED).sell(sell).register();
		Costs.of(Recipe.shapeless(id, 1), cost).gate("slayer", gate).register();
	}
}
