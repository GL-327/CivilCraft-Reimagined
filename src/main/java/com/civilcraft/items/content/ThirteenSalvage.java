package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.ATTACK_SPEED;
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
import com.civilcraft.items.Station;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.thirteen.CrossWire;
import com.civilcraft.items.ability.thirteen.FieldRelics;
import com.civilcraft.items.ability.thirteen.Frames;
import com.civilcraft.items.ability.thirteen.HoldTheLine;
import com.civilcraft.items.ability.thirteen.RailShot;
import com.civilcraft.items.ability.thirteen.Redline;
import com.civilcraft.items.ability.thirteen.Sentry;
import com.civilcraft.items.ability.thirteen.TagRound;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Late-issue field hardware from Division 13 and above, scavenged from the dead and the copies. Newer than anything Division 5 was
 * given: hard plating, status lights, heat sinks and cable runs. The four materials have no drop yet and are crafted from scrap.
 * The two helmets of these sets can carry Drius, like the Drius helm ({@link DivisionGear#carriesDrius}).
 */
final class ThirteenSalvage {
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final String[] SLOT = {"helmet", "chestplate", "leggings", "boots"};
	private static final Item[] NETHERITE = {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS};
	private static final Item[] IRON = {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS};

	private ThirteenSalvage() {
	}

	static void register() {
		Frames.init();
		RailShot.init();
		CrossWire.init();
		HoldTheLine.init();
		TagRound.init();
		FieldRelics.init();
		materials();
		weapons();
		redoubt();
		vane();
		relics();
		ItemTags.file("Late-issue field kit | Division 13 salvage", "late_issue_plating", "spent_heat_sink", "bus_cabling", "charged_capacitor", RailShot.RAIL,
			Sentry.SPADE, CrossWire.KNIFE, HoldTheLine.AXE, TagRound.BOW, Redline.CUTTER, Frames.REDOUBT, Frames.VANE, FieldRelics.CELL, FieldRelics.LAMP);
	}

	private static void material(String id, String name, Rarity rarity, Item base, String lore, long sell, Object... cost) {
		CustomItem.of(id, name, ItemKind.MATERIAL, rarity)
			.look(Look.of(base).model("flat/" + id))
			.lore(lore)
			.source(Source.CRAFTED).sell(sell).register();
		Costs.of(Recipe.shapeless(id, 1), cost).station(Station.ALTAR).gate(id.equals("charged_capacitor") ? "slayer" : "collection", id.equals("charged_capacitor") ? "piglin:5" : "redstone:7").register();
	}

	private static void materials() {
		material("late_issue_plating", "Late-Issue Plating", Rarity.EPIC, Items.NETHERITE_SCRAP, "&7Stamped 13 on the back. The paint is still good.", 40_000, "division_scrap", 64, "refined_iron", 2);
		material("spent_heat_sink", "Spent Heat Sink", Rarity.LEGENDARY, Items.COPPER_INGOT, "&7Every fin is bent the same way. Something ran very hot.", 90_000, "division_scrap", 96, "enchanted_redstone", 32);
		material("bus_cabling", "Bus Cabling", Rarity.LEGENDARY, Items.LEAD, "&7Cut cleanly. Whoever cut it was in a hurry.", 80_000, "division_scrap", 32, "enchanted_string", 16, "enchanted_redstone", 16);
		material("charged_capacitor", "Charged Capacitor", Rarity.MYTHIC, Items.BLAZE_ROD, "&7Dead for years. It still bites.", 300_000, "overclock_coil", 2, "refined_redstone", 8, "late_issue_plating", 2);
	}

	private static void weapons() {
		CustomItem.of(RailShot.RAIL, "Spindle Rail", ItemKind.STAFF, Rarity.MYTHIC)
			// Never a spyglass: a client draws one in use at the eye behind a scope, which would hide the beam pose.
			.look(Look.of(Items.BLAZE_ROD).model(RailShot.RAIL))
			.channelled()
			.stats(DAMAGE, 60, INTELLIGENCE, 520, ABILITY_DAMAGE, 30)
			.ability(Ability.of("Rail Shot", Trigger.RIGHT_CLICK, "Hold use to charge for up to 1.5s and release to fire a slug 40 blocks. It passes through every enemy in line for up to 3,200 base ability damage, scaled by the charge. Walls stop it. Under 0.4s of charge fizzles.", RailShot::start).mana(120).cooldown(8))
			.lore("&7The rails are the same length. The spacing is not.")
			.tier(5).source(Source.CRAFTED).sell(6_000_000).register();
		Costs.of(Recipe.shapeless(RailShot.RAIL, 1), "charged_capacitor", 6, "phase_lens", 16, "runic_keystone", 1, "drius_core", 1)
			.station(Station.ALTAR).gate("slayer", "enderman:6").register();

		CustomItem.of(Sentry.SPADE, "Emplacement Spade", ItemKind.SHOVEL, Rarity.MYTHIC)
			.look(Look.of(Items.IRON_SHOVEL).model(Sentry.SPADE))
			.stats(DAMAGE, 420, STRENGTH, 180, CRIT_CHANCE, 5, CRIT_DAMAGE, 40)
			.ability(Ability.of("Dig In", Trigger.RIGHT_CLICK, "Plant a sentry where you aim, up to 8 blocks away. After 0.8s it fires 4 times a second for 10s at the nearest enemy within 16 blocks, each shot 0.35x weapon damage. When it runs out it blows up for 3x weapon damage within 4 blocks. You have one sentry at a time.", Sentry::deploy).mana(80).cooldown(14))
			.lore("&7You fold it up when you are done. Nobody ever has.")
			.tier(5).source(Source.CRAFTED).sell(3_500_000).register();
		Costs.of(Recipe.shapeless(Sentry.SPADE, 1), "late_issue_plating", 8, "spent_heat_sink", 6, "drius_core", 1, "refined_iron", 4)
			.station(Station.ALTAR).gate("slayer", "zombie:5").register();

		CustomItem.of(CrossWire.KNIFE, "Splice Knife", ItemKind.DAGGER, Rarity.MYTHIC)
			.look(Look.of(Items.IRON_SWORD).model(CrossWire.KNIFE))
			.stats(DAMAGE, 380, STRENGTH, 170, CRIT_CHANCE, 25, CRIT_DAMAGE, 90, ATTACK_SPEED, 20)
			.ability(Ability.of("Cross Wire", Trigger.RIGHT_CLICK, "Wire the enemy you aim at within 16 blocks to the nearest other enemy within 9 blocks of it for 8s. Damage either one takes is copied to the other at 60%. When the wire ends or one of them dies, any still standing take 3x weapon damage.", CrossWire::cast).mana(70).cooldown(12))
			.lore("&7For stripping a line. It works on other things.")
			.tier(5).source(Source.CRAFTED).sell(3_200_000).register();
		Costs.of(Recipe.shapeless(CrossWire.KNIFE, 1), "bus_cabling", 12, "charged_capacitor", 2, "enchanted_diamond", 16, "drius_core", 1)
			.station(Station.ALTAR).gate("slayer", "spider:5").register();

		CustomItem.of(HoldTheLine.AXE, "Shieldwall Axe", ItemKind.AXE, Rarity.MYTHIC)
			.look(Look.of(Items.NETHERITE_AXE).model(HoldTheLine.AXE))
			.stats(DAMAGE, 540, STRENGTH, 210, DEFENSE, 60, HEALTH, 80)
			.attackSpeed(0.9)
			.ability(Ability.of("Hold the Line", Trigger.RIGHT_CLICK, "Raise a dome of radius 4.5 around you for 5s. Players inside take 80% less damage. When it falls, all the damage it soaked is thrown at enemies within 7.5 blocks, at least 1x and at most 15x weapon damage.", HoldTheLine::raise).mana(100).cooldown(20))
			.lore("&7A riot plate with a bit welded to one side.")
			.tier(5).source(Source.CRAFTED).sell(4_000_000).register();
		Costs.of(Recipe.shapeless(HoldTheLine.AXE, 1), "late_issue_plating", 16, "spent_heat_sink", 8, "colossus_heartrock", 4, "refined_iron", 4)
			.station(Station.ALTAR).gate("slayer", "zombie:6").register();

		CustomItem.of(TagRound.BOW, "Tagline Bow", ItemKind.BOW, Rarity.MYTHIC)
			.look(Look.of(Items.BOW).model(TagRound.BOW))
			.stats(DAMAGE, 440, STRENGTH, 170, CRIT_CHANCE, 15, CRIT_DAMAGE, 70)
			.ability(Ability.of("Tag Round", Trigger.SNEAK_RIGHT_CLICK, "Sneak and use to tag the enemy you aim at within 40 blocks for 12s. Your next 6 arrows curve toward it and it takes 25% more damage from you.", TagRound::tag).mana(60).cooldown(10))
			.lore("&7The string hums a note when something is in range.")
			.tier(5).source(Source.CRAFTED).sell(3_600_000).register();
		Costs.of(Recipe.shapeless(TagRound.BOW, 1), "bus_cabling", 8, "charged_capacitor", 3, "enchanted_string", 32, "riftwalker_heartstone", 1)
			.station(Station.ALTAR).gate("slayer", "skeleton:5").register();

		CustomItem.of(Redline.CUTTER, "Redline Cutter", ItemKind.SWORD, Rarity.MYTHIC)
			.look(Look.of(Items.NETHERITE_SWORD).model(Redline.CUTTER))
			.stats(DAMAGE, 600, STRENGTH, 230, CRIT_DAMAGE, 60, ATTACK_SPEED, 25, SPEED, 10)
			.ability(Ability.of("Redline", Trigger.RIGHT_CLICK, "For 8s gain +70 Speed, +50 Attack Speed and +40 Ferocity. You lose 5% of your max health every second and it stops at 25% health. Afterwards you are slowed 40% for 3s.", Redline::overclock).mana(60).cooldown(25))
			.lore("&7The gauge on the spine goes past the red mark.")
			.tier(5).source(Source.CRAFTED).sell(5_000_000).register();
		Costs.of(Recipe.shapeless(Redline.CUTTER, 1), "spent_heat_sink", 12, "charged_capacitor", 3, "late_issue_plating", 10, "warlord_heartstone", 1)
			.station(Station.ALTAR).gate("slayer", "piglin:6").register();
	}

	/** Pieces are built from the same four materials; the heavy frame wants plating, the light one wants cabling. */
	private static void armour(String set, String[] names, Item[] base, ArmorLook worn, Object[][] stat, int[][] cost, String[] bonusCost, String gateType, String gate, boolean wings, String lore) {
		for (int i = 0; i < 4; i++) {
			String id = set + "_" + SLOT[i];
			Look look = Look.of(base[i]).armor(worn).worn(set);
			if (wings && i == 1) {
				look = look.wings();
			}
			CustomItem.of(id, names[i], KIND[i], Rarity.MYTHIC)
				.look(look.model(id))
				.stats(stat[i])
				.set(set)
				.lore(lore)
				.tier(4).source(Source.CRAFTED).sell(2_500_000).register();
			Costs.of(Recipe.shapeless(id, 1), "late_issue_plating", cost[i][0], "spent_heat_sink", cost[i][1], bonusCost[0], cost[i][2], bonusCost[1], cost[i][3])
				.station(Station.ALTAR).gate(gateType, gate).register();
		}
	}

	private static void redoubt() {
		armour(Frames.REDOUBT, new String[] {"Redoubt Helm", "Redoubt Cuirass", "Redoubt Greaves", "Redoubt Treads"}, NETHERITE, ArmorLook.NETHERITE,
			new Object[][] {{HEALTH, 190, DEFENSE, 150, STRENGTH, 35, CRIT_DAMAGE, 20}, {HEALTH, 280, DEFENSE, 220, STRENGTH, 50, CRIT_DAMAGE, 30},
				{HEALTH, 230, DEFENSE, 180, STRENGTH, 42, CRIT_DAMAGE, 25}, {HEALTH, 170, DEFENSE, 130, STRENGTH, 30, CRIT_DAMAGE, 18}},
			new int[][] {{6, 3, 4, 2}, {10, 5, 6, 4}, {8, 4, 5, 3}, {5, 3, 3, 2}}, new String[] {"refined_iron", "enchanted_diamond"}, "slayer", "piglin:6", false,
			"&7Built to be set down and left there.");
		ArmorSet.of(Frames.REDOUBT, "Redoubt Frame")
			.bonus(Gear.FULL_SET, "Planted: after 2s standing still the frame locks to the ground and you gain +180 Defense and +50 Strength until you move. Hex cells circle you.")
			.passive(Gear.FULL_SET, Frames::redoubt)
			.register();
	}

	private static void vane() {
		armour(Frames.VANE, new String[] {"Vane Visor", "Vane Harness", "Vane Leggings", "Vane Boots"}, IRON, ArmorLook.IRON,
			new Object[][] {{HEALTH, 120, DEFENSE, 80, SPEED, 12, CRIT_DAMAGE, 25}, {HEALTH, 175, DEFENSE, 115, SPEED, 18, CRIT_DAMAGE, 35},
				{HEALTH, 145, DEFENSE, 95, SPEED, 15, CRIT_DAMAGE, 30}, {HEALTH, 110, DEFENSE, 72, SPEED, 25, CRIT_DAMAGE, 20}},
			new int[][] {{4, 2, 4, 3}, {7, 3, 6, 5}, {6, 3, 5, 4}, {4, 2, 3, 3}}, new String[] {"bus_cabling", "enchanted_diamond"}, "slayer", "enderman:5", true,
			"&7The fins are for steering. They were never meant to be flown on.");
		ArmorSet.of(Frames.VANE, "Vane Rig")
			.bonus(Gear.FULL_SET, "Slipstream: while you sprint you gain +60 Speed and +35 Crit Damage and leave a bright wake. Thruster fins fold on your back.")
			.passive(Gear.FULL_SET, Frames::vane)
			.register();
	}

	private static void relics() {
		CustomItem.of(FieldRelics.CELL, "Reserve Cell", ItemKind.RELIC, Rarity.MYTHIC)
			.look(Look.of(Items.AMETHYST_SHARD).model(FieldRelics.CELL))
			.stats(INTELLIGENCE, 150, ABILITY_DAMAGE, 12)
			.ability(Ability.of("Spare Charge", Trigger.PASSIVE, "Once every 30s an ability you cast costs no mana, and your ability hits deal +50% for the next 3s.", Gear::onEvents))
			.lore("&7Sealed. Do not open until needed.")
			.stack(1).tier(5).source(Source.CRAFTED).sell(4_000_000).register();
		Costs.of(Recipe.shapeless(FieldRelics.CELL, 1), "charged_capacitor", 4, "spent_heat_sink", 4, "refined_redstone", 8)
			.station(Station.ALTAR).gate("collection", "redstone:7").register();
		CustomItem.of(FieldRelics.LAMP, "Failsafe Lamp", ItemKind.RELIC, Rarity.MYTHIC)
			.look(Look.of(Items.GLOWSTONE_DUST).model(FieldRelics.LAMP))
			.stats(HEALTH, 90, DEFENSE, 50)
			.ability(Ability.of("Last Light", Trigger.PASSIVE, "At 40% health or less you deal 25% more damage and take 15% less. Embers rise off you while it burns.", Gear::onEvents))
			.lore("&7It stays dark until it is needed.")
			.stack(1).tier(5).source(Source.CRAFTED).sell(3_500_000).register();
		Costs.of(Recipe.shapeless(FieldRelics.LAMP, 1), "late_issue_plating", 6, "bus_cabling", 6, "deepsworn_heartstone", 1)
			.station(Station.ALTAR).gate("slayer", "warden:2").register();
	}
}
