package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.ATTACK_SPEED;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FEROCITY;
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
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.ability.BowShots;
import com.civilcraft.items.ability.slayer.Casts;
import com.civilcraft.items.ability.slayer.EndermanGear;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.slayer.PiglinGear;
import com.civilcraft.items.ability.slayer.SkeletonGear;
import com.civilcraft.items.ability.slayer.SlimeGear;
import com.civilcraft.items.ability.slayer.SpiderGear;
import com.civilcraft.items.ability.slayer.WardenGear;
import com.civilcraft.items.ability.slayer.ZombieGear;
import com.civilcraft.stats.Stat;
import com.civilcraft.stats.StatMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * The seven slayer families' armor sets and weapons. Each item has a base form and an Ascended form that the Runic Altar
 * upgrades in place; the form differences are the stat rows and the upgraded abilities and bonuses.
 */
final class SlayerGear {
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	private static final Item[] IRON = {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS};
	private static final Item[] CHAINMAIL = {Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS};
	private static final Item[] GOLD = {Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS};
	private static final Item[] NETHERITE = {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS};

	private static final Stat[] ZOMBIE = {HEALTH, DEFENSE, STRENGTH, CRIT_DAMAGE, HEALTH_REGEN};
	private static final Stat[] SPIDER = {HEALTH, DEFENSE, STRENGTH, CRIT_CHANCE, CRIT_DAMAGE, SPEED};
	private static final Stat[] SKELETON = {HEALTH, DEFENSE, STRENGTH, CRIT_CHANCE, CRIT_DAMAGE};
	private static final Stat[] SLIME = {HEALTH, DEFENSE, INTELLIGENCE, ABILITY_DAMAGE};
	private static final Stat[] PIGLIN = {HEALTH, DEFENSE, STRENGTH, CRIT_CHANCE, CRIT_DAMAGE, FEROCITY};

	/** One armor piece: base and Ascended stat values in the family's column order, and the base recipe. */
	private record Piece(String id, String name, double[] base, double[] ascended, Object[] cost) {
	}

	private SlayerGear() {
	}

	static void register() {
		Casts.init();
		BowShots.init();
		ZombieGear.init();
		SpiderGear.init();
		SkeletonGear.init();
		SlimeGear.init();
		EndermanGear.init();
		PiglinGear.init();
		WardenGear.init();
		zombie();
		spider();
		skeleton();
		slime();
		enderman();
		piglin();
		warden();
	}

	private static void zombie() {
		armorSet("zombie", "gravecaller", Rarity.RARE, 2, ZOMBIE, looks(IRON, null, "ward", "emerald"),
			"&7Dug up and put to better use.",
			new Object[] {"tyrant_heartstone", 1, "grave_core", 2, "rot_tusk", 8, "enchanted_rotten_flesh", 32},
			new Piece("gravecaller_helmet", "Gravecaller Helm", v(73, 47, 4, 4, 2), v(125, 80, 8, 8, 4),
				new Object[] {"grave_silt", 48, "rot_tusk", 2, "enchanted_rotten_flesh", 8}),
			new Piece("gravecaller_chestplate", "Gravecaller Plate", v(106, 69, 6, 6, 3), v(182, 117, 11, 11, 6),
				new Object[] {"grave_silt", 72, "rot_tusk", 4, "grave_core", 1, "enchanted_rotten_flesh", 12}),
			new Piece("gravecaller_leggings", "Gravecaller Greaves", v(86, 56, 5, 5, 3), v(148, 95, 9, 9, 5),
				new Object[] {"grave_silt", 60, "rot_tusk", 3, "grave_core", 1, "enchanted_rotten_flesh", 10}),
			new Piece("gravecaller_boots", "Gravecaller Boots", v(65, 43, 5, 5, 2), v(115, 73, 7, 7, 5),
				new Object[] {"grave_silt", 40, "rot_tusk", 2, "enchanted_rotten_flesh", 6}));
		ArmorSet.of("gravecaller", "Gravecaller")
			.bonus(Gear.FULL_SET, "Grave Hunger: kills heal 4% of your max HP, 6% for zombie kills.")
			.upgradedBonus(Gear.FULL_SET, "Grave Hunger: kills heal 4% of your max HP, 6% for zombie kills. Rise Again: lethal damage leaves you at 20% HP and throws mobs back (every 2 minutes).")
			.register();

		CustomItem.of("grave_cleaver", "Grave Cleaver", ItemKind.AXE, Rarity.RARE)
			.look(Look.of(Items.IRON_AXE))
			.stats(DAMAGE, 145, STRENGTH, 60, CRIT_CHANCE, 5, CRIT_DAMAGE, 20)
			.upgraded("Ascended", StatMap.of(DAMAGE, 260, STRENGTH, 110, CRIT_CHANCE, 5, CRIT_DAMAGE, 30))
			.ability(Ability.of("Rot Cleave", Trigger.ON_HIT, "Also hits enemies within 2.5 blocks in front of you for 50%. +25% damage against zombies.", ZombieGear::rotCleave))
			.upgradedAbility(Ability.of("Rot Cleave", Trigger.ON_HIT, "Cleaves for 65%. Every 5th hit raises a grave spike under the target for +150%. +25% damage against zombies.", ZombieGear::rotCleave))
			.lore("&7Heavy enough that it stays down this time.")
			.tier(2).source(Source.CRAFTED).sell(60_000).register();
		weaponRecipes("zombie", "grave_cleaver", new Object[] {"grave_silt", 64, "rot_tusk", 4, "grave_core", 1, "enchanted_iron", 8},
			new Object[] {"tyrant_heartstone", 1, "grave_core", 3, "rot_tusk", 12});
	}

