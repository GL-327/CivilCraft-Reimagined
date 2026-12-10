package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.ATTACK_SPEED;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.Ability;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.Station;
import com.civilcraft.items.Trigger;
import com.civilcraft.items.ability.catalogue.CopyDagger;
import com.civilcraft.items.ability.catalogue.DinoSmash;
import com.civilcraft.items.ability.catalogue.EarlyShadow;
import com.civilcraft.items.ability.catalogue.HeldBolt;
import com.civilcraft.items.ability.catalogue.HeldBreath;
import com.civilcraft.items.ability.catalogue.NightCut;
import com.civilcraft.items.ability.catalogue.NoonSpear;
import com.civilcraft.items.ability.catalogue.PocketMoon;
import com.civilcraft.items.ability.catalogue.Replay;
import com.civilcraft.items.ability.catalogue.StoppedClock;
import com.civilcraft.items.ability.slayer.Gear;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Non-conforming objects held for collection. Each is one big thing from the original world that the copy got wrong: the wrong size,
 * the wrong material or frozen at the wrong moment. The file code is N, a number and two letters for the class.
 */
final class CatalogueN {
	private CatalogueN() {
	}

	static void register() {
		DinoSmash.init();
		HeldBolt.init();
		Replay.init();
		StoppedClock.init();
		HeldBreath.init();
		EarlyShadow.init();
		dinoSmash();
		heldBolt();
		nightCut();
		pocketMoon();
		replay();
		noonSpear();
		copyDagger();
		stoppedClock();
		heldBreath();
		earlyShadow();
	}

	private static void file(String code, String id) {
		ItemTags.file(code + " | Non-conforming object, hold for collection", id);
	}

	/** One shared shape: a weapon, its stats, its one or two abilities and a recipe at the altar. */
	private static CustomItem weapon(String id, String name, ItemKind kind, Rarity rarity, Item base, String lore, Object[] stats, long sell, Ability... abilities) {
		CustomItem item = CustomItem.of(id, name, kind, rarity).look(Look.of(base).model(id)).stats(stats);
		for (Ability ability : abilities) {
			item = item.ability(ability);
		}
		return item.lore(lore).tier(5).source(Source.CRAFTED).sell(sell).register();
	}

	private static void dinoSmash() {
		weapon(DinoSmash.ID, "N-14-MH \"Dino Smash\"", ItemKind.AXE, Rarity.SOVEREIGN, Items.STONE_AXE, "&7A fossil that came through smiling. It has not stopped.",
			new Object[] {DAMAGE, 780, STRENGTH, 310, CRIT_CHANCE, 8, CRIT_DAMAGE, 90}, 18_000_000L,
			Ability.of("Extinction", Trigger.RIGHT_CLICK, "Leap forward as a pale blue comet lands where you aim. It hits for 6x weapon damage, then three shock rings pass out to 8.5 blocks for 1.5x each and fossil spikes rise. Enemies within 6 blocks are held still for 2s and take 30% more damage from everything for 5s.", DinoSmash::extinction).mana(160).cooldown(20),
			Ability.of("Big Bite", Trigger.PASSIVE, "Every fourth melee hit is a bite: triple damage and you heal 6% of the damage it deals.", Gear::onEvents),
			Ability.of("Stampede", Trigger.SNEAK_RIGHT_CLICK, "Ghosts of three beasts charge 14 blocks down a line after a short warning. Enemies in the way take 5x weapon damage and are thrown up.", DinoSmash::stampede).mana(110).cooldown(12));
		Costs.of(Recipe.shapeless(DinoSmash.ID, 1), "hillfold_maul", 1, "colossus_heartrock", 16, "tyrant_heartstone", 6, "runic_keystone", 1, "warlord_heartstone", 4)
			.station(Station.ALTAR).gate("slayer", "piglin:7").register();
		file("N-14-MH", DinoSmash.ID);
	}

	private static void heldBolt() {
		weapon(HeldBolt.ID, "N-03-LB \"Held Bolt\"", ItemKind.BOW, Rarity.MYTHIC, Items.BOW, "&7Strung with lightning, stopped half way down.",
			new Object[] {DAMAGE, 560, STRENGTH, 225, CRIT_CHANCE, 12, CRIT_DAMAGE, 70}, 4_200_000L,
			Ability.of("Hold the Bolt", Trigger.SNEAK_RIGHT_CLICK, "For 5s every fully drawn arrow hangs in the air where it is, up to 6. Then they all fly at the spot you are aiming at, and a bolt falls there for 1.4x weapon damage for each arrow in an area of 4 blocks.", HeldBolt::hold).mana(90).cooldown(14));
		Costs.of(Recipe.shapeless(HeldBolt.ID, 1), "gale_eye", 8, "rime_crystal", 16, "enchanted_string", 32, "runic_keystone", 1, "riftwalker_heartstone", 2)
			.station(Station.ALTAR).gate("slayer", "enderman:5").register();
		file("N-03-LB", HeldBolt.ID);
	}

