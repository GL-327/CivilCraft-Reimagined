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
import com.civilcraft.items.ability.charadrius.Borrow;
import com.civilcraft.items.ability.charadrius.Carry;
import com.civilcraft.items.ability.charadrius.Charms;
import com.civilcraft.items.ability.charadrius.Frames;
import com.civilcraft.items.ability.charadrius.Gaze;
import com.civilcraft.items.ability.charadrius.Lancet;
import com.civilcraft.items.ability.charadrius.Moult;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * What Project Charadrius left behind in 1986. Two frames, five weapons, two relics and the parts they are made from. The white
 * frame was built for the one who never came. The black one is what the rejects wore.
 */
final class CharadriusGear {
	private static final String WHITE = Frames.WHITEBIRD;
	private static final String SOOT = Frames.SOOTBIRD;
	private static final String PIN = UnderstudyItems.PIN;
	private static final int WHITE_DYE = 0xF3EFE4;
	private static final int SOOT_DYE = 0x2D2926;
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	private static final String[] PIECE = {"helmet", "chestplate", "leggings", "boots"};

	private CharadriusGear() {
	}

	static void register() {
		Buffs.init();
		Gaze.init();
		Moult.init();
		Charms.init();
		parts();
		dagger();
		staff();
		bow();
		axe();
		sword();
		relics();
		whitebird();
		sootbird();
		String issued = "Project Charadrius, 1986 | Issued, never delivered";
		String refused = "Project Charadrius, 1986 | Returned by the subjects";
		ItemTags.file(issued, WHITE, Lancet.DAGGER, Gaze.LAMP, Moult.BOW, Carry.BLADE, Charms.BAND, Charms.PRIMARY, "ward_feather", "gold_leaf", "sterile_lens");
		ItemTags.file(refused, SOOT, Borrow.CLEAVER, "soot_plume", "indicator_lamp");
	}

	private static void part(String id, String name, Rarity rarity, Item base, String lore, long sell) {
		CustomItem.of(id, name, ItemKind.MATERIAL, rarity)
			.look(Look.of(base).model("flat/" + id))
			.lore(lore)
			.source(Source.CRAFTED).sell(sell).register();
	}

	private static void parts() {
		part("ward_feather", "Ward Feather", Rarity.RARE, Items.FEATHER, "&7White all the way through. It was kept in a sleeve and never touched.", 4_000);
		Costs.of(Recipe.shapeless("ward_feather", 1), "minecraft:feather", 64, "enchanted_bone", 2).register();
		part("gold_leaf", "Gold Leaf", Rarity.RARE, Items.GOLD_INGOT, "&7Beaten thin enough to see the lamp through. It is laid on by hand.", 2_500);
		Costs.of(Recipe.shapeless("gold_leaf", 4), "enchanted_gold", 2).register();
		part("sterile_lens", "Sterile Lens", Rarity.EPIC, Items.GLASS_BOTTLE, "&7Ground for an instrument that looks into people. It still looks.", 30_000);
		Costs.of(Recipe.shapeless("sterile_lens", 1), "minecraft:glass", 64, "enchanted_diamond", 1, "gold_leaf", 2).register();
		part("soot_plume", "Soot Plume", Rarity.RARE, Items.FEATHER, "&7Black down to the quill. It leaves a mark on whatever holds it.", 4_000);
		Costs.of(Recipe.shapeless("soot_plume", 1), "minecraft:feather", 64, "enchanted_coal", 2).register();
		part("indicator_lamp", "Indicator Lamp", Rarity.EPIC, Items.GLOWSTONE_DUST, "&7A red lamp off a panel. Somebody wired it to the wrong thing.", 30_000);
		Costs.of(Recipe.shapeless("indicator_lamp", 1), "refined_redstone", 1, "enchanted_redstone", 8, "gold_leaf", 2).register();
	}

	private static CustomItem weapon(String id, String name, ItemKind kind, Rarity rarity, Item base, String lore) {
		return CustomItem.of(id, name, kind, rarity).look(Look.of(base).model(id)).lore(lore);
	}

	/** One sickness, passed on. */
	private static void dagger() {
		weapon(Lancet.DAGGER, "Bedside Lancet", ItemKind.DAGGER, Rarity.LEGENDARY, Items.IRON_SWORD, "&7Ruled like a thermometer. The vial on the side is never empty.")
			.stats(DAMAGE, 260, STRENGTH, 140, CRIT_CHANCE, 15, CRIT_DAMAGE, 90, ATTACK_SPEED, 25)
			.ability(Ability.of("Take the Sickness", Trigger.RIGHT_CLICK, "Takes every harmful effect off the sickest player within 16 blocks and gives them to the enemy you look at for twice as long. You count as a player. The enemy takes 2x weapon damage and three quarters of a hit more for each sickness, up to 6x. A friend who was cured heals 6%.", Lancet::take).mana(70).cooldown(10))
			.tier(5).source(Source.CRAFTED).sell(2_000_000).register();
		Costs.of(Recipe.shapeless(Lancet.DAGGER, 1), "ward_feather", 8, "sterile_lens", 2, "enchanted_diamond", 16, "gold_leaf", 16)
			.station(Station.ALTAR).gate("collection", "diamond:4").register();
	}

