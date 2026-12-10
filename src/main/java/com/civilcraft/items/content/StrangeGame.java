package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.ATTACK_SPEED;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.HEALTH_REGEN;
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
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.strange.Blockjaw;
import com.civilcraft.items.ability.strange.Hides;
import com.civilcraft.items.ability.strange.Misfit;
import com.civilcraft.items.ability.strange.Skipstep;
import com.civilcraft.items.ability.strange.Stairhorn;
import com.civilcraft.items.ability.strange.Stowaway;
import com.civilcraft.items.ability.strange.Switchback;
import com.civilcraft.items.ability.strange.Trinkets;
import com.civilcraft.world.tunnel.CopyDrops;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Strange game: trophies cut from the animals of the deep copies, which came through worse the further down they were made. Two
 * sets, six weapons, two relics and the parts. Each weapon does what the creature it was cut from used to do.
 */
final class StrangeGame {
	private static final String PELT = CopyDrops.WRONG_PELT.item();
	private static final String ANTLER = CopyDrops.STAIR_ANTLER.item();
	private static final String SHELL = CopyDrops.DOOR_SHELL.item();
	private static final String FEATHER = CopyDrops.SAME_FEATHER.item();
	private static final String JAW = CopyDrops.BLOCKJAW.item();
	private static final String PLATE = "scrimshaw_plate";
	private static final String LASHING = "gut_lashing";
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	private static final String[] PIECE = {"helmet", "chestplate", "leggings", "boots"};

	private StrangeGame() {
	}

	static void register() {
		Buffs.init();
		Stairhorn.init();
		Misfit.init();
		Trinkets.init();
		parts();
		sabre();
		maul();
		bow();
		spear();
		horn();
		net();
		relics();
		wrongpelt();
		doorback();
		String file = "Field trophies | Cut from miscopies";
		ItemTags.file(file, Hides.WRONGPELT, Hides.DOORBACK, Skipstep.SABRE, Blockjaw.MAUL, Stairhorn.BOW, Stowaway.SPEAR, Misfit.HORN, Switchback.NET,
			Trinkets.TOGGLE, Trinkets.LURE, PELT, ANTLER, SHELL, FEATHER, JAW, PLATE, LASHING);
	}

	private static void part(String id, String name, Rarity rarity, Item base, String lore, long sell) {
		part(id, name, rarity, base, lore, sell, Source.CRAFTED, null);
	}

	/** A trophy that drops from the copies, with the band it drops in written on it. */
	private static void trophy(CopyDrops.Band band, String name, Rarity rarity, Item base, String lore, long sell) {
		part(band.item(), name, rarity, base, lore, sell, Source.MOB_DROP, band.where());
	}

	private static void part(String id, String name, Rarity rarity, Item base, String lore, long sell, Source source, String where) {
		CustomItem.of(id, name, ItemKind.MATERIAL, rarity)
			.look(Look.of(base).model("flat/" + id))
			.lore(where == null ? new String[] {lore} : new String[] {lore, where})
			.source(source).sell(sell).register();
	}

	/** The five trophies drop from the copies. Hunter's craft, the plate and the lashing, is still made from what a hunter carries. */
	private static void parts() {
		trophy(CopyDrops.WRONG_PELT, "Wrong Pelt", Rarity.RARE, Items.LEATHER, "Stripes down one side and patches down the other. It is warm on both.", 4_000);
		trophy(CopyDrops.STAIR_ANTLER, "Stair Antler", Rarity.RARE, Items.BONE_MEAL, "It grew one step at a time. The top step is flat and a little worn.", 4_000);
		trophy(CopyDrops.DOOR_SHELL, "Door Shell", Rarity.RARE, Items.TURTLE_SCUTE, "A plate of shell with a small brass door in it. It is locked from the inside.", 4_500);
		trophy(CopyDrops.SAME_FEATHER, "Same Feather", Rarity.RARE, Items.FEATHER, "Every feather on the bird was this one. Look at the others and they are this one too.", 4_000);
		trophy(CopyDrops.BLOCKJAW, "Blockjaw", Rarity.EPIC, Items.BONE, "A jaw with a lump of stone still in it. It had that where its head should be.", 30_000);
		part(PLATE, "Scrimshaw Plate", Rarity.RARE, Items.FLINT, "A slice of bone with a stag cut into it. Someone has counted the antler steps.", 3_500);
		Costs.of(Recipe.shapeless(PLATE, 2), "enchanted_bone", 2, "minecraft:ink_sac", 16).register();
		part(LASHING, "Gut Lashing", Rarity.UNCOMMON, Items.LEAD, "Twisted and dried. It holds a knot better than it should.", 2_500);
		Costs.of(Recipe.shapeless(LASHING, 2), "enchanted_string", 2, "enchanted_rotten_flesh", 2).register();
	}

