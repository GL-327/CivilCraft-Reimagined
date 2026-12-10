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
import com.civilcraft.items.ability.reatom.Ashfall;
import com.civilcraft.items.ability.reatom.Frames;
import com.civilcraft.items.ability.reatom.Keepsakes;
import com.civilcraft.items.ability.reatom.Passage;
import com.civilcraft.items.ability.reatom.Rebuild;
import com.civilcraft.items.ability.reatom.Reclaim;
import com.civilcraft.items.ability.reatom.Scatter;
import com.civilcraft.items.ability.reatom.Stand;
import com.civilcraft.items.ability.slayer.Gear;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * What a rebuild leaves behind when it goes slightly wrong, and the hardware that does the rebuilding. Two sets, six weapons, two
 * relics and the parts they are made from. Ashcast is the grey cast taken off the floor. Emberbuilt is what comes out finished
 * and still hot.
 */
final class ReatomGear {
	private static final String ASH = "memory_ash";
	private static final String GLASS = "smoke_glass";
	private static final String LIMB = "half_limb";
	private static final String COIL = "rebuild_coil";
	private static final String PRINT = "clean_print";
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	private static final String[] PIECE = {"helmet", "chestplate", "leggings", "boots"};

	private ReatomGear() {
	}

	static void register() {
		Stand.init();
		Rebuild.init();
		Scatter.init();
		Frames.init();
		Keepsakes.init();
		parts();
		dirk();
		sabre();
		axe();
		blade();
		coil();
		bow();
		relics();
		ashcast();
		emberbuilt();
		String residue = "Reatomisation residue | Rebuilt wrong";
		String hardware = "Reatomisation residue | Hold for collection";
		ItemTags.file(residue, Frames.ASHCAST, Frames.EMBERBUILT, Passage.DIRK, Stand.SABRE, Reclaim.AXE, Ashfall.BLADE, Rebuild.COIL, Scatter.BOW);
		ItemTags.file(hardware, ASH, GLASS, LIMB, COIL, PRINT, Keepsakes.RING, Keepsakes.LENS);
	}

	private static void part(String id, String name, Rarity rarity, Item base, String lore, long sell) {
		CustomItem.of(id, name, ItemKind.MATERIAL, rarity)
			.look(Look.of(base).model("flat/" + id))
			.lore(lore)
			.source(Source.CRAFTED).sell(sell).register();
	}

	private static void parts() {
		part(ASH, "Memory Ash", Rarity.RARE, Items.GUNPOWDER, "&7Grey powder that keeps the shape it burned in. Press it and it stays pressed.", 3_000);
		Costs.of(Recipe.shapeless(ASH, 1), "minecraft:gunpowder", 64, "enchanted_coal", 2).register();
		part(GLASS, "Smoke Glass", Rarity.RARE, Items.GLASS_BOTTLE, "&7Smoke that was cooled before it could leave. It is still faintly warm.", 6_000);
		Costs.of(Recipe.shapeless(GLASS, 1), "minecraft:glass", 64, "enchanted_coal", 4, ASH, 2).register();
		part(LIMB, "Half-Built Limb", Rarity.RARE, Items.BONE, "&7A rebuild that stopped partway. It closes its fingers when you hold it.", 6_000);
		Costs.of(Recipe.shapeless(LIMB, 1), "minecraft:bone", 64, "enchanted_bone", 3, "enchanted_rotten_flesh", 2).register();
		part(COIL, "Rebuild Coil", Rarity.EPIC, Items.COPPER_INGOT, "&7A coil from the hardware that does the rebuilding. It still hums.", 20_000);
		Costs.of(Recipe.shapeless(COIL, 1), "minecraft:copper_ingot", 64, "enchanted_redstone", 4, "enchanted_iron", 2).register();
		part(PRINT, "Clean Print", Rarity.EPIC, Items.QUARTZ, "&7A cast that finished properly. White all the way through and not a mark on it.", 40_000);
		Costs.of(Recipe.shapeless(PRINT, 1), "enchanted_diamond", 2, GLASS, 4, COIL, 1).register();
	}

