package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.ATTACK_SPEED;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FEROCITY;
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
import com.civilcraft.items.ability.deepcopy.DeepCopy;
import com.civilcraft.items.ability.deepcopy.DeepRelics;
import com.civilcraft.items.ability.deepcopy.DoubledEdge;
import com.civilcraft.items.ability.deepcopy.GappedCleaver;
import com.civilcraft.items.ability.deepcopy.RerunStaff;
import com.civilcraft.items.ability.deepcopy.RollbackShiv;
import com.civilcraft.items.ability.deepcopy.Scanfault;
import com.civilcraft.items.ability.deepcopy.StaleFrame;
import com.civilcraft.items.ability.deepcopy.Wrongtone;
import com.civilcraft.items.ability.slayer.Gear;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * What comes back from the copies close to the 124th, where the copy barely holds. Things there came through the way a failing scan
 * comes out: a blade in two places, a shot that is shot again, a strip of ground gone, an enemy set back to where it was.
 * The three materials have no drop yet. They are crafted from what the shallower copies give until the copies on that branch are rebuilt.
 */
final class DeepCopyGear {
	private static final String[] PIECE_IDS = {"scanfault_helmet", "scanfault_chestplate", "scanfault_leggings", "scanfault_boots"};
	private static final String[] PIECE_NAMES = {"Scanfault Visor", "Scanfault Cuirass", "Scanfault Greaves", "Scanfault Treads"};
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	private static final int SHELL = 0x2C3550;

	private DeepCopyGear() {
	}

	static void register() {
		DeepCopy.init();
		materials();
		doubledEdge();
		staleFrameBow();
		gappedCleaver();
		rollbackShiv();
		rerunStaff();
		wrongtoneBlade();
		scanfault();
		relics();
		ItemTags.file("Non-conforming object | Hold for collection", "stuck_pixel", "torn_facet", "echo_lattice", DoubledEdge.SWORD, StaleFrame.BOW,
			GappedCleaver.AXE, RollbackShiv.SHIV, RerunStaff.STAFF, Wrongtone.BLADE, Scanfault.SET, DeepRelics.SPARE_FRAME, DeepRelics.HELD_POSITION);
	}

	private static void material(String id, String name, Rarity rarity, Item base, String lore, long sell) {
		CustomItem.of(id, name, ItemKind.MATERIAL, rarity)
			.look(Look.of(base).model(id))
			.lore(lore)
			.source(Source.CRAFTED).sell(sell).register();
	}

	/** One piece of the scan that came out of the copy on its own. They need no drop table until the deep copies are rebuilt. */
	private static void materials() {
		material("stuck_pixel", "Stuck Pixel", Rarity.LEGENDARY, Items.AMETHYST_SHARD, "&7One colour that will not change. It is a little warm.", 90_000);
		material("torn_facet", "Torn Facet", Rarity.LEGENDARY, Items.PRISMARINE_SHARD, "&7A face of something. The rest of it did not come.", 110_000);
		material("echo_lattice", "Echo Lattice", Rarity.MYTHIC, Items.ECHO_SHARD, "&7The same cell, repeated until it stopped being a cell.", 400_000);
		Costs.of(Recipe.shapeless("stuck_pixel", 1), "rift_shard", 128, "enchanted_diamond", 8).station(Station.ALTAR).gate("collection", "rift_shard:2").register();
		Costs.of(Recipe.shapeless("torn_facet", 1), "phase_lens", 32, "refined_redstone", 8).station(Station.ALTAR).gate("collection", "redstone:7").register();
		Costs.of(Recipe.shapeless("echo_lattice", 1), "null_core", 4, "refined_iron", 16, "stuck_pixel", 2).station(Station.ALTAR).gate("slayer", "enderman:5").register();
	}

	private static void doubledEdge() {
		CustomItem.of(DoubledEdge.SWORD, "Doubled Edge", ItemKind.SWORD, Rarity.SOVEREIGN)
			.look(Look.of(Items.NETHERITE_SWORD).model(DoubledEdge.SWORD))
			.stats(DAMAGE, 700, STRENGTH, 280, CRIT_CHANCE, 15, CRIT_DAMAGE, 90, ATTACK_SPEED, 15, FEROCITY, 20)
			.ability(Ability.of("Second Place", Trigger.RIGHT_CLICK, "Cut a line up to 9 blocks ahead of you and end at its far end. Enemies on it take 3x weapon damage. 1.4s later the copy you left behind cuts the same line for 3x, and 4.5x for any enemy the first cut hit.", DoubledEdge::cut).mana(100).cooldown(10))
			.lore("&7It is in two places. Both of them are sharp.")
			.tier(5).source(Source.CRAFTED).sell(16_000_000).register();
		Costs.of(Recipe.shapeless(DoubledEdge.SWORD, 1), "echo_lattice", 8, "stuck_pixel", 16, "torn_facet", 16, "runic_keystone", 1, "deepsworn_heartstone", 2)
			.station(Station.ALTAR).gate("slayer", "enderman:6").register();
	}

