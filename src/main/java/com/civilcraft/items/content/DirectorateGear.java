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
import com.civilcraft.items.ability.directorate.Frames;
import com.civilcraft.items.ability.directorate.Gavel;
import com.civilcraft.items.ability.directorate.Ledger;
import com.civilcraft.items.ability.directorate.Opener;
import com.civilcraft.items.ability.directorate.Order;
import com.civilcraft.items.ability.directorate.Pen;
import com.civilcraft.items.ability.directorate.Perks;
import com.civilcraft.items.ability.directorate.Stamp;
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * What the capital kept on its top floor. A set for the one who signed and a set for the one who stood outside the door, six
 * pieces of office that fight and two small things to carry. Black lacquer, deep green, gold leaf and red wax.
 */
final class DirectorateGear {
	private static final String SIGNATORY = Frames.SIGNATORY;
	private static final String DOORGUARD = Frames.DOORGUARD;
	private static final int SIGNATORY_DYE = 0x1F3A2C;
	private static final int DOORGUARD_DYE = 0x1B1B20;
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	private static final String[] PIECE = {"helmet", "chestplate", "leggings", "boots"};

	private DirectorateGear() {
	}

	static void register() {
		Buffs.init();
		Frames.init();
		Gavel.init();
		Stamp.init();
		Pen.init();
		Ledger.init();
		Order.init();
		Opener.init();
		Perks.init();
		parts();
		gavel();
		stamp();
		pen();
		ledger();
		order();
		opener();
		relics();
		signatory();
		doorguard();
		String office = "Capitol, top floor | Issued to the signing office";
		String door = "Capitol, top floor | Issued to the door";
		ItemTags.file(office, SIGNATORY, Gavel.AXE, Stamp.DAGGER, Pen.SWORD, Perks.RING, "green_baize", "gilt_nib", "letterhead");
		ItemTags.file(door, DOORGUARD, Ledger.BOW, Order.STAFF, Opener.DAGGER, Perks.TAPE, "black_lacquer", "red_wax");
	}

	private static void part(String id, String name, Rarity rarity, Item base, String lore, long sell) {
		CustomItem.of(id, name, ItemKind.MATERIAL, rarity)
			.look(Look.of(base).model("flat/" + id))
			.lore(lore)
			.source(Source.CRAFTED).sell(sell).register();
	}

	private static void parts() {
		part("black_lacquer", "Black Lacquer", Rarity.RARE, Items.INK_SAC, "&7Forty coats. Each one was signed for.", 3_500);
		Costs.of(Recipe.shapeless("black_lacquer", 2), "enchanted_coal", 4, "enchanted_obsidian", 1).register();
		part("green_baize", "Green Baize", Rarity.RARE, Items.LEATHER, "&7Laid on the table so nothing slides. Nothing does.", 3_500);
		Costs.of(Recipe.shapeless("green_baize", 2), "enchanted_string", 4, "enchanted_slime_ball", 1).register();
		part("red_wax", "Red Wax", Rarity.RARE, Items.HONEYCOMB, "&7Poured warm and pressed once. It has never been used on a happy letter.", 3_500);
		Costs.of(Recipe.shapeless("red_wax", 2), "enchanted_redstone", 4, "minecraft:honeycomb", 8).register();
		part("gilt_nib", "Gilt Nib", Rarity.EPIC, Items.GOLD_NUGGET, "&7A pen point cut from something that was not a pen.", 20_000);
		Costs.of(Recipe.shapeless("gilt_nib", 1), "enchanted_gold", 2, "enchanted_diamond", 1, "black_lacquer", 1).register();
		part("letterhead", "Capitol Letterhead", Rarity.EPIC, Items.PAPER, "&7Heavy stock. The printed address has no street.", 20_000);
		Costs.of(Recipe.shapeless("letterhead", 1), "enchanted_sugar_cane", 4, "green_baize", 1, "red_wax", 1).register();
	}

