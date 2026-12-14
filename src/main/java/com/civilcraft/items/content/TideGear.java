package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.HEALTH;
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
import com.civilcraft.items.ability.tide.Tide;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * The tide kit, from Highwater and the things that wash up round the harbour sites: five materials, the Slackwater set, five
 * weapons and tools, the Tide Table and the Tide Bell that calls Highwater. Stats sit where {@code BossGear} puts a world
 * boss set. The epic weapons are within a few percent of it and the rare ones a step under.
 * The abilities are in {@link Tide}.
 */
final class TideGear {
	private static final ItemKind[] KINDS = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};
	private static final String[] PIECE_NAMES = {"Sou'wester", "Oilskin", "Waders", "Sea Boots"};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	/** What each piece takes: Tide Glass, Harbour Rope and Slack Water. */
	private static final int[] GLASS = {4, 6, 5, 3};
	private static final int[] ROPE = {2, 3, 3, 2};
	private static final int[] WATER = {16, 24, 20, 12};
	private static final int YELLOW = 0xE8B820;

	private TideGear() {
	}

	static void register() {
		Tide.init();
		materials();
		armour();
		weapons();
		tools();
		ItemTags.file("Harbour stores | Field issue", Tide.SET, "harbour_rope", Tide.HOOK, Tide.MAUL, Tide.LEAD, Tide.CUTLASS, Tide.PUMP, Tide.TABLE, "tide_bell");
		ItemTags.file("Harbour stores | Recovered", "tide_glass", "slack_water", "wrack_line", "cracked_bell");
	}

	private static void materials() {
		material("tide_glass", "Tide Glass", Rarity.EPIC, Items.PRISMARINE_SHARD, Source.BOSS, 20_000, "&7Glass with a tide line that moves inside it.");
		material("slack_water", "Slack Water", Rarity.UNCOMMON, Items.PRISMARINE_CRYSTALS, Source.MOB_DROP, 45, "&7Water that will not ripple.");
		material("wrack_line", "Wrack Line", Rarity.UNCOMMON, Items.DRIED_KELP, Source.MOB_DROP, 45, "&7Dried weed twisted into cord.");
		material("harbour_rope", "Harbour Rope", Rarity.RARE, Items.LEAD, Source.CRAFTED, 400, "&7It is always a little wet.");
		Costs.of(Recipe.shapeless("harbour_rope", 1), "wrack_line", 4, "slack_water", 2).register();
		material("cracked_bell", "Cracked Bell", Rarity.UNCOMMON, Items.COPPER_INGOT, Source.MOB_DROP, 60, "&7It rings a quarter tone flat.");
	}

	private static void material(String id, String name, Rarity rarity, Item base, Source source, long sell, String lore) {
		CustomItem.of(id, name, ItemKind.MATERIAL, rarity).look(Look.of(base).model(id)).lore(lore).source(source).sell(sell).register();
	}

	private static void armour() {
		// Within a few percent of the Colossus Bulwark: Health, Defense, then Strength and Crit Chance.
		int[][] stats = {{129, 87, 6, 2}, {187, 127, 10, 3}, {152, 103, 8, 3}, {118, 79, 5, 2}};
		for (int i = 0; i < 4; i++) {
			String id = Tide.SET + "_" + PIECES[i];
			CustomItem.of(id, "Slackwater " + PIECE_NAMES[i], KINDS[i], Rarity.EPIC)
				.look(Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, YELLOW).worn(Tide.SET).model(id))
				.stats(HEALTH, stats[i][0], DEFENSE, stats[i][1], STRENGTH, stats[i][2], CRIT_CHANCE, stats[i][3])
				.set(Tide.SET)
				.lore("&7Oilskin yellow over dark blue.")
				.tier(3).source(Source.CRAFTED).sell(60_000).register();
			Costs.of(Recipe.shapeless(id, 1), "tide_glass", GLASS[i], "harbour_rope", ROPE[i], "slack_water", WATER[i]).register();
		}
		ArmorSet.of(Tide.SET, "Slackwater")
			.bonus(Gear.FULL_SET, "Ebb and Flow: water never slows you. Every 20s you have 4s of slack water, when abilities cost no mana.", HEALTH, 50)
			.passive(Gear.FULL_SET, Tide::ebbAndFlow)
			.register();
	}

	private static CustomItem weapon(String id, String name, ItemKind kind, Rarity rarity, Item base, String lore) {
		return CustomItem.of(id, name, kind, rarity).look(Look.of(base).model(id)).lore(lore);
	}

	private static void weapons() {
		weapon(Tide.HOOK, "Boat Hook", ItemKind.SPEAR, Rarity.EPIC, Items.IRON_SWORD, "&7A pole with an iron hook. It has pulled in more than boats.")
			.stats(DAMAGE, 440, STRENGTH, 176, CRIT_CHANCE, 5, CRIT_DAMAGE, 46)
			.ability(Ability.of("Make Fast", Trigger.RIGHT_CLICK, "Hooks the enemy you look at, up to 10 blocks off and hauls it to you. Bosses are only tugged.", Tide::makeFast).mana(30).cooldown(6))
			.tier(3).source(Source.CRAFTED).sell(130_000).register();
		Costs.of(Recipe.shapeless(Tide.HOOK, 1), "tide_glass", 8, "harbour_rope", 6, "slack_water", 24).register();

		weapon(Tide.MAUL, "Bollard Maul", ItemKind.AXE, Rarity.EPIC, Items.IRON_AXE, "&7Cut from a mooring post. The post is still holding on to something.")
			.stats(DAMAGE, 540, STRENGTH, 205)
			.attackSpeed(0.8)
			.ability(Ability.of("Moor", Trigger.RIGHT_CLICK, "A slam that roots every enemy within 4 blocks for 2s. Bosses are slowed instead.", Tide::moor).mana(40).cooldown(9))
			.tier(3).source(Source.CRAFTED).sell(130_000).register();
		Costs.of(Recipe.shapeless(Tide.MAUL, 1), "tide_glass", 10, "harbour_rope", 8, "cracked_bell", 2, "slack_water", 32).register();

		weapon(Tide.LEAD, "Lead Line", ItemKind.BOW, Rarity.RARE, Items.BOW, "&7A weight on a marked line. It finds the bottom of most things.")
			.stats(DAMAGE, 205, STRENGTH, 80, CRIT_CHANCE, 5, CRIT_DAMAGE, 32)
			.ability(Ability.of("Sounding", Trigger.SNEAK_RIGHT_CLICK, "Throws a weight up to 18 blocks along your aim. It hits what it passes and hits it again on the way back.", Tide::sounding).mana(30).cooldown(5))
			.tier(2).source(Source.CRAFTED).sell(34_000).register();
		Costs.of(Recipe.shapeless(Tide.LEAD, 1), "wrack_line", 24, "slack_water", 16, "harbour_rope", 2).register();

		weapon(Tide.CUTLASS, "Breaker Cutlass", ItemKind.SWORD, Rarity.EPIC, Items.IRON_SWORD, "&7Short and curved. It was made for a deck in a swell.")
			.stats(DAMAGE, 428, STRENGTH, 174, CRIT_CHANCE, 5, CRIT_DAMAGE, 47)
			.ability(Ability.of("Breaker", Trigger.ON_HIT, "Every fourth hit sends a wave 6 blocks ahead. It pushes back everything it meets.", Tide::breaker))
			.tier(3).source(Source.CRAFTED).sell(130_000).register();
		Costs.of(Recipe.shapeless(Tide.CUTLASS, 1), "tide_glass", 10, "harbour_rope", 12, "wrack_line", 32).register();
	}

	private static void tools() {
		weapon(Tide.PUMP, "Bilge Pump", ItemKind.STAFF, Rarity.RARE, Items.IRON_NUGGET, "&7Brass and leather. It moves water from where it is to where it is not.")
			.stats(HEALTH, 40, DEFENSE, 30)
			.ability(Ability.of("Pump Out", Trigger.RIGHT_CLICK, "Clears the water in a 5 block ball round you for 10s and puts out any fire on you.", Tide::pumpOut).mana(25).cooldown(12))
			.tier(2).source(Source.CRAFTED).sell(30_000).register();
		Costs.of(Recipe.shapeless(Tide.PUMP, 1), "slack_water", 32, "wrack_line", 8, "harbour_rope", 4, "cracked_bell", 1).register();

		CustomItem.of(Tide.TABLE, "Tide Table", ItemKind.RELIC, Rarity.EPIC)
			.look(Look.of(Items.PAPER).model(Tide.TABLE))
			.stats(STRENGTH, 28, DEFENSE, 20)
			.ability(Ability.of("High and Low", Trigger.PASSIVE, "Your damage rises 20% over 6s and falls 20% over the next 6s. The damage you take does the opposite.", Gear::onEvents))
			.lore("&7Times of high and low water for a port that is not on any chart.")
			.tier(3).source(Source.CRAFTED).sell(70_000).register();
		Costs.of(Recipe.shapeless(Tide.TABLE, 1), "tide_glass", 6, "harbour_rope", 4, "slack_water", 24).register();

		CustomItem.of("tide_bell", "Tide Bell", ItemKind.CONSUMABLE, Rarity.RARE)
			.look(Look.of(Items.GOLD_NUGGET).model("tide_bell"))
			.ability(Ability.of("Ring", Trigger.RIGHT_CLICK, "Rung on open ground in Ring II or III. The Dry Harbour comes in round it. Uses one.", Tide::ring).cooldown(3))
			.lore("&7A small ship's bell with a cracked lip. It still carries over water.")
			.tier(2).source(Source.CRAFTED).sell(2_000).register();
		Costs.of(Recipe.shapeless("tide_bell", 1), "cracked_bell", 1, "wrack_line", 4, "slack_water", 2).register();
	}
}