	/** One direction, looked at. */
	private static void staff() {
		weapon(Gaze.LAMP, "Examination Lamp", ItemKind.STAFF, Rarity.MYTHIC, Items.BLAZE_ROD, "&7The bird looks at the sick and the sick get up. It does not say what it does to the rest.")
			.stats(DAMAGE, 90, INTELLIGENCE, 520, ABILITY_DAMAGE, 20, HEALTH, 80)
			.ability(Ability.of("Look", Trigger.RIGHT_CLICK, "Marks up to 8 enemies in front of you for 8s. They take 30% more from you and one that dies marked heals you 6%. Enemies behind you within 12 blocks forget you for 4s.", Gaze::look).mana(90).cooldown(14))
			.tier(5).source(Source.CRAFTED).sell(6_000_000).register();
		Costs.of(Recipe.shapeless(Gaze.LAMP, 1), "ward_feather", 16, "sterile_lens", 4, "gold_leaf", 32, PIN, 16, "refined_gold", 2)
			.station(Station.ALTAR).gate("slayer", "enderman:4").register();
	}

	/** Feathers that stay. */
	private static void bow() {
		weapon(Moult.BOW, "Moult Bow", ItemKind.BOW, Rarity.MYTHIC, Items.BOW, "&7Every arrow takes a feather with it. They are all from the same bird.")
			.stats(DAMAGE, 440, STRENGTH, 180, CRIT_CHANCE, 12, CRIT_DAMAGE, 55)
			.ability(Ability.of("Moult", Trigger.ON_HIT, "A fully drawn arrow that hits sheds feathers over the target. They lie as a field 4.5 blocks wide for 9s. Enemies in it are slowed by 35% and take 0.3x weapon damage every half second. Players in it heal 2% of their health every half second.", Moult::moult).mana(45).cooldown(6))
			.tier(5).source(Source.CRAFTED).sell(4_000_000).register();
		Costs.of(Recipe.shapeless(Moult.BOW, 1), "ward_feather", 32, "gold_leaf", 32, "enchanted_string", 16, "refined_gold", 1)
			.station(Station.ALTAR).gate("collection", "gold:5").register();
	}

	/** A trait, borrowed. */
	private static void axe() {
		weapon(Borrow.CLEAVER, "Borrowed Cleaver", ItemKind.AXE, Rarity.MYTHIC, Items.NETHERITE_AXE, "&7Nothing on it was made for it. The brass pins are the Understudy's.")
			.stats(DAMAGE, 500, STRENGTH, 210, CRIT_DAMAGE, 50)
			.attackSpeed(0.9)
			.ability(Ability.of("Take Note", Trigger.ON_HIT, "Remembers the last enemy you hit and the trait it had most of: Quick, Hardened or Savage.", Borrow::note))
			.ability(Ability.of("Wear the Trait", Trigger.RIGHT_CLICK, "Wears the noted trait for 12s, as strong as the creature was. Quick gives Speed and Attack Speed. Hardened gives Defense and Health. Savage gives Strength and Crit Damage.", Borrow::wear).mana(80).cooldown(18))
			.tier(5).source(Source.CRAFTED).sell(5_000_000).register();
		Costs.of(Recipe.shapeless(Borrow.CLEAVER, 1), "soot_plume", 16, "indicator_lamp", 2, PIN, 32, "refined_iron", 4)
			.station(Station.ALTAR).gate("slayer", "zombie:5").register();
	}

	/** Damage, kept and sent up. */
	private static void sword() {
		weapon(Carry.BLADE, "Sunward Blade", ItemKind.SWORD, Rarity.MYTHIC, Items.NETHERITE_SWORD, "&7What the bird took from the sick it carried up to the sun. It was not forgotten up there.")
			.stats(DAMAGE, 660, STRENGTH, 260, CRIT_CHANCE, 8, CRIT_DAMAGE, 70, ATTACK_SPEED, 15)
			.ability(Ability.of("Keep", Trigger.ON_DAMAGED, "Keeps half of every hit you take, up to 8 weapon hits. What it holds is lost after 25s.", Carry::keep))
			.ability(Ability.of("Carry Up", Trigger.RIGHT_CLICK, "Sends everything it kept up to the sun and down on the enemy you look at, as 1.5x that damage and it ignores defense. You heal 20% of it.", Carry::carryUp).mana(100).cooldown(12))
			.tier(5).source(Source.CRAFTED).sell(8_000_000).register();
		Costs.of(Recipe.shapeless(Carry.BLADE, 1), "ward_feather", 24, "gold_leaf", 64, "sterile_lens", 4, PIN, 24, "refined_gold", 4)
			.station(Station.ALTAR).gate("slayer", "warden:4").register();
	}

