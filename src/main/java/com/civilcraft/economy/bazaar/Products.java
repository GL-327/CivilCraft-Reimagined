package com.civilcraft.economy.bazaar;

import java.util.ArrayList;
import java.util.List;

/** The Bazaar's price table: base price (the market makers' reference) and expected daily volume per product. */
public final class Products {
	public enum Category {
		MINING("Mining"), FARMING("Farming"), FORAGING("Foraging"), FISHING("Fishing"), MOB("Mob drops"),
		REFINED("Refined"), BOSS("Bosses"), SLAYER("Bounty"), RIFT("Tunnels"), COPIES("Copy ores");

		public final String label;

		Category(String label) {
			this.label = label;
		}
	}

	public record Product(String id, long base, double dailyVolume, Category category) {
	}

	private static final List<Product> ALL = new ArrayList<>();

	static {
		add(Category.MINING, "enchanted_cobblestone", 400, 200, "enchanted_coal", 1_200, 120, "enchanted_iron", 2_000, 150,
			"enchanted_gold", 2_400, 80, "enchanted_diamond", 6_400, 60, "enchanted_redstone", 800, 150, "enchanted_obsidian", 2_400, 60);
		add(Category.FARMING, "enchanted_wheat", 1_200, 150, "enchanted_carrot", 800, 120, "enchanted_pumpkin", 2_000, 80,
			"enchanted_sugar_cane", 1_000, 100);
		add(Category.FORAGING, "enchanted_oak", 1_600, 100, "enchanted_spruce", 1_600, 80);
		add(Category.FISHING, "enchanted_cod", 2_400, 60, "enchanted_salmon", 3_600, 40, "brine_scale", 400, 400,
			"abyssal_ink", 30_000, 4, "magma_scale", 900, 250, "molten_fin", 45_000, 3, "nemesis_sigil", 75_000, 2);
		add(Category.MOB, "enchanted_rotten_flesh", 800, 100, "enchanted_bone", 1_200, 100, "enchanted_string", 1_200, 100,
			"enchanted_slime_ball", 3_000, 40, "enchanted_ender_pearl", 5_000, 40, "feral_essence", 30, 1_500, "feral_heart", 6_000, 10);
		add(Category.REFINED, "refined_iron", 320_000, 1, "refined_gold", 384_000, 1, "refined_diamond", 1_024_000, 0.5,
			"refined_redstone", 128_000, 2, "refined_ender_pearl", 800_000, 0.5);
		add(Category.BOSS, "colossus_heartrock", 90_000, 8, "gale_eye", 90_000, 8, "wyrm_cinder_heart", 300_000, 5);
		add(Category.SLAYER, "grave_silt", 400, 300, "rot_tusk", 8_000, 15, "grave_core", 60_000, 3, "tyrant_heartstone", 400_000, 0.5,
			"brood_silk", 400, 250, "venom_gland", 8_000, 12, "brood_core", 60_000, 3, "weaver_heartstone", 400_000, 0.5,
			"marrow_shard", 400, 250, "marshal_insignia", 8_000, 12, "ossein_core", 60_000, 3, "marshal_heartstone", 400_000, 0.5,
			"mire_gel", 400, 200, "bog_pearl", 8_000, 10, "mire_core", 60_000, 2, "mire_heartstone", 400_000, 0.5,
			"null_dust", 800, 150, "phase_lens", 20_000, 8, "null_core", 150_000, 2, "riftwalker_heartstone", 1_200_000, 0.3,
			"gilt_scrap", 1_000, 120, "warlord_seal", 25_000, 6, "gilded_core", 200_000, 1.5, "warlord_heartstone", 1_600_000, 0.3,
			"deep_residue", 2_500, 60, "sculk_tendon", 60_000, 3, "deepsworn_core", 600_000, 0.8, "deepsworn_heartstone", 6_000_000, 0.1);
		add(Category.RIFT, "rift_shard", 200, 1_500, "rime_crystal", 4_000, 15, "thorn_bloom", 4_000, 15, "sandglass_grain", 4_000, 15,
			"wrack_pearl", 4_000, 15, "scorch_glass", 4_000, 15, "gloom_spore", 4_000, 15);
	}

	private Products() {
	}

	/** Lists an ore of one of the copies, which only its own copy holds. Listing it again changes its price. */
	public static void ore(String id, long base, double dailyVolume) {
		ALL.removeIf(product -> product.id().equals(id));
		ALL.add(new Product(id, base, dailyVolume, Category.COPIES));
	}

	/** Rows of id, base price, daily volume. */
	private static void add(Category category, Object... rows) {
		for (int i = 0; i < rows.length; i += 3) {
			ALL.add(new Product((String) rows[i], ((Number) rows[i + 1]).longValue(), ((Number) rows[i + 2]).doubleValue(), category));
		}
	}

	public static List<Product> all() {
		return ALL;
	}

	public static Product get(String id) {
		for (Product product : ALL) {
			if (product.id().equals(id)) {
				return product;
			}
		}
		throw new IllegalArgumentException("Unknown product " + id);
	}
}
