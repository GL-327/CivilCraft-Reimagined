package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.ATTACK_SPEED;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.HEALTH_REGEN;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.Ability;
import com.civilcraft.items.ArmorLook;
import com.civilcraft.items.ArmorSet;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Station;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.ability.care.Bowknot;
import com.civilcraft.items.ability.care.Elsewhere;
import com.civilcraft.items.ability.care.Forecast;
import com.civilcraft.items.ability.care.Gifts;
import com.civilcraft.items.ability.care.Lullaby;
import com.civilcraft.items.ability.care.StandIn;
import com.civilcraft.items.ability.care.Unpicking;
import com.civilcraft.items.ability.care.Wardrobe;
import com.civilcraft.items.ability.slayer.Gear;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Care packages: parcels that turn up where they should not, made by something that has only read about gifts. Two sets, six
 * weapons, two relics and the wrapping they are made from.
 */
final class CarePackages {
	private static final String RIBBON = "satin_ribbon";
	private static final String THREAD = "gold_thread";
	private static final String TISSUE = "tissue_wrap";
	private static final String SEAL = "wax_seal";
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	private static final String[] PIECE = {"helmet", "chestplate", "leggings", "boots"};

	private CarePackages() {
	}

	static void register() {
		StandIn.init();
		Bowknot.init();
		Unpicking.init();
		Forecast.init();
		Gifts.init();
		parts();
		musicBox();
		bear();
		bow();
		globe();
		shears();
		card();
		relics();
		ribbonwrap();
		postmark();
		String file = "Unlisted mail | Delivered, no sender";
		ItemTags.file(file, Wardrobe.RIBBONWRAP, Wardrobe.POSTMARK, Lullaby.BOX, StandIn.BEAR, Bowknot.BOW, Elsewhere.GLOBE, Unpicking.SHEARS, Forecast.CARD,
			Gifts.NOTE, Gifts.BUTTON, RIBBON, THREAD, TISSUE, SEAL);
	}

	private static void part(String id, String name, Rarity rarity, Item base, String lore, long sell) {
		CustomItem.of(id, name, ItemKind.MATERIAL, rarity)
			.look(Look.of(base).model("flat/" + id))
			.lore(lore)
			.source(Source.CRAFTED).sell(sell).register();
	}

	private static void parts() {
		part(RIBBON, "Satin Ribbon", Rarity.RARE, Items.LEAD, "A very long ribbon. The end is never where you left it.", 4_000);
		Costs.of(Recipe.shapeless(RIBBON, 1), "minecraft:pink_wool", 64, "enchanted_string", 2).register();
		part(THREAD, "Gold Thread", Rarity.RARE, Items.GOLD_NUGGET, "Wound on a spool that does not get smaller.", 3_000);
		Costs.of(Recipe.shapeless(THREAD, 2), "enchanted_gold", 2, "enchanted_string", 2).register();
		part(TISSUE, "Tissue Wrap", Rarity.RARE, Items.PAPER, "Thin enough to read through. It says thank you in a few places.", 3_500);
		Costs.of(Recipe.shapeless(TISSUE, 2), "enchanted_sugar_cane", 2, "minecraft:white_wool", 32).register();
		part(SEAL, "Wax Seal", Rarity.EPIC, Items.HONEYCOMB, "Pressed with a heart. It is still warm.", 25_000);
		Costs.of(Recipe.shapeless(SEAL, 1), "enchanted_redstone", 4, THREAD, 2, TISSUE, 2).register();
	}

	private static CustomItem weapon(String id, String name, ItemKind kind, Rarity rarity, Item base, String lore) {
		return CustomItem.of(id, name, kind, rarity).look(Look.of(base).model(id)).lore(lore);
	}

	/** The tune that walks them out. */
	private static void musicBox() {
		weapon(Lullaby.BOX, "Lullaby Box", ItemKind.STAFF, Rarity.MYTHIC, Items.BLAZE_ROD, "It plays a song nobody wrote. The dancer has one arm too many.")
			.stats(DAMAGE, 80, INTELLIGENCE, 480, ABILITY_DAMAGE, 25, HEALTH, 60)
			.ability(Ability.of("Walk Them Out", Trigger.RIGHT_CLICK, "Plays a tune for 4s. Every enemy within 9 blocks forgets you and walks away from you. Bosses do not move. The last note hits each enemy for 0.9x weapon damage and slows it by 40% for 2.5s.", Lullaby::play).mana(90).cooldown(16))
			.tier(5).source(Source.CRAFTED).sell(5_000_000).register();
		Costs.of(Recipe.shapeless(Lullaby.BOX, 1), RIBBON, 16, THREAD, 32, SEAL, 4, "refined_gold", 2)
			.station(Station.ALTAR).gate("collection", "gold:5").register();
	}