	private static CustomItem weapon(String id, String name, ItemKind kind, Rarity rarity, Item base, String lore) {
		return CustomItem.of(id, name, kind, rarity).look(Look.of(base).model(id)).lore(lore);
	}

	/** Through, and back together behind. */
	private static void dirk() {
		weapon(Passage.DIRK, "Smokestep Dirk", ItemKind.DAGGER, Rarity.LEGENDARY, Items.IRON_SWORD, "&7It goes through. Then it comes back together on the other side.")
			.stats(DAMAGE, 300, STRENGTH, 150, CRIT_CHANCE, 20, CRIT_DAMAGE, 100, ATTACK_SPEED, 30)
			.ability(Ability.of("Pass Through", Trigger.RIGHT_CLICK, "Turns you to smoke and takes you up to 10 blocks forward. Every enemy on the line is cut for 1.6x weapon damage and slowed by 30% for 3s. You rebuild on the far side and heal 2% for each one, up to 10%.", Passage::pass).mana(60).cooldown(7))
			.tier(5).source(Source.CRAFTED).sell(2_400_000).register();
		Costs.of(Recipe.shapeless(Passage.DIRK, 1), ASH, 24, GLASS, 4, COIL, 4, "enchanted_iron", 16)
			.station(Station.ALTAR).gate("collection", "iron:5").register();
	}

	/** A copy of you that takes the blame. */
	private static void sabre() {
		weapon(Stand.SABRE, "Stand-In Sabre", ItemKind.SWORD, Rarity.LEGENDARY, Items.GOLDEN_SWORD, "&7It leaves a copy of you behind and the copy takes the blame.")
			.stats(DAMAGE, 560, STRENGTH, 220, DEFENSE, 60, HEALTH, 90)
			.ability(Ability.of("Leave a Shape", Trigger.RIGHT_CLICK, "Steps you back 4 blocks and leaves a smoke double where you stood. Enemies near it go for it. The next hit that would land on you, or the first enemy to touch it, sets it off for 2.4x weapon damage within 4.5 blocks and slows them by 50%. It fades after 8s.", Stand::leave).mana(80).cooldown(14))
			.tier(5).source(Source.CRAFTED).sell(3_600_000).register();
		Costs.of(Recipe.shapeless(Stand.SABRE, 1), ASH, 32, GLASS, 8, PRINT, 2, "enchanted_gold", 16)
			.station(Station.ALTAR).gate("collection", "gold:5").register();
	}

	/** Ash that gets up. */
	private static void axe() {
		weapon(Reclaim.AXE, "Reclaim Axe", ItemKind.AXE, Rarity.MYTHIC, Items.NETHERITE_AXE, "&7It remembers the shape of what it cut down. It does not remember why it fell.")
			.stats(DAMAGE, 620, STRENGTH, 240, CRIT_DAMAGE, 60, HEALTH, 60)
			.attackSpeed(0.9)
			.ability(Ability.of("Rebuild What Fell", Trigger.ON_KILL, "An enemy you kill is rebuilt from its ash as a remnant for 8s. It hunts the nearest enemy and hits it for 0.9x weapon damage every 0.4s. It never touches you or your friends. Two stand at a time.", Reclaim::rise).mana(40).cooldown(4))
			.tier(5).source(Source.CRAFTED).sell(4_800_000).register();
		Costs.of(Recipe.shapeless(Reclaim.AXE, 1), ASH, 24, LIMB, 8, COIL, 4, "enchanted_iron", 16)
			.station(Station.ALTAR).gate("slayer", "zombie:5").register();
	}

