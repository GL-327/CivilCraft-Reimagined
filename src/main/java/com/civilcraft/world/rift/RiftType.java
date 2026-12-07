package com.civilcraft.world.rift;

import com.civilcraft.slayer.MoveSpec;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * The six rift types: where they open, what their waves are made of, who guards them and what they drop. Mob ids
 * name the {@code RiftMobs} types; the percentages are the catalog's wave mix. Guardian move cooldowns are not in the
 * catalog and were chosen to keep each fight busy without stacking moves.
 */
public enum RiftType {
	RIMEFROST("rimefrost", "Rimefrost", 0x8FD8FF, "rime_crystal", "The Hoarfrost Matron",
		Set.of("snowy_plains", "ice_spikes", "snowy_taiga", "snowy_beach", "frozen_river", "frozen_ocean", "deep_frozen_ocean",
			"grove", "snowy_slopes", "frozen_peaks", "jagged_peaks", "stony_peaks"),
		List.of(new Share("rift_stray", 40), new Share("rift_rimebound", 40), new Share("rift_polar_bear", 20)),
		List.of(new MoveSpec("Glacier Spikes", 20, 40, 10), new MoveSpec("Frost Nova", 24, 35, 12), new MoveSpec("Whiteout", 30, 30, 18))),
	THORNWILD("thornwild", "Thornwild", 0x6BD66B, "thorn_bloom", "The Briar Stag",
		Set.of("forest", "birch_forest", "old_growth_birch_forest", "flower_forest", "jungle", "sparse_jungle", "bamboo_jungle", "taiga",
			"old_growth_pine_taiga", "old_growth_spruce_taiga", "plains", "sunflower_plains", "meadow", "cherry_grove",
			"windswept_forest", "windswept_hills", "windswept_gravelly_hills"),
		List.of(new Share("rift_leafbound", 40), new Share("rift_thorn_spider", 30), new Share("rift_wild_wolf", 30)),
		List.of(new MoveSpec("Thorn Charge", 24, 45, 11), new MoveSpec("Root Snare", 20, 20, 12), new MoveSpec("Bramble Wall", 20, 25, 16))),
	SANDGLASS("sandglass", "Sandglass", 0xF2D27A, "sandglass_grain", "The Hourkeeper",
		Set.of("desert", "badlands", "eroded_badlands", "wooded_badlands"),
		List.of(new Share("rift_sand_husk", 50), new Share("rift_dune_archer", 30), new Share("rift_sand_vex", 20)),
		List.of(new MoveSpec("Sandstorm", 24, 8, 12), new MoveSpec("Time Slip", 30, 15, 16), new MoveSpec("Quicksand", 20, 20, 15))),
	TIDEWRACK("tidewrack", "Tidewrack", 0x2FB8A8, "wrack_pearl", "The Brinehulk",
		Set.of("ocean", "deep_ocean", "cold_ocean", "deep_cold_ocean", "lukewarm_ocean", "deep_lukewarm_ocean", "warm_ocean", "beach",
			"river", "mushroom_fields", "stony_shore"),
		List.of(new Share("rift_trident_drowned", 50), new Share("rift_tide_guardian", 30), new Share("rift_wrack_crab", 20)),
		List.of(new MoveSpec("Tidal Surge", 24, 40, 12), new MoveSpec("Undertow", 30, 25, 14), new MoveSpec("Coral Spikes", 16, 30, 13))),
	SCORCHLAND("scorchland", "Scorchland", 0xFF7A33, "scorch_glass", "The Cinder Matriarch",
		Set.of("savanna", "savanna_plateau", "windswept_savanna"),
		List.of(new Share("rift_blaze", 35), new Share("rift_magma_cube", 35), new Share("rift_burning_husk", 30)),
		List.of(new MoveSpec("Flame Pillars", 20, 35, 11), new MoveSpec("Ember Rain", 20, 25, 16), new MoveSpec("Heat Shield", 30, 8, 20))),
	GLOOMFEN("gloomfen", "Gloomfen", 0x6F9B3A, "gloom_spore", "The Mirelight Crone",
		Set.of("swamp", "mangrove_swamp", "dark_forest", "pale_garden"),
		List.of(new Share("rift_witch", 25), new Share("rift_bogged", 35), new Share("rift_mire_slime", 40)),
		List.of(new MoveSpec("Hex Bolt", 16, 35, 9), new MoveSpec("Spore Cloud", 24, 6, 14), new MoveSpec("Curse Totems", 30, 2, 25)));

	/** A wave mob and its percent of a wave. */
	public record Share(String mobId, int percent) {
	}

	public final String id;
	public final String title;
	public final int colour;
	/** Item id of the biome material this rift pays. */
	public final String material;
	public final String guardian;
	private final Set<String> biomes;
	private final List<Share> mix;
	private final List<MoveSpec> moves;

	RiftType(String id, String title, int colour, String material, String guardian, Set<String> biomes, List<Share> mix, List<MoveSpec> moves) {
		this.id = id;
		this.title = title;
		this.colour = colour;
		this.material = material;
		this.guardian = guardian;
		this.biomes = biomes;
		this.mix = mix;
		this.moves = moves;
	}

	/** The type for a biome's name (the path of its key); null where rifts do not open, such as caves. */
	public static @Nullable RiftType ofBiome(String biome) {
		for (RiftType type : values()) {
			if (type.biomes.contains(biome)) {
				return type;
			}
		}
		return null;
	}

	public static @Nullable RiftType byName(String name) {
		for (RiftType type : values()) {
			if (type.id.equals(name.toLowerCase(Locale.ROOT))) {
				return type;
			}
		}
		return null;
	}

	public List<Share> mix() {
		return mix;
	}

	/** The guardian's moves at this tier: two, and a third from tier III. */
	public List<MoveSpec> moves(int tier) {
		return tier >= 3 ? moves : moves.subList(0, 2);
	}

	/**
	 * How many of each wave mob a wave of {@code total} holds, in mix order: each share rounded down, the remainder
	 * given to the largest share, so the wave always has exactly {@code total} mobs.
	 */
	public int[] counts(int total) {
		int[] counts = new int[mix.size()];
		int given = 0;
		int largest = 0;
		for (int i = 0; i < counts.length; i++) {
			counts[i] = total * mix.get(i).percent() / 100;
			given += counts[i];
			if (mix.get(i).percent() > mix.get(largest).percent()) {
				largest = i;
			}
		}
		counts[largest] += total - given;
		return counts;
	}
}
