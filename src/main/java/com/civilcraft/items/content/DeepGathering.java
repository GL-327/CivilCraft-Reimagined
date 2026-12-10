package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FARMING_FORTUNE;
import static com.civilcraft.stats.Stat.FISHING_SPEED;
import static com.civilcraft.stats.Stat.FORAGING_FORTUNE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_SPEED;
import static com.civilcraft.stats.Stat.SEA_CREATURE_CHANCE;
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
import com.civilcraft.items.ability.deepgather.Canopy;
import com.civilcraft.items.ability.deepgather.Fields;
import com.civilcraft.items.ability.deepgather.Rigs;
import com.civilcraft.items.ability.deepgather.Seams;
import com.civilcraft.items.ability.deepgather.Soundings;
import com.civilcraft.items.ability.slayer.Gear;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * The top of the gathering skills. The copies still hold what their voids held, so MFLUX built survey and extraction kit for itself
 * and the long-serving gatherers built more from what the deep copies grow. Eight tools, two sets, two relics and four parts.
 */
final class DeepGathering {
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	private static final String[] PIECE = {"helmet", "chestplate", "leggings", "boots"};
	private static final String SAMPLE = "core_sample";
	private static final String LENS = "growth_lens";
	private static final String CABLE = "rigging_cable";
	private static final String DIAL = "tide_dial";

	private DeepGathering() {
	}

	static void register() {
		Seams.init();
		Fields.init();
		Canopy.init();
		Soundings.init();
		Rigs.init();
		parts();
		mining();
		farming();
		foraging();
		fishing();
		set(Rigs.SEAMWARDEN, 0x35527F, new String[] {"Seamwarden Visor", "Seamwarden Plate", "Seamwarden Greaves", "Seamwarden Boots"}, "&7It hears the rock before the rock moves.",
			new Object[] {HEALTH, DEFENSE, MINING_FORTUNE, MINING_SPEED}, new int[][] {{160, 225, 190, 150}, {95, 140, 115, 90}, {42, 60, 50, 38}, {55, 80, 66, 50}},
			SAMPLE, "enchanted_diamond", "enchanted_obsidian", "diamond:7");
		ArmorSet.of(Rigs.SEAMWARDEN, "Seamwarden")
			.bonus(Gear.FULL_SET, "Bedrock Ear: below y 60 and out of the sky you gain +50 Mining Fortune and a ring rolls out from your feet.", MINING_SPEED, 60, DEFENSE, 40)
			.passive(Gear.FULL_SET, Rigs::seamwarden)
			.register();
		set(Rigs.LAMPWRIGHT, 0xB98A4E, new String[] {"Lampwright Hat", "Lampwright Coat", "Lampwright Leggings", "Lampwright Boots"}, "&7The pockets are full of seed and the buckle is a small sun.",
			new Object[] {HEALTH, DEFENSE, FARMING_FORTUNE, SPEED}, new int[][] {{160, 225, 190, 150}, {95, 140, 115, 90}, {42, 60, 50, 38}, {5, 8, 6, 4}},
			LENS, "enchanted_wheat", "enchanted_pumpkin", "wheat:7");
		ArmorSet.of(Rigs.LAMPWRIGHT, "Lampwright")
			.bonus(Gear.FULL_SET, "Long Day: within 5 blocks of a crop you gain +45 Farming Fortune. Young crops within 4 blocks grow a stage every 10s.", FARMING_FORTUNE, 30, HEALTH, 40)
			.passive(Gear.FULL_SET, Rigs::lampwright)
			.register();
		relics();
		ItemTags.file("Deep survey kit | Survey desk issue", Seams.PICK, Seams.DRILL, Soundings.ROD, Soundings.WHEEL, Rigs.SEAMWARDEN, SAMPLE, DIAL, Rigs.STYLUS);
		ItemTags.file("Field-made kit | Long-service gatherers", Fields.HOE, Fields.SICKLE, Canopy.AXE, Canopy.ADZE, Rigs.LAMPWRIGHT, LENS, CABLE, Rigs.GLASS);
	}