	private static void staleFrameBow() {
		CustomItem.of(StaleFrame.BOW, "Stale Frame Bow", ItemKind.BOW, Rarity.SOVEREIGN)
			.look(Look.of(Items.BOW).model(StaleFrame.BOW))
			.stats(DAMAGE, 640, STRENGTH, 260, CRIT_CHANCE, 15, CRIT_DAMAGE, 100, SPEED, 10)
			.ability(Ability.of("Stale Frame", Trigger.SNEAK_RIGHT_CLICK, "For 7s every fully drawn arrow is loosed again 1s later from the place you stood, along the same line, for 80% of its damage.", StaleFrame::open).mana(80).cooldown(16))
			.lore("&7It shoots where you were.")
			.tier(5).source(Source.CRAFTED).sell(15_000_000).register();
		Costs.of(Recipe.shapeless(StaleFrame.BOW, 1), "echo_lattice", 6, "torn_facet", 16, "enchanted_string", 32, "runic_keystone", 1, "riftwalker_heartstone", 2)
			.station(Station.ALTAR).gate("slayer", "skeleton:6").register();
	}

	private static void gappedCleaver() {
		CustomItem.of(GappedCleaver.AXE, "Gapped Cleaver", ItemKind.AXE, Rarity.SOVEREIGN)
			.look(Look.of(Items.NETHERITE_AXE).model(GappedCleaver.AXE))
			.stats(DAMAGE, 760, STRENGTH, 300, CRIT_DAMAGE, 70, FEROCITY, 10)
			.attackSpeed(0.8)
			.ability(Ability.of("Dropped Strip", Trigger.RIGHT_CLICK, "A strip of ground 4 blocks wide and 13 long starts dropping ahead of you. After 0.8s everything on it takes 2x weapon damage and is drawn to its middle and held for 1.8s. Then the strip is put back and each held enemy takes 4x.", GappedCleaver::drop).mana(120).cooldown(12))
			.lore("&7Part of the ground came through without a part of the ground.")
			.tier(5).source(Source.CRAFTED).sell(17_000_000).register();
		Costs.of(Recipe.shapeless(GappedCleaver.AXE, 1), "echo_lattice", 8, "stuck_pixel", 12, "torn_facet", 24, "colossus_heartrock", 8, "deepsworn_heartstone", 2)
			.station(Station.ALTAR).gate("slayer", "zombie:6").register();
	}

	private static void rollbackShiv() {
		CustomItem.of(RollbackShiv.SHIV, "Rollback Shiv", ItemKind.DAGGER, Rarity.SOVEREIGN)
			.look(Look.of(Items.IRON_SWORD).model(RollbackShiv.SHIV))
			.stats(DAMAGE, 520, STRENGTH, 220, CRIT_CHANCE, 30, CRIT_DAMAGE, 110, SPEED, 20, ATTACK_SPEED, 25)
			.ability(Ability.of("Rewind", Trigger.RIGHT_CLICK, "Save the aimed enemy within 16 blocks as it stands. After 3s it is set back to that spot with the health it had, slowed 60% for 2s and cut for 4x weapon damage. Bosses stay where they are but still take the cut.", RollbackShiv::stamp).mana(70).cooldown(14))
			.lore("&7Whatever it healed, it gets back as it was.")
			.tier(5).source(Source.CRAFTED).sell(14_000_000).register();
		Costs.of(Recipe.shapeless(RollbackShiv.SHIV, 1), "echo_lattice", 6, "stuck_pixel", 20, "torn_facet", 8, "runic_keystone", 1, "null_core", 4)
			.station(Station.ALTAR).gate("slayer", "spider:6").register();
	}

	private static void rerunStaff() {
		CustomItem.of(RerunStaff.STAFF, "Rerun Staff", ItemKind.STAFF, Rarity.SOVEREIGN)
			.look(Look.of(Items.BLAZE_ROD).model(RerunStaff.STAFF))
			.stats(DAMAGE, 80, INTELLIGENCE, 600, ABILITY_DAMAGE, 35)
			.ability(Ability.of("Rerun", Trigger.RIGHT_CLICK, "Strike the aimed enemy within 24 blocks for 2,400 base ability damage and slow it 35%. The spot it stood on is then struck 3 more times, 0.6s apart, for 1,600, 1,200 and 900 within 2.6 blocks, whether the enemy is still there or not.", RerunStaff::rerun).mana(140).cooldown(14))
			.lore("&7Every bolt is shown again. The second showing hits too.")
			.tier(5).source(Source.CRAFTED).sell(16_000_000).register();
		Costs.of(Recipe.shapeless(RerunStaff.STAFF, 1), "echo_lattice", 8, "stuck_pixel", 16, "torn_facet", 12, "drius_core", 1, "refined_redstone", 16)
			.station(Station.ALTAR).gate("slayer", "slime:6").register();
	}

