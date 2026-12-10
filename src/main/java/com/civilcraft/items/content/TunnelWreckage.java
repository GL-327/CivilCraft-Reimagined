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
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.items.ability.wreckage.Closer;
import com.civilcraft.items.ability.wreckage.Collar;
import com.civilcraft.items.ability.wreckage.Coolant;
import com.civilcraft.items.ability.wreckage.Cutter;
import com.civilcraft.items.ability.wreckage.Iris;
import com.civilcraft.items.ability.wreckage.Plating;
import com.civilcraft.items.ability.wreckage.Wheel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * What is left of the machine that held the tunnel open, and of the crew sent to close it. Ring plating, aperture leaves,
 * coolant lines and a collar, made into six tools. Two suits: the closure crew's sealed one and a frame cut from the ring.
 */
final class TunnelWreckage {
	private static final int CREW_DYE = 0xDC5E16;
	private static final int RING_DYE = 0x2C333D;
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	private static final String[] PIECE = {"helmet", "chestplate", "leggings", "boots"};

	private TunnelWreckage() {
	}

	static void register() {
		Buffs.init();
		parts();
		staff();
		dagger();
		pike();
		bow();
		axe();
		charge();
		relics();
		crewseal();
		ringplate();
		ItemTags.file("Tunnel closure, 2025 | Issued to the crew", Plating.CREWSEAL, Cutter.DAGGER, Closer.BLADE, "hazard_tape", "crew_tag");
		ItemTags.file("Tunnel machine | Recovered from the ring", Plating.RINGPLATE, Iris.STAFF, Collar.PIKE, Coolant.BOW, Wheel.AXE, "ring_plating", "aperture_leaf",
			"coolant_line", "held_light", "held_rim");
	}

	private static void part(String id, String name, Rarity rarity, Item base, String lore, long sell) {
		CustomItem.of(id, name, ItemKind.MATERIAL, rarity)
			.look(Look.of(base).model("flat/" + id))
			.lore(lore)
			.source(Source.CRAFTED).sell(sell).register();
	}

	private static void parts() {
		part("ring_plating", "Ring Plating", Rarity.EPIC, Items.IRON_INGOT, "&7A plate off the ring. It is the size of a door and weighs less than it should.", 12_000);
		Costs.of(Recipe.shapeless("ring_plating", 1), "enchanted_iron", 48, "enchanted_coal", 8).register();
		part("aperture_leaf", "Aperture Leaf", Rarity.EPIC, Items.PRISMARINE_SHARD, "&7One blade of the iris. It still closes when nobody is looking.", 14_000);
		Costs.of(Recipe.shapeless("aperture_leaf", 1), "enchanted_iron", 16, "enchanted_redstone", 8, "enchanted_diamond", 1).register();
		part("coolant_line", "Coolant Line", Rarity.RARE, Items.GLASS_BOTTLE, "&7A length of pipe with frost on the inside. It was not running.", 3_000);
		Costs.of(Recipe.shapeless("coolant_line", 1), "minecraft:packed_ice", 32, "enchanted_iron", 8).register();
		part("held_light", "Held Light", Rarity.LEGENDARY, Items.GLOWSTONE_DUST, "&7A rim of light with nothing behind it. It is waiting to be told it can stop.", 60_000);
		Costs.of(Recipe.shapeless("held_light", 1), "aperture_leaf", 4, "enchanted_diamond", 4, "enchanted_redstone", 16).register();
		part("hazard_tape", "Hazard Tape", Rarity.RARE, Items.GOLD_NUGGET, "&7Yellow and black. It was wound round things that were not safe.", 3_000);
		Costs.of(Recipe.shapeless("hazard_tape", 2), "enchanted_gold", 4, "enchanted_coal", 4).register();
	}

	private static CustomItem weapon(String id, String name, ItemKind kind, Rarity rarity, Item base, String lore) {
		return CustomItem.of(id, name, kind, rarity).look(Look.of(base).model(id)).lore(lore);
	}