	/** A plush that takes the hits. */
	private static void bear() {
		weapon(StandIn.BEAR, "Stand-In Bear", ItemKind.AXE, Rarity.MYTHIC, Items.NETHERITE_AXE, "One eye is a button. The other is a coin. It was made to be hit instead.")
			.stats(DAMAGE, 480, STRENGTH, 190, CRIT_DAMAGE, 40, HEALTH, 90)
			.ability(Ability.of("Stand In", Trigger.RIGHT_CLICK, "Sets a plush where you stand for 10s. It takes 85% of each of the next 5 hits meant for you and thumps whatever hit it for 0.8x weapon damage. When it is spent you heal 4% for every hit it took.", StandIn::stand).mana(90).cooldown(22))
			.tier(5).source(Source.CRAFTED).sell(5_000_000).register();
		Costs.of(Recipe.shapeless(StandIn.BEAR, 1), RIBBON, 16, TISSUE, 32, SEAL, 4, "enchanted_slime_ball", 16)
			.station(Station.ALTAR).gate("slayer", "zombie:5").register();
	}

	/** A ribbon that ties them down. */
	private static void bow() {
		weapon(Bowknot.BOW, "Bowknot Bow", ItemKind.BOW, Rarity.MYTHIC, Items.BOW, "The big bow at the grip has a third loop. Nobody tied it.")
			.stats(DAMAGE, 430, STRENGTH, 170, CRIT_CHANCE, 14, CRIT_DAMAGE, 60)
			.ability(Ability.of("Tie Off", Trigger.ON_HIT, "A fully drawn arrow ties the enemy to the spot for 6s. It cannot go more than 3.5 blocks from the knot. Each time the ribbon pulls it back it takes 0.5x weapon damage, up to 6 times. When the bow comes undone it takes 1.2x. Bosses only take the knot.", Bowknot::tie).mana(45).cooldown(8))
			.tier(5).source(Source.CRAFTED).sell(4_500_000).register();
		Costs.of(Recipe.shapeless(Bowknot.BOW, 1), RIBBON, 32, THREAD, 16, "enchanted_string", 16, "refined_gold", 1)
			.station(Station.ALTAR).gate("slayer", "spider:5").register();
	}

	/** Weather from somewhere else. */
	private static void globe() {
		weapon(Elsewhere.GLOBE, "Elsewhere Globe", ItemKind.STAFF, Rarity.MYTHIC, Items.BLAZE_ROD, "The little house hangs from the glass roof. It is snowing in there all the time.")
			.stats(DAMAGE, 70, INTELLIGENCE, 540, ABILITY_DAMAGE, 30)
			.ability(Ability.of("Other Weather", Trigger.RIGHT_CLICK, "Throws the globe where you look and opens a dome 7 blocks wide for 10s. The weather changes with each throw. Snow slows enemies by 40% and chills them. A sun shower mends players and soaks enemies. Star fall drops stars on two enemies every half second.", Elsewhere::open).mana(110).cooldown(20))
			.tier(5).source(Source.CRAFTED).sell(6_000_000).register();
		Costs.of(Recipe.shapeless(Elsewhere.GLOBE, 1), RIBBON, 16, TISSUE, 16, THREAD, 16, "minecraft:glass", 64, "refined_diamond", 1)
			.station(Station.ALTAR).gate("slayer", "enderman:4").register();
	}

	/** Cuts the strengths off and hands them over. */
	private static void shears() {
		weapon(Unpicking.SHEARS, "Unpicking Shears", ItemKind.DAGGER, Rarity.LEGENDARY, Items.IRON_SWORD, "A third finger loop and a spool that never runs out. It has already cut something today.")
			.stats(DAMAGE, 250, STRENGTH, 130, CRIT_CHANCE, 18, CRIT_DAMAGE, 100, ATTACK_SPEED, 30)
			.ability(Ability.of("Cut Loose", Trigger.RIGHT_CLICK, "Snips the enemy you look at for 0.6x weapon damage. For 8s it hits players for half and moves 25% slower. You wear what it lost: +70 Strength, +30 Crit Damage and +10 Speed. Bosses cannot be slowed and give you half.", Unpicking::cut).mana(60).cooldown(12))
			.tier(5).source(Source.CRAFTED).sell(2_000_000).register();
		Costs.of(Recipe.shapeless(Unpicking.SHEARS, 1), THREAD, 24, RIBBON, 8, "enchanted_diamond", 16, SEAL, 2)
			.station(Station.ALTAR).gate("collection", "diamond:4").register();
	}

	/** Tells you what is coming and softens it. */
	private static void card() {
		weapon(Forecast.CARD, "Forecast Card", ItemKind.SWORD, Rarity.MYTHIC, Items.NETHERITE_SWORD, "The picture on it is what happens next. One corner is folded the wrong way.")
			.stats(DAMAGE, 620, STRENGTH, 240, DEFENSE, 90, HEALTH, 70)
			.ability(Ability.of("Read Ahead", Trigger.RIGHT_CLICK, "Marks the enemy that will reach you next and names it on the bar. For 12s the next 3 hits you take are cut by 60%, or by 70% from the marked one. The card marks the next enemy after each hit. You heal 3% for every hit it softened.", Forecast::draw).mana(50).cooldown(14))
			.tier(5).source(Source.CRAFTED).sell(6_500_000).register();
		Costs.of(Recipe.shapeless(Forecast.CARD, 1), TISSUE, 32, THREAD, 32, SEAL, 4, "refined_iron", 2)
			.station(Station.ALTAR).gate("slayer", "warden:4").register();
	}