	private static void relic(String id, String name, Rarity rarity, Item base, String lore, String effect, long sell, Object... stats) {
		CustomItem.of(id, name, ItemKind.RELIC, rarity)
			.look(Look.of(base).model(id))
			.stats(stats)
			.lore(lore, "&7" + effect)
			.tier(4).source(Source.CRAFTED).sell(sell).register();
	}

	private static void relics() {
		relic(Charms.BAND, "Patient Band", Rarity.EPIC, Items.NAME_TAG, "&7A wristband from a ward. The name on it was peeled off.", "Every sickness on you runs out twice as fast.", 90_000, HEALTH, 25, DEFENSE, 8);
		Costs.of(Recipe.shapeless(Charms.BAND, 1), "ward_feather", 4, "sterile_lens", 1, "gold_leaf", 8, "enchanted_gold", 8).register();
		relic(Charms.PRIMARY, "Dropped Primary", Rarity.EPIC, Items.FEATHER, "&7One flight feather. It lets go of the ground slowly.", "Sneaking in the air lets you down slowly and unhurt.", 90_000, SPEED, 6, HEALTH, 10);
		Costs.of(Recipe.shapeless(Charms.PRIMARY, 1), "ward_feather", 16, "gold_leaf", 8, "enchanted_diamond", 4).register();
	}

	private static void set(String set, String name, String[] titles, int dye, int[][] stats, int[] pins, long[] sells, boolean white) {
		for (int i = 0; i < 4; i++) {
			String id = set + "_" + PIECE[i];
			Look look = Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, dye);
			look = i == 0 ? look.model(id) : look.worn(set).model(id);
			if (i == 1) {
				look = look.wings();
			}
			CustomItem.of(id, titles[i], KIND[i], Rarity.LEGENDARY)
				.look(look)
				.stats(HEALTH, stats[0][i], DEFENSE, stats[1][i], white ? INTELLIGENCE : STRENGTH, stats[2][i], white ? SPEED : CRIT_DAMAGE, stats[3][i])
				.set(set)
				.lore(white ? "&7Made to fit one person. The person did not come." : "&7Handed out to the ones who did not take. It was cut to a size they grew out of.")
				.tier(5).source(Source.CRAFTED).sell(sells[i]).register();
			int k = pins[i];
			Recipe recipe = white
				? Costs.of(Recipe.shapeless(id, 1), "ward_feather", 4 * k, "gold_leaf", 8 * k, "enchanted_gold", 2 * k, PIN, k)
				: Costs.of(Recipe.shapeless(id, 1), "soot_plume", 4 * k, "indicator_lamp", (k + 1) / 2, "refined_iron", 1, PIN, k);
			recipe.station(Station.ALTAR).gate("collection", white ? "gold:5" : "iron:5").register();
		}
	}

	private static void whitebird() {
		set(WHITE, "Whitebird", new String[] {"Whitebird Halo", "Whitebird Mantle", "Whitebird Greaves", "Whitebird Sabatons"}, WHITE_DYE,
			new int[][] {{230, 320, 270, 210}, {140, 200, 165, 130}, {90, 130, 110, 70}, {6, 10, 8, 14}}, new int[] {4, 6, 5, 3},
			new long[] {900_000, 1_300_000, 1_100_000, 800_000}, true);
		ArmorSet.of(WHITE, "Whitebird")
			.bonus(Gear.FULL_SET, "Looked Upon: every 4s it takes one sickness off you and each player within 8 blocks and heals them 3%.", INTELLIGENCE, 120, HEALTH, 100)
			.passive(Gear.FULL_SET, Frames::whitebird)
			.register();
	}

	private static void sootbird() {
		set(SOOT, "Sootbird", new String[] {"Sootbird Cowl", "Sootbird Cloak", "Sootbird Greaves", "Sootbird Claws"}, SOOT_DYE,
			new int[][] {{200, 285, 235, 180}, {120, 175, 145, 115}, {40, 60, 50, 30}, {20, 30, 25, 15}}, new int[] {4, 6, 5, 3},
			new long[] {900_000, 1_300_000, 1_100_000, 800_000}, false);
		ArmorSet.of(SOOT, "Sootbird")
			.bonus(Gear.FULL_SET, "Unclean: each sickness you carry gives +35 Strength and +15 Crit Damage, up to four. The red light blinks faster the more you carry.", HEALTH, 100, DEFENSE, 60)
			.passive(Gear.FULL_SET, Frames::sootbird)
			.register();
	}
}