	/** Two mouths, one pole. */
	private static void staff() {
		weapon(Iris.STAFF, "Twin Aperture", ItemKind.STAFF, Rarity.MYTHIC, Items.BLAZE_ROD, "&7Two mouths on one pole. Nobody has gone to see where either one ends.")
			.stats(DAMAGE, 110, INTELLIGENCE, 480, ABILITY_DAMAGE, 18, SPEED, 6)
			.ability(Ability.of("Two Mouths", Trigger.RIGHT_CLICK, "Opens a mouth where you look and another 2 blocks in front of you, for 10s. What enters one leaves the other. Your arrows are carried across. Enemies are thrown out of the far one, cut for 0.9x weapon damage and slowed 30%. Bosses are cut but stay where they are.", Iris::open).mana(90).cooldown(16))
			.tier(5).source(Source.CRAFTED).sell(5_000_000).register();
		Costs.of(Recipe.shapeless(Iris.STAFF, 1), "aperture_leaf", 16, "ring_plating", 6, "held_light", 4, "enchanted_diamond", 16)
			.station(Station.ALTAR).gate("collection", "diamond:4").register();
	}

	/** A door, cut. */
	private static void dagger() {
		weapon(Cutter.DAGGER, "Door Cutter", ItemKind.DAGGER, Rarity.LEGENDARY, Items.IRON_SWORD, "&7Made to get a crew through a door that was welded shut. It does not ask which door.")
			.stats(DAMAGE, 240, STRENGTH, 120, CRIT_CHANCE, 12, CRIT_DAMAGE, 70, ATTACK_SPEED, 20)
			.ability(Ability.of("Cut Through", Trigger.RIGHT_CLICK, "Cuts a line up to 12 blocks ahead and steps through it, and through a wall up to 5 blocks thick. The cut shows open for 2.5s and the wall is as it was after. Every enemy on the line takes 1.7x weapon damage.", Cutter::cut).mana(60).cooldown(8))
			.tier(4).source(Source.CRAFTED).sell(1_200_000).register();
		Costs.of(Recipe.shapeless(Cutter.DAGGER, 1), "ring_plating", 4, "hazard_tape", 8, "held_light", 1, "enchanted_iron", 32)
			.station(Station.ALTAR).gate("collection", "iron:5").register();
	}

	/** A collar that held a hole open. */
	private static void pike() {
		weapon(Collar.PIKE, "Holdopen Pike", ItemKind.SWORD, Rarity.MYTHIC, Items.NETHERITE_SWORD, "&7A spreader for the collar that held a hole in the world open. It is still holding.")
			.stats(DAMAGE, 560, STRENGTH, 220, CRIT_DAMAGE, 55)
			.ability(Ability.of("Hold Open", Trigger.RIGHT_CLICK, "Clamps a collar on the enemy you look at for 8s. It takes 1.2x weapon damage and is slowed 40%. Every point of health it loses from then on leaks 60% of itself to up to 5 enemies standing behind it.", Collar::hold).mana(70).cooldown(14))
			.tier(5).source(Source.CRAFTED).sell(4_500_000).register();
		Costs.of(Recipe.shapeless(Collar.PIKE, 1), "ring_plating", 12, "hazard_tape", 12, "held_light", 4, "refined_iron", 4)
			.station(Station.ALTAR).gate("slayer", "zombie:4").register();
	}

