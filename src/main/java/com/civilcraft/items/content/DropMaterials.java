package com.civilcraft.items.content;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Source;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;

/**
 * Materials that come from world systems: wild mobs, slayer families, bosses, incursions, sea and lava creatures,
 * event tokens and Underground Auction lots. These are items only; the systems that drop them are built elsewhere.
 * Block-item looks are untinted because a tint needs a flat base item.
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
		drop("feral_essence", "Feral Essence", Rarity.COMMON, Source.MOB_DROP, 20, Look.of(Items.GLOW_INK_SAC).tint(0xE0533A));
		drop("feral_heart", "Feral Heart", Rarity.RARE, Source.MOB_DROP, 2_000, Look.of(Items.FERMENTED_SPIDER_EYE).tint(0xB0122A).glint());
	}

	private static void slayer() {
		drop("grave_silt", "Grave Silt", Rarity.UNCOMMON, Source.SLAYER, 150, Look.of(Items.GUNPOWDER).tint(0x5B4A3A));
		drop("rot_tusk", "Rot Tusk", Rarity.RARE, Source.SLAYER, 2_000, Look.of(Items.BONE).tint(0x9E9A5C));
		drop("grave_core", "Grave Core", Rarity.EPIC, Source.SLAYER, 15_000, Look.of(Items.HEART_OF_THE_SEA).tint(0x6F8F3A).glint());
		drop("tyrant_heartstone", "Tyrant Heartstone", Rarity.LEGENDARY, Source.SLAYER, 100_000, Look.of(Items.HEAVY_CORE).glint());

		drop("brood_silk", "Brood Silk", Rarity.UNCOMMON, Source.SLAYER, 150, Look.of(Items.STRING),
			"&7Spun by spiders that grew too large for their webs.");
		drop("venom_gland", "Venom Gland", Rarity.RARE, Source.SLAYER, 2_000, Look.of(Items.FERMENTED_SPIDER_EYE).tint(0x6BE03A));
		drop("brood_core", "Brood Core", Rarity.EPIC, Source.SLAYER, 15_000, Look.of(Items.HEART_OF_THE_SEA).tint(0x7A2E8F).glint());
		drop("weaver_heartstone", "Weaver Heartstone", Rarity.LEGENDARY, Source.SLAYER, 100_000, Look.of(Items.HEAVY_CORE).glint());

		drop("marrow_shard", "Marrow Shard", Rarity.UNCOMMON, Source.SLAYER, 150, Look.of(Items.BONE_MEAL).tint(0xEDE6CF));
		drop("marshal_insignia", "Marshal's Insignia", Rarity.RARE, Source.SLAYER, 2_000, Look.of(Items.FLOWER_BANNER_PATTERN).tint(0xC9B98E));
		drop("ossein_core", "Ossein Core", Rarity.EPIC, Source.SLAYER, 15_000, Look.of(Items.HEART_OF_THE_SEA).tint(0xE8E2D0).glint());
		drop("marshal_heartstone", "Marshal Heartstone", Rarity.LEGENDARY, Source.SLAYER, 100_000, Look.of(Items.HEAVY_CORE).glint());

		drop("mire_gel", "Mire Gel", Rarity.UNCOMMON, Source.SLAYER, 150, Look.of(Items.SLIME_BALL).tint(0x4F7A3A));
		drop("bog_pearl", "Bog Pearl", Rarity.RARE, Source.SLAYER, 2_000, Look.of(Items.ENDER_PEARL).tint(0x6E9A2F));
		drop("mire_core", "Mire Core", Rarity.EPIC, Source.SLAYER, 15_000, Look.of(Items.HEART_OF_THE_SEA).tint(0x3FA34D).glint());
		drop("mire_heartstone", "Mire Heartstone", Rarity.LEGENDARY, Source.SLAYER, 100_000, Look.of(Items.HEAVY_CORE).glint());

		drop("null_dust", "Null Dust", Rarity.UNCOMMON, Source.SLAYER, 300, Look.of(Items.GLOWSTONE_DUST).tint(0x3B1F5E));
		drop("phase_lens", "Phase Lens", Rarity.RARE, Source.SLAYER, 5_000, Look.of(Items.ENDER_EYE).tint(0x9C6BFF));
		drop("null_core", "Null Core", Rarity.EPIC, Source.SLAYER, 40_000, Look.of(Items.HEART_OF_THE_SEA).tint(0x4A1A7A).glint());
		drop("riftwalker_heartstone", "Riftwalker Heartstone", Rarity.LEGENDARY, Source.SLAYER, 300_000, Look.of(Items.HEAVY_CORE).glint());

		drop("gilt_scrap", "Gilt Scrap", Rarity.UNCOMMON, Source.SLAYER, 400, Look.of(Items.GOLD_NUGGET).tint(0xC79A2B));
		drop("warlord_seal", "Warlord's Seal", Rarity.RARE, Source.SLAYER, 6_000, Look.of(Items.SUNFLOWER));
		drop("gilded_core", "Gilded Core", Rarity.EPIC, Source.SLAYER, 50_000, Look.of(Items.HEART_OF_THE_SEA).tint(0xF2B705).glint());
		drop("warlord_heartstone", "Warlord Heartstone", Rarity.LEGENDARY, Source.SLAYER, 400_000, Look.of(Items.HEAVY_CORE).glint());

		drop("deep_residue", "Deep Residue", Rarity.UNCOMMON, Source.SLAYER, 800, Look.of(Items.ECHO_SHARD).tint(0x0E3B43));
		drop("sculk_tendon", "Sculk Tendon", Rarity.RARE, Source.SLAYER, 15_000, Look.of(Items.SCULK_VEIN));
		drop("deepsworn_core", "Deepsworn Core", Rarity.EPIC, Source.SLAYER, 150_000, Look.of(Items.HEART_OF_THE_SEA).tint(0x0A6E7A).glint());
		drop("deepsworn_heartstone", "Deepsworn Heartstone", Rarity.MYTHIC, Source.SLAYER, 1_500_000, Look.of(Items.HEAVY_CORE).glint());
	}

	private static void trophies() {
		drop("colossus_heartrock", "Colossus Heartrock", Rarity.LEGENDARY, Source.BOSS, 20_000, Look.of(Items.LODESTONE).glint());
		drop("gale_eye", "Eye of the Gale", Rarity.LEGENDARY, Source.BOSS, 20_000, Look.of(Items.ENDER_EYE).tint(0xCFF3FF).glint());
		drop("wyrm_cinder_heart", "Wyrm Cinderheart", Rarity.LEGENDARY, Source.BOSS, 60_000, Look.of(Items.MAGMA_CREAM).tint(0xFF5A1F).glint());
	}

	private static void incursion() {
		drop("rift_shard", "Rift Shard", Rarity.UNCOMMON, Source.EVENT, 60, Look.of(Items.AMETHYST_SHARD).tint(0xC86BFF));
		drop("rime_crystal", "Rime Crystal", Rarity.RARE, Source.EVENT, 1_000, Look.of(Items.PRISMARINE_CRYSTALS).tint(0xBFEFFF).glint());
		drop("thorn_bloom", "Thorn Bloom", Rarity.RARE, Source.EVENT, 1_000, Look.of(Items.WITHER_ROSE).glint());
		drop("sandglass_grain", "Sandglass Grain", Rarity.RARE, Source.EVENT, 1_000, Look.of(Items.GLOWSTONE_DUST).tint(0xF2D27A).glint());
		drop("wrack_pearl", "Wrack Pearl", Rarity.RARE, Source.EVENT, 1_000, Look.of(Items.HEART_OF_THE_SEA).tint(0x2FB8A8).glint());
		drop("scorch_glass", "Scorch Glass", Rarity.RARE, Source.EVENT, 1_000, Look.of(Items.STAINED_GLASS_PANE.pick(DyeColor.ORANGE)).glint());
		drop("gloom_spore", "Gloom Spore", Rarity.RARE, Source.EVENT, 1_000, Look.of(Items.CRIMSON_FUNGUS).glint());
	}

	private static void creatures() {
		drop("brine_scale", "Brine Scale", Rarity.UNCOMMON, Source.FISHING, 150, Look.of(Items.PRISMARINE_SHARD).tint(0x3C8FA8));
		drop("abyssal_ink", "Abyssal Ink", Rarity.EPIC, Source.FISHING, 8_000, Look.of(Items.INK_SAC).tint(0x12082A).glint());
		drop("magma_scale", "Magma Scale", Rarity.UNCOMMON, Source.FISHING, 300, Look.of(Items.MAGMA_CREAM).tint(0xD9480F));
		drop("molten_fin", "Molten Fin", Rarity.EPIC, Source.FISHING, 12_000, Look.of(Items.BLAZE_POWDER).tint(0xFF8F00).glint());
	}

	private static void tokens() {
		drop("hunt_token", "Hunter's Mark", Rarity.RARE, Source.EVENT, 0, Look.of(Items.RABBIT_FOOT).tint(0xB5651D).glint());
		drop("nemesis_sigil", "Nemesis Sigil", Rarity.EPIC, Source.BOSS, 20_000, Look.of(Items.SKULL_BANNER_PATTERN).tint(0x8B0000).glint());
	}

	/** Auction lots: never sold to NPCs and not on the Bazaar, so they have no sell price, and they stack to 16. */
	private static void auction() {
		lot("overclock_coil", "Overclock Coil", Look.of(Items.LIGHTNING_ROD.weathering().unaffected()).glint());
		lot("wyrmsoul_prism", "Wyrmsoul Prism", Look.of(Items.END_CRYSTAL).tint(0xFF6A3D).glint());
		lot("crownwire_filament", "Crownwire Filament", Look.of(Items.IRON_CHAIN).glint());
		lot("drowned_lodestone", "Drowned Lodestone", Look.of(Items.LODESTONE).glint());
		lot("runic_keystone", "Runic Keystone", Look.of(Items.TRIAL_KEY).tint(0xE9D7FF).glint());
	}

	/** A sell price of 0 means no NPC buys it. */
	private static void drop(String id, String name, Rarity rarity, Source source, long sell, Look look, String... lore) {
		CustomItem.of(id, name, ItemKind.MATERIAL, rarity)
			.look(look)
			.lore(lore)
			.source(source).sell(sell).register();
	}

	private static void lot(String id, String name, Look look) {
		CustomItem.of(id, name, ItemKind.MATERIAL, Rarity.MYTHIC)
			.look(look)
			.source(Source.AUCTION).sell(0).stack(16).register();
	}
}
