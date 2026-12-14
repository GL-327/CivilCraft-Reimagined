package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.Ability;
import com.civilcraft.items.ArmorLook;
import com.civilcraft.items.ArmorSet;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.DropChime;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.survey.Survey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * The survey kit, from the Benchmark and the things that guard the survey sites: four materials, the Chainman set, five
 * weapons and tools, the Theodolite and the Bench Stone that calls the Benchmark. Stats sit where {@code BossGear} puts a
 * world boss set. The epic weapons are within a few percent of it and the rare ones a step under.
 * The abilities are in {@link Survey}.
 */
final class SurveyGear {
	private static final ItemKind[] KINDS = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};
	private static final String[] PIECE_NAMES = {"Cap", "Vest", "Breeches", "Boots"};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	/** What each piece takes: Datum Pins, Survey Chain and Peg Brass. */
	private static final int[] PINS = {4, 6, 5, 3};
	private static final int[] CHAINS = {2, 3, 3, 2};
	private static final int[] BRASS = {16, 24, 20, 12};
	private static final int ORANGE = 0xE0701C;

	private SurveyGear() {
	}

	static void register() {
		Survey.init();
		DropChime.ring("peg_brass", SoundEvents.NOTE_BLOCK_BELL.value(), 0.9f, 1.5f);
		materials();
		armour();
		weapons();
		tools();
		ItemTags.file("Survey desk | Field issue", Survey.SET, "survey_chain", Survey.ROD, Survey.CHAIN, Survey.BOB, Survey.POLE, Survey.MALLET, Survey.THEODOLITE, "bench_stone");
		ItemTags.file("Survey desk | Recovered", "datum_pin", "peg_brass", "plumb_line");
	}

	private static void materials() {
		material("datum_pin", "Datum Pin", Rarity.EPIC, Items.GOLD_NUGGET, Source.BOSS, 20_000, "&7Brass, and always exactly upright. It stays so in a pocket.");
		material("peg_brass", "Peg Brass", Rarity.UNCOMMON, Items.COPPER_INGOT, Source.MOB_DROP, 45, "&7The cap of a survey peg. It rings when you drop it.");
		material("plumb_line", "Plumb Line", Rarity.UNCOMMON, Items.LEAD, Source.MOB_DROP, 45, "&7Cord that hangs straight whichever way you hold it.");
		material("survey_chain", "Survey Chain", Rarity.RARE, Items.IRON_NUGGET, Source.CRAFTED, 400, "&7Twenty-two links. It never tangles.");
		Costs.of(Recipe.shapeless("survey_chain", 1), "peg_brass", 4, "plumb_line", 2).register();
	}

	private static void material(String id, String name, Rarity rarity, Item base, Source source, long sell, String lore) {
		CustomItem.of(id, name, ItemKind.MATERIAL, rarity).look(Look.of(base).model(id)).lore(lore).source(source).sell(sell).register();
	}

	private static void armour() {
		// Within a few percent of the Colossus Bulwark: Health, Defense, then Strength and Crit Chance.
		int[][] stats = {{126, 90, 6, 2}, {183, 131, 10, 3}, {149, 106, 8, 3}, {115, 82, 5, 2}};
		for (int i = 0; i < 4; i++) {
			String id = Survey.SET + "_" + PIECES[i];
			CustomItem.of(id, "Chainman " + PIECE_NAMES[i], KINDS[i], Rarity.EPIC)
				.look(Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, ORANGE).worn(Survey.SET).model(id))
				.stats(HEALTH, stats[i][0], DEFENSE, stats[i][1], STRENGTH, stats[i][2], CRIT_CHANCE, stats[i][3])
				.set(Survey.SET)
				.lore("&7Canvas and brass in survey orange.")
				.tier(3).source(Source.CRAFTED).sell(60_000).register();
			Costs.of(Recipe.shapeless(id, 1), "datum_pin", PINS[i], "survey_chain", CHAINS[i], "peg_brass", BRASS[i]).register();
		}
		ArmorSet.of(Survey.SET, "Chainman")
			.bonus(Gear.FULL_SET, "On the Level: stand still for 2s and you are set up. Set up, you take 20% less damage. Your next hit after you move deals 35% more.", DEFENSE, 20)
			.passive(Gear.FULL_SET, Survey::onTheLevel)
			.register();
	}

	private static CustomItem weapon(String id, String name, ItemKind kind, Rarity rarity, Item base, String lore) {
		return CustomItem.of(id, name, kind, rarity).look(Look.of(base).model(id)).lore(lore);
	}

	private static void weapons() {
		weapon(Survey.ROD, "Sighting Rod", ItemKind.STAFF, Rarity.EPIC, Items.BLAZE_ROD, "&7A rod with a slit sight at the top. It looks where it is told to.")
			.stats(DAMAGE, 62, INTELLIGENCE, 175, ABILITY_DAMAGE, 5)
			.ability(Ability.of("Sight Line", Trigger.RIGHT_CLICK, "Draws a line to where you look, up to 28 blocks. For 6s anything that crosses it is slowed 30% and marked. You deal 30% more to marked targets.", Survey::sightLine).mana(45).cooldown(10))
			.tier(3).source(Source.CRAFTED).sell(90_000).register();
		Costs.of(Recipe.shapeless(Survey.ROD, 1), "datum_pin", 8, "survey_chain", 4, "peg_brass", 24).register();

		weapon(Survey.CHAIN, "Gunter's Chain", ItemKind.SWORD, Rarity.EPIC, Items.IRON_SWORD, "&7A hundred links to the chain. It also reaches.")
			.stats(DAMAGE, 430, STRENGTH, 172, CRIT_CHANCE, 5, CRIT_DAMAGE, 48)
			.ability(Ability.of("Full Chain", Trigger.ON_HIT, "Every third hit whips the chain 8 blocks along your aim. Everything on the line takes a full hit.", Survey::fullChain))
			.tier(3).source(Source.CRAFTED).sell(130_000).register();
		Costs.of(Recipe.shapeless(Survey.CHAIN, 1), "datum_pin", 10, "survey_chain", 12, "plumb_line", 32).register();

		weapon(Survey.BOB, "Plumb Bob", ItemKind.DAGGER, Rarity.RARE, Items.IRON_SWORD, "&7A brass cone on a cord. It points at where it will land.")
			.stats(DAMAGE, 215, STRENGTH, 82, CRIT_CHANCE, 15, CRIT_DAMAGE, 40)
			.ability(Ability.of("Dead Drop", Trigger.RIGHT_CLICK, "Drops a weight on the enemy you look at, up to 14 blocks off, for 1x weapon damage. Each block you stand above it adds 20%, up to 3x.", Survey::deadDrop).mana(30).cooldown(5))
			.tier(2).source(Source.CRAFTED).sell(30_000).register();
		Costs.of(Recipe.shapeless(Survey.BOB, 1), "plumb_line", 24, "peg_brass", 16, "survey_chain", 2).register();

		weapon(Survey.POLE, "Ranging Pole", ItemKind.SPEAR, Rarity.RARE, Items.IRON_SWORD, "&7Banded red and white so it can be seen from a long way off.")
			.stats(DAMAGE, 250, STRENGTH, 96, CRIT_DAMAGE, 35)
			.ability(Ability.of("On the Mark", Trigger.PASSIVE, "The first hit on an enemy at full health is a certain critical.", Gear::onEvents))
			.tier(2).source(Source.CRAFTED).sell(32_000).register();
		Costs.of(Recipe.shapeless(Survey.POLE, 1), "survey_chain", 6, "peg_brass", 32, "plumb_line", 8).register();

		weapon(Survey.MALLET, "Peg Mallet", ItemKind.AXE, Rarity.RARE, Items.IRON_AXE, "&7It drives pegs. It does not ask what is under them.")
			.stats(DAMAGE, 385, STRENGTH, 150)
			.attackSpeed(0.8)
			.ability(Ability.of("Stake", Trigger.ON_HIT, "Pins the enemy you hit where it stands for 2s. Bosses are slowed instead.", Survey::stake).cooldown(6))
			.tier(2).source(Source.CRAFTED).sell(34_000).register();
		Costs.of(Recipe.shapeless(Survey.MALLET, 1), "peg_brass", 48, "plumb_line", 8, "survey_chain", 4).register();
	}

	private static void tools() {
		CustomItem.of(Survey.THEODOLITE, "Theodolite", ItemKind.RELIC, Rarity.EPIC)
			.look(Look.of(Items.SPYGLASS).model(Survey.THEODOLITE))
			.stats(STRENGTH, 30, CRIT_CHANCE, 4)
			.ability(Ability.of("Level Sight", Trigger.PASSIVE, "You deal 20% more to anything standing within 1 block of your own height.", Gear::onEvents))
			.lore("&7A telescope on a stand, made small enough for a belt. The bubble in it stays centred.")
			.tier(3).source(Source.CRAFTED).sell(70_000).register();
		Costs.of(Recipe.shapeless(Survey.THEODOLITE, 1), "datum_pin", 6, "survey_chain", 4, "peg_brass", 24).register();

		CustomItem.of("bench_stone", "Bench Stone", ItemKind.CONSUMABLE, Rarity.RARE)
			.look(Look.of(Items.FLINT).model("bench_stone"))
			.ability(Ability.of("Set Down", Trigger.RIGHT_CLICK, "Set on open ground in Ring II or beyond. The Levelling Ground rises round it. Uses one.", Survey::setDown).cooldown(3))
			.lore("&7A datum stone, cut flat on top. Everything is measured from it.")
			.tier(2).source(Source.CRAFTED).sell(2_000).register();
		Costs.of(Recipe.shapeless("bench_stone", 1), "peg_brass", 6, "plumb_line", 2, "minecraft:stone", 1).register();
	}
}
