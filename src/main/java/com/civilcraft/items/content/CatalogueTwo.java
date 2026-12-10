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
import com.civilcraft.items.ability.catalogue.Cat;
import com.civilcraft.items.ability.catalogue2.Burrow;
import com.civilcraft.items.ability.catalogue2.FallingTimber;
import com.civilcraft.items.ability.catalogue2.FogMatchbox;
import com.civilcraft.items.ability.catalogue2.LampRoom;
import com.civilcraft.items.ability.catalogue2.LastHarvest;
import com.civilcraft.items.ability.catalogue2.LongThread;
import com.civilcraft.items.ability.catalogue2.LumpOfWeight;
import com.civilcraft.items.ability.catalogue2.SnowUnderGlass;
import com.civilcraft.items.ability.catalogue2.SparePrism;
import com.civilcraft.items.ability.catalogue2.SpoilHeap;
import com.civilcraft.items.ability.catalogue2.StandingWave;
import com.civilcraft.items.ability.catalogue2.UpwardRain;
import com.civilcraft.items.ability.slayer.Gear;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * The second shelf of non-conforming objects held for collection. Same rule as the first: each is one big thing from the original world
 * that the copy got wrong. Eight weapons, one suit that is itself a catalogued object and three relics.
 */
final class CatalogueTwo {
	private static final String SUIT = LampRoom.SET;
	private static final int SUIT_DYE = 0xEFEBDD;
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	private static final String[] PIECE = {"helmet", "chestplate", "leggings", "boots"};

	private CatalogueTwo() {
	}

	static void register() {
		Cat.init();
		LongThread.init();
		LastHarvest.init();
		FogMatchbox.init();
		LumpOfWeight.init();
		SnowUnderGlass.init();
		standingWave();
		longThread();
		fallingTimber();
		spareRainbow();
		upwardRain();
		lastHarvest();
		spoilHeap();
		burrow();
		relics();
		lampRoom();
	}

	private static void file(String code, String id) {
		ItemTags.file(code + " | Non-conforming object, hold for collection", id);
	}

	private static CustomItem weapon(String id, String name, ItemKind kind, Item base, String lore, long sell, Object[] stats, Ability... abilities) {
		CustomItem item = CustomItem.of(id, name, kind, Rarity.MYTHIC).look(Look.of(base).model(id)).stats(stats);
		for (Ability ability : abilities) {
			item = item.ability(ability);
		}
		return item.lore(lore).tier(5).source(Source.CRAFTED).sell(sell).register();
	}

	private static void standingWave() {
		weapon(StandingWave.ID, "N-41-WV \"Standing Wave\"", ItemKind.SWORD, Items.DIAMOND_SWORD, "&7A breaker at the top of its curl. It has not come down yet.", 6_800_000L,
			new Object[] {DAMAGE, 700, STRENGTH, 270, CRIT_CHANCE, 10, CRIT_DAMAGE, 80, ATTACK_SPEED, 10},
			Ability.of("Break the Crest", Trigger.RIGHT_CLICK, "After a short warning a wave of sea glass runs 14 blocks forward. It hits what it touches for 2x weapon damage and carries them in front of it. At the end it breaks. Each one it carried takes 3x weapon damage and a quarter more for every block it rode, is thrown up and slowed. A pool of cold water stays for 3.5s.", StandingWave::crest).mana(110).cooldown(14));
		Costs.of(Recipe.shapeless(StandingWave.ID, 1), "rime_crystal", 24, "wrack_pearl", 12, "enchanted_diamond", 32, "mire_heartstone", 3, "runic_keystone", 1)
			.station(Station.ALTAR).gate("slayer", "slime:5").register();
		file("N-41-WV", StandingWave.ID);
	}

