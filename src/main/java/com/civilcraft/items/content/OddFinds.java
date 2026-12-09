package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.HEALTH_REGEN;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.MAGIC_FIND;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Source;
import com.civilcraft.mobs.RareRolls;
import net.minecraft.world.item.Items;

/**
 * More miscopied objects, in the line of the Seedless Apple and the Thirteen-Hour Clock. Ordinary things from outside that came
 * through wrong, stranger the further out. Tiered mobs carry them: the plain ones from tier 4, the odd ones only from the far rings.
 * Each is a small relic. The sabre is the one thing here that is a weapon.
 */
final class OddFinds {
	private static final String[] ALL = {"traffic_cone", "hollow_brick", "street_sign", "two_headed_coin", "rain_jar", "lost_property_tag", "snow_globe",
		"licence_plate", "lunchbox", "other_window_pane", "tomorrows_milk", "bowling_ball", "undelivered_mailbag", "broken_mirror", "hourglass_sabre", "receipt_for_everything"};

	private OddFinds() {
	}

	static void register() {
		find("traffic_cone", "Traffic Cone", Rarity.COMMON, 0, 4, 0.02, 150, Look.of(Items.COPPER_INGOT),
			"&7It closes off a lane. There is no lane.", HEALTH, 4);
		find("hollow_brick", "Hollow Brick", Rarity.COMMON, 0, 4, 0.02, 200, Look.of(Items.BRICK),
			"&7Knock and it answers. Something in there knocks back.", DEFENSE, 3);
		find("street_sign", "Street Sign", Rarity.UNCOMMON, 1, 5, 0.014, 600, Look.of(Items.PAPER).tint(0x2E7D32),
			"&7It names a street. Every map says the street ends before this one.", SPEED, 3, INTELLIGENCE, 3);
		find("two_headed_coin", "Two-Headed Coin", Rarity.UNCOMMON, 1, 5, 0.012, 800, Look.of(Items.GOLD_NUGGET),
			"&7Flip it and it lands on the edge more often than it should.", MAGIC_FIND, 1);
		find("rain_jar", "Jar of Rain", Rarity.UNCOMMON, 1, 5, 0.012, 700, Look.of(Items.GLASS_BOTTLE),
			"&7It is still coming down inside. The lid stays dry.", HEALTH_REGEN, 2);
		find("lost_property_tag", "Lost Property Tag", Rarity.UNCOMMON, 1, 6, 0.01, 900, Look.of(Items.NAME_TAG),
			"&7Tied to something. The something is not here.", HEALTH, 8, SPEED, 1);
		find("snow_globe", "Snow Globe", Rarity.RARE, 2, 6, 0.008, 2_500, Look.of(Items.SNOWBALL).glint(),
			"&7The town inside has one more house each time you look.", INTELLIGENCE, 12);
		find("licence_plate", "Licence Plate", Rarity.RARE, 2, 6, 0.008, 2_800, Look.of(Items.IRON_NUGGET).tint(0xD9D2B0),
			"&7Seven characters. They are different when you are not holding it.", SPEED, 5, CRIT_CHANCE, 1);
		find("lunchbox", "Lunchbox", Rarity.RARE, 2, 7, 0.008, 3_000, Look.of(Items.COOKIE),
			"&7Whatever is in it is what you wanted. It is never the same twice.", HEALTH, 15, HEALTH_REGEN, 2);
		find("other_window_pane", "Pane of Another Window", Rarity.RARE, 3, 7, 0.006, 4_500, Look.of(Items.AMETHYST_SHARD).tint(0xBFE9FF),
			"&7Look through it and the room is the same room, tidier.", DEFENSE, 8, INTELLIGENCE, 8);
		find("tomorrows_milk", "Tomorrow's Milk", Rarity.RARE, 3, 8, 0.006, 5_000, Look.of(Items.POTION).tint(0xF4F1E8),
			"&7The date on the label has not happened yet. It is fresh.", HEALTH, 25, HEALTH_REGEN, 4);
		find("bowling_ball", "Bowling Ball", Rarity.EPIC, 3, 8, 0.005, 6_500, Look.of(Items.CHARCOAL).tint(0x1B1B2E),
			"&7Set it on the floor and it finds the middle of the room.", STRENGTH, 14, DEFENSE, 6);
		find("undelivered_mailbag", "Undelivered Mailbag", Rarity.EPIC, 4, 9, 0.004, 12_000, Look.of(Items.LEATHER).tint(0x5B4A3A),
			"&7Every letter in it is addressed to you. The postmark is next year.", INTELLIGENCE, 25, MAGIC_FIND, 2);
		find("broken_mirror", "Broken Mirror", Rarity.EPIC, 4, 9, 0.004, 14_000, Look.of(Items.QUARTZ).glint(),
			"&7Seven years of bad luck. None of it has been used.", MAGIC_FIND, 3, CRIT_DAMAGE, 12);
		find("receipt_for_everything", "Receipt for Everything", Rarity.LEGENDARY, 5, 10, 0.002, 40_000, Look.of(Items.PAPER).glint(),
			"&7The total is blank. It is marked paid.", HEALTH, 30, DEFENSE, 15, MAGIC_FIND, 4);
		sabre();
		ItemTags.file("Non-conforming object | Held for collection", ALL);
	}

	/** A small relic carried by tiered mobs from {@code minTier} up. */
	private static void find(String id, String name, Rarity rarity, int tier, int minTier, double chance, long sell, Look look, String lore, Object... stats) {
		CustomItem.of(id, name, ItemKind.RELIC, rarity)
			.look(look.model(id))
			.stats(stats)
			.lore(lore)
			.tier(tier).source(Source.MOB_DROP).sell(sell).register();
		RareRolls.find(id, minTier, null, chance);
	}

	private static void sabre() {
		CustomItem.of("hourglass_sabre", "Hourglass Sabre", ItemKind.SWORD, Rarity.EPIC)
			.look(Look.of(Items.GOLDEN_SWORD).model("hourglass_sabre"))
			.stats(DAMAGE, 290, STRENGTH, 115, CRIT_CHANCE, 5, CRIT_DAMAGE, 35)
			.lore("&7The sand runs up the blade. The edge does not mind which way.")
			.tier(4).source(Source.MOB_DROP).sell(60_000).register();
		RareRolls.find("hourglass_sabre", 9, null, 0.003);
	}
}