	private static void wrongtoneBlade() {
		CustomItem.of(Wrongtone.BLADE, "Wrongtone Blade", ItemKind.SWORD, Rarity.SOVEREIGN)
			.look(Look.of(Items.GOLDEN_SWORD).model(Wrongtone.BLADE))
			.stats(DAMAGE, 680, STRENGTH, 270, CRIT_CHANCE, 12, CRIT_DAMAGE, 85, HEALTH, 80)
			.ability(Ability.of("Trade Places", Trigger.RIGHT_CLICK, "Swap places with the aimed enemy within 14 blocks and cut it for 3x weapon damage as it arrives. For 4s every other enemy within 12 blocks of it takes it for you and attacks it. Bosses cannot be swapped.", Wrongtone::trade).mana(90).cooldown(16))
			.lore("&7Every colour on it is off by one. The enemies cannot tell who is who.")
			.tier(5).source(Source.CRAFTED).sell(15_500_000).register();
		Costs.of(Recipe.shapeless(Wrongtone.BLADE, 1), "echo_lattice", 6, "stuck_pixel", 16, "torn_facet", 16, "runic_keystone", 1, "gale_eye", 8)
			.station(Station.ALTAR).gate("slayer", "piglin:6").register();
	}

	private static void scanfault() {
		Object[][] stats = {{HEALTH, 260, DEFENSE, 150, INTELLIGENCE, 120, CRIT_DAMAGE, 35}, {HEALTH, 380, DEFENSE, 220, STRENGTH, 60, CRIT_DAMAGE, 50},
			{HEALTH, 310, DEFENSE, 180, CRIT_CHANCE, 8, CRIT_DAMAGE, 45}, {HEALTH, 240, DEFENSE, 140, SPEED, 25, CRIT_DAMAGE, 40}};
		int[] facets = {10, 16, 12, 8};
		for (int i = 0; i < PIECE_IDS.length; i++) {
			CustomItem.of(PIECE_IDS[i], PIECE_NAMES[i], KIND[i], Rarity.SOVEREIGN)
				.look(Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, SHELL).worn(Scanfault.SET).model(PIECE_IDS[i]))
				.stats(stats[i])
				.set(Scanfault.SET)
				.lore("&7Built from the parts of a scan that did not finish. It fits anyway.")
				.tier(5).source(Source.CRAFTED).sell(6_000_000).register();
			Costs.of(Recipe.shapeless(PIECE_IDS[i], 1), "echo_lattice", 4, "torn_facet", facets[i], "stuck_pixel", facets[i], "refined_iron", 16)
				.station(Station.ALTAR).gate("slayer", "enderman:6").register();
		}
		ArmorSet.of(Scanfault.SET, "Scanfault")
			.bonus(Gear.FULL_SET, "Dropped Frame: +40 Strength, +25 Ability Damage and +40 Crit Damage. Glitch blocks circle you. Every 12s the next hit you take is dropped before it lands.",
				STRENGTH, 40, ABILITY_DAMAGE, 25, CRIT_DAMAGE, 40)
			.passive(Gear.FULL_SET, Scanfault::wear)
			.register();
	}

	/** A relic is any item of that kind: the bag counts its stats and the listeners in {@link DeepRelics} do the rest. */
	private static void relics() {
		CustomItem.of(DeepRelics.SPARE_FRAME, "Spare Frame", ItemKind.RELIC, Rarity.MYTHIC)
			.look(Look.of(Items.AMETHYST_SHARD).model(DeepRelics.SPARE_FRAME))
			.stats(STRENGTH, 45, CRIT_DAMAGE, 40, FEROCITY, 15)
			.ability(Ability.of("Reprise", Trigger.PASSIVE, "When you kill an enemy, the same blow lands again 0.3s later on the nearest enemy within 6 blocks of it for 1x weapon damage.", Gear::onEvents))
			.lore("&7A frame that did not move on.")
			.stack(1).tier(5).source(Source.CRAFTED).sell(7_000_000).register();
		Costs.of(Recipe.shapeless(DeepRelics.SPARE_FRAME, 1), "stuck_pixel", 16, "torn_facet", 8, "enchanted_diamond", 16)
			.station(Station.ALTAR).gate("collection", "rift_shard:2").register();
		CustomItem.of(DeepRelics.HELD_POSITION, "Held Position", ItemKind.RELIC, Rarity.MYTHIC)
			.look(Look.of(Items.ECHO_SHARD).model(DeepRelics.HELD_POSITION))
			.stats(HEALTH, 120, DEFENSE, 60, SPEED, 8)
			.ability(Ability.of("Walk It Back", Trigger.PASSIVE, "A hit worth 30% of your health or more sets you back to where you stood 3s ago and leaves a copy of you there. The spot must be clear. It works once every 90s.", Gear::onEvents))
			.lore("&7It keeps the last few seconds of you. It does not use them for anything else.")
			.stack(1).tier(5).source(Source.CRAFTED).sell(7_500_000).register();
		Costs.of(Recipe.shapeless(DeepRelics.HELD_POSITION, 1), "echo_lattice", 6, "phase_lens", 16, "rift_shard", 128)
			.station(Station.ALTAR).gate("slayer", "enderman:5").register();
	}
}