	private static void part(String id, String name, Item base, String lore, long sell, String gate, Object... cost) {
		CustomItem.of(id, name, ItemKind.MATERIAL, Rarity.EPIC)
			.look(Look.of(base).model("flat/" + id))
			.lore(lore)
			.source(Source.CRAFTED).sell(sell).register();
		Costs.of(Recipe.shapeless(id, 1), cost).gate("collection", gate).register();
	}

	private static void parts() {
		part(SAMPLE, "Core Sample", Items.AMETHYST_SHARD, "&7A cylinder of rock lifted whole. Every layer in it is from a different year.", 30_000, "diamond:7",
			"enchanted_diamond", 16, "enchanted_obsidian", 8, "enchanted_redstone", 32);
		part(LENS, "Growth Lens", Items.EMERALD, "&7Ground for a lamp. The seedlings lean toward it from across the room.", 30_000, "pumpkin:5",
			"enchanted_pumpkin", 16, "enchanted_carrot", 16, "enchanted_sugar_cane", 16);
		part(CABLE, "Rigging Cable", Items.LEAD, "&7Braided for a load it never met. It still holds.", 30_000, "spruce:5",
			"enchanted_string", 32, "enchanted_spruce", 16, "refined_iron", 1);
		part(DIAL, "Tide Dial", Items.CLOCK, "&7One hand shows the tide. The other shows a tide that has not come.", 30_000, "brine_scale:5",
			"enchanted_salmon", 16, "brine_scale", 64, "refined_gold", 1);
	}

	private static CustomItem tool(String id, String name, ItemKind kind, Rarity rarity, Item base, String lore, Object... stats) {
		return CustomItem.of(id, name, kind, rarity).look(Look.of(base).model(id)).lore(lore).stats(stats);
	}

	private static void finish(CustomItem item, int tier, long sell, String station, String gate, String id, Object... cost) {
		item.tier(tier).source(Source.CRAFTED).sell(sell).register();
		Recipe recipe = Costs.of(Recipe.shapeless(id, 1), cost).gate("collection", gate);
		(station == null ? recipe : recipe.station(Station.ALTAR)).register();
	}

	private static void mining() {
		finish(tool(Seams.PICK, "Faultmap Pick", ItemKind.PICKAXE, Rarity.LEGENDARY, Items.NETHERITE_PICKAXE, "&7The paper on the side has never run out. It has never been blank either.",
				MINING_SPEED, 400, MINING_FORTUNE, 180)
			.ability(Ability.of("Follow the Seam", Trigger.PASSIVE, "Breaking an ore breaks up to 18 more of the same ore joined to it, one every 2 ticks.", Gear::onEvents).cooldown(1))
			.ability(Ability.of("Survey Pulse", Trigger.RIGHT_CLICK, "Sends a wave out to 20 blocks. Every ore it reaches is marked for 15s and gives +60 Mining Fortune.", Seams::survey).mana(70).cooldown(30)),
			4, 2_400_000, "alt", "diamond:7", Seams.PICK, "daniels_pickaxe", 1, SAMPLE, 6, "refined_diamond", 2, "enchanted_redstone", 64);
		finish(tool(Seams.DRILL, "Coring Drill", ItemKind.PICKAXE, Rarity.MYTHIC, Items.NETHERITE_PICKAXE, "&7It was built to bring up a sample. It brings up all of it.",
				MINING_SPEED, 560, MINING_FORTUNE, 240)
			.ability(Ability.of("Bore", Trigger.RIGHT_CLICK, "Bores a shaft up to 28 blocks along the face you look at, a block a tick. Only rock you could break by hand. The whole core goes into your pack.",
				Seams::bore).mana(90).cooldown(25)),
			5, 5_000_000, "alt", "obsidian:6", Seams.DRILL, Seams.PICK, 1, SAMPLE, 12, "refined_diamond", 4, "enchanted_obsidian", 64);
	}