	private static CustomItem weapon(String id, String name, ItemKind kind, Rarity rarity, Item base, String lore) {
		return CustomItem.of(id, name, kind, rarity).look(Look.of(base).model(id)).lore(lore);
	}

	/** A sentence that lands late and has grown. */
	private static void gavel() {
		weapon(Gavel.AXE, "Presiding Gavel", ItemKind.AXE, Rarity.MYTHIC, Items.NETHERITE_AXE, "&7Sentence is passed at once. It is served when the paperwork clears.")
			.stats(DAMAGE, 520, STRENGTH, 230, CRIT_DAMAGE, 60)
			.attackSpeed(0.9)
			.ability(Ability.of("Pass Sentence", Trigger.RIGHT_CLICK, "Names the enemy you look at. Everything you deal to it over the next 5s is added to a sentence that lands as true damage: 2x weapon damage and 85% of what you dealt. If it dies first the sentence is read over the nearest enemy within 8 blocks.", Gavel::sentence).mana(90).cooldown(16))
			.tier(5).source(Source.CRAFTED).sell(5_000_000).register();
		Costs.of(Recipe.shapeless(Gavel.AXE, 1), "black_lacquer", 16, "gilt_nib", 6, "red_wax", 6, "enchanted_obsidian", 8, "refined_iron", 4)
			.station(Station.ALTAR).gate("collection", "iron:4").register();
	}

	/** An attack, refused. */
	private static void stamp() {
		weapon(Stamp.DAGGER, "Rejection Stamp", ItemKind.DAGGER, Rarity.LEGENDARY, Items.IRON_SWORD, "&7Every form came back with this on it. Nobody read why.")
			.stats(DAMAGE, 240, STRENGTH, 120, CRIT_CHANCE, 14, CRIT_DAMAGE, 80, ATTACK_SPEED, 25)
			.ability(Ability.of("Rejected", Trigger.RIGHT_CLICK, "Stamps the enemy you look at for 8s. Its next attack on anyone does nothing and half of it goes back to it as true damage. Anything that shrugs off control only has the attack cut to 40%.", Stamp::reject).mana(45).cooldown(8))
			.tier(5).source(Source.CRAFTED).sell(2_200_000).register();
		Costs.of(Recipe.shapeless(Stamp.DAGGER, 1), "black_lacquer", 8, "red_wax", 12, "gilt_nib", 2, "enchanted_diamond", 12)
			.station(Station.ALTAR).gate("collection", "diamond:4").register();
	}

	/** An enemy, signed over. */
	private static void pen() {
		weapon(Pen.SWORD, "Signing Pen", ItemKind.SWORD, Rarity.MYTHIC, Items.DIAMOND_SWORD, "&7It only needs a name at the bottom. It has never been the name on the line.")
			.stats(DAMAGE, 610, STRENGTH, 250, CRIT_CHANCE, 10, CRIT_DAMAGE, 75, ATTACK_SPEED, 20)
			.ability(Ability.of("Countersign", Trigger.RIGHT_CLICK, "Signs the enemy you look at over to you for 7s. It turns on the nearest other enemy within 16 blocks, hits twice as hard and cannot hurt a player. When the contract lapses it is slowed for 3s. Bosses will not sign.", Pen::sign).mana(110).cooldown(24))
			.tier(5).source(Source.CRAFTED).sell(6_500_000).register();
		Costs.of(Recipe.shapeless(Pen.SWORD, 1), "gilt_nib", 8, "letterhead", 4, "black_lacquer", 12, "refined_gold", 3)
			.station(Station.ALTAR).gate("slayer", "piglin:5").register();
	}