	private static void longThread() {
		weapon(LongThread.ID, "N-43-TH \"Long Thread\"", ItemKind.DAGGER, Items.IRON_SWORD, "&7A needle that came through still trailing its thread. Nobody has found the other end.", 6_200_000L,
			new Object[] {DAMAGE, 430, STRENGTH, 190, CRIT_CHANCE, 30, CRIT_DAMAGE, 110, ATTACK_SPEED, 35},
			Ability.of("Draw Tight", Trigger.RIGHT_CLICK, "Throws thread over up to 4 enemies near the one you look at and drags them in to it. The knot hits the middle one for 5x weapon damage and the rest for 4x, and holds them for 1.5s. For 5s after that every hit one of them takes is felt by the others as 30% true damage.", LongThread::draw).mana(90).cooldown(12));
		Costs.of(Recipe.shapeless(LongThread.ID, 1), "enchanted_string", 64, "venom_gland", 32, "phase_lens", 8, "weaver_heartstone", 3, "runic_keystone", 1)
			.station(Station.ALTAR).gate("slayer", "spider:5").register();
		file("N-43-TH", LongThread.ID);
	}

	private static void fallingTimber() {
		weapon(FallingTimber.ID, "N-46-FT \"Falling Timber\"", ItemKind.AXE, Items.DIAMOND_AXE, "&7A pine at the moment it goes over. It has been going over for years.", 7_400_000L,
			new Object[] {DAMAGE, 740, STRENGTH, 290, CRIT_DAMAGE, 70},
			Ability.of("Let It Land", Trigger.RIGHT_CLICK, "After a short warning the pine comes down on the enemy you look at for 5x weapon damage. A splinter then jumps to the nearest other enemy within 7 blocks, up to 6 times, each hit a fifth weaker than the one before. Where the last one lands the rest of the trunk comes down for 2.5x weapon damage in 4 blocks and holds enemies for 1s.", FallingTimber::land).mana(100).cooldown(12));
		Costs.of(Recipe.shapeless(FallingTimber.ID, 1), "enchanted_iron", 64, "gloom_spore", 16, "enchanted_bone", 16, "tyrant_heartstone", 3, "runic_keystone", 1)
			.station(Station.ALTAR).gate("slayer", "zombie:5").register();
		file("N-46-FT", FallingTimber.ID);
	}

	private static void spareRainbow() {
		weapon(SparePrism.ID, "N-47-RB \"Spare Rainbow\"", ItemKind.BOW, Items.BOW, "&7One rainbow that was kept whole. It went solid.", 6_600_000L,
			new Object[] {DAMAGE, 600, STRENGTH, 240, CRIT_CHANCE, 15, CRIT_DAMAGE, 80},
			Ability.of("Seven Rays", Trigger.SNEAK_RIGHT_CLICK, "After a short wait the prism throws seven rays across a fan, left to right, each 26 blocks long and 1.3x weapon damage. Red sets alight. Orange throws up. Yellow makes it take 20% more damage for 4s. Green heals you 2%. Blue slows by 45%. Indigo blinds. Violet pulls it toward you.", SparePrism::volley).mana(130).cooldown(12));
		Costs.of(Recipe.shapeless(SparePrism.ID, 1), "gale_eye", 12, "rime_crystal", 16, "enchanted_string", 48, "scorch_glass", 8, "riftwalker_heartstone", 3, "runic_keystone", 1)
			.station(Station.ALTAR).gate("slayer", "enderman:5").register();
		file("N-47-RB", SparePrism.ID);
	}

	private static void upwardRain() {
		weapon(UpwardRain.ID, "N-49-UR \"Upward Rain\"", ItemKind.STAFF, Items.BLAZE_ROD, "&7A storm falling the wrong way. The umbrella is full.", 6_400_000L,
			new Object[] {DAMAGE, 480, STRENGTH, 150, INTELLIGENCE, 480, ABILITY_DAMAGE, 25},
			Ability.of("Wrong Weather", Trigger.RIGHT_CLICK, "After a short warning rain climbs out of a circle of 6.5 blocks where you look. Enemies in it rise for 3.5s and take 0.5x weapon damage every half second. Then the rain stops and they drop. Each lands for 1.2x weapon damage and 0.8x more for every block it rose, up to 8x. A pool stays for 3s.", UpwardRain::weather).mana(130).cooldown(16));
		Costs.of(Recipe.shapeless(UpwardRain.ID, 1), "wrack_pearl", 16, "gale_eye", 8, "enchanted_diamond", 24, "rift_shard", 128, "marshal_heartstone", 3, "runic_keystone", 1)
			.station(Station.ALTAR).gate("slayer", "skeleton:5").register();
		file("N-49-UR", UpwardRain.ID);
	}

