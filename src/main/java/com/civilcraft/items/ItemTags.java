package com.civilcraft.items;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/** The dark gray System line at the bottom of every tooltip. The group of an item decides it; the item rows stay untouched. */
public final class ItemTags {
	/** Items that fit no group and so carry no line. */
	static final Set<String> UNTAGGED = Set.of();

	private static final Set<String> NO_RECORD_IDS = Set.of("hermes_shoes", "cinderscale", "stormwing", "sovereign_edge", "abyssal_longbow",
		"overclock_coil", "wyrmsoul_prism", "crownwire_filament", "drowned_lodestone", "runic_keystone");
	private static final String NO_RECORD = "&8[MFLUX: No matching record]";
	private static final Map<String, String> FIXED = new HashMap<>();
	private static final Map<String, Integer> SLAYER_DROPS = new HashMap<>();
	private static final Map<String, Integer> SLAYER_GEAR = new HashMap<>();

	static {
		slayer(1, List.of("grave_silt", "rot_tusk", "grave_core", "tyrant_heartstone"), List.of("gravecaller", "grave_cleaver"));
		slayer(2, List.of("brood_silk", "venom_gland", "brood_core", "weaver_heartstone"), List.of("broodsilk", "brood_fang"));
		slayer(3, List.of("marrow_shard", "marshal_insignia", "ossein_core", "marshal_heartstone"), List.of("ossuary", "marshal_longbow"));
		slayer(4, List.of("mire_gel", "bog_pearl", "mire_core", "mire_heartstone"), List.of("bogmantle", "mire_scepter"));
		slayer(5, List.of("null_dust", "phase_lens", "null_core", "riftwalker_heartstone"), List.of("nullweave", "rift_katana"));
		slayer(6, List.of("deep_residue", "sculk_tendon", "deepsworn_core", "deepsworn_heartstone"), List.of("echoplate", "deepsworn_glaive"));
		slayer(7, List.of("gilt_scrap", "warlord_seal", "gilded_core", "warlord_heartstone"), List.of("warplate", "warlord_halberd"));

		fixed("Contractor issue | Standard kit", "wildstalker", "ironbark", "feral_blade", "ashwood_bow");
		fixed("Contractor issue | Extraction detail", "tempered_pickaxe", "seismic_pickaxe", "prospector", "deepdelver");
		fixed("Contractor issue | Agriculture detail", "furrow_hoe", "bountiful_hoe", "garden_heart_overalls", "tiller", "harvestwarden");
		fixed("Contractor issue | Forestry detail", "splitting_axe", "timberfall_axe", "canopy");
		fixed("Contractor issue | Fisheries detail", "riverglass_rod", "tidecaller_rod", "emberline_rod", "magmaweave_rod", "angler", "tideborn");
		fixed("Powered field armour | Division 13 issue", "division_plate");
		fixed("Powered field armour | DRIUS fitted", "drius_helm");
		fixed("Salvage | Division 13 issue", "division_scrap");
		fixed("Field intelligence core | DRIUS", "drius_core", "drius_core_fragment");
		fixed("Site material | Grade I", "feral_essence", "feral_heart",
			"tainted_marrow", "chitin_plate", "spectral_dust", "ember_cinder", "void_sinew",
			"frost_shard", "blast_core", "raider_steel", "abyssal_scale", "withered_heart",
			"storm_core", "apex_fang", "primal_ichor", "feral_crystal");
		fixed("Field-forged kit | Wild salvage",
			"grappling_hook", "stride_boots", "riftstep_blade", "skyglider_cloak", "hookshot_launcher",
			"marrow_spear", "chitin_fang_dagger", "cinder_halberd", "frostbite_bow", "blast_hammer",
			"stormcaller_staff", "abyssal_trident_spear", "withered_greatsword",
			"chitin_brawler", "spectral_arcanist", "raider_bulwark");
		fixed("Outstation equipment | Automated unit",
			"field_waystone",
			"mining_minion", "farming_minion", "foraging_minion", "fishing_minion", "combat_minion",
			"mob_spawner_zombie", "mob_spawner_skeleton", "mob_spawner_spider", "mob_spawner_creeper",
			"mob_spawner_enderman", "mob_spawner_blaze", "mob_spawner_slime", "mob_spawner_piglin");
		fixed("Anomalous biological sample | Aquatic", "brine_scale", "abyssal_ink");
		fixed("Anomalous biological sample | Thermal", "magma_scale", "molten_fin");
		fixed("Anomalous residue | Unclassified, large", "colossus_heartrock", "gale_eye", "wyrm_cinder_heart", "colossus", "galeshear_bow", "gale_staff", "cinderwake_greatsword");
		// What a nemesis carries is something it took from a contractor.
		fixed("Contractor property | Recovered from subject", "nemesis_sigil");
		fixed("Tunnel residue | Depth unknown", "rift_shard", "rime_crystal", "thorn_bloom", "sandglass_grain", "wrack_pearl", "scorch_glass", "gloom_spore", "riftbinder_staff");
		// Ordinary things that came through wrong. The records do not say so. They only say the item failed inspection.
		fixed("Non-conforming item | Hold for collection", com.civilcraft.items.content.Curios.IDS.toArray(String[]::new));
		fixed("Outstation produce | Receiving", "trade_goods");
		fixed("Pay docket | Payable to bearer", "credit_note");
		fixed("Unlinked locker | Open to finder", "dropped_backpack");
		fixed("Field Survey chit", "hunt_token");
		fixed("Outstation marker | Registered", "settlement_cornerstone");
		fixed("Applied Research | Procedure sheet", "enchant_book");
		fixed("Mk.I prototype | Research Division", "hpebm_mk1");
		fixed("Mk.II prototype | Research Division", "hpebm_mk2");
		fixed("Mk.III prototype | Research Division", "hpebm_mk3");
		fixed("Mk.IV prototype | Research Division", "hpebm_mk4");
		fixed("Mk.V prototype | Research Division", "hpebm_mk5");
		fixed("Mk.VI beyond-class weapon | Containment VOID", "ultra_overclocked_hpebm");
		fixed("Judicial enforcement weapon | Contractor-grade", "the_gavel");
		fixed("Contractor-issued armament | CRD-experimental", "daniels_pickaxe", "harveys_stick");
		fixed("PHS-011 | Partial-displacement headgear", "ender_phase_helmet");
		fixed("VNM-003 | Cultivated arachnid toxin, live sample", "venomous_dagger");
		fixed("CRD-005 | Void-phase containment circlet", "voidwalkers_crown");
	}