	private static void farming() {
		finish(tool(Fields.HOE, "Growlamp Hoe", ItemKind.HOE, Rarity.LEGENDARY, Items.NETHERITE_HOE, "&7Nothing in the field is allowed to be behind.",
				FARMING_FORTUNE, 190)
			.ability(Ability.of("Replant", Trigger.PASSIVE, "Harvesting a ripe crop replants it from its own drops.", Gear::onEvents))
			.ability(Ability.of("Ripen", Trigger.RIGHT_CLICK, "A wave of lamp light crosses the field. Every young crop within 9 blocks grows to full. Harvesting pays as usual.", Fields::ripen).mana(60).cooldown(20)),
			4, 2_200_000, "alt", "wheat:7", Fields.HOE, "bountiful_hoe", 1, LENS, 6, "enchanted_pumpkin", 64, "enchanted_carrot", 64);
		finish(tool(Fields.SICKLE, "Vault Sickle", ItemKind.HOE, Rarity.MYTHIC, Items.NETHERITE_HOE, "&7The door on the handle has never been opened from the outside.",
				FARMING_FORTUNE, 260, SPEED, 10)
			.ability(Ability.of("Seed Vault", Trigger.PASSIVE, "Every crop cut with it puts one of its seeds in the vault, up to 192.", Gear::onEvents))
			.ability(Ability.of("Sow the Vault", Trigger.RIGHT_CLICK, "Plants vault seed on bare farmland within 7 blocks, nearest first, in rings you can watch.", Fields::sow).mana(50).cooldown(15)),
			5, 4_600_000, "alt", "pumpkin:5", Fields.SICKLE, Fields.HOE, 1, LENS, 10, "enchanted_wheat", 64, "refined_iron", 4);
	}

	private static void foraging() {
		finish(tool(Canopy.AXE, "Rigline Axe", ItemKind.TOOL_AXE, Rarity.LEGENDARY, Items.NETHERITE_AXE, "&7The rope goes up first. The tree follows it down.",
				FORAGING_FORTUNE, 170, MINING_SPEED, 220)
			.ability(Ability.of("Rigged Fell", Trigger.PASSIVE, "Breaking a log fells up to 32 joined logs from the crown down. They ride a line into your pack.", Gear::onEvents).cooldown(1))
			.ability(Ability.of("Ride the Line", Trigger.RIGHT_CLICK, "Rigs a rope to a tree up to 24 blocks away. Up to 64 of its logs come down it into your pack.", Canopy::rig).mana(50).cooldown(14)),
			4, 2_300_000, "alt", "oak:7", Canopy.AXE, "timberfall_axe", 1, CABLE, 6, "enchanted_oak", 64, "enchanted_spruce", 64);
		finish(tool(Canopy.ADZE, "Resin Adze", ItemKind.TOOL_AXE, Rarity.MYTHIC, Items.NETHERITE_AXE, "&7Warm in the hand. The tank is never quite full and never quite empty.",
				FORAGING_FORTUNE, 230, MINING_SPEED, 300)
			.ability(Ability.of("Sap Flow", Trigger.PASSIVE, "Each log broken within 3s of the last adds +10 Foraging Fortune, up to +100.", Gear::onEvents))
			.ability(Ability.of("Tap", Trigger.RIGHT_CLICK, "Taps the tree in front of you. Every log in it gives +100 Foraging Fortune for 20s.", Canopy::tap).mana(60).cooldown(30)),
			5, 4_800_000, "alt", "spruce:5", Canopy.ADZE, Canopy.AXE, 1, CABLE, 10, "enchanted_spruce", 64, "enchanted_string", 32);
	}