	private static void spider() {
		armorSet("spider", "broodsilk", Rarity.RARE, 2, SPIDER, looks(LEATHER, 0x3B2A4F, "silence", "amethyst"),
			"&7Cloth that remembers every web it was spun in.",
			new Object[] {"weaver_heartstone", 1, "brood_core", 2, "venom_gland", 8, "enchanted_string", 32},
			new Piece("broodsilk_helmet", "Broodsilk Cowl", v(48, 33, 6, 4, 13, 2), v(88, 59, 12, 5, 23, 3),
				new Object[] {"brood_silk", 48, "venom_gland", 2, "enchanted_string", 8}),
			new Piece("broodsilk_chestplate", "Broodsilk Wrap", v(70, 48, 10, 6, 19, 3), v(128, 86, 18, 8, 34, 5),
				new Object[] {"brood_silk", 72, "venom_gland", 4, "brood_core", 1, "enchanted_string", 12}),
			new Piece("broodsilk_leggings", "Broodsilk Leggings", v(57, 39, 8, 5, 16, 3), v(104, 70, 14, 7, 27, 4),
				new Object[] {"brood_silk", 60, "venom_gland", 3, "brood_core", 1, "enchanted_string", 10}),
			new Piece("broodsilk_boots", "Broodsilk Slippers", v(45, 30, 6, 5, 12, 2), v(80, 55, 11, 5, 21, 3),
				new Object[] {"brood_silk", 40, "venom_gland", 2, "enchanted_string", 6}));
		ArmorSet.of("broodsilk", "Broodsilk")
			.bonus(Gear.FULL_SET, "Silk Lines: a critical hit binds you to the target for 8s. It takes +10% damage from you and is slowed 15% (not bosses).")
			.upgradedBonus(Gear.FULL_SET, "Silk Lines: a critical hit binds you to the target for 8s. It takes +10% damage from you and is slowed 15% (not bosses). Brood Swarm: every 10th crit sends 3 spiderlings biting for 6s.")
			.register();

		CustomItem.of("brood_fang", "Brood Fang", ItemKind.DAGGER, Rarity.RARE)
			.look(Look.of(Items.IRON_SWORD).tint(0x3B2A4F))
			.stats(DAMAGE, 115, STRENGTH, 60, CRIT_CHANCE, 10, CRIT_DAMAGE, 25, ATTACK_SPEED, 30)
			.upgraded("Ascended", StatMap.of(DAMAGE, 210, STRENGTH, 110, CRIT_CHANCE, 10, CRIT_DAMAGE, 40, ATTACK_SPEED, 30))
			.ability(Ability.of("Web Lunge", Trigger.RIGHT_CLICK, "Lunge up to 6 blocks along a silk line to the enemy you aim at and strike for 1.5x weapon damage.", SpiderGear::webLunge).mana(30).cooldown(4))
			.upgradedAbility(Ability.of("Web Lunge", Trigger.RIGHT_CLICK, "Lunge up to 8 blocks to the enemy you aim at and strike for 2x weapon damage. Your landing spot gets a web patch that slows mobs 40% for 3s.", SpiderGear::webLunge).mana(30).cooldown(4))
			.lore("&7Still warm from the thing it came out of.")
			.tier(2).source(Source.CRAFTED).sell(60_000).register();
		weaponRecipes("spider", "brood_fang", new Object[] {"brood_silk", 64, "venom_gland", 4, "brood_core", 1, "enchanted_iron", 8},
			new Object[] {"weaver_heartstone", 1, "brood_core", 3, "venom_gland", 12});
	}

