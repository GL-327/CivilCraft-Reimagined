package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FISHING_SPEED;
import static com.civilcraft.stats.Stat.FORAGING_FORTUNE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_SPEED;
import static com.civilcraft.stats.Stat.SEA_CREATURE_CHANCE;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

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
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.mobs.Family;
import com.civilcraft.mobs.RareRolls;
import com.civilcraft.stats.StatMap;
import com.civilcraft.world.rift.Rifts;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * What comes through rifts from copies further down, where fidelity is lower and the shapes come out slightly wrong, and what a
 * Nemesis kept from the person it took. Paid for in rift shards and Nemesis sigils.
 */
final class RiftGear {
	static final String FARWALKER = "farwalker";

	private static final int SUIT = 0xDAD3BF;
	private static final double NEAR_RIFT = 48;
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};

	private RiftGear() {
	}

	static void register() {
		Buffs.init();
		farwalker();
		throughRifts();
		keptByNemeses();
		ItemTags.file("Inbound through rift | Hold for collection", FARWALKER, "crooked_hatchet", "inside_sabre", "dry_rod", "overlong_pick", "fogged_bow",
			"hollow_staff");
		ItemTags.file("Recovered from a Nemesis | Owner unknown", "grudgebearer");
	}

	private static void farwalker() {
		String[] ids = {"farwalker_helmet", "farwalker_chestplate", "farwalker_leggings", "farwalker_boots"};
		String[] names = {"Farwalker Hood", "Farwalker Suit", "Farwalker Leggings", "Farwalker Boots"};
		int[][] stats = {{135, 85, 20, 40}, {195, 120, 28, 60}, {160, 100, 24, 50}, {120, 75, 18, 35}};
		int[] shards = {96, 192, 128, 64};
		for (int i = 0; i < ids.length; i++) {
			CustomItem.of(ids[i], names[i], KIND[i], Rarity.LEGENDARY)
				.look(Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, SUIT).worn(FARWALKER).model(ids[i]))
				.stats(HEALTH, stats[i][0], DEFENSE, stats[i][1], STRENGTH, stats[i][2], INTELLIGENCE, stats[i][3])
				.set(FARWALKER)
				.lore("&7A sealed suit from further down. The seams are on the outside.")
				.tier(4).source(Source.CRAFTED).sell(450_000).register();
			Costs.of(Recipe.shapeless(ids[i], 1), "rift_shard", shards[i], "riftwalker_heartstone", 1, "null_core", i == 1 ? 2 : 1, "enchanted_diamond", 16)
				.station(Station.ALTAR).gate("collection", "rift_shard:5").register();
		}
		ArmorSet.of(FARWALKER, "Farwalker")
			.bonus(Gear.FULL_SET, "Near the Door: +30 Strength, +40 Defense and +15 Speed within 48 blocks of an open rift.")
			.passive(Gear.FULL_SET, RiftGear::nearTheDoor)
			.register();
	}

	/** Runs once a second while the whole set is worn. */
	private static void nearTheDoor(ServerPlayer player) {
		Vec3 rift = Rifts.nearestTo(player);
		boolean near = rift != null && rift.distanceToSqr(player.position()) <= NEAR_RIFT * NEAR_RIFT;
		Buffs.set(player, "farwalker_near_the_door", near, StatMap.of(STRENGTH, 30, DEFENSE, 40, SPEED, 15), FARWALKER);
	}

	private static void throughRifts() {
		item("crooked_hatchet", "Crooked Hatchet", ItemKind.TOOL_AXE, Rarity.EPIC, Items.DIAMOND_AXE, "&7The head is on the wrong side of the haft. It cuts anyway.", 3,
			Source.CRAFTED, 60_000, FORAGING_FORTUNE, 95, MINING_SPEED, 160);
		Costs.of(Recipe.shapeless("crooked_hatchet", 1), "rift_shard", 48, "enchanted_oak", 24, "enchanted_iron", 6).gate("collection", "rift_shard:3").register();

		item("inside_sabre", "Inside Sabre", ItemKind.SWORD, Rarity.EPIC, Items.IRON_SWORD, "&7The guard is on the inside of the curve. The hand gets used to it.", 3,
			Source.MOB_DROP, 65_000, DAMAGE, 200, STRENGTH, 80, CRIT_CHANCE, 10, CRIT_DAMAGE, 25);
		RareRolls.find("inside_sabre", 6, Family.ENDERMAN, 0.005);

		item("dry_rod", "Dry Rod", ItemKind.FISHING_ROD, Rarity.EPIC, Items.FISHING_ROD, "&7The line comes up dry out of any water.", 3,
			Source.CRAFTED, 55_000, FISHING_SPEED, 55, SEA_CREATURE_CHANCE, 7);
		Costs.of(Recipe.shapeless("dry_rod", 1), "rift_shard", 32, "enchanted_string", 8, "enchanted_salmon", 16).gate("collection", "rift_shard:3").register();

		item("overlong_pick", "Overlong Pick", ItemKind.PICKAXE, Rarity.LEGENDARY, Items.NETHERITE_PICKAXE, "&7The handle is a hand too long. Every one that comes through is.", 4,
			Source.CRAFTED, 450_000, MINING_SPEED, 250, MINING_FORTUNE, 110);
		Costs.of(Recipe.shapeless("overlong_pick", 1), "rift_shard", 128, "refined_iron", 1, "enchanted_diamond", 8).station(Station.ALTAR)
			.gate("collection", "rift_shard:4").register();

		item("fogged_bow", "Fogged Bow", ItemKind.BOW, Rarity.LEGENDARY, Items.BOW, "&7The string is on the front. It shoots straight all the same.", 4,
			Source.MOB_DROP, 500_000, DAMAGE, 300, STRENGTH, 130, CRIT_DAMAGE, 40);
		RareRolls.find("fogged_bow", 7, null, 0.003);

		item("hollow_staff", "Hollow Staff", ItemKind.STAFF, Rarity.MYTHIC, Items.STICK, "&7It came through hollow. It is heavier than a full one.", 5,
			Source.CRAFTED, 3_000_000, DAMAGE, 110, INTELLIGENCE, 320, ABILITY_DAMAGE, 8);
		Costs.of(Recipe.shapeless("hollow_staff", 1), "rift_shard", 256, "null_core", 4, "riftwalker_heartstone", 1, "refined_ender_pearl", 1)
			.station(Station.ALTAR).gate("collection", "rift_shard:6").register();
	}

	private static void keptByNemeses() {
		item("grudgebearer", "Grudgebearer", ItemKind.SWORD, Rarity.MYTHIC, Items.NETHERITE_SWORD, "&7Pulled from a Nemesis. The owner's grip tape is still on it.", 5,
			Source.CRAFTED, 3_500_000, DAMAGE, 600, STRENGTH, 240, CRIT_CHANCE, 10, CRIT_DAMAGE, 60);
		Costs.of(Recipe.shapeless("grudgebearer", 1), "nemesis_sigil", 64, "refined_iron", 4, "deepsworn_heartstone", 1).station(Station.ALTAR).register();

		CustomItem.of("kept_locket", "Kept Locket", ItemKind.RELIC, Rarity.EPIC)
			.look(Look.of(Items.GOLD_NUGGET).model("kept_locket"))
			.stats(STRENGTH, 4, CRIT_DAMAGE, 5)
			.lore("&7It was round the neck of a Nemesis. The face inside is nobody on site.")
			.tier(4).source(Source.CRAFTED).sell(40_000).register();
		Costs.of(Recipe.shapeless("kept_locket", 1), "nemesis_sigil", 24, "enchanted_gold", 8).register();
	}

	private static void item(String id, String name, ItemKind kind, Rarity rarity, Item base, String lore, int tier, Source source, long sell, Object... stats) {
		CustomItem.of(id, name, kind, rarity)
			.look(Look.of(base).model(id))
			.stats(stats)
			.lore(lore)
			.tier(tier).source(source).sell(sell).register();
	}
}
