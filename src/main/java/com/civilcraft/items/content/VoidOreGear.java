package com.civilcraft.items.content;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Station;
import com.civilcraft.world.ore.VoidOre;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * The elements of the voids and what is made of them: a raw piece from each ore, a pure piece refined from it, and the Laser Drill
 * that is built from the pure ones. Where the ores sit and how they are cut lives in {@code world.ore}.
 */
final class VoidOreGear {
	private VoidOreGear() {
	}

	static void register() {
		for (VoidOre ore : VoidOre.values()) {
			Rarity rarity = switch (ore.tier) {
				case 0 -> Rarity.UNCOMMON;
				case 1 -> Rarity.RARE;
				case 2 -> Rarity.EPIC;
				default -> Rarity.LEGENDARY;
			};
			long worth = 120L << (ore.tier * 2);
			CustomItem.of(ore.rawId(), "Raw " + ore.displayName, ItemKind.MATERIAL, rarity)
				.look(Look.of(base(ore)).model("flat/" + ore.rawId()))
				.lore("&7" + ore.blurb)
				.source(Source.EVENT).sell(worth).register();
			CustomItem.of(ore.pureId(), "Pure " + ore.displayName, ItemKind.MATERIAL, rarity)
				.look(Look.of(base(ore)).model("flat/" + ore.pureId()).glint())
				.lore("&7" + ore.displayName + " refined until nothing else is left in it.")
				.source(Source.CRAFTED).sell(worth * ore.refineCost).register();
			Recipe recipe = Costs.of(Recipe.shapeless(ore.pureId(), 1), ore.rawId(), ore.refineCost).gate("collection", "elements:" + gate(ore));
			if (ore.tier >= 3) {
				recipe.station(Station.ALTAR);
			}
			recipe.register();
			ItemTags.file("Void element | Recovered from copied rock", ore.rawId(), ore.pureId());
		}

		CustomItem.of("laser_drill", "Laser Drill", ItemKind.STATION, Rarity.LEGENDARY)
			.look(Look.of(Items.TRIAL_KEY).model("laser_drill").glint())
			.lore("&7Place it facing rock and give it an HPEBM.", "&7It bores a tunnel and keeps every ore it finds.",
				"&7The mark of the beam sets its speed, reach and what it can cut.", "&8Free to pick up. Everything inside comes with it.")
			.tier(3).sell(400_000).register();
		Costs.of(Recipe.shapeless("laser_drill", 1), "coring_drill", 1, "pure_kerrite", 12, "pure_vantite", 6, "pure_orrel", 4,
			"pure_lumenite", 3, "refined_iron", 2, "enchanted_redstone", 64)
			.station(Station.ALTAR).gate("collection", "elements:4").register();
		ItemTags.file("Contractor issue | Extraction detail", "laser_drill");
	}

	/** The collection tier that opens the refining of an ore: the common ones early, the deep ones late. */
	private static int gate(VoidOre ore) {
		return switch (ore) {
			case KERRITE, SULPHINE -> 2;
			case VANTITE, ORREL -> 3;
			case LUMENITE, MARROWSTONE -> 4;
			default -> 5;
		};
	}

	/** What a client without the pack sees. */
	private static Item base(VoidOre ore) {
		return switch (ore) {
			case KERRITE -> Items.IRON_NUGGET;
			case SULPHINE -> Items.GLOWSTONE_DUST;
			case VANTITE -> Items.NETHERITE_SCRAP;
			case ORREL -> Items.PRISMARINE_CRYSTALS;
			case LUMENITE -> Items.AMETHYST_SHARD;
			case MARROWSTONE -> Items.BONE_MEAL;
			case QUARKITE -> Items.ECHO_SHARD;
			case NULLIUM -> Items.DISC_FRAGMENT_5;
		};
	}
}