	private static void skeleton() {
		armorSet("skeleton", "ossuary", Rarity.RARE, 2, SKELETON, looks(CHAINMAIL, null, "rib", "quartz"),
			"&7Rattles a little before it holds.",
			new Object[] {"marshal_heartstone", 1, "ossein_core", 2, "marshal_insignia", 8, "enchanted_bone", 32},
			new Piece("ossuary_helmet", "Ossuary Skullcap", v(55, 39, 9, 2, 11), v(95, 66, 15, 3, 19),
				new Object[] {"marrow_shard", 48, "marshal_insignia", 2, "enchanted_bone", 8}),
			new Piece("ossuary_chestplate", "Ossuary Ribcage", v(80, 56, 13, 3, 16), v(138, 96, 22, 5, 27),
				new Object[] {"marrow_shard", 72, "marshal_insignia", 4, "ossein_core", 1, "enchanted_bone", 12}),
			new Piece("ossuary_leggings", "Ossuary Tassets", v(65, 46, 10, 3, 13), v(112, 78, 18, 4, 22),
				new Object[] {"marrow_shard", 60, "marshal_insignia", 3, "ossein_core", 1, "enchanted_bone", 10}),
			new Piece("ossuary_boots", "Ossuary Boots", v(50, 34, 8, 2, 10), v(85, 60, 15, 3, 17),
				new Object[] {"marrow_shard", 40, "marshal_insignia", 2, "enchanted_bone", 6}));
		ArmorSet.of("ossuary", "Ossuary")
			.bonus(Gear.FULL_SET, "Marrow Volley: every 3rd fully charged shot also fires 5 bone shards for 30% damage each.")
			.upgradedBonus(Gear.FULL_SET, "Marrow Volley: every 3rd fully charged shot also fires 5 bone shards for 30% damage each. Marshal's Command: sneak and right click the Longbow to plant a war banner.")
			.register();

		CustomItem.of("marshal_longbow", "Marshal's Longbow", ItemKind.BOW, Rarity.RARE)
			.look(Look.of(Items.BOW))
			.stats(DAMAGE, 140, STRENGTH, 60, CRIT_CHANCE, 5, CRIT_DAMAGE, 25)
			.upgraded("Ascended", StatMap.of(DAMAGE, 250, STRENGTH, 110, CRIT_CHANCE, 5, CRIT_DAMAGE, 35))
			.ability(Ability.of("Pinning Shot", Trigger.ON_HIT, "A fully charged arrow that hits a target standing near the ground raises bone spikes around it for 40% splash.", SkeletonGear::pinningShot))
			.upgradedAbility(Ability.of("Pinning Shot", Trigger.ON_HIT, "A fully charged arrow that hits a target standing near the ground raises bone spikes around it for 60% splash and roots mobs for 0.5s.", SkeletonGear::pinningShot))
			.upgradedAbility(Ability.of("Marshal's Command", Trigger.SNEAK_RIGHT_CLICK, "With the full Ossuary set: plant a bone war banner for 10s. You and allies within 8 blocks fire arrows that pierce 1 extra target and deal +15%.", SkeletonGear::marshalsCommand).mana(80).cooldown(25))
			.lore("&7The last order it gave is still being obeyed.")
			.tier(2).source(Source.CRAFTED).sell(60_000).register();
		weaponRecipes("skeleton", "marshal_longbow", new Object[] {"marrow_shard", 64, "marshal_insignia", 4, "ossein_core", 1, "enchanted_string", 8},
			new Object[] {"marshal_heartstone", 1, "ossein_core", 3, "marshal_insignia", 12});
	}