	/** A lane of cold. */
	private static void bow() {
		weapon(Coolant.BOW, "Coolant Bow", ItemKind.BOW, Rarity.LEGENDARY, Items.BOW, "&7The tanks never ran dry. Nobody checked what they were filled with.")
			.stats(DAMAGE, 380, STRENGTH, 140, CRIT_CHANCE, 10, CRIT_DAMAGE, 45)
			.ability(Ability.of("Cold Line", Trigger.ON_HIT, "A fully drawn arrow that hits freezes a lane from you to the target and 5 blocks past it. Enemies in it are slowed 90% for 2s. Then it shatters and cuts whatever is still in the lane for 1.6x weapon damage and leaves a 35% chill for 3s.", Coolant::line).mana(55).cooldown(9))
			.tier(4).source(Source.CRAFTED).sell(1_500_000).register();
		Costs.of(Recipe.shapeless(Coolant.BOW, 1), "coolant_line", 24, "ring_plating", 3, "enchanted_string", 16, "aperture_leaf", 2)
			.station(Station.ALTAR).gate("collection", "iron:5").register();
	}

	/** A wheel that comes back. */
	private static void axe() {
		weapon(Wheel.AXE, "Ring Cleaver", ItemKind.AXE, Rarity.MYTHIC, Items.NETHERITE_AXE, "&7One segment of a ring the size of a house. Somebody put a handle on it.")
			.stats(DAMAGE, 520, STRENGTH, 200, CRIT_DAMAGE, 50)
			.attackSpeed(0.9)
			.ability(Ability.of("Roll the Ring", Trigger.RIGHT_CLICK, "Throws the head as a wheel up to 17 blocks, stopping at a wall. It cuts every enemy it passes for 1x weapon damage, then comes back along the same path and cuts them again for 1.5x.", Wheel::spin).mana(50).cooldown(7))
			.tier(5).source(Source.CRAFTED).sell(4_000_000).register();
		Costs.of(Recipe.shapeless(Wheel.AXE, 1), "ring_plating", 24, "hazard_tape", 6, "held_light", 2, "refined_iron", 4)
			.station(Station.ALTAR).gate("collection", "iron:5").register();
	}

	/** A room, closed. */
	private static void charge() {
		weapon(Closer.BLADE, "Closing Charge", ItemKind.SWORD, Rarity.MYTHIC, Items.NETHERITE_SWORD, "&7The crew carried three. They only needed the one.")
			.stats(DAMAGE, 600, STRENGTH, 230, CRIT_CHANCE, 8, CRIT_DAMAGE, 65)
			.ability(Ability.of("Close the Room", Trigger.RIGHT_CLICK, "Plants a charge where you look. After 1.5s it draws every enemy within 9 blocks into one point and crushes them for 3.2x weapon damage, then seals the point under a dome for 5s. Enemies inside cannot walk out and take 0.4x weapon damage every half second. Bosses are crushed but not drawn in or held.", Closer::plant).mana(120).cooldown(22))
			.tier(5).source(Source.CRAFTED).sell(5_500_000).register();
		Costs.of(Recipe.shapeless(Closer.BLADE, 1), "ring_plating", 16, "hazard_tape", 16, "held_light", 6, "enchanted_diamond", 16, "refined_gold", 2)
			.station(Station.ALTAR).gate("slayer", "enderman:4").register();
	}

	private static void relic(String id, String name, Rarity rarity, Item base, String lore, String more, long sell, Object... stats) {
		CustomItem.of(id, name, ItemKind.RELIC, rarity)
			.look(Look.of(base).model(id))
			.stats(stats)
			.lore(lore, more)
			.tier(4).source(Source.CRAFTED).sell(sell).register();
	}

	private static void relics() {
		relic("crew_tag", "Crew Tag", Rarity.EPIC, Items.NAME_TAG, "&7Off a sealed suit. The name was in grease pencil and has rubbed off.", "&7There is hazard tape wound twice round it.", 80_000, DEFENSE, 12, HEALTH, 25);
		Costs.of(Recipe.shapeless("crew_tag", 1), "hazard_tape", 6, "ring_plating", 1, "enchanted_iron", 16).register();
		relic("held_rim", "Held Rim", Rarity.EPIC, Items.ENDER_EYE, "&7A ring of light that thinks it is still part of something.", "&7It is warm on the side facing the ground.", 90_000, INTELLIGENCE, 45, SPEED, 5, CRIT_DAMAGE, 8);
		Costs.of(Recipe.shapeless("held_rim", 1), "held_light", 1, "aperture_leaf", 2, "enchanted_gold", 8).register();
	}