	private static void lastHarvest() {
		weapon(LastHarvest.ID, "N-51-LH \"Last Harvest\"", ItemKind.HOE, Items.NETHERITE_HOE, "&7The last day before the first frost, cut and left standing.", 6_900_000L,
			new Object[] {DAMAGE, 690, STRENGTH, 260, CRIT_CHANCE, 12, CRIT_DAMAGE, 75, ATTACK_SPEED, 10},
			Ability.of("Ripen", Trigger.RIGHT_CLICK, "After a short warning one sweep covers a circle of 7 blocks where you look. It hits for 1.5x weapon damage and makes every enemy in it take 15% more damage for 6s. Each enemy that dies in the field for those 6s sets off a burst of grain for 2.5x weapon damage in 3.5 blocks, up to 12 bursts. When the field ends the frost slows what is left in it.", LastHarvest::ripen).mana(110).cooldown(15));
		Costs.of(Recipe.shapeless(LastHarvest.ID, 1), "sandglass_grain", 16, "enchanted_gold", 48, "refined_gold", 8, "warlord_heartstone", 3, "runic_keystone", 1)
			.station(Station.ALTAR).gate("slayer", "piglin:5").register();
		file("N-51-LH", LastHarvest.ID);
	}

	private static void spoilHeap() {
		weapon(SpoilHeap.ID, "N-52-SH \"Spoil Heap\"", ItemKind.SHOVEL, Items.NETHERITE_SHOVEL, "&7One hole and everything that came out of it. The copy kept all of it.", 6_300_000L,
			new Object[] {DAMAGE, 650, STRENGTH, 250, DEFENSE, 120, HEALTH, 100},
			Ability.of("Raise the Heap", Trigger.RIGHT_CLICK, "After a short warning a wall of earth rises in a ring of 5.5 blocks round you and throws out every enemy inside it for 2x weapon damage. For 7s anything that reaches the wall is sent back, slowed and cut for 0.6x weapon damage every half second. When it ends the heap slumps outward for 1.5x weapon damage.", SpoilHeap::raise).mana(100).cooldown(14));
		Costs.of(Recipe.shapeless(SpoilHeap.ID, 1), "enchanted_obsidian", 48, "enchanted_iron", 64, "colossus_heartrock", 8, "deepsworn_heartstone", 3, "runic_keystone", 1)
			.station(Station.ALTAR).gate("slayer", "warden:5").register();
		file("N-52-SH", SpoilHeap.ID);
	}

	private static void burrow() {
		weapon(Burrow.ID, "N-54-BW \"Burrow\"", ItemKind.PICKAXE, Items.NETHERITE_PICKAXE, "&7It went in a long time ago. It is still on its way out.", 7_100_000L,
			new Object[] {DAMAGE, 710, STRENGTH, 275, CRIT_DAMAGE, 70, SPEED, 8},
			Ability.of("Go Under", Trigger.RIGHT_CLICK, "After a short warning you go into the floor and run 15 blocks forward unseen. Every enemy you pass is thrown up for 3x weapon damage. You come out under whatever is at the end. It takes 2.5x weapon damage within 4.5 blocks, is thrown up, held for 1s and takes 20% more damage for 3s. Then the tunnel falls in on whatever followed for 1x weapon damage.", Burrow::dig).mana(90).cooldown(10));
		Costs.of(Recipe.shapeless(Burrow.ID, 1), "null_core", 6, "refined_redstone", 24, "enchanted_diamond", 32, "deepsworn_heartstone", 2, "runic_keystone", 1)
			.station(Station.ALTAR).gate("slayer", "warden:6").register();
		file("N-54-BW", Burrow.ID);
	}

	private static void relic(String id, String name, String lore, String effect, long sell, Object[] stats, String[] costs, String gate, String code) {
		CustomItem.of(id, name, ItemKind.RELIC, Rarity.LEGENDARY)
			.look(Look.of(Items.CLOCK).model(id))
			.stats(stats)
			.ability(Ability.of(effect.substring(0, effect.indexOf('|')), Trigger.PASSIVE, effect.substring(effect.indexOf('|') + 1), Gear::onEvents))
			.lore(lore)
			.stack(1).tier(4).source(Source.CRAFTED).sell(sell).register();
		Object[] cost = new Object[costs.length];
		for (int i = 0; i < costs.length; i++) {
			cost[i] = i % 2 == 0 ? costs[i] : Integer.valueOf(costs[i]);
		}
		Costs.of(Recipe.shapeless(id, 1), cost).station(Station.ALTAR).gate("slayer", gate).register();
		file(code, id);
	}