	private static void slime() {
		armorSet("slime", "bogmantle", Rarity.RARE, 2, SLIME, looks(LEATHER, 0x4F7A3A, "wild", "emerald"),
			"&7It never quite stops moving.",
			new Object[] {"mire_heartstone", 1, "mire_core", 2, "bog_pearl", 8, "enchanted_slime_ball", 32},
			new Piece("bogmantle_helmet", "Bogmantle Hood", v(55, 37, 44, 1), v(95, 64, 73, 2),
				new Object[] {"mire_gel", 48, "bog_pearl", 2, "enchanted_slime_ball", 8}),
			new Piece("bogmantle_chestplate", "Bogmantle Robe", v(80, 54, 64, 2), v(138, 93, 106, 3),
				new Object[] {"mire_gel", 72, "bog_pearl", 4, "mire_core", 1, "enchanted_slime_ball", 12}),
			new Piece("bogmantle_leggings", "Bogmantle Leggings", v(65, 44, 52, 1), v(112, 75, 86, 3),
				new Object[] {"mire_gel", 60, "bog_pearl", 3, "mire_core", 1, "enchanted_slime_ball", 10}),
			new Piece("bogmantle_boots", "Bogmantle Boots", v(50, 35, 40, 1), v(85, 58, 65, 2),
				new Object[] {"mire_gel", 40, "bog_pearl", 2, "enchanted_slime_ball", 6}));
		ArmorSet.of("bogmantle", "Bogmantle")
			.bonus(Gear.FULL_SET, "Gelatinous: 20% chance to shed a slime that absorbs half of a hit (3s). Your abilities leave a mire puddle that slows enemies 30%.")
			.upgradedBonus(Gear.FULL_SET, "Gelatinous: 20% chance to shed a slime that absorbs half of a hit (3s). Your abilities leave a mire puddle that slows enemies 30%. King's Bounce: landing within 3s of a cast releases a slime shockwave.")
			.passive(Gear.FULL_SET, SlimeGear::passive)
			.register();

		CustomItem.of("mire_scepter", "Mire Scepter", ItemKind.STAFF, Rarity.RARE)
			.look(Look.of(Items.BLAZE_ROD).tint(0x6BBF3A))
			.stats(DAMAGE, 60, INTELLIGENCE, 150, ABILITY_DAMAGE, 5)
			.upgraded("Ascended", StatMap.of(DAMAGE, 90, INTELLIGENCE, 260, ABILITY_DAMAGE, 5))
			.ability(Ability.of("Mire Glob", Trigger.RIGHT_CLICK, "Lob a slime glob that bursts in 3 blocks for 1,000 base ability damage and leaves a slowing puddle.", SlimeGear::mireGlob).mana(50).cooldown(1))
			.upgradedAbility(Ability.of("Mire Glob", Trigger.RIGHT_CLICK, "Lob a slime glob that bursts in 3 blocks for 1,400 base ability damage, then splits into 3 small globs for 40% each.", SlimeGear::mireGlob).mana(80).cooldown(1))
			.lore("&7Handle with something you can afford to lose.")
			.tier(2).source(Source.CRAFTED).sell(60_000).register();
		weaponRecipes("slime", "mire_scepter", new Object[] {"mire_gel", 64, "bog_pearl", 4, "mire_core", 1, "enchanted_slime_ball", 8},
			new Object[] {"mire_heartstone", 1, "mire_core", 3, "bog_pearl", 12});
	}

