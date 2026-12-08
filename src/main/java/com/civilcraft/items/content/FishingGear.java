package com.civilcraft.items.content;

import static com.civilcraft.items.content.GatherArmor.v;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FISHING_SPEED;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.SEA_CREATURE_CHANCE;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.Ability;
import com.civilcraft.items.ArmorSet;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.ability.gather.FishAbilities;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.content.GatherArmor.Piece;
import com.civilcraft.stats.Stat;
import net.minecraft.world.item.Items;

/** The fishing line: four rods and the Angler and Tideborn sets. */
final class FishingGear {
	private static final Stat[] ANGLER = {HEALTH, DEFENSE, FISHING_SPEED, SEA_CREATURE_CHANCE};
	private static final Stat[] TIDEBORN = {HEALTH, DEFENSE, FISHING_SPEED, SEA_CREATURE_CHANCE, STRENGTH};

	private FishingGear() {
	}

	static void register() {
		FishAbilities.init();
		rods();
		angler();
		tideborn();
	}

	private static void rods() {
		CustomItem.of("riverglass_rod", "Riverglass Rod", ItemKind.FISHING_ROD, Rarity.UNCOMMON)
			.look(Look.of(Items.FISHING_ROD))
			.stats(FISHING_SPEED, 20, SEA_CREATURE_CHANCE, 3, DAMAGE, 30)
			.ability(Ability.of("Clear Water", Trigger.PASSIVE, "1s before a bite the bobber glows and a ripple ring spreads. +10% Fishing XP.", Gear::onEvents))
			.lore("&7You can see the fish through it. They can see you too.")
			.tier(1).source(Source.CRAFTED).sell(3_500).register();
		Costs.of(Recipe.shapeless("riverglass_rod", 1), "enchanted_cod", 2, "enchanted_string", 2, "minecraft:stick", 3)
			.gate("collection", "cod:3").register();

		CustomItem.of("tidecaller_rod", "Tidecaller Rod", ItemKind.FISHING_ROD, Rarity.RARE)
			.look(Look.of(Items.FISHING_ROD).tint(0x2FA3C7).glint())
			.stats(FISHING_SPEED, 50, SEA_CREATURE_CHANCE, 6, DAMAGE, 110, STRENGTH, 40)
			.ability(Ability.of("Call the Tide", Trigger.SNEAK_RIGHT_CLICK, "For 15s a ring of water (radius 3) rises around the bobber. +10 Sea Creature Chance while it stands, and sea creatures surface inside the ring.",
				FishAbilities::callTheTide).mana(60).cooldown(60))
			.lore("&7Cast it and the water leans your way.")
			.tier(2).source(Source.CRAFTED).sell(45_000).register();
		Costs.of(Recipe.shapeless("tidecaller_rod", 1), "riverglass_rod", 1, "enchanted_salmon", 8, "brine_scale", 64, "abyssal_ink", 1)
			.gate("collection", "brine_scale:4").register();

		CustomItem.of("emberline_rod", "Emberline Rod", ItemKind.FISHING_ROD, Rarity.RARE)
			.look(Look.of(Items.FISHING_ROD).tint(0xFF7A1A).glint())
			.stats(FISHING_SPEED, 30, SEA_CREATURE_CHANCE, 5, DAMAGE, 130, STRENGTH, 45)
			.ability(Ability.of("Heatproof Line", Trigger.PASSIVE, "Casts into lava. Lava catches roll the lava table, and the items you catch are fire-immune.", Gear::onEvents))
			.lore("&7The line does not burn. Nobody knows why and nobody asks.")
			.tier(2).source(Source.CRAFTED).sell(18_000).register();
		Costs.of(Recipe.shapeless("emberline_rod", 1), "enchanted_obsidian", 8, "minecraft:blaze_rod", 32, "enchanted_gold", 4, "enchanted_string", 4)
			.gate("collection", "blaze_rod:4").register();

		CustomItem.of("magmaweave_rod", "Magmaweave Rod", ItemKind.FISHING_ROD, Rarity.EPIC)
			.look(Look.of(Items.FISHING_ROD).tint(0xFF3D00).glint())
			.stats(FISHING_SPEED, 60, SEA_CREATURE_CHANCE, 9, DAMAGE, 240, STRENGTH, 90)
			.ability(Ability.of("Eruption", Trigger.SNEAK_RIGHT_CLICK, "With the bobber in lava: after a 0.8s warning, magma spikes erupt in a 4 block ring around it for 1,500 base ability damage (scaling 0.5) to every creature inside. A hooked creature is yanked onto land.",
				FishAbilities::eruption).mana(80).cooldown(30))
			.lore("&7Warm to the touch, even in Deepfrost.")
			.tier(3).source(Source.CRAFTED).sell(140_000).register();
		Costs.of(Recipe.shapeless("magmaweave_rod", 1), "emberline_rod", 1, "magma_scale", 128, "molten_fin", 2, "enchanted_obsidian", 16)
			.gate("collection", "magma_scale:5").register();
	}

	private static void angler() {
		GatherArmor.register("angler", Rarity.UNCOMMON, 1, 6_000, ANGLER, GatherArmor.looks(GatherArmor.LEATHER, 0x3A6E8F, null, null), "&7Smells of the morning catch.", "salmon:3",
			new Piece("angler_helmet", "Angler's Sou'wester", v(13, 9, 4, 1), new Object[] {"enchanted_cod", 2, "enchanted_string", 1}),
			new Piece("angler_chestplate", "Angler's Oilskin", v(19, 13, 7, 1), new Object[] {"enchanted_cod", 3, "enchanted_salmon", 1, "enchanted_string", 1}),
			new Piece("angler_leggings", "Angler's Waders", v(16, 10, 5, 1), new Object[] {"enchanted_cod", 3, "enchanted_string", 1}),
			new Piece("angler_boots", "Angler's Galoshes", v(12, 8, 4, 1), new Object[] {"enchanted_cod", 2}));
		ArmorSet.of("angler", "Angler")
			.bonus(Gear.FULL_SET, "Double Hook: 10% chance that a non-creature catch also hooks a second copy.")
			.register();
	}

	private static void tideborn() {
		GatherArmor.register("tideborn", Rarity.RARE, 2, 50_000, TIDEBORN, GatherArmor.looks(GatherArmor.CHAINMAIL, null, "coast", "diamond"), "&7Scaled for the deep and the cold.", "brine_scale:5",
			new Piece("tideborn_helmet", "Tideborn Helm", v(24, 17, 9, 2, 4), new Object[] {"angler_helmet", 1, "brine_scale", 48, "enchanted_salmon", 4}),
			new Piece("tideborn_chestplate", "Tideborn Cuirass", v(35, 26, 13, 2, 6), new Object[] {"angler_chestplate", 1, "brine_scale", 80, "enchanted_salmon", 6, "abyssal_ink", 1}),
			new Piece("tideborn_leggings", "Tideborn Leggings", v(29, 21, 10, 2, 6), new Object[] {"angler_leggings", 1, "brine_scale", 64, "enchanted_salmon", 5}),
			new Piece("tideborn_boots", "Tideborn Flippers", v(22, 16, 8, 2, 4), new Object[] {"angler_boots", 1, "brine_scale", 40, "enchanted_salmon", 3}));
		ArmorSet.of("tideborn", "Tideborn")
			.bonus(Gear.FULL_SET, "Undertow: a hooked sea or lava creature is yanked 4 blocks toward you by a water tether and takes +20% damage from you for 8s. In water you get +50 Speed.")
			.passive(Gear.FULL_SET, FishAbilities::swimmer)
			.register();
	}
}
