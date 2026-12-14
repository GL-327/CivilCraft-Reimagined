package com.civilcraft.items.content;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Source;
import net.minecraft.world.item.Items;

/**
 * Materials that come from world systems: wild mobs, slayer families, bosses, incursions, sea and lava creatures,
 * event tokens and Underground Auction lots. These are items only; the systems that drop them are built elsewhere.
 * Every look is a flat icon from tools/flat.py; the base item is only what a client without the pack would see.
 */
final class DropMaterials {
	private DropMaterials() {
	}

	static void register() {
		wild();
		slayer();
		trophies();
		incursion();
		creatures();
		tokens();
		auction();
	}

	private static void wild() {
		drop("feral_essence", "Feral Essence", Rarity.COMMON, Source.MOB_DROP, 20, Look.of(Items.GLOW_INK_SAC));
		drop("feral_heart", "Feral Heart", Rarity.RARE, Source.MOB_DROP, 2_000, Look.of(Items.FERMENTED_SPIDER_EYE).glint());
		plainDrop("tainted_marrow", "Tainted Marrow", Rarity.COMMON, Source.MOB_DROP, 35, Look.of(Items.BONE_MEAL).model("flat/tainted_marrow"), "&7Dense marrow from wild undead.");
		plainDrop("chitin_plate", "Chitin Plate", Rarity.COMMON, Source.MOB_DROP, 40, Look.of(Items.ARMADILLO_SCUTE).model("flat/chitin_plate"), "&7Hard shell peeled from wild crawlers.");
		plainDrop("spectral_dust", "Spectral Dust", Rarity.UNCOMMON, Source.MOB_DROP, 65, Look.of(Items.PHANTOM_MEMBRANE).model("flat/spectral_dust"), "&7Pale residue left by ranged and arcane foes.");
		plainDrop("ember_cinder", "Ember Cinder", Rarity.UNCOMMON, Source.MOB_DROP, 85, Look.of(Items.BLAZE_POWDER).model("flat/ember_cinder"), "&7Hot cinder that still glows in your pack.");
		plainDrop("void_sinew", "Void Sinew", Rarity.RARE, Source.MOB_DROP, 160, Look.of(Items.CHORUS_FRUIT).model("flat/void_sinew").glint(), "&7Stretched strand from creatures that step between places.");
		plainDrop("frost_shard", "Frost Shard", Rarity.UNCOMMON, Source.MOB_DROP, 70, Look.of(Items.PRISMARINE_CRYSTALS).model("flat/frost_shard"), "&7Cold splinter taken from chill and water foes.");
		plainDrop("blast_core", "Blast Core", Rarity.UNCOMMON, Source.MOB_DROP, 90, Look.of(Items.FIRE_CHARGE).model("flat/blast_core"), "&7Volatile shell from explosive mobs.");
		plainDrop("raider_steel", "Raider Steel", Rarity.UNCOMMON, Source.MOB_DROP, 110, Look.of(Items.IRON_INGOT).model("flat/raider_steel").glint(), "&7Heavy forged plate prized by raiders and brutes.");
		plainDrop("abyssal_scale", "Abyssal Scale", Rarity.RARE, Source.MOB_DROP, 140, Look.of(Items.PRISMARINE_SHARD).model("flat/abyssal_scale").glint(), "&7Ridged scale from deep water guardians.");
		plainDrop("withered_heart", "Withered Heart", Rarity.EPIC, Source.MOB_DROP, 600, Look.of(Items.COAL).model("flat/withered_heart").glint(), "&7Darkened core dropped by strong undead and nether foes.");
		plainDrop("storm_core", "Storm Core", Rarity.RARE, Source.MOB_DROP, 220, Look.of(Items.WIND_CHARGE).model("flat/storm_core").glint(), "&7Crackling air pocket that hums on high ground.");
		plainDrop("apex_fang", "Apex Fang", Rarity.UNCOMMON, Source.MOB_DROP, 120, Look.of(Items.GHAST_TEAR).model("flat/apex_fang"), "&7Sharp tooth pulled from stronger wild hunters.");
		plainDrop("primal_ichor", "Primal Ichor", Rarity.EPIC, Source.MOB_DROP, 500, Look.of(Items.HONEYCOMB).model("flat/primal_ichor").glint(), "&7Thick gold ichor carried by high-tier creatures.");
		plainDrop("feral_crystal", "Feral Crystal", Rarity.RARE, Source.MOB_DROP, 180, Look.of(Items.AMETHYST_SHARD).model("flat/feral_crystal").glint(), "&7Feral essence grown hard inside tiered beasts.");
	}