	private static void enderman() {
		armorSet("enderman", "nullweave", Rarity.EPIC, 3, SPIDER, looks(LEATHER, 0x1E0F33, "vex", "amethyst"),
			"&7Stitched from the places between places.",
			new Object[] {"riftwalker_heartstone", 3, "null_core", 4, "refined_ender_pearl", 1},
			new Piece("nullweave_helmet", "Nullweave Mask", v(92, 64, 13, 4, 22, 2), v(158, 97, 22, 5, 31, 3),
				new Object[] {"null_dust", 64, "phase_lens", 4, "null_core", 2, "enchanted_ender_pearl", 16}),
			new Piece("nullweave_chestplate", "Nullweave Robe", v(134, 93, 19, 6, 32, 3), v(230, 141, 32, 8, 45, 5),
				new Object[] {"null_dust", 96, "phase_lens", 6, "null_core", 3, "enchanted_ender_pearl", 24}),
			new Piece("nullweave_leggings", "Nullweave Leggings", v(109, 75, 16, 5, 26, 3), v(187, 114, 26, 7, 36, 4),
				new Object[] {"null_dust", 80, "phase_lens", 5, "null_core", 2, "enchanted_ender_pearl", 20}),
			new Piece("nullweave_boots", "Nullweave Boots", v(85, 58, 12, 5, 20, 2), v(145, 88, 20, 5, 28, 3),
				new Object[] {"null_dust", 48, "phase_lens", 3, "null_core", 2, "enchanted_ender_pearl", 12}));
		ArmorSet.of("nullweave", "Nullweave")
			.bonus(Gear.FULL_SET, "Rift Mark: a critical hit marks the target for 5s. Your first hit on it from behind, or within 1s of a teleport, deals +40%.")
			.upgradedBonus(Gear.FULL_SET, "Rift Mark: a critical hit marks the target for 5s. Your first hit on it from behind, or within 1s of a teleport, deals +40%. Null Echo: your next hit replays 0.5s later for 35% (6s).")
			.register();

		CustomItem.of("rift_katana", "Rift Katana", ItemKind.SWORD, Rarity.EPIC)
			.look(Look.of(Items.NETHERITE_SWORD).model("rift_katana"))
			.stats(DAMAGE, 260, STRENGTH, 110, CRIT_CHANCE, 5, CRIT_DAMAGE, 30)
			.upgraded("Ascended", StatMap.of(DAMAGE, 430, STRENGTH, 180, CRIT_CHANCE, 5, CRIT_DAMAGE, 50))
			.ability(Ability.of("Riftcut", Trigger.RIGHT_CLICK, "Teleport up to 8 blocks forward, dealing 2x weapon damage to every enemy you cross.", EndermanGear::riftcut).mana(60).cooldown(5))
			.upgradedAbility(Ability.of("Rift Return", Trigger.RIGHT_CLICK, "Right click again within 2s of Riftcut, free, to return to where you started.", EndermanGear::riftReturn))
			.upgradedAbility(Ability.of("Riftcut", Trigger.RIGHT_CLICK, "Teleport up to 10 blocks forward, dealing 2.5x weapon damage to every enemy you cross.", EndermanGear::riftcut).mana(80).cooldown(5))
			.lore("&7The cut lands a hand's width ahead of the blade.")
			.tier(3).source(Source.CRAFTED).sell(400_000).register();
		weaponRecipes("enderman", "rift_katana", new Object[] {"null_dust", 96, "phase_lens", 6, "null_core", 3, "enchanted_obsidian", 16},
			new Object[] {"riftwalker_heartstone", 4, "null_core", 6, "refined_ender_pearl", 1});
	}

