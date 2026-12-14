package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.HEALTH;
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
import com.civilcraft.items.Trigger;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.sun.Sun;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * The sun kit, from the Second Sun and the things that keep its light and shadow: four materials, the Gnomon set, five
 * weapons and tools, the Kept Shadow and the Noon Glass that calls the Second Sun. Stats sit where {@code BossGear} puts a
 * world boss set. The epic weapons are within a few percent of it and the rare ones a step under.
 * The abilities are in {@link Sun}.
 */
final class SunGear {
	private static final ItemKind[] KINDS = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};
	private static final String[] PIECE_NAMES = {"Visor", "Cuirass", "Greaves", "Sandals"};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	/** What each piece takes: Noon Brass, Dial Plates and Smoked Glass. */
	private static final int[] BRASS = {4, 6, 5, 3};
	private static final int[] PLATES = {2, 3, 3, 2};
	private static final int[] GLASS = {16, 24, 20, 12};
	private static final int GOLD = 0xD9A930;

	private SunGear() {
	}

	static void register() {
		Sun.init();
		materials();
		armour();
		weapons();
		tools();
		ItemTags.file("Field-made | Unlisted", Sun.SET, "dial_plate", Sun.GLASS, Sun.STYLE, Sun.HOUR, Sun.BOW, Sun.COMPASS, Sun.CHARM, "noon_glass");
		ItemTags.file("Non-conforming | Held for collection", "noon_brass", "smoked_glass", "second_shadow");
	}

	private static void materials() {
		material("noon_brass", "Noon Brass", Rarity.EPIC, Items.GOLD_INGOT, Source.BOSS, 20_000, "&7Brass that is warm on one side whatever the hour.");
		material("smoked_glass", "Smoked Glass", Rarity.UNCOMMON, Items.FLINT, Source.MOB_DROP, 45, "&7Dark glass. Things look further off through it.");
		material("second_shadow", "Second Shadow", Rarity.RARE, Items.INK_SAC, Source.MOB_DROP, 700, "&7A shadow with nothing to cast it, folded small.");
		material("dial_plate", "Dial Plate", Rarity.RARE, Items.COPPER_INGOT, Source.CRAFTED, 400, "&7An hour plate off a sundial. The hour on it changes.");
		Costs.of(Recipe.shapeless("dial_plate", 1), "smoked_glass", 4, "second_shadow", 1, "minecraft:copper_ingot", 2).register();
	}

	private static void material(String id, String name, Rarity rarity, Item base, Source source, long sell, String lore) {
		CustomItem.of(id, name, ItemKind.MATERIAL, rarity).look(Look.of(base).model(id)).lore(lore).source(source).sell(sell).register();
	}

	private static void armour() {
		// Within a few percent of the Colossus Bulwark: Health, Defense, then Strength and Crit Chance.
		int[][] stats = {{123, 92, 6, 2}, {179, 134, 10, 3}, {146, 108, 8, 3}, {112, 84, 5, 2}};
		for (int i = 0; i < 4; i++) {
			String id = Sun.SET + "_" + PIECES[i];
			CustomItem.of(id, "Gnomon " + PIECE_NAMES[i], KINDS[i], Rarity.EPIC)
				.look(Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, GOLD).worn(Sun.SET).model(id))
				.stats(HEALTH, stats[i][0], DEFENSE, stats[i][1], STRENGTH, stats[i][2], CRIT_CHANCE, stats[i][3])
				.set(Sun.SET)
				.lore("&7Brass plate and a smoked visor.")
				.tier(3).source(Source.CRAFTED).sell(60_000).register();
			Costs.of(Recipe.shapeless(id, 1), "noon_brass", BRASS[i], "dial_plate", PLATES[i], "smoked_glass", GLASS[i]).register();
		}
		ArmorSet.of(Sun.SET, "Gnomon")
			.bonus(Gear.FULL_SET, "Long Shadow: every 10s your shadow repeats your last melee hit at 40% damage.", INTELLIGENCE, 40)
			.passive(Gear.FULL_SET, Sun::longShadow)
			.register();
	}

	private static CustomItem weapon(String id, String name, ItemKind kind, Rarity rarity, Item base, String lore) {
		return CustomItem.of(id, name, kind, rarity).look(Look.of(base).model(id)).lore(lore);
	}

	private static void weapons() {
		weapon(Sun.GLASS, "Burning Glass", ItemKind.STAFF, Rarity.EPIC, Items.BLAZE_ROD, "&7A lens in a brass ring on a pole. It is warm to hold.")
			.stats(DAMAGE, 60, INTELLIGENCE, 178, ABILITY_DAMAGE, 5)
			.ability(Ability.of("Focus", Trigger.RIGHT_CLICK, "Holds a beam on what you look at for 3s. Each pulse on the same target hits harder than the last. Past the fourth it sets the target alight.", Sun::focus).mana(50).cooldown(10))
			.tier(3).source(Source.CRAFTED).sell(90_000).register();
		Costs.of(Recipe.shapeless(Sun.GLASS, 1), "noon_brass", 8, "dial_plate", 4, "smoked_glass", 24).register();

		weapon(Sun.STYLE, "The Style", ItemKind.DAGGER, Rarity.EPIC, Items.IRON_SWORD, "&7The pointer of a sundial, sharpened. It tells the time by where it falls.")
			.stats(DAMAGE, 300, STRENGTH, 118, CRIT_CHANCE, 20, CRIT_DAMAGE, 55)
			.ability(Ability.of("Shadow Side", Trigger.PASSIVE, "A hit from behind the target is a certain critical and blinds it for 1s.", Gear::onEvents))
			.tier(3).source(Source.CRAFTED).sell(100_000).register();
		Costs.of(Recipe.shapeless(Sun.STYLE, 1), "noon_brass", 8, "second_shadow", 6, "smoked_glass", 16).register();

		weapon(Sun.HOUR, "Hour Hand", ItemKind.SWORD, Rarity.EPIC, Items.IRON_SWORD, "&7The long hand off a tower clock. It keeps its own time.")
			.stats(DAMAGE, 432, STRENGTH, 170, CRIT_CHANCE, 5, CRIT_DAMAGE, 50)
			.ability(Ability.of("Sweep", Trigger.RIGHT_CLICK, "Hits every enemy within 5 blocks one after another for 1x weapon damage. It goes clockwise from where you face.", Sun::sweep).mana(40).cooldown(6))
			.tier(3).source(Source.CRAFTED).sell(130_000).register();
		Costs.of(Recipe.shapeless(Sun.HOUR, 1), "noon_brass", 10, "dial_plate", 12, "smoked_glass", 32).register();

		weapon(Sun.BOW, "Sunset Bow", ItemKind.BOW, Rarity.EPIC, Items.BOW, "&7Strung with a thread of low light. It leaves a glow behind it.")
			.stats(DAMAGE, 240, STRENGTH, 96, CRIT_CHANCE, 5, CRIT_DAMAGE, 40)
			.ability(Ability.of("Last Light", Trigger.PASSIVE, "A fully drawn arrow leaves a line of light for 3s. Enemies standing in it burn.", Gear::onEvents))
			.tier(3).source(Source.CRAFTED).sell(110_000).register();
		Costs.of(Recipe.shapeless(Sun.BOW, 1), "noon_brass", 8, "dial_plate", 6, "smoked_glass", 24).register();
	}

	private static void tools() {
		weapon(Sun.COMPASS, "Sun Compass", ItemKind.STAFF, Rarity.RARE, Items.IRON_NUGGET, "&7The needle leans toward the nearest thing that does not belong.")
			.stats(SPEED, 8)
			.ability(Ability.of("Bearing", Trigger.RIGHT_CLICK, "Names the nearest site or live world boss and how far it is. The direction shows on the action bar.", Sun::bearing).cooldown(2))
			.tier(2).source(Source.CRAFTED).sell(30_000).register();
		Costs.of(Recipe.shapeless(Sun.COMPASS, 1), "dial_plate", 4, "smoked_glass", 16, "second_shadow", 2).register();

		CustomItem.of(Sun.CHARM, "Kept Shadow", ItemKind.RELIC, Rarity.EPIC)
			.look(Look.of(Items.INK_SAC).model(Sun.CHARM))
			.stats(HEALTH, 50, DEFENSE, 20)
			.ability(Ability.of("Taken Instead", Trigger.PASSIVE, "Once a minute a hit that would have landed on you lands on your shadow instead.", Gear::onEvents))
			.lore("&7A shadow in a brass case. It does not mind.")
			.tier(3).source(Source.CRAFTED).sell(70_000).register();
		Costs.of(Recipe.shapeless(Sun.CHARM, 1), "noon_brass", 6, "second_shadow", 8, "dial_plate", 4).register();

		CustomItem.of("noon_glass", "Noon Glass", ItemKind.CONSUMABLE, Rarity.RARE)
			.look(Look.of(Items.GLASS_BOTTLE).model("noon_glass"))
			.ability(Ability.of("Hold Up", Trigger.RIGHT_CLICK, "Held up under open sky in Ring III. The Sundial Court comes down round it. Uses one.", Sun::holdUp).cooldown(3))
			.lore("&7A smoked lens with a shadow caught in it. Held up to the sky it shows noon.")
			.tier(2).source(Source.CRAFTED).sell(2_000).register();
		Costs.of(Recipe.shapeless("noon_glass", 1), "smoked_glass", 4, "second_shadow", 1).register();
	}
}