	private static CustomItem weapon(String id, String name, ItemKind kind, Rarity rarity, Item base, String lore) {
		return CustomItem.of(id, name, kind, rarity).look(Look.of(base).model(id)).lore(lore);
	}

	/** An elk that blinked a few steps over. */
	private static void sabre() {
		weapon(Skipstep.SABRE, "Skipstep Sabre", ItemKind.SWORD, Rarity.LEGENDARY, Items.IRON_SWORD, "The blade is in three pieces with a gap between each. It cuts all the same.")
			.stats(DAMAGE, 270, STRENGTH, 150, CRIT_CHANCE, 15, CRIT_DAMAGE, 85, ATTACK_SPEED, 20)
			.ability(Ability.of("Skip Ahead", Trigger.RIGHT_CLICK, "Skips you up to 3 times, each time to just behind the nearest enemy ahead, and cuts it for 0.8x weapon damage. The swings you left behind land a moment after the last skip and cut every enemy you skipped to for 0.5x more.", Skipstep::skip).mana(60).cooldown(9))
			.tier(5).source(Source.CRAFTED).sell(2_200_000).register();
		Costs.of(Recipe.shapeless(Skipstep.SABRE, 1), ANTLER, 8, FEATHER, 8, PLATE, 4, LASHING, 8, "enchanted_diamond", 16)
			.station(Station.ALTAR).gate("collection", "diamond:4").register();
	}

	/** A jaw that kept the block it had for a head. */
	private static void maul() {
		weapon(Blockjaw.MAUL, "Blockjaw Maul", ItemKind.AXE, Rarity.MYTHIC, Items.NETHERITE_AXE, "It hits, and then it hits again, a little smaller. The block in the jaw has not noticed.")
			.stats(DAMAGE, 520, STRENGTH, 230, CRIT_DAMAGE, 55, HEALTH, 60)
			.attackSpeed(0.9)
			.ability(Ability.of("Smaller Again", Trigger.ON_HIT, "Every hit comes back 3 more times a moment apart, each one smaller: 0.6x, 0.35x and 0.2x weapon damage. If the enemy has fallen by then the echo comes back on the nearest enemy within 6 blocks of it.", Blockjaw::echo).mana(25).cooldown(4))
			.tier(5).source(Source.CRAFTED).sell(5_000_000).register();
		Costs.of(Recipe.shapeless(Blockjaw.MAUL, 1), JAW, 4, PELT, 8, LASHING, 16, "refined_iron", 4)
			.station(Station.ALTAR).gate("slayer", "zombie:5").register();
	}

	/** Antlers that grew as a staircase. */
	private static void bow() {
		weapon(Stairhorn.BOW, "Stairhorn Bow", ItemKind.BOW, Rarity.MYTHIC, Items.BOW, "The limbs go up in steps. Arrows stop on the top one and look down before they go.")
			.stats(DAMAGE, 450, STRENGTH, 170, CRIT_CHANCE, 14, CRIT_DAMAGE, 65)
			.ability(Ability.of("Held Frame", Trigger.ON_HIT, "A fully drawn arrow holds the enemy in one frame for 2.5s. It cannot move. When the frame lets go it takes 1.6x weapon damage and every other enemy within 5 blocks takes 0.6x and loses a frame, standing still for 1s. Bosses are not held and only take the hit.", Stairhorn::hold).mana(50).cooldown(10))
			.tier(5).source(Source.CRAFTED).sell(4_500_000).register();
		Costs.of(Recipe.shapeless(Stairhorn.BOW, 1), ANTLER, 24, LASHING, 16, PLATE, 8, "refined_diamond", 1)
			.station(Station.ALTAR).gate("slayer", "skeleton:5").register();
	}