	/** A blade that is ash until it lands. */
	private static void blade() {
		weapon(Ashfall.BLADE, "Ashfall Blade", ItemKind.SWORD, Rarity.MYTHIC, Items.NETHERITE_SWORD, "&7Ash with the memory of an edge. It becomes one when it has something to be one in.")
			.stats(DAMAGE, 700, STRENGTH, 270, CRIT_CHANCE, 10, CRIT_DAMAGE, 80)
			.ability(Ability.of("Cast in Ash", Trigger.RIGHT_CLICK, "Throws ash up to 28 blocks. It passes through soft things and sets into a blade inside the first enemy it meets for 3.2x weapon damage. Two seconds later the blade falls back to ash and hits everything within 3 blocks for 1.2x. Ash that finds nothing gives back half the mana.", Ashfall::cast).mana(55).cooldown(8))
			.tier(5).source(Source.CRAFTED).sell(6_000_000).register();
		Costs.of(Recipe.shapeless(Ashfall.BLADE, 1), ASH, 64, GLASS, 6, PRINT, 4, "enchanted_diamond", 8)
			.station(Station.ALTAR).gate("collection", "diamond:4").register();
	}

	/** One more chance, not a whole one. */
	private static void coil() {
		weapon(Rebuild.COIL, "Return Coil", ItemKind.STAFF, Rarity.MYTHIC, Items.BLAZE_ROD, "&7A rebuild coil on a pole, wound tight. It gets you back once and does not get all of you.")
			.stats(DAMAGE, 100, INTELLIGENCE, 600, ABILITY_DAMAGE, 25, HEALTH, 120)
			.ability(Ability.of("Rebuild Once", Trigger.RIGHT_CLICK, "Winds the coil for 30s. A hit that would kill you in that time rebuilds you at 40% health instead and throws back enemies within 6 blocks. The rebuild is unfinished: your mana is gone and you are slowed and weakened for 10s.", Rebuild::wind).mana(100).cooldown(60))
			.tier(5).source(Source.CRAFTED).sell(5_400_000).register();
		Costs.of(Recipe.shapeless(Rebuild.COIL, 1), COIL, 12, PRINT, 4, GLASS, 8, "refined_redstone", 2)
			.station(Station.ALTAR).gate("slayer", "enderman:4").register();
	}

	/** An arrow that takes the wall apart in order to get through it. */
	private static void bow() {
		weapon(Scatter.BOW, "Farside Bow", ItemKind.BOW, Rarity.MYTHIC, Items.BOW, "&7The arrow does not stop for a wall. A wall is only something it has to come apart for.")
			.stats(DAMAGE, 480, STRENGTH, 190, CRIT_CHANCE, 15, CRIT_DAMAGE, 70)
			.ability(Ability.of("Reform", Trigger.ON_HIT, "A fully drawn arrow that stops in stone comes apart, crosses up to 14 blocks of it and builds itself again on the far side. It flies on to the first enemy in line for 2.4x weapon damage and slows it. Costs 40 mana, once every 5s.", Gear::onEvents).mana(40).cooldown(5))
			.tier(5).source(Source.CRAFTED).sell(4_400_000).register();
		Costs.of(Recipe.shapeless(Scatter.BOW, 1), ASH, 32, GLASS, 8, LIMB, 4, "enchanted_string", 16)
			.station(Station.ALTAR).gate("slayer", "warden:4").register();
	}

	private static void relic(String id, String name, Item base, String lore, String effect, Object... stats) {
		CustomItem.of(id, name, ItemKind.RELIC, Rarity.EPIC)
			.look(Look.of(base).model(id))
			.stats(stats)
			.lore(lore, "&7" + effect)
			.tier(4).source(Source.CRAFTED).sell(120_000).register();
	}

