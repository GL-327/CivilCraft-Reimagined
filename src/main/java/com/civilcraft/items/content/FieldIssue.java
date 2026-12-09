package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.ATTACK_SPEED;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.MAGIC_FIND;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_SPEED;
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
import com.civilcraft.mobs.Danger;
import com.civilcraft.mobs.RareRolls;
import com.civilcraft.stats.StatMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * The kit MFLUX issued to protect its people and collect samples, and what was pulled off the powered armour of Division 13 and
 * above. Built on the Division scrap and Drius cores of {@link DivisionGear}; the rarest pieces turn up on high-tier mobs far out,
 * where the later Divisions fell.
 */
final class FieldIssue {
	static final String SALVAGER = "salvager";

	private static final int CANVAS = 0x8D7B56;
	/** Ring III starts here. Past it the bodies in armour are common enough to pick over. */
	private static final double FAR_OUT = 3_000;
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};

	private FieldIssue() {
	}

	static void register() {
		Buffs.init();
		salvager();
		issue();
		recovered();
		relics();
		ItemTags.file("Contractor issue | Return on discharge", "field_knife", "trenching_spade", "pry_bar", "survey_pole", "plate_cutter");
		ItemTags.file("Recovered Division equipment | Owner deceased", SALVAGER, "breaching_pick", "servo_maul", "breaker_blade");
	}

	private static void salvager() {
		String[] ids = {"salvager_helmet", "salvager_chestplate", "salvager_leggings", "salvager_boots"};
		String[] names = {"Salvager Hood", "Salvager Coat", "Salvager Trousers", "Salvager Boots"};
		int[][] stats = {{80, 52, 4}, {115, 76, 6}, {95, 62, 5}, {72, 48, 4}};
		int[] scrap = {3, 5, 4, 2};
		for (int i = 0; i < ids.length; i++) {
			CustomItem.of(ids[i], names[i], KIND[i], Rarity.RARE)
				.look(Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, CANVAS).worn(SALVAGER).model(ids[i]))
				.stats(HEALTH, stats[i][0], DEFENSE, stats[i][1], STRENGTH, stats[i][2])
				.set(SALVAGER)
				.lore("&7Canvas with plate cut off a suit nobody was using.")
				.tier(2).source(Source.CRAFTED).sell(9_000).register();
			Costs.of(Recipe.shapeless(ids[i], 1), "division_scrap", scrap[i], "minecraft:leather", scrap[i] * 3, "enchanted_iron", scrap[i] * 2).register();
		}
		ArmorSet.of(SALVAGER, "Salvager")
			.bonus(Gear.FULL_SET, "Far Out: +40 Defense and +10 Magic Find while you are 3,000 blocks or more from the site.")
			.passive(Gear.FULL_SET, FieldIssue::farOut)
			.register();
	}

	/** Runs once a second while the whole set is worn. */
	private static void farOut(ServerPlayer player) {
		boolean far = Danger.distance(player.level(), player.blockPosition()) >= FAR_OUT;
		Buffs.set(player, "salvager_far_out", far, StatMap.of(DEFENSE, 40, MAGIC_FIND, 10), SALVAGER);
	}

	/** What was handed out. */
	private static void issue() {
		craft("field_knife", "Field Knife", ItemKind.DAGGER, Rarity.UNCOMMON, Items.IRON_SWORD, "&7Issue knife. A number was scratched off the handle.", 1, 3_000,
			new Object[] {DAMAGE, 50, CRIT_CHANCE, 10, CRIT_DAMAGE, 15, ATTACK_SPEED, 10}, "enchanted_iron", 2, "division_scrap", 1, "minecraft:leather", 2).register();
		craft("trenching_spade", "Trenching Spade", ItemKind.SHOVEL, Rarity.UNCOMMON, Items.IRON_SHOVEL, "&7Folds in half for carrying. The hinge goes first.", 1, 2_500,
			new Object[] {MINING_SPEED, 55, MINING_FORTUNE, 10}, "enchanted_iron", 2, "division_scrap", 1, "minecraft:stick", 2).register();
		craft("pry_bar", "Pry Bar", ItemKind.AXE, Rarity.RARE, Items.IRON_AXE, "&7Made for opening crates. It opens most things.", 2, 12_000,
			new Object[] {DAMAGE, 130, STRENGTH, 50, CRIT_DAMAGE, 15}, "enchanted_iron", 8, "division_scrap", 4).register();
		craft("survey_pole", "Survey Pole", ItemKind.STAFF, Rarity.RARE, Items.STICK, "&7Marked in tenths up the side. Somebody was measuring something out here.", 2, 11_000,
			new Object[] {DAMAGE, 35, INTELLIGENCE, 80, SPEED, 5}, "enchanted_redstone", 6, "enchanted_iron", 4, "division_scrap", 2).register();
		craft("plate_cutter", "Plate Cutter", ItemKind.SWORD, Rarity.EPIC, Items.IRON_SWORD, "&7Ordered through procurement. The invoice is still taped to the grip.", 3, 60_000,
			new Object[] {DAMAGE, 190, STRENGTH, 85, CRIT_CHANCE, 5, CRIT_DAMAGE, 30}, "division_scrap", 16, "drius_core_fragment", 1, "enchanted_diamond", 4)
			.station(Station.ALTAR).register();
	}

	/** What was pulled off the dead of the later Divisions. */
	private static void recovered() {
		drop("breaching_pick", "Breaching Pick", ItemKind.PICKAXE, Rarity.EPIC, Items.DIAMOND_PICKAXE, "&7Found beside a body in armour, a long way out. The pick was in better shape.", 3, 60_000,
			new Object[] {MINING_SPEED, 200, MINING_FORTUNE, 75});
		RareRolls.find("breaching_pick", 6, null, 0.004);
		CustomItem.of("servo_maul", "Servo Maul", ItemKind.AXE, Rarity.LEGENDARY)
			.look(Look.of(Items.NETHERITE_AXE).model("servo_maul"))
			.stats(DAMAGE, 380, STRENGTH, 160, CRIT_DAMAGE, 40)
			.attackSpeed(0.7)
			.lore("&7The head is the servo from a suit's arm. It still pushes when you swing.")
			.tier(4).source(Source.CRAFTED).sell(500_000).register();
		Costs.of(Recipe.shapeless("servo_maul", 1), "drius_core", 1, "division_scrap", 32, "refined_iron", 1).station(Station.ALTAR).register();
		craft("breaker_blade", "Breaker Blade", ItemKind.SWORD, Rarity.MYTHIC, Items.NETHERITE_SWORD, "&7A Drius core sits in the guard. It hums near plate.", 5, 3_000_000,
			new Object[] {DAMAGE, 560, STRENGTH, 220, CRIT_CHANCE, 5, CRIT_DAMAGE, 55}, "plate_cutter", 1, "drius_core", 2, "division_scrap", 64, "refined_iron", 4)
			.station(Station.ALTAR).register();
	}

	/** Relics are filed by the records on their own. */
	private static void relics() {
		CustomItem.of("service_tag", "Service Tag", ItemKind.RELIC, Rarity.RARE)
			.look(Look.of(Items.NAME_TAG).model("service_tag"))
			.stats(HEALTH, 6, DEFENSE, 5)
			.lore("&7A name and a number on a chain. The name is worn smooth.")
			.tier(1).source(Source.MOB_DROP).sell(3_000).register();
		RareRolls.find("service_tag", 4, null, 0.02);
		CustomItem.of("reworked_servo", "Reworked Servo", ItemKind.RELIC, Rarity.EPIC)
			.look(Look.of(Items.IRON_NUGGET).model("reworked_servo"))
			.stats(STRENGTH, 5, ATTACK_SPEED, 4)
			.lore("&7Out of a suit's knee. Somebody rewired it to run on its own.")
			.tier(4).source(Source.MOB_DROP).sell(40_000).register();
		RareRolls.find("reworked_servo", 8, null, 0.003);
	}

	/** One crafted item. Returns the recipe so the caller can add a station before registering it. */
	private static Recipe craft(String id, String name, ItemKind kind, Rarity rarity, Item base, String lore, int tier, long sell, Object[] stats, Object... cost) {
		CustomItem.of(id, name, kind, rarity)
			.look(Look.of(base).model(id))
			.stats(stats)
			.lore(lore)
			.tier(tier).source(Source.CRAFTED).sell(sell).register();
		return Costs.of(Recipe.shapeless(id, 1), cost);
	}

	private static void drop(String id, String name, ItemKind kind, Rarity rarity, Item base, String lore, int tier, long sell, Object[] stats) {
		CustomItem.of(id, name, kind, rarity)
			.look(Look.of(base).model(id))
			.stats(stats)
			.lore(lore)
			.tier(tier).source(Source.MOB_DROP).sell(sell).register();
	}
}