	/** A rider that does not belong. */
	private static void spear() {
		weapon(Stowaway.SPEAR, "Stowaway Spear", ItemKind.DAGGER, Rarity.LEGENDARY, Items.IRON_SWORD, "There is a little hunter carved on the shaft. Every time you look it is further up.")
			.stats(DAMAGE, 255, STRENGTH, 135, CRIT_CHANCE, 16, CRIT_DAMAGE, 95, ATTACK_SPEED, 25)
			.ability(Ability.of("Send the Rider", Trigger.RIGHT_CLICK, "Sends the rider from the tip to the enemy you look at, up to 14 blocks. It lands for 1.5x weapon damage and rides for 5s, jabbing every second for 0.35x, slowing the enemy by 25% and healing you 1.5% a jab. If its mount falls it hops to the nearest enemy within 8 blocks, up to 2 times.", Stowaway::send).mana(70).cooldown(14))
			.tier(5).source(Source.CRAFTED).sell(2_100_000).register();
		Costs.of(Recipe.shapeless(Stowaway.SPEAR, 1), SHELL, 8, PLATE, 6, LASHING, 12, PELT, 4, "enchanted_iron", 16)
			.station(Station.ALTAR).gate("slayer", "spider:5").register();
	}

	/** A ram that came out the wrong size. */
	private static void horn() {
		weapon(Misfit.HORN, "Misfit Horn", ItemKind.STAFF, Rarity.MYTHIC, Items.BLAZE_ROD, "The note it plays is the right one. It is just played at the wrong size.")
			.stats(DAMAGE, 85, INTELLIGENCE, 500, ABILITY_DAMAGE, 22, HEALTH, 70)
			.ability(Ability.of("Wrong Size", Trigger.RIGHT_CLICK, "Sets every enemy within 9 blocks to the wrong size for 6s. Every second one is huge and slowed by 40% and the rest are tiny and weakened. When the sizes snap back, huge enemies take 1.3x weapon damage and tiny ones 0.8x. Bosses keep their size and take nothing.", Misfit::blow).mana(100).cooldown(18))
			.tier(5).source(Source.CRAFTED).sell(5_500_000).register();
		Costs.of(Recipe.shapeless(Misfit.HORN, 1), JAW, 2, SHELL, 12, PLATE, 8, PELT, 8, "refined_gold", 2)
			.station(Station.ALTAR).gate("slayer", "enderman:4").register();
	}

	/** Gut, bone toggles and the same feather for a weight. */
	private static void net() {
		weapon(Switchback.NET, "Switchback Net", ItemKind.HOE, Rarity.MYTHIC, Items.NETHERITE_HOE, "The weights on the rim are all the same feather. It lands on the pair and not on what is between.")
			.stats(DAMAGE, 400, STRENGTH, 150, ABILITY_DAMAGE, 20, HEALTH, 50)
			.ability(Ability.of("Swap and Snare", Trigger.RIGHT_CLICK, "Throws the net over the enemy you look at and the nearest enemy to it within 10 blocks. They trade places and are tangled for 4s, slowed by 60%. Every second the cord pulls them together and each takes 0.3x weapon damage. When the net closes each takes 1.2x. Bosses are not moved.", Switchback::cast).mana(65).cooldown(12))
			.tier(5).source(Source.CRAFTED).sell(4_800_000).register();
		Costs.of(Recipe.shapeless(Switchback.NET, 1), LASHING, 32, FEATHER, 16, PLATE, 6, "refined_iron", 2)
			.station(Station.ALTAR).gate("collection", "string:5").register();
	}

	private static void relic(String id, String name, Item base, String lore, String effect, long sell, Object... stats) {
		CustomItem.of(id, name, ItemKind.RELIC, Rarity.EPIC)
			.look(Look.of(base).model(id))
			.stats(stats)
			.lore(lore, effect)
			.tier(4).source(Source.CRAFTED).sell(sell).register();
	}

