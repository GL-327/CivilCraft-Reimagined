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
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Station;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.ability.signature.Crown;
import com.civilcraft.items.ability.signature.Gavel;
import com.civilcraft.items.ability.signature.Harvey;
import com.civilcraft.items.ability.signature.PhaseOut;
import com.civilcraft.items.ability.signature.Venom;
import com.civilcraft.items.ability.signature.Wings;
import com.civilcraft.items.ability.slayer.Gear;
import net.minecraft.world.item.Items;

/** The signature items: Harvey's Stick, The Gavel, Hermes Shoes, the Venomous Dagger, Voidwalker's Crown and the Ender Phase Helmet. */
final class SignatureGear {
	private SignatureGear() {
	}

	static void register() {
		Harvey.init();
		Gavel.init();
		Wings.init();
		Venom.init();
		Crown.init();
		PhaseOut.init();

		CustomItem.of("harveys_stick", "Harvey's Stick", ItemKind.STAFF, Rarity.LEGENDARY)
			.look(Look.of(Items.STICK).model("harveys_stick"))
			.stats(DAMAGE, 120, INTELLIGENCE, 240, ABILITY_DAMAGE, 5)
			.ability(Ability.of("Fetch!", Trigger.RIGHT_CLICK, "Throw the stick up to 18 blocks. It plants itself and drags every enemy within 7 blocks to it, then the ground bursts for 1,200 base ability damage in 4 blocks. Biscuit brings it back.", Harvey::fetch).mana(80).cooldown(6))
			.ability(Ability.of("Good Boy", Trigger.PASSIVE, "Yanked enemies take +15% damage from all players for 4s.", Gear::onEvents))
			.lore("&7Good boy. Who's a good boy?")
			.tier(3).source(Source.CRAFTED).sell(210_000).register();
		Costs.of(Recipe.shapeless("harveys_stick", 1), "enchanted_oak", 64, "enchanted_bone", 64, "tyrant_heartstone", 1, "mire_core", 4, "thorn_bloom", 8)
			.station(Station.ALTAR).gate("collection", "oak:7").register();

		CustomItem.of("the_gavel", "The Gavel", ItemKind.AXE, Rarity.LEGENDARY)
			.look(Look.of(Items.WOODEN_AXE).model("the_gavel"))
			.stats(DAMAGE, 270, STRENGTH, 110, CRIT_CHANCE, 5, CRIT_DAMAGE, 30)
			.ability(Ability.of("Objection", Trigger.ON_HIT, "Each hit adds a Verdict (up to 5, for 10s), shown as gold bars above the target.", Gavel::objection))
			.ability(Ability.of("Sentence", Trigger.RIGHT_CLICK, "After 1s a giant gavel slams the target: 1x weapon damage plus 0.6x per Verdict (up to 4x) to enemies within 3 blocks, stunning non-boss mobs for 1s. Spends the Verdict.", Gavel::sentence).mana(70).cooldown(8))
			.ability(Ability.of("Bench", Trigger.PASSIVE, "In the hands of the seated Judge: Sentence recovers in 6s and +10% damage. +25% damage to Nemesis mobs for anyone.", Gear::onEvents))
			.lore("&7Order in the court. Order everywhere else too.")
			.tier(3).source(Source.CRAFTED).sell(300_000).register();
		Costs.of(Recipe.shapeless("the_gavel", 1), "refined_iron", 1, "enchanted_obsidian", 32, "marshal_heartstone", 1, "colossus_heartrock", 4, "enchanted_oak", 16)
			.station(Station.ALTAR).gate("collection", "iron:7").register();

		CustomItem.of("hermes_shoes", "Hermes Shoes", ItemKind.BOOTS, Rarity.LEGENDARY)
			.look(Look.of(Items.LEATHER_BOOTS).armor(ArmorLook.LEATHER, 0xF5F0E1).trim("wayfinder", "gold").worn("hermes_shoes").glint())
			.stats(HEALTH, 70, DEFENSE, 45, SPEED, 40)
			.ability(Ability.of("Winged Stride", Trigger.PASSIVE, "After 2s of sprinting, feather wings unfold. While winged, sneaking dashes 7 blocks where you look and leaves a trail of feathers. Dashes never cause fall damage.", Wings::watch))
			.ability(Ability.of("Courier", Trigger.PASSIVE, "+25 speed on dirt paths. A caravan you escort moves 10% faster.", Gear::onEvents))
			.lore("&7Delivered before the order was placed.")
			.tier(3).source(Source.CRAFTED).sell(250_000).register();
		Costs.of(Recipe.shapeless("hermes_shoes", 1), "gale_eye", 6, "refined_gold", 1, "enchanted_sugar_cane", 64, "rime_crystal", 4, "minecraft:feather", 64)
			.station(Station.ALTAR).gate("collection", "sugar_cane:7").register();

		CustomItem.of("venomous_dagger", "Venomous Dagger", ItemKind.DAGGER, Rarity.LEGENDARY)
			.look(Look.of(Items.IRON_SWORD).model("venomous_dagger"))
			.stats(DAMAGE, 220, STRENGTH, 110, CRIT_CHANCE, 15, CRIT_DAMAGE, 40, ATTACK_SPEED, 40)
			.ability(Ability.of("Toxin", Trigger.ON_HIT, "Each hit adds a Venom stack (up to 10, refreshed for 5s). Each stack deals 3% of your last hit per second as true damage. At 10 stacks the target blooms for 4x your last hit and 5 stacks jump to enemies within 4 blocks (12s per target).", Venom::toxin))
			.ability(Ability.of("Envenom", Trigger.RIGHT_CLICK, "The blade drips green: your next 5 hits add 2 stacks each.", Venom::envenom).mana(40).cooldown(15))
			.lore("&7A little goes a long way. A lot goes further.")
			.tier(3).source(Source.CRAFTED).sell(275_000).register();
		Costs.of(Recipe.shapeless("venomous_dagger", 1), "brood_fang", 1, "weaver_heartstone", 2, "venom_gland", 16, "gloom_spore", 8)
			.station(Station.ALTAR).gate("slayer", "spider:5").register();

		CustomItem.of("voidwalkers_crown", "Voidwalker's Crown", ItemKind.HELMET, Rarity.LEGENDARY)
			.look(Look.of(Items.GOLDEN_HELMET).armor(ArmorLook.GOLD).model("voidwalkers_crown"))
			.stats(HEALTH, 70, DEFENSE, 45, INTELLIGENCE, 100, ABILITY_DAMAGE, 5)
			.ability(Ability.of("Void Orbit", Trigger.PASSIVE, "3 ender pearls circle your head. Casting an ability that costs 30 or more mana spends one, refunds 25% of the cost and fires a homing void bolt at the nearest enemy within 16 blocks for 600 base ability damage. A pearl regrows every 6s.", Crown::orbit))
			.lore("&7Whatever wore it first did not have a head this shape.")
			.tier(3).source(Source.CRAFTED).sell(400_000).register();
		Costs.of(Recipe.shapeless("voidwalkers_crown", 1), "refined_ender_pearl", 1, "null_core", 4, "phase_lens", 8, "gloom_spore", 4)
			.station(Station.ALTAR).gate("slayer", "enderman:3").register();

		CustomItem.of("ender_phase_helmet", "Ender Phase Helmet", ItemKind.HELMET, Rarity.LEGENDARY)
			.look(Look.of(Items.IRON_HELMET).armor(ArmorLook.IRON).model("ender_phase_helmet"))
			.stats(HEALTH, 105, DEFENSE, 73, STRENGTH, 12, CRIT_DAMAGE, 15)
			.ability(Ability.of("Phase Out", Trigger.ON_DAMAGED, "A hit that would drop you below 30% HP is negated. You turn intangible for 1.2s and blink 6 blocks back, leaving an afterimage that draws mob aggro for 2s.", PhaseOut::onEvents).cooldown(40))
			.ability(Ability.of("Phase Step", Trigger.SNEAK_RIGHT_CLICK, "Blink to the block you look at within 12 blocks. Needs 2 free blocks of air.", PhaseOut::onEvents).mana(50).cooldown(12))
			.lore("&7Part of it is always somewhere else.")
			.tier(3).source(Source.CRAFTED).sell(205_000).register();
		Costs.of(Recipe.shapeless("ender_phase_helmet", 1), "enchanted_ender_pearl", 48, "phase_lens", 12, "null_core", 2, "enchanted_obsidian", 16)
			.station(Station.ALTAR).gate("collection", "ender_pearl:6").register();
	}
}