	private static void relics() {
		relic(FogMatchbox.ID, "N-45-FM \"Fog in a Matchbox\"", "&7A matchbox with a fog bank in it. The drawer will not shut.",
			"Slide the Drawer|A hit opens the box. Fog fills 6 blocks round you, enemies in it go blind for 3s and lose you, and you run 40% faster for 4s. Once every 20s.", 900_000,
			new Object[] {SPEED, 12, DEFENSE, 20}, new String[] {"rime_crystal", "8", "gloom_spore", "8", "enchanted_diamond", "8", "mire_heartstone", "2"}, "slime:3", "N-45-FM");
		relic(LumpOfWeight.ID, "N-53-LW \"Lump of Weight\"", "&7One kilogram on any other scale. Here it keeps sinking into the table.",
			"Dead Weight|An enemy that hits you is slowed by 60% for 3s and pressed into the ground. Once every 6s.", 900_000,
			new Object[] {HEALTH, 80, DEFENSE, 40}, new String[] {"enchanted_iron", "32", "enchanted_obsidian", "16", "colossus_heartrock", "2", "tyrant_heartstone", "2"}, "zombie:3", "N-53-LW");
		relic(SnowUnderGlass.ID, "N-59-SF \"Snowfall Under Glass\"", "&7One snowfall that has not reached the floor yet.",
			"Let Some Out|Each kill lets out some of the snow. Enemies within 5 blocks of it are slowed by 45% for 3s.", 900_000,
			new Object[] {STRENGTH, 30, CRIT_DAMAGE, 15}, new String[] {"rime_crystal", "12", "wrack_pearl", "4", "enchanted_diamond", "4", "marshal_heartstone", "2"}, "skeleton:3", "N-59-SF");
	}

	private static void lampRoom() {
		String[] titles = {"Lamp Room Lens", "Lamp Room Gallery", "Lamp Room Stair", "Lamp Room Footing"};
		int[][] stats = {{270, 370, 310, 250}, {170, 240, 200, 150}, {110, 160, 130, 90}, {20, 32, 26, 16}};
		int[] share = {4, 6, 5, 3};
		long[] sells = {1_200_000, 1_700_000, 1_450_000, 1_000_000};
		for (int i = 0; i < 4; i++) {
			String id = SUIT + "_" + PIECE[i];
			Look look = Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, SUIT_DYE);
			look = i == 0 ? look.model(id) : look.worn(SUIT).model(id);
			if (i == 1) {
				look = look.wings();
			}
			CustomItem.of(id, titles[i], KIND[i], Rarity.MYTHIC)
				.look(look)
				.stats(HEALTH, stats[0][i], DEFENSE, stats[1][i], STRENGTH, stats[2][i], CRIT_DAMAGE, stats[3][i])
				.set(SUIT)
				.lore("&7The top of a lighthouse at the size of a person. The lens is still turning.")
				.tier(5).source(Source.CRAFTED).sell(sells[i]).register();
			int k = share[i];
			Costs.of(Recipe.shapeless(id, 1), "refined_gold", 2 * k, "scorch_glass", 3 * k, "enchanted_diamond", 4 * k, "deepsworn_heartstone", (k + 1) / 2, "runic_keystone", 1)
				.station(Station.ALTAR).gate("slayer", "warden:5").register();
		}
		ArmorSet.of(SUIT, "Lamp Room")
			.bonus(Gear.FULL_SET, "Sweep: every 3s the beam comes round once. Up to 6 enemies within 14 blocks are lit for 4s and take 12% more damage from everything.", HEALTH, 150, DEFENSE, 80, STRENGTH, 60)
			.passive(Gear.FULL_SET, LampRoom::passive)
			.register();
		file("N-58-LR", SUIT);
	}
}