	/** A share of everything, paid out at once. */
	private static void ledger() {
		weapon(Ledger.BOW, "Receiver's Ledger", ItemKind.BOW, Rarity.MYTHIC, Items.BOW, "&7Kept in the left hand. Everything is entered and nothing is written off.")
			.stats(DAMAGE, 430, STRENGTH, 170, CRIT_CHANCE, 12, CRIT_DAMAGE, 55)
			.ability(Ability.of("Audit", Trigger.ON_HIT, "A fully drawn arrow that hits opens an account 5 blocks wide for 10s. 40% of everything you deal inside it is entered. When it closes the whole sum is paid out as true damage to every enemy inside, up to 30 weapon hits.", Ledger::audit).mana(70).cooldown(14))
			.tier(5).source(Source.CRAFTED).sell(4_500_000).register();
		Costs.of(Recipe.shapeless(Ledger.BOW, 1), "green_baize", 16, "letterhead", 6, "gilt_nib", 4, "enchanted_string", 16, "refined_gold", 2)
			.station(Station.ALTAR).gate("collection", "gold:5").register();
	}

	/** Everything in front of you, held. */
	private static void order() {
		weapon(Order.STAFF, "Standing Order", ItemKind.STAFF, Rarity.MYTHIC, Items.BLAZE_ROD, "&7Issued without a name and without a way to appeal. It is followed anyway.")
			.stats(DAMAGE, 110, INTELLIGENCE, 560, ABILITY_DAMAGE, 25, HEALTH, 90)
			.ability(Ability.of("Stop Where You Are", Trigger.RIGHT_CLICK, "Everything within 12 blocks in front of you stops moving for 4s and takes 25% more from you. Anything that will not stop takes 1.5x weapon damage instead. Held enemies are slowed for 3s once released.", Order::command).mana(120).cooldown(20))
			.tier(5).source(Source.CRAFTED).sell(6_000_000).register();
		Costs.of(Recipe.shapeless(Order.STAFF, 1), "black_lacquer", 12, "green_baize", 8, "red_wax", 8, "gilt_nib", 4, "refined_diamond", 1)
			.station(Station.ALTAR).gate("slayer", "warden:4").register();
	}

	/** Whatever it is weakest to, found. */
	private static void opener() {
		weapon(Opener.DAGGER, "Letter Opener", ItemKind.DAGGER, Rarity.LEGENDARY, Items.GOLDEN_SWORD, "&7Opens whatever it is sent. The envelope is usually a person.")
			.stats(DAMAGE, 280, STRENGTH, 135, CRIT_CHANCE, 18, CRIT_DAMAGE, 95, ATTACK_SPEED, 30)
			.ability(Ability.of("Read", Trigger.RIGHT_CLICK, "Opens the enemy you look at for 1.5x weapon damage that ignores defense and reads what it is weakest to: blows, arrows or abilities. For 10s your hits of that kind do 75% more to it.", Opener::read).mana(50).cooldown(8))
			.tier(5).source(Source.CRAFTED).sell(2_400_000).register();
		Costs.of(Recipe.shapeless(Opener.DAGGER, 1), "gilt_nib", 4, "letterhead", 2, "black_lacquer", 6, "enchanted_diamond", 8)
			.station(Station.ALTAR).gate("collection", "iron:4").register();
	}

	private static void relic(String id, String name, Rarity rarity, Item base, String lore, String effect, long sell, Object... stats) {
		CustomItem.of(id, name, ItemKind.RELIC, rarity)
			.look(Look.of(base).model(id))
			.stats(stats)
			.lore(lore, "&7" + effect)
			.tier(4).source(Source.CRAFTED).sell(sell).register();
	}