	private static void slayer() {
		drop("grave_silt", "Grave Silt", Rarity.UNCOMMON, Source.SLAYER, 150, Look.of(Items.GUNPOWDER));
		drop("rot_tusk", "Rot Tusk", Rarity.RARE, Source.SLAYER, 2_000, Look.of(Items.BONE));
		drop("grave_core", "Grave Core", Rarity.EPIC, Source.SLAYER, 15_000, Look.of(Items.HEART_OF_THE_SEA).glint());
		drop("tyrant_heartstone", "Tyrant Heartstone", Rarity.LEGENDARY, Source.SLAYER, 100_000, Look.of(Items.HEART_OF_THE_SEA).glint());

		drop("brood_silk", "Brood Silk", Rarity.UNCOMMON, Source.SLAYER, 150, Look.of(Items.LEAD),
			"&7Spun by spiders that grew too large for their webs.");
		drop("venom_gland", "Venom Gland", Rarity.RARE, Source.SLAYER, 2_000, Look.of(Items.FERMENTED_SPIDER_EYE));
		drop("brood_core", "Brood Core", Rarity.EPIC, Source.SLAYER, 15_000, Look.of(Items.HEART_OF_THE_SEA).glint());
		drop("weaver_heartstone", "Weaver Heartstone", Rarity.LEGENDARY, Source.SLAYER, 100_000, Look.of(Items.HEART_OF_THE_SEA).glint());

		drop("marrow_shard", "Marrow Shard", Rarity.UNCOMMON, Source.SLAYER, 150, Look.of(Items.BONE_MEAL));
		drop("marshal_insignia", "Marshal's Insignia", Rarity.RARE, Source.SLAYER, 2_000, Look.of(Items.FLOWER_BANNER_PATTERN));
		drop("ossein_core", "Ossein Core", Rarity.EPIC, Source.SLAYER, 15_000, Look.of(Items.HEART_OF_THE_SEA).glint());
		drop("marshal_heartstone", "Marshal Heartstone", Rarity.LEGENDARY, Source.SLAYER, 100_000, Look.of(Items.HEART_OF_THE_SEA).glint());

		drop("mire_gel", "Mire Gel", Rarity.UNCOMMON, Source.SLAYER, 150, Look.of(Items.SLIME_BALL));
		drop("bog_pearl", "Bog Pearl", Rarity.RARE, Source.SLAYER, 2_000, Look.of(Items.ENDER_PEARL));
		drop("mire_core", "Mire Core", Rarity.EPIC, Source.SLAYER, 15_000, Look.of(Items.HEART_OF_THE_SEA).glint());
		drop("mire_heartstone", "Mire Heartstone", Rarity.LEGENDARY, Source.SLAYER, 100_000, Look.of(Items.HEART_OF_THE_SEA).glint());

		drop("null_dust", "Null Dust", Rarity.UNCOMMON, Source.SLAYER, 300, Look.of(Items.GLOWSTONE_DUST));
		drop("phase_lens", "Phase Lens", Rarity.RARE, Source.SLAYER, 5_000, Look.of(Items.ENDER_EYE));
		drop("null_core", "Null Core", Rarity.EPIC, Source.SLAYER, 40_000, Look.of(Items.HEART_OF_THE_SEA).glint());
		drop("riftwalker_heartstone", "Riftwalker Heartstone", Rarity.LEGENDARY, Source.SLAYER, 300_000, Look.of(Items.HEART_OF_THE_SEA).glint());

		drop("gilt_scrap", "Gilt Scrap", Rarity.UNCOMMON, Source.SLAYER, 400, Look.of(Items.GOLD_NUGGET));
		drop("warlord_seal", "Warlord's Seal", Rarity.RARE, Source.SLAYER, 6_000, Look.of(Items.GOLD_NUGGET));
		drop("gilded_core", "Gilded Core", Rarity.EPIC, Source.SLAYER, 50_000, Look.of(Items.HEART_OF_THE_SEA).glint());
		drop("warlord_heartstone", "Warlord Heartstone", Rarity.LEGENDARY, Source.SLAYER, 400_000, Look.of(Items.HEART_OF_THE_SEA).glint());

		drop("deep_residue", "Deep Residue", Rarity.UNCOMMON, Source.SLAYER, 800, Look.of(Items.ECHO_SHARD));
		drop("sculk_tendon", "Sculk Tendon", Rarity.RARE, Source.SLAYER, 15_000, Look.of(Items.ECHO_SHARD));
		drop("deepsworn_core", "Deepsworn Core", Rarity.EPIC, Source.SLAYER, 150_000, Look.of(Items.HEART_OF_THE_SEA).glint());
		drop("deepsworn_heartstone", "Deepsworn Heartstone", Rarity.MYTHIC, Source.SLAYER, 1_500_000, Look.of(Items.HEART_OF_THE_SEA).glint());
	}

