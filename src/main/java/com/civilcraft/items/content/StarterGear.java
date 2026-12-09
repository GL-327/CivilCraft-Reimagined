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
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.ability.BowShots;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.starter.StarterAbilities;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** G1 combat gear: the Wildstalker and Ironbark sets, the Feral Blade and the Ashwood Bow. */
final class StarterGear {
	private static final int WILD_COLOUR = 0x6B4F2A;
	private static final int KINDS = 4;

	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	private static final Item[] IRON = {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS};

	private StarterGear() {
	}

	static void register() {
		StarterAbilities.init();
		BowShots.init();
		wildstalker();
		ironbark();
		weapons();
	}

	private static void wildstalker() {
		String[] ids = {"wildstalker_helmet", "wildstalker_chestplate", "wildstalker_leggings", "wildstalker_boots"};
		String[] names = {"Wildstalker Hood", "Wildstalker Jerkin", "Wildstalker Leggings", "Wildstalker Boots"};
		int[][] stats = {{33, 22, 3, 1, 3}, {48, 32, 5, 2, 5}, {39, 26, 4, 1, 4}, {30, 20, 3, 1, 3}};
		Object[][] cost = {
			{"feral_essence", 64, "enchanted_string", 4},
			{"feral_essence", 96, "enchanted_string", 6, "enchanted_bone", 2},
			{"feral_essence", 80, "enchanted_string", 5, "enchanted_bone", 1},
			{"feral_essence", 48, "enchanted_string", 3}};
		for (int i = 0; i < KINDS; i++) {
			CustomItem.of(ids[i], names[i], KIND[i], Rarity.UNCOMMON)
				.look(Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, WILD_COLOUR).trim("wild", "copper").worn("wildstalker"))
				.stats(HEALTH, stats[i][0], DEFENSE, stats[i][1], STRENGTH, stats[i][2], CRIT_CHANCE, stats[i][3], CRIT_DAMAGE, stats[i][4])
				.set("wildstalker")
				.lore("&7Cut from hides that did not stay down.")
				.tier(1).source(Source.CRAFTED).sell(3_000).register();
			Costs.of(Recipe.shapeless(ids[i], 1), cost[i]).gate("collection", "feral_essence:3").register();
		}
		ArmorSet.of("wildstalker", "Wildstalker")
			.bonus(Gear.FULL_SET, "Scent of Prey: killing a tiered mob gives +3 Strength for 20s, stacking up to 5 times.")
			.register();
	}

	private static void ironbark() {
		String[] ids = {"ironbark_helmet", "ironbark_chestplate", "ironbark_leggings", "ironbark_boots"};
		String[] names = {"Ironbark Helm", "Ironbark Plate", "Ironbark Greaves", "Ironbark Sabatons"};
		int[][] stats = {{40, 29}, {58, 42}, {47, 34}, {35, 25}};
		int[][] cost = {{3, 2, 4}, {5, 3, 6}, {4, 3, 5}, {3, 2, 3}};
		for (int i = 0; i < KINDS; i++) {
			CustomItem.of(ids[i], names[i], KIND[i], Rarity.UNCOMMON)
				.look(Look.of(IRON[i]).armor(ArmorLook.IRON).trim("rib", "copper").worn("ironbark"))
				.stats(HEALTH, stats[i][0], DEFENSE, stats[i][1])
				.set("ironbark")
				.lore("&7Iron plate over a core of old oak.")
				.tier(1).source(Source.CRAFTED).sell(4_000).register();
			Costs.of(Recipe.shapeless(ids[i], 1), "enchanted_iron", cost[i][0], "enchanted_oak", cost[i][1], "enchanted_cobblestone", cost[i][2])
				.gate("collection", "iron:4").register();
		}
		ArmorSet.of("ironbark", "Ironbark")
			.bonus(Gear.FULL_SET, "Bark Skin: hits taken while sneaking are reduced by 30%.")
			.register();
	}

	private static void weapons() {
		CustomItem.of("feral_blade", "Feral Blade", ItemKind.SWORD, Rarity.UNCOMMON)
			.look(Look.of(Items.IRON_SWORD))
			.stats(DAMAGE, 75, STRENGTH, 30, CRIT_DAMAGE, 10)
			.ability(Ability.of("Feral Rend", Trigger.ON_HIT, "Every 4th hit on the same target deals +50% damage.", StarterAbilities::feralRend))
			.lore("&7Standard issue. Keeps its edge longer than it should.")
			.tier(1).source(Source.CRAFTED).sell(8_000).register();
		Costs.of(Recipe.shapeless("feral_blade", 1), "feral_essence", 128, "enchanted_iron", 2, "minecraft:stick", 1)
			.gate("collection", "feral_essence:2").register();

		CustomItem.of("ashwood_bow", "Ashwood Bow", ItemKind.BOW, Rarity.UNCOMMON)
			.look(Look.of(Items.BOW))
			.stats(DAMAGE, 70, STRENGTH, 25, CRIT_DAMAGE, 15)
			.ability(Ability.of("Split Draw", Trigger.PASSIVE, "Fully charged shots fire 2 extra arrows at 60% damage in a 10 degree fan.", Gear::onEvents))
			.lore("&7Strung tight enough to shake in the hand.")
			.tier(1).source(Source.CRAFTED).sell(8_000).register();
		Costs.of(Recipe.shapeless("ashwood_bow", 1), "enchanted_oak", 2, "enchanted_string", 3, "enchanted_bone", 1)
			.gate("collection", "bone:3").register();
	}
}