	private static void relics() {
		relic(Keepsakes.RING, "Humming Ring", Items.COPPER_INGOT, "&7A coil bent into a ring. It hums when something is missing.",
			"When nothing has hurt you for 5s it rebuilds you a little each second: 1% of your health, or 3% below 30%.", HEALTH, 30, DEFENSE, 10);
		Costs.of(Recipe.shapeless(Keepsakes.RING, 1), COIL, 4, PRINT, 1, "enchanted_iron", 8).register();
		relic(Keepsakes.LENS, "Smoke Lens", Items.GLASS_BOTTLE, "&7A pane of smoke glass in a clip. Things that die look through it.",
			"Each kill gives back 6% of your mana.", INTELLIGENCE, 40, SPEED, 4);
		Costs.of(Recipe.shapeless(Keepsakes.LENS, 1), GLASS, 4, PRINT, 1, "enchanted_gold", 8).register();
	}

	private static void set(String set, String[] titles, int dye, Rarity rarity, int tier, int[][] stats, int[] factor, long[] sells, String lore,
		String ingredient, int each, String gateKind, String gate, boolean wings, boolean top) {
		for (int i = 0; i < 4; i++) {
			String id = set + "_" + PIECE[i];
			Look look = Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, dye);
			look = i == 0 ? look.model(id) : look.worn(set).model(id);
			if (i == 1 && wings) {
				look = look.wings();
			}
			CustomItem.of(id, titles[i], KIND[i], rarity)
				.look(look)
				.stats(HEALTH, stats[0][i], DEFENSE, stats[1][i], STRENGTH, stats[2][i], top ? CRIT_DAMAGE : INTELLIGENCE, stats[3][i])
				.set(set)
				.lore(lore)
				.tier(tier).source(Source.CRAFTED).sell(sells[i]).register();
			int k = factor[i];
			Recipe recipe = top
				? Costs.of(Recipe.shapeless(id, 1), PRINT, k, LIMB, 2 * k, COIL, k, ingredient, each * k)
				: Costs.of(Recipe.shapeless(id, 1), ASH, 4 * k, GLASS, k, ingredient, each * k);
			recipe.station(Station.ALTAR).gate(gateKind, gate).register();
		}
	}

	private static void ashcast() {
		set(Frames.ASHCAST, new String[] {"Ashcast Mask", "Ashcast Cuirass", "Ashcast Faulds", "Ashcast Sabatons"}, 0x8A847C, Rarity.EPIC, 3,
			new int[][] {{110, 160, 130, 95}, {70, 100, 80, 60}, {30, 45, 38, 22}, {20, 30, 25, 15}}, new int[] {4, 6, 5, 3},
			new long[] {160_000, 240_000, 200_000, 140_000}, "&7Cast from what a rebuild left on the floor. It holds the shape of a person who never stood up.",
			"enchanted_iron", 2, "collection", "iron:4", false, false);
		ArmorSet.of(Frames.ASHCAST, "Ashcast")
			.bonus(Gear.FULL_SET, "Settled: stand still for 3s and ash settles over you. You gain 150 Defense and 60 Health until you move.", HEALTH, 60)
			.passive(Gear.FULL_SET, Frames::ashcast)
			.register();
	}

	private static void emberbuilt() {
		set(Frames.EMBERBUILT, new String[] {"Emberbuilt Visor", "Emberbuilt Mantle", "Emberbuilt Greaves", "Emberbuilt Treads"}, 0x3A2F2A, Rarity.LEGENDARY, 5,
			new int[][] {{240, 340, 285, 220}, {150, 215, 175, 140}, {100, 140, 115, 75}, {10, 15, 12, 18}}, new int[] {4, 6, 5, 3},
			new long[] {1_000_000, 1_450_000, 1_200_000, 900_000}, "&7What a rebuild leaves when it is done and still hot. It is finished everywhere except the edges.",
			"enchanted_diamond", 2, "collection", "diamond:4", true, true);
		ArmorSet.of(Frames.EMBERBUILT, "Emberbuilt")
			.bonus(Gear.FULL_SET, "Rebuilt Hot: every kill gives a charge of heat for 10s, up to 5. Each charge gives 30 Strength and 8 Crit Damage.", STRENGTH, 60, HEALTH, 120)
			.passive(Gear.FULL_SET, Frames::emberbuilt)
			.register();
	}
}