	private static void trophies() {
		drop("colossus_heartrock", "Colossus Heartrock", Rarity.LEGENDARY, Source.BOSS, 20_000, Look.of(Items.FLINT).glint());
		drop("gale_eye", "Eye of the Gale", Rarity.LEGENDARY, Source.BOSS, 20_000, Look.of(Items.ENDER_EYE).glint());
		drop("wyrm_cinder_heart", "Wyrm Cinderheart", Rarity.LEGENDARY, Source.BOSS, 60_000, Look.of(Items.MAGMA_CREAM).glint());
	}

	private static void incursion() {
		drop("rift_shard", "Rift Shard", Rarity.UNCOMMON, Source.EVENT, 60, Look.of(Items.AMETHYST_SHARD));
		drop("rime_crystal", "Rime Crystal", Rarity.RARE, Source.EVENT, 1_000, Look.of(Items.PRISMARINE_CRYSTALS).glint());
		drop("thorn_bloom", "Thorn Bloom", Rarity.RARE, Source.EVENT, 1_000, Look.of(Items.BRICK).glint());
		drop("sandglass_grain", "Sandglass Grain", Rarity.RARE, Source.EVENT, 1_000, Look.of(Items.GLOWSTONE_DUST).glint());
		drop("wrack_pearl", "Wrack Pearl", Rarity.RARE, Source.EVENT, 1_000, Look.of(Items.HEART_OF_THE_SEA).glint());
		drop("scorch_glass", "Scorch Glass", Rarity.RARE, Source.EVENT, 1_000, Look.of(Items.BLAZE_POWDER).glint());
		drop("gloom_spore", "Gloom Spore", Rarity.RARE, Source.EVENT, 1_000, Look.of(Items.AMETHYST_SHARD).glint());
	}

	private static void creatures() {
		drop("brine_scale", "Brine Scale", Rarity.UNCOMMON, Source.FISHING, 150, Look.of(Items.PRISMARINE_SHARD));
		drop("abyssal_ink", "Abyssal Ink", Rarity.EPIC, Source.FISHING, 8_000, Look.of(Items.INK_SAC).glint());
		drop("magma_scale", "Magma Scale", Rarity.UNCOMMON, Source.FISHING, 300, Look.of(Items.MAGMA_CREAM));
		drop("molten_fin", "Molten Fin", Rarity.EPIC, Source.FISHING, 12_000, Look.of(Items.BLAZE_POWDER).glint());
	}

	private static void tokens() {
		drop("hunt_token", "Hunter's Mark", Rarity.RARE, Source.EVENT, 0, Look.of(Items.RABBIT_FOOT).glint());
		drop("nemesis_sigil", "Nemesis Sigil", Rarity.EPIC, Source.BOSS, 20_000, Look.of(Items.SKULL_BANNER_PATTERN).glint());
	}

	/** Auction lots: never sold to NPCs and not on the Bazaar, so they have no sell price, and they stack to 16. */
	private static void auction() {
		lot("overclock_coil", "Overclock Coil", Look.of(Items.COPPER_INGOT).glint());
		lot("wyrmsoul_prism", "Wyrmsoul Prism", Look.of(Items.END_CRYSTAL).glint());
		lot("crownwire_filament", "Crownwire Filament", Look.of(Items.GOLD_NUGGET).glint());
		lot("drowned_lodestone", "Drowned Lodestone", Look.of(Items.NAUTILUS_SHELL).glint());
		lot("runic_keystone", "Runic Keystone", Look.of(Items.TRIAL_KEY).glint());
	}

	/** A sell price of 0 means no NPC buys it. */
	private static void drop(String id, String name, Rarity rarity, Source source, long sell, Look look, String... lore) {
		CustomItem.of(id, name, ItemKind.MATERIAL, rarity)
			.look(look.model("flat/" + id))
			.lore(lore)
			.source(source).sell(sell).register();
	}

	/** Wild drop without a custom flat texture (uses its styled vanilla icon cleanly). */
	private static void plainDrop(String id, String name, Rarity rarity, Source source, long sell, Look look, String... lore) {
		CustomItem.of(id, name, ItemKind.MATERIAL, rarity)
			.look(look)
			.lore(lore)
			.source(source).sell(sell).register();
	}

	private static void lot(String id, String name, Look look) {
		CustomItem.of(id, name, ItemKind.MATERIAL, Rarity.MYTHIC)
			.look(look.model("flat/" + id))
			.source(Source.AUCTION).sell(0).stack(16).register();
	}
}