	private static void piglin() {
		armorSet("piglin", "warplate", Rarity.EPIC, 3, PIGLIN, looks(GOLD, null, "snout", "netherite"),
			"&7Gold worn as a threat.",
			new Object[] {"warlord_heartstone", 3, "gilded_core", 4, "refined_gold", 1},
			new Piece("warplate_helmet", "Gilded War Helm", v(99, 68, 15, 1, 11, 3), v(167, 103, 24, 2, 17, 5),
				new Object[] {"gilt_scrap", 64, "warlord_seal", 4, "gilded_core", 2, "enchanted_gold", 16}),
			new Piece("warplate_chestplate", "Gilded Warplate", v(144, 99, 22, 2, 16, 5), v(243, 150, 35, 3, 26, 8),
				new Object[] {"gilt_scrap", 96, "warlord_seal", 6, "gilded_core", 3, "enchanted_gold", 24}),
			new Piece("warplate_leggings", "Gilded War Tassets", v(117, 81, 18, 1, 13, 4), v(198, 122, 29, 3, 21, 7),
				new Object[] {"gilt_scrap", 80, "warlord_seal", 5, "gilded_core", 2, "enchanted_gold", 20}),
			new Piece("warplate_boots", "Gilded War Sabatons", v(90, 62, 15, 1, 10, 3), v(152, 95, 22, 2, 16, 5),
				new Object[] {"gilt_scrap", 48, "warlord_seal", 3, "gilded_core", 2, "enchanted_gold", 12}));
		ArmorSet.of("warplate", "Gilded Warplate")
			.bonus(Gear.FULL_SET, "Gilded Fury: kills give +10% coins and a gold stack (+3 Ferocity for 15s, up to 5).")
			.upgradedBonus(Gear.FULL_SET, "Gilded Fury: kills give +10% coins and a gold stack (+3 Ferocity for 15s, up to 5). Warlord's Tithe: a hit at 5 stacks calls a gold meteor for 3x that hit and spends the stacks.")
			.register();

		CustomItem.of("warlord_halberd", "Warlord's Halberd", ItemKind.AXE, Rarity.EPIC)
			.look(Look.of(Items.GOLDEN_AXE).model("warlord_halberd"))
			.stats(DAMAGE, 255, STRENGTH, 110, CRIT_DAMAGE, 30, FEROCITY, 10)
			.upgraded("Ascended", StatMap.of(DAMAGE, 425, STRENGTH, 180, CRIT_DAMAGE, 50, FEROCITY, 15))
			.ability(Ability.of("Sweep of Tribute", Trigger.RIGHT_CLICK, "A 270 degree sweep of radius 4 for 1.5x weapon damage with heavy knockback. Each enemy hit adds a gold stack, or +2% damage for 5s without the set.", PiglinGear::sweepOfTribute).mana(70).cooldown(8))
			.upgradedAbility(Ability.of("Sweep of Tribute", Trigger.RIGHT_CLICK, "A 270 degree sweep of radius 5 for 2x weapon damage with heavy knockback. Each enemy hit adds a gold stack, or +2% damage for 5s without the set.", PiglinGear::sweepOfTribute).mana(70).cooldown(8))
			.lore("&7It was used to collect debts. It still is.")
			.tier(3).source(Source.CRAFTED).sell(400_000).register();
		weaponRecipes("piglin", "warlord_halberd", new Object[] {"gilt_scrap", 96, "warlord_seal", 6, "gilded_core", 3, "enchanted_gold", 16},
			new Object[] {"warlord_heartstone", 4, "gilded_core", 6, "refined_gold", 1});
	}

	private static void warden() {
		armorSet("warden", "echoplate", Rarity.LEGENDARY, 4, SKELETON, looks(NETHERITE, null, "silence", "diamond"),
			"&7It hums back at the dark.",
			new Object[] {"deepsworn_heartstone", 2, "deepsworn_core", 3, "sculk_tendon", 6},
			new Piece("echoplate_helmet", "Echoplate Helm", v(198, 123, 15, 2, 13), v(229, 141, 19, 3, 15),
				new Object[] {"deep_residue", 64, "sculk_tendon", 6, "deepsworn_core", 6, "refined_diamond", 1}),
			new Piece("echoplate_chestplate", "Echoplate Cuirass", v(288, 179, 22, 3, 19), v(333, 205, 27, 4, 22),
				new Object[] {"deep_residue", 96, "sculk_tendon", 9, "deepsworn_core", 9, "refined_diamond", 1}),
			new Piece("echoplate_leggings", "Echoplate Greaves", v(234, 146, 18, 3, 16), v(270, 166, 22, 3, 18),
				new Object[] {"deep_residue", 80, "sculk_tendon", 7, "deepsworn_core", 7, "refined_diamond", 1}),
			new Piece("echoplate_boots", "Echoplate Sabatons", v(180, 112, 15, 2, 12), v(208, 128, 17, 2, 15),
				new Object[] {"deep_residue", 48, "sculk_tendon", 5, "deepsworn_core", 5, "refined_diamond", 1}));
		ArmorSet.of("echoplate", "Echoplate")
			.bonus(Gear.FULL_SET, "Resonance: 20% of damage you take is stored. Sneak and right click with a weapon (12s) to release a sonic ring of radius 6 for 4x the stored amount, ignoring defense.")
			.upgradedBonus(Gear.FULL_SET, "Resonance: 20% of damage you take is stored. Sneak and right click with a weapon (12s) to release a sonic ring of radius 8 for 4x the stored amount, ignoring defense. It heals you for 30% of the damage dealt.")
			.passive(Gear.FULL_SET, WardenGear::ring)
			.register();

		CustomItem.of("deepsworn_glaive", "Deepsworn Glaive", ItemKind.SWORD, Rarity.LEGENDARY)
			.look(Look.of(Items.NETHERITE_SWORD).model("deepsworn_glaive"))
			.stats(DAMAGE, 430, STRENGTH, 180, CRIT_CHANCE, 5, CRIT_DAMAGE, 50)
			.upgraded("Ascended", StatMap.of(DAMAGE, 470, STRENGTH, 200, CRIT_CHANCE, 5, CRIT_DAMAGE, 55))
			.ability(Ability.of("Sonic Lance", Trigger.RIGHT_CLICK, "After a 0.5s charge, fire a piercing beam 16 blocks long for 3x weapon damage to everything in line.", WardenGear::sonicLance).mana(90).cooldown(6))
			.upgradedAbility(Ability.of("Sonic Lance", Trigger.RIGHT_CLICK, "After a 0.5s charge, fire a piercing beam 16 blocks long for 3.5x weapon damage. It leaves a resonance line that strikes once more for 50%.", WardenGear::sonicLance).mana(90).cooldown(6))
			.lore("&7Swing it and you hear the hit before you feel it.")
			.tier(4).source(Source.CRAFTED).sell(2_000_000).register();
		weaponRecipes("warden", "deepsworn_glaive", new Object[] {"deep_residue", 96, "sculk_tendon", 8, "deepsworn_core", 8, "refined_diamond", 1},
			new Object[] {"deepsworn_heartstone", 2, "deepsworn_core", 4, "sculk_tendon", 8});
	}