	private static void set(String set, String[] titles, int dye, int[][] stats, Object[] extra, int[] weight, long[] sells, String lore, boolean wings) {
		for (int i = 0; i < 4; i++) {
			String id = set + "_" + PIECE[i];
			Look look = Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, dye);
			look = i == 0 ? look.model(id) : look.worn(set).model(id);
			if (i == 1 && wings) {
				look = look.wings();
			}
			Object[] pairs = new Object[8];
			pairs[0] = HEALTH;
			pairs[1] = stats[0][i];
			pairs[2] = DEFENSE;
			pairs[3] = stats[1][i];
			pairs[4] = extra[0];
			pairs[5] = stats[2][i];
			pairs[6] = extra[1];
			pairs[7] = stats[3][i];
			CustomItem.of(id, titles[i], KIND[i], Rarity.LEGENDARY)
				.look(look)
				.stats(pairs)
				.set(set)
				.lore(lore)
				.tier(5).source(Source.CRAFTED).sell(sells[i]).register();
			int k = weight[i];
			Recipe recipe = set.equals(Plating.CREWSEAL)
				? Costs.of(Recipe.shapeless(id, 1), "ring_plating", 2 * k, "hazard_tape", 3 * k, "coolant_line", 2 * k, "enchanted_iron", 8 * k)
				: Costs.of(Recipe.shapeless(id, 1), "ring_plating", 4 * k, "aperture_leaf", k, "held_light", (k + 1) / 2, "enchanted_iron", 8 * k);
			recipe.station(Station.ALTAR).gate("collection", set.equals(Plating.CREWSEAL) ? "iron:5" : "diamond:4").register();
		}
	}

	private static void crewseal() {
		set(Plating.CREWSEAL, new String[] {"Crewseal Helm", "Crewseal Suit", "Crewseal Leggings", "Crewseal Boots"}, CREW_DYE,
			new int[][] {{210, 300, 250, 190}, {160, 225, 185, 150}, {50, 75, 60, 35}, {10, 16, 12, 8}}, new Object[] {STRENGTH, CRIT_DAMAGE},
			new int[] {4, 6, 5, 3}, new long[] {800_000, 1_200_000, 1_000_000, 700_000},
			"&7Issued to the crew that went to shut the tunnel. The number on the chest is still legible.", false);
		ArmorSet.of(Plating.CREWSEAL, "Crewseal")
			.bonus(Gear.FULL_SET, "Sealed: with an enemy within 6 blocks you gain +50 Defense and +25 Strength, and every 4s the suit mends 2% of your health.", HEALTH, 80, DEFENSE, 40)
			.passive(Gear.FULL_SET, Plating::crewseal)
			.register();
	}

	private static void ringplate() {
		set(Plating.RINGPLATE, new String[] {"Ringplate Helm", "Ringplate Cuirass", "Ringplate Greaves", "Ringplate Sabatons"}, RING_DYE,
			new int[][] {{190, 270, 225, 170}, {130, 190, 160, 120}, {70, 100, 85, 55}, {5, 8, 6, 10}}, new Object[] {INTELLIGENCE, SPEED},
			new int[] {4, 6, 5, 3}, new long[] {900_000, 1_300_000, 1_100_000, 800_000},
			"&7Cut from the ring and bolted into a frame. A heat blanket hangs off the shoulders.", true);
		ArmorSet.of(Plating.RINGPLATE, "Ringplate")
			.bonus(Gear.FULL_SET, "Rim Light: +40 Speed and +30 Crit Damage while you sprint or are off the ground.", INTELLIGENCE, 100, HEALTH, 60)
			.passive(Gear.FULL_SET, Plating::ringplate)
			.register();
	}
}
