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
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.marvel.Echoes;
import com.civilcraft.items.ability.marvel.FullCircle;
import com.civilcraft.items.ability.marvel.Landslide;
import com.civilcraft.items.ability.signature.Beams;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.StatMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * The few pieces people talk about. A greatsword of void matter that weighs nothing, a maul with a hill for a head, a bow that came
 * through a rift as three, a sample cutter from the Research Division that also cuts people, and a suit of feathers.
 */
final class Marvels {
	static final String GALECREST = "galecrest";
	static final String CORE_LANCE = "core_lance";

	private static final int FEATHER = 0xECF5F9;
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};

	private Marvels() {
	}

	static void register() {
		Buffs.init();
		Echoes.init();
		weightlessGreatsword();
		hillfoldMaul();
		threefoldBow();
		coreLance();
		galecrest();
		ItemTags.file("Non-conforming object | Hold for collection", FullCircle.SWORD, Landslide.MAUL, Echoes.BOW, GALECREST);
		ItemTags.file("Research Division property | Prototype", CORE_LANCE);
	}

	/** Void matter doing what iron cannot: a blade as long as a door that lifts like a stick. */
	private static void weightlessGreatsword() {
		CustomItem.of(FullCircle.SWORD, "Weightless Greatsword", ItemKind.SWORD, Rarity.MYTHIC)
			.look(Look.of(Items.NETHERITE_SWORD).model(FullCircle.SWORD))
			.stats(DAMAGE, 620, STRENGTH, 250, CRIT_CHANCE, 10, CRIT_DAMAGE, 60, ATTACK_SPEED, 20)
			.ability(Ability.of("Full Circle", Trigger.RIGHT_CLICK, "Sweep all the way round you. Every enemy within 6 blocks takes 5x weapon damage, half a hit less for each other enemy caught, never under 2.5x. Light enemies are thrown up.", FullCircle::sweep).mana(120).cooldown(10))
			.lore("&7As long as a door. It lifts like a stick.")
			.tier(5).source(Source.CRAFTED).sell(12_000_000).register();
		Costs.of(Recipe.shapeless(FullCircle.SWORD, 1), "null_core", 6, "refined_iron", 8, "runic_keystone", 1, "deepsworn_heartstone", 1)
			.station(Station.ALTAR).gate("slayer", "enderman:6").register();
	}

	/** A landscape miscopy: a hill that came through the size of a fist. */
	private static void hillfoldMaul() {
		CustomItem.of(Landslide.MAUL, "Hillfold Maul", ItemKind.AXE, Rarity.MYTHIC)
			.look(Look.of(Items.STONE_AXE).model(Landslide.MAUL))
			.stats(DAMAGE, 480, STRENGTH, 200, CRIT_DAMAGE, 45)
			.attackSpeed(0.8)
			.ability(Ability.of("Landslide", Trigger.RIGHT_CLICK, "The ground ahead of you slides away in a line 12 blocks long. Enemies on it take 2x weapon damage at your feet rising to 4x at the far end and are slowed by 40% for 3s.", Landslide::slide).mana(90).cooldown(8))
			.lore("&7The head is a hill. There is still grass on it.")
			.tier(4).source(Source.CRAFTED).sell(2_500_000).register();
		Costs.of(Recipe.shapeless(Landslide.MAUL, 1), "colossus_heartrock", 8, "enchanted_cobblestone", 64, "refined_iron", 2, "enchanted_oak", 32)
			.station(Station.ALTAR).gate("collection", "cobblestone:7").register();
	}

	/** From further down: one bow that came through a rift as three. */
	private static void threefoldBow() {
		CustomItem.of(Echoes.BOW, "Threefold Bow", ItemKind.BOW, Rarity.MYTHIC)
			.look(Look.of(Items.BOW).model(Echoes.BOW))
			.stats(DAMAGE, 420, STRENGTH, 170, CRIT_CHANCE, 10, CRIT_DAMAGE, 50)
			.ability(Ability.of("Echo", Trigger.PASSIVE, "Fully drawn shots loose two more arrows 7 degrees either side of the first. Every third full draw looses four.", Gear::onEvents))
			.lore("&7Three bows grown into one. All three shoot.")
			.tier(4).source(Source.CRAFTED).sell(3_000_000).register();
		Costs.of(Recipe.shapeless(Echoes.BOW, 1), "fogged_bow", 1, "rift_shard", 256, "riftwalker_heartstone", 2, "enchanted_string", 32)
			.station(Station.ALTAR).gate("slayer", "enderman:5").register();
	}

	/** The one prototype: the HPEBM's channel with its own numbers, a narrow beam that passes through two more targets. */
	private static void coreLance() {
		Beams.Spec spec = new Beams.Spec(140, 140, 45, 9, 0xFFB02E, 0.24f, 2, true, 0, 0, false);
		Beams.SPECS.put(CORE_LANCE, spec);
		String beam = "Hold use to channel an amber cutting beam " + spec.range() + " blocks long: " + Math.round(spec.tick()) + " base damage 5 times a second to the first enemy in line, "
			+ Math.round(spec.manaPerSecond()) + " mana and " + Math.round(spec.heatPerSecond()) + " Heat per second. Releasing cools 25 Heat per second; at 100 it overheats, vents and locks for 3s. "
			+ "Pierces 2 extra targets. Focus: +10% damage per second channelled on the same target, up to +50%.";
		CustomItem.of(CORE_LANCE, "Core Lance", ItemKind.STAFF, Rarity.MYTHIC)
			// Never a spyglass: a client draws one in use at the eye behind a scope, which would hide the beam pose.
			.look(Look.of(Items.BLAZE_ROD).model(CORE_LANCE))
			.channelled()
			.stats(DAMAGE, 60, INTELLIGENCE, 500, ABILITY_DAMAGE, 20)
			.ability(Ability.of("Cutting Beam", Trigger.RIGHT_CLICK, beam, Beams::start))
			.lore("&7Made to cut samples out of rock.", "&7Stamped PROTOTYPE under the grip.")
			.tier(4).source(Source.CRAFTED).sell(4_500_000).register();
		Costs.of(Recipe.shapeless(CORE_LANCE, 1), "drius_core", 1, "refined_redstone", 4, "phase_lens", 16, "enchanted_diamond", 32)
			.station(Station.ALTAR).gate("collection", "redstone:7").register();
	}

	private static void galecrest() {
		String[] ids = {"galecrest_helmet", "galecrest_chestplate", "galecrest_leggings", "galecrest_boots"};
		String[] names = {"Galecrest Hood", "Galecrest Mantle", "Galecrest Leggings", "Galecrest Boots"};
		int[][] stats = {{130, 80, 8, 20}, {190, 115, 10, 30}, {155, 95, 9, 25}, {120, 72, 12, 18}};
		int[] eyes = {4, 6, 5, 3};
		for (int i = 0; i < ids.length; i++) {
			CustomItem.of(ids[i], names[i], KIND[i], Rarity.LEGENDARY)
				.look(Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, FEATHER).worn(GALECREST).model(ids[i]))
				.stats(HEALTH, stats[i][0], DEFENSE, stats[i][1], SPEED, stats[i][2], CRIT_DAMAGE, stats[i][3])
				.set(GALECREST)
				.lore("&7Feathers off something that flew over the ridge once and did not come down.")
				.tier(4).source(Source.CRAFTED).sell(500_000).register();
			Costs.of(Recipe.shapeless(ids[i], 1), "gale_eye", eyes[i], "rime_crystal", eyes[i] * 2, "minecraft:feather", 32, "enchanted_diamond", eyes[i] * 2)
				.station(Station.ALTAR).register();
		}
		ArmorSet.of(GALECREST, "Galecrest")
			.bonus(Gear.FULL_SET, "Open Sky: +30 Speed, +25 Crit Damage and +10 Strength while nothing stands between you and the sky.")
			.passive(Gear.FULL_SET, Marvels::openSky)
			.register();
	}

	/** Runs once a second while the whole set is worn. */
	private static void openSky(ServerPlayer player) {
		boolean open = player.level().canSeeSky(player.blockPosition().above());
		Buffs.set(player, "galecrest_open_sky", open, StatMap.of(SPEED, 30, CRIT_DAMAGE, 25, STRENGTH, 10), GALECREST);
	}
}