	private static void relic(String id, String name, Item base, String lore, String effect, long sell, Object... stats) {
		CustomItem.of(id, name, ItemKind.RELIC, Rarity.EPIC)
			.look(Look.of(base).model(id))
			.stats(stats)
			.lore(lore, effect)
			.tier(4).source(Source.CRAFTED).sell(sell).register();
	}

	private static void relics() {
		relic(Gifts.NOTE, "Kind Note", Items.PAPER, "A card with a heart on it. It says look after yourself and has no name at the bottom.",
			"Every 4s it mends a nearby player below 60% health by 3%.", 90_000, HEALTH, 20, HEALTH_REGEN, 10);
		Costs.of(Recipe.shapeless(Gifts.NOTE, 1), TISSUE, 6, THREAD, 4, SEAL, 1).register();
		relic(Gifts.BUTTON, "Held Button", Items.GOLD_NUGGET, "A pearl button off a coat nobody has seen. It is sewn on very tightly.",
			"Sneaking on the ground for 2s gives you 60 Defense for as long as you hold still.", 90_000, DEFENSE, 12, SPEED, 4);
		Costs.of(Recipe.shapeless(Gifts.BUTTON, 1), THREAD, 8, RIBBON, 4, "enchanted_diamond", 4).register();
	}

	private static void set(String set, String[] titles, int dye, int[][] stats, Object[] extra, int[] k, long[] sells, boolean ribbon) {
		for (int i = 0; i < 4; i++) {
			String id = set + "_" + PIECE[i];
			Look look = Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, dye);
			look = i == 0 ? look.model(id) : look.worn(set).model(id);
			if (i == 1 && ribbon) {
				look = look.wings();
			}
			CustomItem.of(id, titles[i], KIND[i], Rarity.LEGENDARY)
				.look(look)
				.stats(HEALTH, stats[0][i], DEFENSE, stats[1][i], extra[0], stats[2][i], extra[1], stats[3][i])
				.set(set)
				.lore(ribbon ? "Tied on with more care than it needs. There is a bow on every part." : "Addressed to the wearer. The name on the label is a little off.")
				.tier(5).source(Source.CRAFTED).sell(sells[i]).register();
			int n = k[i];
			Recipe recipe = ribbon
				? Costs.of(Recipe.shapeless(id, 1), RIBBON, 4 * n, THREAD, 2 * n, "enchanted_gold", n)
				: Costs.of(Recipe.shapeless(id, 1), TISSUE, 4 * n, THREAD, 2 * n, SEAL, (n + 1) / 2);
			recipe.station(Station.ALTAR).gate("collection", ribbon ? "gold:5" : "iron:5").register();
		}
	}

	private static void ribbonwrap() {
		set(Wardrobe.RIBBONWRAP, new String[] {"Ribbonwrap Bonnet", "Ribbonwrap Bowcoat", "Ribbonwrap Trousers", "Ribbonwrap Shoes"}, 0xF28CB2,
			new int[][] {{220, 310, 260, 200}, {130, 190, 155, 120}, {14, 20, 16, 10}, {6, 8, 7, 12}},
			new Object[] {HEALTH_REGEN, SPEED}, new int[] {4, 6, 5, 3}, new long[] {900_000, 1_300_000, 1_100_000, 800_000}, true);
		ArmorSet.of(Wardrobe.RIBBONWRAP, "Ribbonwrap")
			.bonus(Gear.FULL_SET, "Kept Warm: below 60% health you mend 2% every second. Hearts and bows circle you while the set is on.", HEALTH, 120, DEFENSE, 50)
			.passive(Gear.FULL_SET, Wardrobe::ribbonwrap)
			.register();
	}

	private static void postmark() {
		set(Wardrobe.POSTMARK, new String[] {"Postmark Cap", "Postmark Parcel Coat", "Postmark Leggings", "Postmark Boots"}, 0xF4E6C6,
			new int[][] {{200, 285, 235, 180}, {125, 180, 150, 115}, {40, 60, 50, 30}, {10, 14, 12, 18}},
			new Object[] {STRENGTH, SPEED}, new int[] {4, 6, 5, 3}, new long[] {900_000, 1_300_000, 1_100_000, 800_000}, false);
		ArmorSet.of(Wardrobe.POSTMARK, "Postmark")
			.bonus(Gear.FULL_SET, "Special Delivery: every 8s you get +25 Speed for 3s. Notes and stars circle you while the set is on.", STRENGTH, 60, CRIT_DAMAGE, 30)
			.passive(Gear.FULL_SET, Wardrobe::postmark)
			.register();
	}
}