	private ItemTags() {
	}

	private static void slayer(int family, List<String> drops, List<String> gear) {
		drops.forEach(id -> SLAYER_DROPS.put(id, family));
		gear.forEach(id -> SLAYER_GEAR.put(id, family));
	}

	/**
	 * Files items under one record line: {@code file("Improvised kit | Made on site", "leafwrap", "bone_club")}. A name is an item id or
	 * a set id, which covers every piece of the set. A batch of content calls this from its own {@code register()}.
	 */
	public static void file(String text, String... ids) {
		fixed(text, ids);
	}

	/** Armor pieces are listed by set id, so a name here matches the item itself or any item of that set. */
	private static void fixed(String text, String... ids) {
		for (String id : ids) {
			FIXED.put(id, "&8[MFLUX: " + text + "]");
		}
	}

	/** The tag for a stack of this item, or null when it has none. {@code upgraded} picks the T2 form of slayer gear. */
	public static @Nullable String line(CustomItem item, boolean upgraded) {
		String id = item.id();
		Integer drop = SLAYER_DROPS.get(id);
		if (drop != null) {
			return "&8[MFLUX: Specimen residue | " + crd(drop) + "]";
		}
		Integer gear = SLAYER_GEAR.get(item.set() != null ? item.set() : id);
		if (gear != null) {
			return upgraded ? "&8[MFLUX: Upgraded containment gear | " + crd(gear) + "-T2]" : "&8[MFLUX: Field-tested containment gear | " + crd(gear) + "]";
		}
		String fixed = FIXED.get(id);
		if (fixed == null && item.set() != null) {
			fixed = FIXED.get(item.set());
		}
		if (fixed != null) {
			return fixed;
		}
		if (id.startsWith("enchanted_")) {
			return "&8[MFLUX: Processed site material | Grade II]";
		}
		if (id.startsWith("refined_")) {
			return "&8[MFLUX: Processed site material | Grade III]";
		}
		if (item.kind() == ItemKind.RELIC) {
			return "&8[MFLUX: Evidence item | Do not remove from locker]";
		}
		if (item.kind() == ItemKind.PET) {
			return "&8[MFLUX: Anomalous organism | Harmless, unassigned]";
		}
		if (UNTAGGED.contains(id)) {
			return null;
		}
		return NO_RECORD_IDS.contains(id) || item.set() != null && NO_RECORD_IDS.contains(item.set()) ? NO_RECORD : null;
	}

	private static String crd(int family) {
		return "CRD-00" + family;
	}
}
