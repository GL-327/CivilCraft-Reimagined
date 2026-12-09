package com.civilcraft.items.content;

import static com.civilcraft.items.content.GatherArmor.v;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FARMING_FORTUNE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.SPEED;

import com.civilcraft.items.Ability;
import com.civilcraft.items.ArmorLook;
import com.civilcraft.items.ArmorSet;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Station;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.ability.gather.FarmAbilities;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.content.GatherArmor.Piece;
import com.civilcraft.stats.Stat;
import net.minecraft.world.item.Items;

/** The farming line: two hoes, Garden Heart Overalls and the Tiller and Harvestwarden sets. */
final class FarmingGear {
	private static final Stat[] COLUMNS = {HEALTH, DEFENSE, FARMING_FORTUNE, SPEED};

	private FarmingGear() {
	}

	static void register() {
		FarmAbilities.init();
		hoes();
		tiller();
		harvestwarden();
		overalls();
	}

	private static void hoes() {
		CustomItem.of("furrow_hoe", "Furrow Hoe", ItemKind.HOE, Rarity.UNCOMMON)
			.look(Look.of(Items.IRON_HOE))
			.stats(FARMING_FORTUNE, 30)
			.ability(Ability.of("Replant", Trigger.PASSIVE, "Harvesting a mature crop replants it from its own drops.", Gear::onEvents))
			.lore("&7The row is sown again before you turn around.")
			.tier(1).source(Source.CRAFTED).sell(3_000).register();
		Costs.of(Recipe.shapeless("furrow_hoe", 1), "enchanted_wheat", 3, "enchanted_sugar_cane", 2, "minecraft:stick", 2)
			.gate("collection", "wheat:3").register();

		CustomItem.of("bountiful_hoe", "Bountiful Hoe", ItemKind.HOE, Rarity.RARE)
			.look(Look.of(Items.DIAMOND_HOE).glint())
			.stats(FARMING_FORTUNE, 75)
			.ability(Ability.of("Furrow Sweep", Trigger.PASSIVE, "Breaking a mature crop also harvests and replants mature crops of the same type in the 3x3 around it.", Gear::onEvents))
			.ability(Ability.of("Tally", Trigger.PASSIVE, "+1 Farming Fortune per 2,000 crops broken with this hoe, up to +25.", Gear::onEvents))
			.lore("&7It keeps count so you do not have to.")
			.tier(2).source(Source.CRAFTED).sell(23_000).register();
		Costs.of(Recipe.shapeless("bountiful_hoe", 1), "furrow_hoe", 1, "enchanted_pumpkin", 8, "enchanted_wheat", 8, "enchanted_carrot", 8, "enchanted_sugar_cane", 8)
			.gate("collection", "pumpkin:5").register();
	}

	private static void tiller() {
		GatherArmor.register("tiller", Rarity.UNCOMMON, 1, 6_000, COLUMNS, GatherArmor.looks(GatherArmor.LEATHER, 0xC8A96B, null, null), "&7Sun-faded and field-worn.", "carrot:3",
			new Piece("tiller_helmet", "Tiller's Straw Hat", v(13, 9, 9, 2), new Object[] {"enchanted_wheat", 3, "enchanted_carrot", 3}),
			new Piece("tiller_chestplate", "Tiller's Smock", v(19, 13, 13, 3), new Object[] {"enchanted_wheat", 5, "enchanted_carrot", 4, "enchanted_pumpkin", 1}),
			new Piece("tiller_leggings", "Tiller's Breeches", v(16, 10, 10, 3), new Object[] {"enchanted_wheat", 4, "enchanted_carrot", 4}),
			new Piece("tiller_boots", "Tiller's Clogs", v(12, 8, 8, 2), new Object[] {"enchanted_wheat", 2, "enchanted_sugar_cane", 3}));
		ArmorSet.of("tiller", "Tiller")
			.bonus(Gear.FULL_SET, "Murmuration: every 200 crops harvested, 6 crows swoop over the 5x5 around you, harvesting and replanting its mature crops. The drops go to you.")
			.register();
	}

	private static void harvestwarden() {
		GatherArmor.register("harvestwarden", Rarity.RARE, 2, 50_000, COLUMNS, GatherArmor.looks(GatherArmor.GOLD, null, "wild", "emerald"), "&7Keeps the fields through the longest night.", "carrot:5",
			new Piece("harvestwarden_helmet", "Harvestwarden Hood", v(24, 17, 20, 4),
				new Object[] {"tiller_helmet", 1, "enchanted_pumpkin", 12, "enchanted_wheat", 12, "enchanted_carrot", 8}),
			new Piece("harvestwarden_chestplate", "Harvestwarden Coat", v(35, 26, 29, 6),
				new Object[] {"tiller_chestplate", 1, "enchanted_pumpkin", 20, "enchanted_wheat", 20, "enchanted_carrot", 12}),
			new Piece("harvestwarden_leggings", "Harvestwarden Leggings", v(29, 21, 23, 6),
				new Object[] {"tiller_leggings", 1, "enchanted_pumpkin", 16, "enchanted_wheat", 16, "enchanted_carrot", 10}),
			new Piece("harvestwarden_boots", "Harvestwarden Boots", v(22, 16, 18, 4),
				new Object[] {"tiller_boots", 1, "enchanted_pumpkin", 10, "enchanted_wheat", 10, "enchanted_sugar_cane", 12}));
		ArmorSet.of("harvestwarden", "Harvestwarden")
			.bonus(Gear.FULL_SET, "Harvest Moon: at night +40 Farming Fortune, and a pale moon hovers above you.")
			.passive(Gear.FULL_SET, FarmAbilities::harvestMoon)
			.register();
	}

	private static void overalls() {
		CustomItem.of("garden_heart_overalls", "Garden Heart Overalls", ItemKind.LEGGINGS, Rarity.LEGENDARY)
			.look(Look.of(Items.LEATHER_LEGGINGS).armor(ArmorLook.LEATHER, 0x3B6EA8).trim("wild", "emerald").worn("garden_heart_overalls").glint())
			.stats(HEALTH, 125, DEFENSE, 85, FARMING_FORTUNE, 120, SPEED, 15)
			.ability(Ability.of("Heartbeat Bloom", Trigger.PASSIVE, "If you harvested a crop in the last 8s, a green pulse advances every crop within 5 blocks by one growth stage.", FarmAbilities::heartbeat).cooldown(8))
			.ability(Ability.of("Harvest Combo", Trigger.PASSIVE, "Each crop harvested within 1s of the last adds +1 Farming Fortune (max +40), reset after 2s idle.", Gear::onEvents))
			.lore("&7The pockets are full of seed however often you empty them.")
			.tier(3).source(Source.CRAFTED).sell(300_000).register();
		Costs.of(Recipe.shapeless("garden_heart_overalls", 1), "harvestwarden_leggings", 1, "enchanted_wheat", 64, "enchanted_pumpkin", 64, "enchanted_carrot", 64,
			"enchanted_sugar_cane", 64, "thorn_bloom", 8, "mire_core", 2)
			.station(Station.ALTAR).gate("collection", "wheat:7").register();
	}
}