	private static void nightCut() {
		weapon(NightCut.ID, "N-22-NS \"Night Cut\"", ItemKind.SWORD, Rarity.MYTHIC, Items.NETHERITE_SWORD, "&7A slice of the night sky. The stars are still out.",
			new Object[] {DAMAGE, 600, STRENGTH, 235, CRIT_CHANCE, 10, CRIT_DAMAGE, 75}, 4_500_000L,
			Ability.of("Night Strip", Trigger.RIGHT_CLICK, "Cut a strip of night 11 blocks long in front of you. The cut hits for 3x weapon damage and blinds. The strip stays for 8s and hits anything standing in it for 0.7x weapon damage every half second, slowing and blinding it.", NightCut::cut).mana(100).cooldown(14));
		Costs.of(Recipe.shapeless(NightCut.ID, 1), "gloom_spore", 8, "null_core", 4, "scorch_glass", 8, "enchanted_obsidian", 32, "deepsworn_heartstone", 1)
			.station(Station.ALTAR).gate("slayer", "warden:5").register();
		file("N-22-NS", NightCut.ID);
	}

	private static void pocketMoon() {
		weapon(PocketMoon.ID, "N-31-MN \"Pocket Moon\"", ItemKind.STAFF, Rarity.MYTHIC, Items.BLAZE_ROD, "&7A small moon with its own tides. It comes when called.",
			new Object[] {DAMAGE, 420, STRENGTH, 170, INTELLIGENCE, 400, ABILITY_DAMAGE, 20}, 4_000_000L,
			Ability.of("Throw the Moon", Trigger.RIGHT_CLICK, "Throw the moon up to 16 blocks. It hits what it passes for 2.5x weapon damage, then hangs for 3.5s pulling in enemies within 6 blocks for 0.6x weapon damage every half second. After that it comes back by itself.", PocketMoon::toss).mana(80).cooldown(10),
			Ability.of("Call the Moon", Trigger.SNEAK_RIGHT_CLICK, "The moon flies back to you at once, hitting everything on the way for 3x weapon damage.", PocketMoon::recall).mana(10).cooldown(1));
		Costs.of(Recipe.shapeless(PocketMoon.ID, 1), "sandglass_grain", 8, "wrack_pearl", 8, "rift_shard", 128, "enchanted_diamond", 16, "marshal_heartstone", 2)
			.station(Station.ALTAR).gate("slayer", "spider:5").register();
		file("N-31-MN", PocketMoon.ID);
	}

	private static void replay() {
		weapon(Replay.ID, "N-08-RP \"Replay\"", ItemKind.SWORD, Rarity.MYTHIC, Items.IRON_SWORD, "&7It remembers every swing. It is not done with them.",
			new Object[] {DAMAGE, 580, STRENGTH, 230, CRIT_CHANCE, 12, CRIT_DAMAGE, 65, ATTACK_SPEED, 10}, 4_300_000L,
			Ability.of("Stored Swings", Trigger.PASSIVE, "Your last 12 melee hits with it are stored for 10s. Each one is kept at the damage it dealt.", Gear::onEvents),
			Ability.of("Playback", Trigger.RIGHT_CLICK, "After a short wind-up, every stored hit lands again on the enemy you aim at as true damage, 6% more for each one stored. Enemies within 4 blocks take 35% of it.", Replay::play).mana(70).cooldown(8));
		Costs.of(Recipe.shapeless(Replay.ID, 1), "phase_lens", 16, "drius_core", 1, "enchanted_iron", 64, "runic_keystone", 1, "mire_heartstone", 3)
			.station(Station.ALTAR).gate("slayer", "enderman:5").register();
		file("N-08-RP", Replay.ID);
	}

	private static void noonSpear() {
		weapon(NoonSpear.ID, "N-40-SB \"Noon Spear\"", ItemKind.SWORD, Rarity.MYTHIC, Items.GOLDEN_SWORD, "&7Sunlight stood on end. It is warm all the way along.",
			new Object[] {DAMAGE, 620, STRENGTH, 245, CRIT_CHANCE, 8, CRIT_DAMAGE, 70}, 4_600_000L,
			Ability.of("High Noon", Trigger.RIGHT_CLICK, "After a short warning, a ray 26 blocks long goes through everything in line for 6x weapon damage, 10% more for each enemy pierced before it, and sets them alight. Half a second later it runs back along the line for 3x weapon damage.", NoonSpear::noon).mana(120).cooldown(12));
		Costs.of(Recipe.shapeless(NoonSpear.ID, 1), "wyrm_cinder_heart", 6, "refined_gold", 16, "scorch_glass", 16, "warlord_heartstone", 2, "runic_keystone", 1)
			.station(Station.ALTAR).gate("slayer", "piglin:5").register();
		file("N-40-SB", NoonSpear.ID);
	}