	private static void fishing() {
		finish(tool(Soundings.ROD, "Sounding Rod", ItemKind.FISHING_ROD, Rarity.LEGENDARY, Items.FISHING_ROD, "&7It does not wait for a bite. It asks what is down there.",
				FISHING_SPEED, 90, SEA_CREATURE_CHANCE, 14, DAMAGE, 320, STRENGTH, 120)
			.ability(Ability.of("Sound", Trigger.RIGHT_CLICK, "With the bobber in water: a ping shows what swims below and draws a shoal of 5 catches to you. Each counts as a catch.", Soundings::sound).mana(60).cooldown(40)),
			4, 2_400_000, "alt", "brine_scale:5", Soundings.ROD, "magmaweave_rod", 1, DIAL, 6, "brine_scale", 128, "abyssal_ink", 2);
		finish(tool(Soundings.WHEEL, "Tidewheel Rod", ItemKind.FISHING_ROD, Rarity.MYTHIC, Items.FISHING_ROD, "&7The dial is always set to a tide an hour from now.",
				FISHING_SPEED, 120, SEA_CREATURE_CHANCE, 18, DAMAGE, 450, STRENGTH, 160)
			.ability(Ability.of("Tide Table", Trigger.PASSIVE, "Each catch within 30s of the last adds +6 Fishing Speed, up to +60.", Gear::onEvents))
			.ability(Ability.of("Slack Tide", Trigger.RIGHT_CLICK, "With the bobber in water: stills the water around it for 20s. +120 Fishing Speed and +6 Sea Creature Chance.", Soundings::slack).mana(50).cooldown(45)),
			5, 4_900_000, "alt", "magma_scale:5", Soundings.WHEEL, Soundings.ROD, 1, DIAL, 10, "enchanted_salmon", 64, "molten_fin", 4);
	}

	private static void set(String set, int dye, String[] titles, String lore, Object[] columns, int[][] values, String part, String second, String third, String gate) {
		int[] k = {3, 5, 4, 2};
		for (int i = 0; i < 4; i++) {
			String id = set + "_" + PIECE[i];
			Look look = Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, dye);
			look = i == 0 ? look.model(id) : look.worn(set).model(id);
			if (i == 1) {
				look = look.wings();
			}
			Object[] stats = new Object[8];
			for (int c = 0; c < 4; c++) {
				stats[c * 2] = columns[c];
				stats[c * 2 + 1] = values[c][i];
			}
			CustomItem.of(id, titles[i], KIND[i], Rarity.LEGENDARY).look(look).stats(stats).set(set).lore(lore)
				.tier(4).source(Source.CRAFTED).sell(700_000L + 120_000L * k[i]).register();
			Costs.of(Recipe.shapeless(id, 1), part, k[i], second, 4 * k[i], third, 4 * k[i]).station(Station.ALTAR).gate("collection", gate).register();
		}
	}

	private static void relic(String id, String name, Rarity rarity, Item base, String lore, String effect, Object[] cost, Object... stats) {
		CustomItem.of(id, name, ItemKind.RELIC, rarity).look(Look.of(base).model(id)).stats(stats).lore(lore, "&7" + effect)
			.tier(4).source(Source.CRAFTED).sell(150_000).register();
		Costs.of(Recipe.shapeless(id, 1), cost).register();
	}

	private static void relics() {
		relic(Rigs.STYLUS, "Strata Stylus", Rarity.EPIC, Items.AMETHYST_SHARD, "&7It writes one line a day. The line is a layer of rock.",
			"Each ore you mine adds +6 Mining Fortune for 10s, up to five times.", new Object[] {SAMPLE, 2, "enchanted_gold", 8, "refined_gold", 1}, MINING_FORTUNE, 25, MINING_SPEED, 40);
		relic(Rigs.GLASS, "Weather Glass", Rarity.EPIC, Items.CLOCK, "&7The needle has never pointed at fair.",
			"In rain you gain +20 Foraging Fortune, +20 Farming Fortune and +12 Fishing Speed.", new Object[] {DIAL, 1, LENS, 1, CABLE, 1, "enchanted_diamond", 4},
			FORAGING_FORTUNE, 12, FARMING_FORTUNE, 12, FISHING_SPEED, 8);
	}
}
