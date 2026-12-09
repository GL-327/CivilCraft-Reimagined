package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_SPEED;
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
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.mobs.RareRolls;
import com.civilcraft.stats.StatMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Gear worked from what was in this void before it took shape: a rock, a scale and a metal that are not quite what they are
 * outside. Voidstone and slag scale come off tiered mobs. The ingot is worked from voidstone, and the tools, the weapons and the
 * Slagscale set are made from the three.
 */
final class VoidstoneGear {
	static final String SLAGSCALE = "slagscale";

	private static final int SLAG_GREY = 0x33343B;
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};

	private VoidstoneGear() {
	}

	static void register() {
		Buffs.init();
		materials();
		slagscale();
		tools();
		weapons();
		ItemTags.file("Pre-copy matter | Unclassified", "voidstone", "slag_scale", "lode_ingot");
		ItemTags.file("Extraction detail | Void-grade", SLAGSCALE, "slag_pick", "lode_spade", "black_pick");
		ItemTags.file("Field-fabricated | Void-grade", "lode_knife", "slag_maul", "hollow_blade", "seam_staff");
	}

	private static void materials() {
		material("voidstone", "Voidstone", Rarity.UNCOMMON, Items.FLINT, 0x2A2A3A, 800, "&7Grey rock that is a little too heavy for its size.");
		material("slag_scale", "Slag Scale", Rarity.RARE, Items.NETHERITE_SCRAP, 0, 4_000, "&7Warm when it is picked up. Warm again an hour later.");
		RareRolls.find("voidstone", 4, null, 0.02);
		RareRolls.find("slag_scale", 5, null, 0.012);

		CustomItem.of("lode_ingot", "Lode Ingot", ItemKind.MATERIAL, Rarity.RARE)
			.look(Look.of(Items.IRON_INGOT).tint(0x5C5F73).model("lode_ingot"))
			.lore("&7It rings on a bench the way iron does not.")
			.source(Source.CRAFTED).sell(6_000).register();
		Costs.of(Recipe.shapeless("lode_ingot", 1), "voidstone", 64, "enchanted_coal", 4).gate("collection", "iron:4").register();
	}

	private static void material(String id, String name, Rarity rarity, Item base, int tint, long sell, String lore) {
		Look look = tint == 0 ? Look.of(base) : Look.of(base).tint(tint);
		CustomItem.of(id, name, ItemKind.MATERIAL, rarity)
			.look(look.model(id))
			.lore(lore)
			.source(Source.MOB_DROP).sell(sell).register();
	}

	private static void slagscale() {
		String[] ids = {"slagscale_helmet", "slagscale_chestplate", "slagscale_leggings", "slagscale_boots"};
		String[] names = {"Slagscale Helm", "Slagscale Plate", "Slagscale Greaves", "Slagscale Treads"};
		int[][] stats = {{26, 19, 18, 21}, {37, 27, 26, 29}, {31, 22, 21, 24}, {24, 17, 16, 19}};
		Object[][] cost = {
			{"slag_scale", 24, "lode_ingot", 4, "enchanted_cobblestone", 8},
			{"slag_scale", 40, "lode_ingot", 6, "enchanted_cobblestone", 12},
			{"slag_scale", 32, "lode_ingot", 5, "enchanted_cobblestone", 10},
			{"slag_scale", 20, "lode_ingot", 3, "enchanted_cobblestone", 6}};
		for (int i = 0; i < ids.length; i++) {
			CustomItem.of(ids[i], names[i], KIND[i], Rarity.RARE)
				.look(Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, SLAG_GREY).worn(SLAGSCALE).model(ids[i]))
				.stats(HEALTH, stats[i][0], DEFENSE, stats[i][1], MINING_SPEED, stats[i][2], MINING_FORTUNE, stats[i][3])
				.set(SLAGSCALE)
				.lore("&7The seams run hot. The rest of it does not.")
				.tier(2).source(Source.CRAFTED).sell(45_000).register();
			Costs.of(Recipe.shapeless(ids[i], 1), cost[i]).gate("collection", "obsidian:4").register();
		}
		ArmorSet.of(SLAGSCALE, "Slagscale")
			.bonus(Gear.FULL_SET, "Banked Heat: +40 Mining Speed and +15 Mining Fortune while you stand below height 40.")
			.passive(Gear.FULL_SET, VoidstoneGear::bankedHeat)
			.register();
	}

	/** Runs once a second while the whole set is worn. */
	private static void bankedHeat(ServerPlayer player) {
		Buffs.set(player, "banked_heat", player.getY() < 40, StatMap.of(MINING_SPEED, 40, MINING_FORTUNE, 15), SLAGSCALE);
	}

	private static void tools() {
		item("slag_pick", "Slag Pick", ItemKind.PICKAXE, Rarity.UNCOMMON, Items.IRON_PICKAXE, 1, 6_000,
			"&7Cast in a hole in the ground. The hole is still warm.",
			new Object[] {MINING_SPEED, 65, MINING_FORTUNE, 22},
			new Object[] {"voidstone", 48, "minecraft:stick", 2, "enchanted_coal", 2}, "coal:3");
		item("lode_spade", "Lode Spade", ItemKind.SHOVEL, Rarity.RARE, Items.IRON_SHOVEL, 2, 22_000,
			"&7It goes into gravel like a hand into water.",
			new Object[] {MINING_SPEED, 130, MINING_FORTUNE, 30},
			new Object[] {"lode_ingot", 4, "slag_scale", 8, "minecraft:stick", 2}, "iron:4");
		item("black_pick", "Black Pick", ItemKind.PICKAXE, Rarity.EPIC, Items.NETHERITE_PICKAXE, 3, 600_000,
			"&7Nothing sticks to the head. Nothing needs to.",
			new Object[] {MINING_SPEED, 260, MINING_FORTUNE, 115},
			new Object[] {"lode_ingot", 16, "slag_scale", 24, "enchanted_diamond", 8, "minecraft:stick", 2}, "diamond:4");
	}

	private static void weapons() {
		item("lode_knife", "Lode Knife", ItemKind.DAGGER, Rarity.UNCOMMON, Items.IRON_SWORD, 1, 7_000,
			"&7Thin enough to read through. Nobody has.",
			new Object[] {DAMAGE, 60, STRENGTH, 20, CRIT_CHANCE, 8, CRIT_DAMAGE, 15},
			new Object[] {"voidstone", 64, "enchanted_iron", 2, "minecraft:string", 2}, "iron:3");
		item("slag_maul", "Slag Maul", ItemKind.AXE, Rarity.RARE, Items.IRON_AXE, 2, 55_000,
			"&7Poured once and never trimmed.",
			new Object[] {DAMAGE, 140, STRENGTH, 55, CRIT_DAMAGE, 20},
			new Object[] {"lode_ingot", 8, "slag_scale", 16, "minecraft:stick", 4}, "iron:5").attackSpeed(0.8);
		item("hollow_blade", "Hollow Blade", ItemKind.SWORD, Rarity.EPIC, Items.NETHERITE_SWORD, 3, 380_000,
			"&7There is less sword in it than there looks.",
			new Object[] {DAMAGE, 250, STRENGTH, 100, CRIT_CHANCE, 5, CRIT_DAMAGE, 30},
			new Object[] {"lode_ingot", 16, "slag_scale", 24, "enchanted_obsidian", 8, "minecraft:stick", 2}, "obsidian:5");
		item("seam_staff", "Seam Staff", ItemKind.STAFF, Rarity.LEGENDARY, Items.BLAZE_ROD, 4, 1_800_000,
			"&7The crystal in the head follows the seam it was cut from.",
			new Object[] {DAMAGE, 150, INTELLIGENCE, 400},
			new Object[] {"lode_ingot", 16, "slag_scale", 32, "enchanted_obsidian", 16, "refined_diamond", 1}, "obsidian:6");
	}

	private static CustomItem item(String id, String name, ItemKind kind, Rarity rarity, Item base, int tier, long sell, String lore,
		Object[] stats, Object[] cost, String gate) {
		CustomItem item = CustomItem.of(id, name, kind, rarity)
			.look(Look.of(base).model(id))
			.stats(stats)
			.lore(lore)
			.tier(tier).source(Source.CRAFTED).sell(sell).register();
		Costs.of(Recipe.shapeless(id, 1), cost).gate("collection", gate).register();
		return item;
	}
}
