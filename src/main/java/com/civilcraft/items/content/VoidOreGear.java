package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.HEALTH_REGEN;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.MAGIC_FIND;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_SPEED;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Station;
import com.civilcraft.world.ore.OreRelics;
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
		relics();

		CustomItem.of("laser_drill", "Laser Drill", ItemKind.STATION, Rarity.LEGENDARY)
			.look(Look.of(Items.TRIAL_KEY).model("laser_drill").glint())
			.lore("&7Place it facing rock and give it an HPEBM.", "&7It bores a tunnel and keeps every ore it finds,",
				"&7cutting twice as fast as any other rig on the same beam", "&7with Fortune I built in. Four node sockets.",
				"&7The mark of the beam sets its speed, reach and what it can cut.", "&8Free to pick up. Everything inside comes with it.")
			.tier(3).sell(400_000).register();
		Costs.of(Recipe.shapeless("laser_drill", 1), "coring_drill", 1, "pure_kerrite", 12, "pure_vantite", 6, "pure_orrel", 4,
			"pure_lumenite", 3, "refined_iron", 2, "enchanted_redstone", 64)
			.station(Station.ALTAR).gate("collection", "elements:4").register();
		ItemTags.file("Contractor issue | Extraction detail", "laser_drill");
	}

	/**
	 * One relic per element. MFLUX made implants and trinkets from what the copies held, and the chip still reads a piece of
	 * an element it was tuned to: carry one in the relic bag and the chip lends you something of its nature. What each does
	 * past its stats is in {@link OreRelics}.
	 */
	private static void relics() {
		relic(VoidOre.KERRITE, OreRelics.KERRITE, "Kerrite Locket", Items.IRON_NUGGET,
			"A soft pale locket that bends to fit whoever wears it.", "Underground it gives 20 more Defense.",
			Costs.of(Recipe.shapeless(OreRelics.KERRITE, 1), "pure_kerrite", 4, "minecraft:iron_chain", 1), DEFENSE, 15, HEALTH, 10);
		relic(VoidOre.SULPHINE, OreRelics.SULPHINE, "Sulphine Cage", Items.GLOWSTONE_DUST,
			"A cage round a chip of Sulphine. It burns clean and takes the fire off you with it.", "You stop burning a moment after you catch fire.",
			Costs.of(Recipe.shapeless(OreRelics.SULPHINE, 1), "pure_sulphine", 4, "minecraft:iron_bars", 2), HEALTH_REGEN, 10, HEALTH, 10);
		relic(VoidOre.VANTITE, OreRelics.VANTITE, "Vantite Whetstone", Items.FLINT,
			"A dark stone that holds a cut edge, and puts one on anything drawn across it.", "Holding a blade gives 10 more Crit Chance.",
			Costs.of(Recipe.shapeless(OreRelics.VANTITE, 1), "pure_vantite", 4, "enchanted_iron", 2), STRENGTH, 15, CRIT_DAMAGE, 10);
		relic(VoidOre.ORREL, OreRelics.ORREL, "Orrel Tuning Fork", Items.PRISMARINE_SHARD,
			"Orrel rings when struck, and it rings back at more of itself.", "Chimes when void ore is within 6 blocks, higher the closer it is.",
			Costs.of(Recipe.shapeless(OreRelics.ORREL, 1), "pure_orrel", 4, "minecraft:copper_ingot", 2), MINING_FORTUNE, 10, MINING_SPEED, 10);
		relic(VoidOre.LUMENITE, OreRelics.LUMENITE, "Lumenite Lens", Items.AMETHYST_SHARD,
			"A lens ground from a mineral that gives off its own light.", "Below Y 50 you see in the dark.",
			Costs.of(Recipe.shapeless(OreRelics.LUMENITE, 1), "pure_lumenite", 3, "minecraft:glass_pane", 2), INTELLIGENCE, 20, MAGIC_FIND, 5);
		relic(VoidOre.MARROWSTONE, OreRelics.MARROWSTONE, "Marrowstone Feather", Items.FEATHER,
			"Carved from a rock that is lighter than it looks. So is whoever carries it.", "A fall of more than 5 blocks turns into a drift.",
			Costs.of(Recipe.shapeless(OreRelics.MARROWSTONE, 1), "pure_marrowstone", 3, "minecraft:feather", 4), SPEED, 8, HEALTH, 15);
		relic(VoidOre.QUARKITE, OreRelics.QUARKITE, "Quarkite Seed", Items.ECHO_SHARD,
			"A bead of the smallest particles, held in a claw. It only holds together deep.", "Below Y 0 it gives 50 more Mining Speed and 15 more Mining Fortune.",
			Costs.of(Recipe.shapeless(OreRelics.QUARKITE, 1), "pure_quarkite", 2, "enchanted_obsidian", 2).station(Station.ALTAR), MINING_SPEED, 25, MINING_FORTUNE, 10);
		relic(VoidOre.NULLIUM, OreRelics.NULLIUM, "Nullium Hollow", Items.ENDER_EYE,
			"A frame round almost nothing, which is what its void held.", "While you sneak you are almost nothing too: you turn invisible.",
			Costs.of(Recipe.shapeless(OreRelics.NULLIUM, 1), "pure_nullium", 2, "enchanted_diamond", 4).station(Station.ALTAR), HEALTH, 25, DEFENSE, 25, INTELLIGENCE, 25);
		ItemTags.file("Void element | Tuned to one element", OreRelics.ALL.toArray(String[]::new));
	}

	private static void relic(VoidOre ore, String id, String name, Item base, String lore, String effect, Recipe recipe, Object... stats) {
		CustomItem.of(id, name, ItemKind.RELIC, ore.tier >= 3 ? Rarity.EPIC : ore.tier >= 1 ? Rarity.RARE : Rarity.UNCOMMON)
			.look(Look.of(base).model("flat/" + id))
			.stats(stats)
			.lore("&7" + lore, "&a" + effect)
			.tier(ore.tier + 1).source(Source.CRAFTED).sell((120L << (ore.tier * 2)) * ore.refineCost * 5).register();
		recipe.gate("collection", "elements:" + gate(ore)).register();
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
