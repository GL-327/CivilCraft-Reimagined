package com.civilcraft.items.content;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Source;
import java.util.List;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Miscopied objects: ordinary things that came through wrong. They look like what they were meant to be, and the name and one line
 * say what is off. Tiered wild mobs carry them, stranger ones the further out, and a Shopkeeper buys them. These are items only;
 * {@code RareRolls} drops them.
 */
public final class Curios {
	/** Plainest first. A mob's tier decides how far down this list its find can come from. */
	public static final List<String> IDS = List.of("seedless_apple", "almost_bread", "twice_fletched_arrow", "cold_candle", "glass_feather", "egg_within_an_egg",
		"quiet_bell", "thirteen_hour_clock", "mirrored_map", "doorless_key", "one_page_book", "faceless_portrait");
	/** The highest tier a wild mob has. At that tier the whole list is in reach. */
	private static final int TOP_TIER = 10;
	/** The lowest mob tier that carries one. */
	public static final int MIN_TIER = 4;
	private static final double BASE_CHANCE = 0.01;
	private static final double CHANCE_PER_TIER = 0.005;

	private Curios() {
	}

	static void register() {
		curio("seedless_apple", "Seedless Apple", Rarity.COMMON, 80, Look.of(Items.APPLE), "&7There is no core. It is apple all the way through.");
		curio("almost_bread", "Almost Bread", Rarity.COMMON, 120, Look.of(Items.BREAD), "&7It looks right and smells of nothing.");
		curio("twice_fletched_arrow", "Twice-Fletched Arrow", Rarity.COMMON, 150, Look.of(Items.ARROW), "&7Feathers at both ends. Nobody can say which way it goes.");
		curio("cold_candle", "Cold Candle", Rarity.UNCOMMON, 400, Look.of(Items.STICK), "&7It lights like any other. The flame gives no heat.");
		curio("egg_within_an_egg", "Egg Within an Egg", Rarity.UNCOMMON, 500, Look.of(Items.EGG), "&7Shake it and a second shell knocks inside.");
		curio("quiet_bell", "Quiet Bell", Rarity.UNCOMMON, 700, Look.of(Items.GOLD_NUGGET), "&7It swings like any bell. It has never made a sound.");
		curio("doorless_key", "Doorless Key", Rarity.RARE, 3_000, Look.of(Items.TRIAL_KEY), "&7Cut for a lock that nobody has found.");
		curio("glass_feather", "Glass Feather", Rarity.UNCOMMON, 600, Look.of(Items.FEATHER), "&7It rings when you tap it.");
		curio("thirteen_hour_clock", "Thirteen-Hour Clock", Rarity.UNCOMMON, 900, Look.of(Items.CLOCK), "&7It keeps good time. There is one hour too many on the face.");
		curio("mirrored_map", "Mirrored Map", Rarity.RARE, 2_500, Look.of(Items.MAP), "&7The coast is right. Everything on it is the wrong way round.");
		curio("one_page_book", "Book of One Page", Rarity.RARE, 4_000, Look.of(Items.BOOK).glint(), "&7Every page in it is the same page.");
		curio("faceless_portrait", "Faceless Portrait", Rarity.EPIC, 12_000, Look.of(Items.PAINTING).glint(), "&7A family at a table. Whoever painted it left the faces out.");
	}

	public static boolean is(String id) {
		return IDS.contains(id);
	}

	/**
	 * What a mob of this tier carries, or null below tier 4. {@code roll} is a random number from 0 up to 1. It is squared, so the plain
	 * finds stay the usual ones and the strange ones stay rare, and each tier reaches further down the list until tier 10 reaches all of it.
	 */
	public static @Nullable String forTier(int tier, double roll) {
		if (tier < MIN_TIER) {
			return null;
		}
		int reach = Math.min(IDS.size(), 2 + (tier - MIN_TIER) * (IDS.size() - 2) / (TOP_TIER - MIN_TIER));
		return IDS.get(Math.min(reach - 1, (int) (roll * roll * reach)));
	}

	/** The odds that a kill gives one: 1 in 100 at tier 4, 1 in 25 at tier 10. */
	public static double chance(int tier) {
		return tier < MIN_TIER ? 0 : BASE_CHANCE + CHANCE_PER_TIER * (Math.min(tier, 10) - MIN_TIER);
	}

	private static void curio(String id, String name, Rarity rarity, long sell, Look look, String line) {
		CustomItem.of(id, name, ItemKind.MATERIAL, rarity)
			.look(look.model("flat/" + id))
			.lore(line)
			.source(Source.MOB_DROP).sell(sell).stack(16).register();
	}
}