	private static double[] v(double... values) {
		return values;
	}

	/** The four worn looks of a family: undyed material or leather with a dye, plus its trim. */
	private static Look[] looks(Item[] material, Integer dye, String pattern, String trimMaterial) {
		ArmorLook worn = material == LEATHER ? ArmorLook.LEATHER : material == IRON ? ArmorLook.IRON : material == CHAINMAIL ? ArmorLook.CHAINMAIL
			: material == GOLD ? ArmorLook.GOLD : ArmorLook.NETHERITE;
		Look[] looks = new Look[KIND.length];
		for (int i = 0; i < looks.length; i++) {
			Look look = Look.of(material[i]);
			looks[i] = (dye == null ? look.armor(worn) : look.armor(worn, dye)).trim(pattern, trimMaterial);
		}
		return looks;
	}

	private static Object[] pairs(Stat[] columns, double[] values) {
		Object[] pairs = new Object[columns.length * 2];
		for (int i = 0; i < columns.length; i++) {
			pairs[i * 2] = columns[i];
			pairs[i * 2 + 1] = values[i];
		}
		return pairs;
	}

	/** Registers the four pieces with their base recipes and the Ascended altar upgrades. Slayer level 2 crafts, level 5 ascends. */
	private static void armorSet(String family, String setId, Rarity rarity, int tier, Stat[] columns, Look[] looks, String lore, Object[] upgrade, Piece... pieces) {
		for (int i = 0; i < pieces.length; i++) {
			Piece piece = pieces[i];
			CustomItem.of(piece.id(), piece.name(), KIND[i], rarity)
				.look(looks[i].worn(setId))
				.stats(pairs(columns, piece.base()))
				.upgraded("Ascended", StatMap.of(pairs(columns, piece.ascended())))
				.set(setId)
				.lore(lore)
				.tier(tier).source(Source.CRAFTED).sell(sellPrice(tier)).register();
			Costs.of(Recipe.shapeless(piece.id(), 1), piece.cost()).gate("slayer", family + ":2").register();
			Costs.of(Recipe.upgrade(piece.id()), upgrade).gate("slayer", family + ":5").register();
		}
	}

	/** Slayer level 1 crafts the weapon, level 4 ascends it. */
	private static void weaponRecipes(String family, String id, Object[] cost, Object[] upgrade) {
		Costs.of(Recipe.shapeless(id, 1), cost).gate("slayer", family + ":1").register();
		Costs.of(Recipe.upgrade(id), upgrade).gate("slayer", family + ":4").register();
	}

	private static long sellPrice(int tier) {
		return switch (tier) {
			case 2 -> 20_000;
			case 3 -> 120_000;
			default -> 600_000;
		};
	}
}