	private static void relics() {
		relic(Perks.TAPE, "Red Tape Spool", Rarity.EPIC, Items.LEAD, "&7Official. It has never been cut and it is never finished.", "Enemies that hit you are wound in tape and slowed by 30% for 3s.", 95_000, HEALTH, 30, DEFENSE, 10);
		Costs.of(Recipe.shapeless(Perks.TAPE, 1), "red_wax", 6, "letterhead", 2, "enchanted_string", 12).register();
		relic(Perks.RING, "Notary Ring", Rarity.EPIC, Items.GOLD_NUGGET, "&7It witnesses everything and it keeps a seal for one thing at a time.", "Every 8th hit you land is notarised and does 80% more damage.", 95_000, STRENGTH, 20, SPEED, 4);
		Costs.of(Recipe.shapeless(Perks.RING, 1), "gilt_nib", 2, "red_wax", 4, "enchanted_gold", 8).register();
	}

	private static void set(String set, String[] titles, int dye, int[][] stats, int[] weight, long[] sells, boolean signatory) {
		for (int i = 0; i < 4; i++) {
			String id = set + "_" + PIECE[i];
			Look look = Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, dye);
			look = i == 0 ? look.model(id) : look.worn(set).model(id);
			if (i == 1 && signatory) {
				look = look.wings();
			}
			CustomItem.of(id, titles[i], KIND[i], Rarity.LEGENDARY)
				.look(look)
				.stats(HEALTH, stats[0][i], DEFENSE, stats[1][i], signatory ? INTELLIGENCE : STRENGTH, stats[2][i], signatory ? ABILITY_DAMAGE : CRIT_DAMAGE, stats[3][i])
				.set(set)
				.lore(signatory ? "&7Cut to be seen across a long table. The sleeves were made for pens." : "&7Cut to stand in a doorway for a working week. It was never asked to do anything else.")
				.tier(5).source(Source.CRAFTED).sell(sells[i]).register();
			int k = weight[i];
			Recipe recipe = signatory
				? Costs.of(Recipe.shapeless(id, 1), "green_baize", 4 * k, "gilt_nib", k, "red_wax", (k + 1) / 2, "enchanted_gold", 2 * k)
				: Costs.of(Recipe.shapeless(id, 1), "black_lacquer", 4 * k, "gilt_nib", (k + 1) / 2, "red_wax", (k + 1) / 2, "refined_iron", 1);
			recipe.station(Station.ALTAR).gate("collection", signatory ? "gold:5" : "iron:4").register();
		}
	}

	private static void signatory() {
		set(SIGNATORY, new String[] {"Signatory Coronet", "Signatory Mantle", "Signatory Pinstripes", "Signatory Oxfords"}, SIGNATORY_DYE,
			new int[][] {{210, 300, 250, 190}, {120, 175, 145, 110}, {120, 170, 140, 90}, {10, 16, 12, 8}}, new int[] {4, 6, 5, 3},
			new long[] {900_000, 1_300_000, 1_100_000, 800_000}, true);
		ArmorSet.of(SIGNATORY, "Signatory Regalia")
			.bonus(Gear.FULL_SET, "Signed Off: every 10s the next blow a mob lands on you is waived and does nothing. A red seal over your shoulder lights when it is ready.", INTELLIGENCE, 130, HEALTH, 110)
			.passive(Gear.FULL_SET, Frames::signatory)
			.register();
	}

	private static void doorguard() {
		set(DOORGUARD, new String[] {"Doorguard Visor", "Doorguard Cuirass", "Doorguard Greaves", "Doorguard Sabatons"}, DOORGUARD_DYE,
			new int[][] {{230, 330, 275, 215}, {150, 215, 180, 140}, {70, 100, 85, 55}, {12, 18, 14, 10}}, new int[] {4, 6, 5, 3},
			new long[] {900_000, 1_300_000, 1_100_000, 800_000}, false);
		ArmorSet.of(DOORGUARD, "Doorguard Harness")
			.bonus(Gear.FULL_SET, "Hold the Door: standing still for 2s gives +160 Defense and +60 Strength. Every 3s after that it throws back everything within 4 blocks for 0.8x weapon damage.", HEALTH, 120, DEFENSE, 80)
			.passive(Gear.FULL_SET, Frames::doorguard)
			.register();
	}
}