	private static void relics() {
		relic(Trinkets.TOGGLE, "Bone Toggle", Items.BONE, "A knuckle on a gut loop. It only holds when something is pulling.",
			"While an enemy within 8 blocks has you in its sights you have 45 more Defense.", 90_000, DEFENSE, 10, HEALTH, 15);
		Costs.of(Recipe.shapeless(Trinkets.TOGGLE, 1), JAW, 1, LASHING, 6, "enchanted_bone", 6).register();
		relic(Trinkets.LURE, "Scrimshaw Lure", Items.FLINT, "A stag cut into ivory. The antlers go up one step at a time.",
			"Each enemy within 14 blocks that is the wrong size gives you 20 Strength and 10 Crit Damage, up to 4 enemies.", 90_000, STRENGTH, 8, CRIT_DAMAGE, 6);
		Costs.of(Recipe.shapeless(Trinkets.LURE, 1), PLATE, 6, ANTLER, 2, "enchanted_diamond", 4).register();
	}

	private static void set(String set, String[] titles, int dye, int[][] stats, Object[] extra, int[] k, long[] sells, boolean pelt) {
		for (int i = 0; i < 4; i++) {
			String id = set + "_" + PIECE[i];
			Look look = Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, dye);
			look = i == 0 ? look.model(id) : look.worn(set).model(id);
			if (i == 1) {
				look = look.wings();
			}
			CustomItem.of(id, titles[i], KIND[i], Rarity.LEGENDARY)
				.look(look)
				.stats(HEALTH, stats[0][i], DEFENSE, stats[1][i], extra[0], stats[2][i], extra[1], stats[3][i])
				.set(set)
				.lore(pelt ? "Stitched from three animals and worn by a fourth. The pattern changes when you are not looking."
					: "It was a shell once and it is a house now. Knock before you take it off.")
				.tier(5).source(Source.CRAFTED).sell(sells[i]).register();
			int n = k[i];
			Recipe recipe = pelt
				? Costs.of(Recipe.shapeless(id, 1), PELT, 2 * n, LASHING, 2 * n, PLATE, (n + 1) / 2)
				: Costs.of(Recipe.shapeless(id, 1), SHELL, 2 * n, FEATHER, n, ANTLER, (n + 1) / 2);
			recipe.station(Station.ALTAR).gate(pelt ? "collection" : "slayer", pelt ? "bone:5" : "spider:5").register();
		}
	}

	private static void wrongpelt() {
		set(Hides.WRONGPELT, new String[] {"Wrongpelt Hood", "Wrongpelt Mantle", "Wrongpelt Chaps", "Wrongpelt Wraps"}, 0xB9824A,
			new int[][] {{210, 300, 250, 190}, {120, 175, 145, 110}, {50, 70, 60, 35}, {8, 12, 10, 16}},
			new Object[] {STRENGTH, SPEED}, new int[] {4, 6, 5, 3}, new long[] {900_000, 1_300_000, 1_100_000, 800_000}, true);
		ArmorSet.of(Hides.WRONGPELT, "Wrongpelt")
			.bonus(Gear.FULL_SET, "Wrong Animal: every 8s the pelt shows the pattern of a different animal. Stripes give +35 Speed, plates give +70 Defense and spots give +22 Crit Chance. Tracks and claw marks circle you while the set is on.", HEALTH, 100, STRENGTH, 40)
			.passive(Gear.FULL_SET, Hides::wrongpelt)
			.register();
	}

	private static void doorback() {
		set(Hides.DOORBACK, new String[] {"Doorback Crown", "Doorback Shell", "Doorback Greaves", "Doorback Boots"}, 0x6E7048,
			new int[][] {{230, 330, 275, 210}, {150, 215, 180, 140}, {6, 9, 7, 4}, {50, 70, 60, 35}},
			new Object[] {HEALTH_REGEN, STRENGTH}, new int[] {4, 6, 5, 3}, new long[] {900_000, 1_300_000, 1_100_000, 800_000}, false);
		ArmorSet.of(Hides.DOORBACK, "Doorback")
			.bonus(Gear.FULL_SET, "Door Shut: below 35% health the door in the shell closes for 4s. It gives +350 Defense and costs 30 Speed. It will not close again for 30s. Hexes and the same feather circle you while the set is on.", HEALTH, 120, DEFENSE, 60)
			.passive(Gear.FULL_SET, Hides::doorback)
			.register();
	}
}
