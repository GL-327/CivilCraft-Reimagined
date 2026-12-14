package com.civilcraft.items.content;

import static com.civilcraft.items.content.GatherArmor.v;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_SPEED;

import com.civilcraft.items.Ability;
import com.civilcraft.items.ArmorSet;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Station;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.ability.gather.MiningAbilities;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.content.GatherArmor.Piece;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import net.minecraft.world.item.Items;

/** The mining line: three pickaxes and the Prospector and Deepdelver sets. */
final class MiningGear {
	private static final Stat[] COLUMNS = {HEALTH, DEFENSE, MINING_FORTUNE, MINING_SPEED};

	private MiningGear() {
	}

	static void register() {
		MiningAbilities.init();
		pickaxes();
		prospector();
		deepdelver();
	}

	private static void pickaxes() {
		CustomItem.of("tempered_pickaxe", "Tempered Pickaxe", ItemKind.PICKAXE, Rarity.UNCOMMON)
			.look(Look.of(Items.IRON_PICKAXE))
			.stats(MINING_SPEED, 60, MINING_FORTUNE, 25)
			.ability(Ability.of("Ore Sense", Trigger.PASSIVE, "10% per ore broken: every ore of the same type within 4 blocks glows for 5s.", Gear::onEvents))
			.upgraded("Kerrite-Shod", StatMap.of(MINING_SPEED, 85, MINING_FORTUNE, 38))
			.lore("&7It hums when it is near something worth finding.")
			.tier(1).source(Source.CRAFTED).sell(5_000).register();
		Costs.of(Recipe.shapeless("tempered_pickaxe", 1), "enchanted_iron", 3, "enchanted_coal", 2, "minecraft:stick", 2)
			.gate("collection", "iron:3").register();
		Costs.of(Recipe.upgrade("tempered_pickaxe"), "pure_kerrite", 2, "pure_orrel", 1).gate("collection", "elements:3").register();

		CustomItem.of("seismic_pickaxe", "Seismic Pickaxe", ItemKind.PICKAXE, Rarity.RARE)
			.look(Look.of(Items.DIAMOND_PICKAXE).glint())
			.stats(MINING_SPEED, 150, MINING_FORTUNE, 60)
			.ability(Ability.of("Fault Line", Trigger.SNEAK_RIGHT_CLICK, "For 10s each block you break also breaks the next 2 blocks straight behind it (same or lower hardness, never containers or protected blocks).",
				MiningAbilities::faultLineCast).mana(40).cooldown(30))
			.upgraded("Quark-Cored", StatMap.of(MINING_SPEED, 200, MINING_FORTUNE, 85))
			.lore("&7The rock starts cracking a moment before it lands.")
			.tier(2).source(Source.CRAFTED).sell(25_000).register();
		Costs.of(Recipe.shapeless("seismic_pickaxe", 1), "tempered_pickaxe", 1, "enchanted_diamond", 4, "enchanted_redstone", 8, "enchanted_obsidian", 2)
			.gate("collection", "diamond:4").register();
		Costs.of(Recipe.upgrade("seismic_pickaxe"), "pure_quarkite", 1, "pure_marrowstone", 2, "pure_lumenite", 1).gate("collection", "elements:5").register();

		CustomItem.of("daniels_pickaxe", "Daniel's Pickaxe", ItemKind.PICKAXE, Rarity.LEGENDARY)
			.look(Look.of(Items.DIAMOND_PICKAXE).model("daniels_pickaxe"))
			.stats(MINING_SPEED, 280, MINING_FORTUNE, 130)
			.ability(Ability.of("Vein Memory", Trigger.PASSIVE, "Breaking an ore also breaks up to 7 connected blocks of the same ore, one every 2 ticks.", Gear::onEvents).cooldown(1))
			.ability(Ability.of("Mother Lode", Trigger.RIGHT_CLICK, "For 20s every ore of the type you last mined within 24 blocks glows through walls and gives +50 Mining Fortune. A gold beam leads you to the nearest one.",
				MiningAbilities::motherLode).mana(60).cooldown(60))
			.upgraded("Nullbound", StatMap.of(MINING_SPEED, 340, MINING_FORTUNE, 160))
			.lore("&7Daniel swears it finds the same vein twice.")
			.tier(3).source(Source.CRAFTED).sell(900_000).register();
		Costs.of(Recipe.shapeless("daniels_pickaxe", 1), "seismic_pickaxe", 1, "refined_diamond", 1, "refined_gold", 1, "colossus_heartrock", 4, "enchanted_redstone", 64)
			.station(Station.ALTAR).gate("collection", "diamond:7").register();
		Costs.of(Recipe.upgrade("daniels_pickaxe"), "pure_nullium", 1, "pure_quarkite", 1).gate("collection", "elements:6").register();
	}

	private static void prospector() {
		GatherArmor.register("prospector", Rarity.UNCOMMON, 1, 6_000, COLUMNS, GatherArmor.looks(GatherArmor.LEATHER, 0x9C7A4E, null, null), "&7Every seam is somebody's lucky day.", "coal:3",
			new Piece("prospector_helmet", "Prospector Cap", v(13, 9, 9, 9), new Object[] {"enchanted_cobblestone", 6, "enchanted_coal", 3}),
			new Piece("prospector_chestplate", "Prospector Vest", v(19, 13, 13, 13), new Object[] {"enchanted_cobblestone", 8, "enchanted_coal", 4, "enchanted_iron", 2}),
			new Piece("prospector_leggings", "Prospector Trousers", v(16, 10, 10, 10), new Object[] {"enchanted_cobblestone", 7, "enchanted_coal", 3, "enchanted_iron", 1}),
			new Piece("prospector_boots", "Prospector Boots", v(12, 8, 8, 8), new Object[] {"enchanted_cobblestone", 4, "enchanted_coal", 2}));
		ArmorSet.of("prospector", "Prospector")
			.bonus(Gear.FULL_SET, "Glimmer Seam: each ore mined has a 2% chance to leave a glimmer of that ore for 6s. Punch it 3 times for 8 extra of the ore's drop.")
			.register();
	}

	private static void deepdelver() {
		GatherArmor.register("deepdelver", Rarity.RARE, 2, 50_000, COLUMNS, GatherArmor.looks(GatherArmor.IRON, null, "eye", "lapis"), "&7The deeper it goes, the more it hears.", "obsidian:4",
			new Piece("deepdelver_helmet", "Deepdelver Helm", v(24, 17, 20, 17),
				new Object[] {"prospector_helmet", 1, "enchanted_diamond", 6, "enchanted_obsidian", 4, "enchanted_redstone", 8}),
			new Piece("deepdelver_chestplate", "Deepdelver Harness", v(35, 26, 29, 26),
				new Object[] {"prospector_chestplate", 1, "enchanted_diamond", 10, "enchanted_obsidian", 6, "enchanted_redstone", 12}),
			new Piece("deepdelver_leggings", "Deepdelver Greaves", v(29, 21, 23, 21),
				new Object[] {"prospector_leggings", 1, "enchanted_diamond", 8, "enchanted_obsidian", 5, "enchanted_redstone", 10}),
			new Piece("deepdelver_boots", "Deepdelver Treads", v(22, 16, 18, 16),
				new Object[] {"prospector_boots", 1, "enchanted_diamond", 5, "enchanted_obsidian", 3, "enchanted_redstone", 6}));
		ArmorSet.of("deepdelver", "Deepdelver")
			.bonus(Gear.FULL_SET, "Sonar Pick: every 40th ore mined sends out a sonar pulse of radius 12. Ores inside glow through walls for 8s and give +30 Mining Fortune.")
			.register();
	}
}