	private static void copyDagger() {
		weapon(CopyDagger.ID, "N-17-TD \"Copy Dagger\"", ItemKind.DAGGER, Rarity.MYTHIC, Items.IRON_SWORD, "&7One dagger, copied twice. Nobody can say which is in your hand.",
			new Object[] {DAMAGE, 360, STRENGTH, 150, CRIT_CHANCE, 25, CRIT_DAMAGE, 95, ATTACK_SPEED, 30}, 4_100_000L,
			Ability.of("Second Dagger", Trigger.RIGHT_CLICK, "Throw the copy 20 blocks. It sticks in the first enemy or wall it meets and stays for 8s. An enemy takes 2.5x weapon damage.", CopyDagger::toss).mana(30).cooldown(2),
			Ability.of("Trade Places", Trigger.SNEAK_RIGHT_CLICK, "Swap places with the thrown dagger. If it is in an enemy, that enemy goes to where you stood, takes 4x weapon damage and is held for 1s.", CopyDagger::swap).mana(50).cooldown(4));
		Costs.of(Recipe.shapeless(CopyDagger.ID, 1), "venom_gland", 32, "phase_lens", 8, "enchanted_iron", 32, "weaver_heartstone", 3, "runic_keystone", 1)
			.station(Station.ALTAR).gate("slayer", "spider:5").register();
		file("N-17-TD", CopyDagger.ID);
	}

	private static void stoppedClock() {
		weapon(StoppedClock.ID, "N-19-CK \"Stopped Clock\"", ItemKind.AXE, Rarity.MYTHIC, Items.IRON_AXE, "&7One minute short. It has been one minute short for years.",
			new Object[] {DAMAGE, 640, STRENGTH, 250, CRIT_DAMAGE, 60}, 4_800_000L,
			Ability.of("Rewind", Trigger.RIGHT_CLICK, "While you hold it, it remembers where you were for 4s. After a short wind-up you go back to the oldest place. Enemies along the way take 4x weapon damage and are held for 1.5s. You win back health lost since then, up to 35% of your maximum.", StoppedClock::rewind).mana(100).cooldown(16));
		Costs.of(Recipe.shapeless(StoppedClock.ID, 1), "sandglass_grain", 24, "refined_redstone", 16, "enchanted_iron", 64, "deepsworn_heartstone", 2, "runic_keystone", 1)
			.station(Station.ALTAR).gate("slayer", "warden:5").register();
		file("N-19-CK", StoppedClock.ID);
	}

	private static void heldBreath() {
		CustomItem.of(HeldBreath.ID, "N-26-JB \"Jar of Held Breath\"", ItemKind.RELIC, Rarity.LEGENDARY)
			.look(Look.of(Items.GLASS_BOTTLE).model(HeldBreath.ID))
			.stats(HEALTH, 60, DEFENSE, 25)
			.ability(Ability.of("Let Go", Trigger.PASSIVE, "A hit that leaves you under 30% health opens the jar. After a breath you heal 35% of your maximum. Once every 90s.", Gear::onEvents))
			.lore("&7The breath was let go of years ago. It has not come out yet.")
			.stack(1).tier(4).source(Source.CRAFTED).sell(900_000).register();
		Costs.of(Recipe.shapeless(HeldBreath.ID, 1), "wrack_pearl", 8, "rime_crystal", 8, "enchanted_diamond", 8, "tyrant_heartstone", 2)
			.station(Station.ALTAR).gate("slayer", "warden:2").register();
		file("N-26-JB", HeldBreath.ID);
	}

	private static void earlyShadow() {
		CustomItem.of(EarlyShadow.ID, "N-29-SH \"Early Shadow\"", ItemKind.RELIC, Rarity.LEGENDARY)
			.look(Look.of(Items.CLOCK).model(EarlyShadow.ID))
			.stats(STRENGTH, 25, CRIT_DAMAGE, 15)
			.ability(Ability.of("Already There", Trigger.PASSIVE, "Each kill drops a shadow where the enemy fell. A second later it strikes enemies within 5 blocks for 2.5x weapon damage. Once every 8s.", Gear::onEvents))
			.lore("&7Its shadow falls an hour ahead of it.")
			.stack(1).tier(4).source(Source.CRAFTED).sell(900_000).register();
		Costs.of(Recipe.shapeless(EarlyShadow.ID, 1), "gloom_spore", 8, "sandglass_grain", 8, "refined_gold", 4, "marshal_heartstone", 2)
			.station(Station.ALTAR).gate("slayer", "enderman:3").register();
		file("N-29-SH", EarlyShadow.ID);
	}
}
