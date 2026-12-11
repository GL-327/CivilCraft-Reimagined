package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FARMING_FORTUNE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.HEALTH_REGEN;
import static com.civilcraft.stats.Stat.INTELLIGENCE;
import static com.civilcraft.stats.Stat.MAGIC_FIND;
import static com.civilcraft.stats.Stat.MINING_FORTUNE;
import static com.civilcraft.stats.Stat.MINING_SPEED;
import static com.civilcraft.stats.Stat.SPEED;
import static com.civilcraft.stats.Stat.STRENGTH;

import com.civilcraft.items.ArmorLook;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.ItemTags;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.Recipe;
import com.civilcraft.items.Source;
import com.civilcraft.items.content.GearPerks.Strike;
import com.civilcraft.items.content.GearPerks.When;
import com.civilcraft.stats.Stat;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Pattern gear. The copies keep the old gear patterns, and a pattern takes whatever block it is fed: a chestplate of crying
 * obsidian is as easy to make as one of iron. Some of the block stays in the piece, so each one carries a small passive.
 * Every material makes a helmet, chestplate, leggings, boots, sword, axe, pickaxe, shovel and hoe in the vanilla shapes. The
 * weapons and tools are 3D models from tools/models_pattern.py, picked up by their ids.
 */
public final class MaterialGear {
	private record Mat(String id, String name, String block, int tier, int color, String perk, Stat stat, int amount, When when, Strike strike) {
	}

	private static final List<Mat> MATS = List.of(
		new Mat("andesite", "Andesite", "minecraft:andesite", 0, 0x8A8A8E, "Bulwark", DEFENSE, 4, When.SNEAKING, Strike.SHOVE),
		new Mat("diorite", "Diorite", "minecraft:diorite", 0, 0xD8D8D2, "Pale Step", SPEED, 3, When.BRIGHT, Strike.GLOW),
		new Mat("granite", "Granite", "minecraft:granite", 0, 0x9A6A55, "Grit", STRENGTH, 4, When.HEALTHY, Strike.WEAKEN),
		new Mat("tuff", "Tuff", "minecraft:tuff", 0, 0x6D6E65, "Ash Bed", HEALTH, 8, When.DEEP, Strike.SLOW),
		new Mat("calcite", "Calcite", "minecraft:calcite", 0, 0xE6E4DE, "Chalk Bones", HEALTH_REGEN, 2, When.HIGH, Strike.BLIND),
		new Mat("terracotta", "Terracotta", "minecraft:terracotta", 0, 0x985E43, "Kiln", DEFENSE, 5, When.BURNING, Strike.BURN),
		new Mat("mud", "Mud", "minecraft:packed_mud", 0, 0x8C6A4E, "Sludge", HEALTH, 10, When.WET, Strike.SLOW),
		new Mat("basalt", "Basalt", "minecraft:basalt", 0, 0x4D4D52, "Cooling Flow", DEFENSE, 6, When.NETHER, Strike.BURN),
		new Mat("blackstone", "Blackstone", "minecraft:blackstone", 0, 0x2E2A30, "Bastion", STRENGTH, 6, When.NETHER, Strike.WITHER),
		new Mat("deepslate", "Deepslate", "minecraft:cobbled_deepslate", 0, 0x4A4A50, "Underweight", DEFENSE, 6, When.DEEP, Strike.SLOW),
		new Mat("bone", "Bone", "minecraft:bone_block", 0, 0xE3DDC4, "Marrow", CRIT_DAMAGE, 6, When.DARK, Strike.WEAKEN),
		new Mat("hay", "Hay", "minecraft:hay_block", 0, 0xC9A63A, "Harvest Rest", HEALTH_REGEN, 2, When.BRIGHT, Strike.SLOW),
		new Mat("kelp", "Kelp", "minecraft:dried_kelp_block", 0, 0x3B4A2A, "Undertow", SPEED, 4, When.WET, Strike.SLOW),
		new Mat("cactus", "Cactus", "minecraft:cactus", 0, 0x5D8A3A, "Prickle", DEFENSE, 4, When.ALWAYS, Strike.POISON),
		new Mat("pumpkin", "Pumpkin", "minecraft:pumpkin", 0, 0xD8822A, "Lantern Head", HEALTH, 8, When.DARK, Strike.GLOW),
		new Mat("snow", "Snow", "minecraft:snow_block", 0, 0xF0F6F8, "Drift", SPEED, 4, When.HIGH, Strike.FREEZE),
		new Mat("cherry", "Cherry", "minecraft:cherry_log", 0, 0xE8A6B8, "Blossom", SPEED, 4, When.BRIGHT, Strike.DRAIN),
		new Mat("bamboo", "Bamboo", "minecraft:bamboo_block", 0, 0x9AB53A, "Spring", SPEED, 5, When.SPRINTING, Strike.SHOVE),
		new Mat("mangrove", "Mangrove", "minecraft:mangrove_log", 0, 0x6A2A2A, "Root Tangle", HEALTH, 8, When.WET, Strike.POISON),
		new Mat("pale_oak", "Pale Oak", "minecraft:pale_oak_log", 0, 0xD8D0C8, "Creak", CRIT_CHANCE, 2, When.DARK, Strike.BLIND),
		new Mat("crimson", "Crimson", "minecraft:crimson_stem", 0, 0x8A2A3A, "Fungal Heat", STRENGTH, 5, When.NETHER, Strike.BURN),
		new Mat("warped", "Warped", "minecraft:warped_stem", 0, 0x2A8A7A, "Warp", INTELLIGENCE, 8, When.NETHER, Strike.LIFT),
		new Mat("prismarine", "Prismarine", "minecraft:prismarine", 1, 0x5FA59A, "Tidewall", DEFENSE, 8, When.WET, Strike.SLOW),
		new Mat("quartz", "Quartz", "minecraft:quartz_block", 1, 0xEDE6DD, "Facet", CRIT_CHANCE, 3, When.BRIGHT, Strike.GLOW),
		new Mat("purpur", "Purpur", "minecraft:purpur_block", 1, 0xA67BA6, "Shulker Drift", SPEED, 6, When.END, Strike.LIFT),
		new Mat("end_stone", "End Stone", "minecraft:end_stone", 1, 0xDCDD9F, "Void Footing", DEFENSE, 7, When.END, Strike.LIFT),
		new Mat("magma", "Magma", "minecraft:magma_block", 1, 0x8E3A1E, "Molten Core", STRENGTH, 8, When.BURNING, Strike.BURN),
		new Mat("glowstone", "Glowstone", "minecraft:glowstone", 1, 0xD6B25A, "Lit", INTELLIGENCE, 10, When.DARK, Strike.GLOW),
		new Mat("sea_lantern", "Sea Lantern", "minecraft:sea_lantern", 1, 0xB8D8D0, "Beacon Light", INTELLIGENCE, 8, When.WET, Strike.GLOW),
		new Mat("nether_brick", "Nether Brick", "minecraft:nether_bricks", 1, 0x452326, "Fortress", DEFENSE, 8, When.NETHER, Strike.BURN),
		new Mat("red_nether_brick", "Red Nether Brick", "minecraft:red_nether_bricks", 1, 0x6A1A1D, "Crimson Mortar", STRENGTH, 7, When.NETHER, Strike.WEAKEN),
		new Mat("copper", "Copper", "minecraft:copper_block", 1, 0xC06B45, "Conductor", SPEED, 5, When.WET, Strike.SHOVE),
		new Mat("amethyst", "Amethyst", "minecraft:amethyst_block", 1, 0x9A6FCF, "Resonance", INTELLIGENCE, 12, When.HEALTHY, Strike.SLOW),
		new Mat("lapis", "Lapis", "minecraft:lapis_block", 1, 0x2F4FA8, "Scholar", INTELLIGENCE, 10, When.ALWAYS, Strike.WEAKEN),
		new Mat("redstone", "Redstone", "minecraft:redstone_block", 1, 0xA51C10, "Charged", SPEED, 6, When.SPRINTING, Strike.SHOVE),
		new Mat("coal", "Coal", "minecraft:coal_block", 1, 0x303030, "Banked Fire", STRENGTH, 6, When.BURNING, Strike.BURN),
		new Mat("packed_ice", "Packed Ice", "minecraft:packed_ice", 1, 0x8DB4F0, "Glide", SPEED, 6, When.ALWAYS, Strike.FREEZE),
		new Mat("slime", "Slime", "minecraft:slime_block", 1, 0x7EBF5E, "Bounce", HEALTH, 15, When.ALWAYS, Strike.SHOVE),
		new Mat("honeycomb", "Honeycomb", "minecraft:honeycomb_block", 1, 0xE19A2A, "Comb", HEALTH_REGEN, 3, When.HURT, Strike.SLOW),
		new Mat("resin", "Resin", "minecraft:resin_block", 1, 0xD8702A, "Seal", HEALTH_REGEN, 3, When.HURT, Strike.SLOW),
		new Mat("sculk", "Sculk", "minecraft:sculk", 1, 0x0F2A33, "Listening Dark", CRIT_DAMAGE, 8, When.DARK, Strike.BLIND),
		new Mat("crying_obsidian", "Crying Obsidian", "minecraft:crying_obsidian", 2, 0x3A1260, "Weeping", HEALTH_REGEN, 6, When.HURT, Strike.DRAIN),
		new Mat("obsidian", "Obsidian", "minecraft:obsidian", 2, 0x1E1430, "Unbroken", DEFENSE, 14, When.ALWAYS, Strike.SLOW),
		new Mat("gilded_blackstone", "Gilded Blackstone", "minecraft:gilded_blackstone", 2, 0x5B4B22, "Hoard", MAGIC_FIND, 3, When.NETHER, Strike.WITHER),
		new Mat("emerald", "Emerald", "minecraft:emerald_block", 2, 0x2FBF5A, "Fortune", MAGIC_FIND, 3, When.ALWAYS, Strike.DRAIN),
		new Mat("blue_ice", "Blue Ice", "minecraft:blue_ice", 2, 0x74A8F0, "Frostbite", SPEED, 8, When.ALWAYS, Strike.FREEZE),
		new Mat("shroomlight", "Shroomlight", "minecraft:shroomlight", 2, 0xF0A050, "Warm Glow", HEALTH_REGEN, 4, When.NETHER, Strike.BURN),
		new Mat("honey", "Honey", "minecraft:honey_block", 2, 0xE8A030, "Sticky", HEALTH, 20, When.HURT, Strike.SLOW),
		new Mat("dark_prismarine", "Dark Prismarine", "minecraft:dark_prismarine", 2, 0x335B4F, "Deepwater", STRENGTH, 10, When.WET, Strike.POISON),
		new Mat("echo", "Echo", "minecraft:echo_shard", 3, 0x0D4A5A, "Echo", CRIT_CHANCE, 5, When.DARK, Strike.BLIND),
		new Mat("ancient_debris", "Ancient Debris", "minecraft:ancient_debris", 3, 0x6A4A3C, "Old Scrap", STRENGTH, 15, When.NETHER, Strike.BURN),
		new Mat("dragon", "Dragon", "minecraft:dragon_breath", 3, 0x9A3AB0, "Last Breath", CRIT_DAMAGE, 15, When.END, Strike.WITHER));

	private static final String[] PIECE = {"helmet", "chestplate", "leggings", "boots"};
	private static final String[] PIECE_NAME = {"Helmet", "Chestplate", "Leggings", "Boots"};
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	/** Slots each piece fills in its vanilla shape. */
	private static final int[] SLOTS = {5, 8, 7, 4};
	/** Health and Defense of each piece at the lowest tier. */
	private static final int[][] ARMOUR = {{8, 4}, {12, 6}, {10, 5}, {7, 3}};
	private static final Rarity[] RARITY = {Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC};
	/** Material per slot by tier. */
	private static final int[] PER = {2, 4, 8, 12};

	private MaterialGear() {
	}

	public static void register() {
		for (Mat mat : MATS) {
			armour(mat);
			weapons(mat);
			tools(mat);
		}
	}

	private static void armour(Mat mat) {
		double scale = 1 + 0.6 * mat.tier;
		for (int i = 0; i < 4; i++) {
			String id = mat.id + "_" + PIECE[i];
			item(mat, id, mat.name + " " + PIECE_NAME[i], KIND[i], Look.of(LEATHER[i]).armor(ArmorLook.LEATHER).worn(mat.id).model("flat/" + id),
				HEALTH, (int) Math.round(ARMOUR[i][0] * scale), DEFENSE, (int) Math.round(ARMOUR[i][1] * scale))
				.ability(GearPerks.worn(mat.perk, id, mat.when, mat.stat, mat.amount))
				.register();
			Costs.of(Recipe.shapeless(id, 1), mat.block, PER[mat.tier] * SLOTS[i]).register();
		}
	}

	private static void weapons(Mat mat) {
		int t = mat.tier;
		String sword = mat.id + "_sword";
		item(mat, sword, mat.name + " Sword", ItemKind.SWORD, Look.of(Items.IRON_SWORD), DAMAGE, 30 + 14 * t, STRENGTH, 5 + 6 * t)
			.ability(GearPerks.strike(mat.perk, mat.strike))
			.register();
		Costs.of(Recipe.shapeless(sword, 1), mat.block, PER[t] * 2, "minecraft:stick", 1).register();
		String axe = mat.id + "_axe";
		item(mat, axe, mat.name + " Axe", ItemKind.AXE, Look.of(Items.IRON_AXE), DAMAGE, 36 + 17 * t, STRENGTH, 3 + 5 * t)
			.ability(GearPerks.strike(mat.perk, mat.strike))
			.attackSpeed(0.9)
			.register();
		Costs.of(Recipe.shapeless(axe, 1), mat.block, PER[t] * 3, "minecraft:stick", 2).register();
	}

	private static void tools(Mat mat) {
		int t = mat.tier;
		tool(mat, "pickaxe", "Pickaxe", ItemKind.PICKAXE, Items.IRON_PICKAXE, 3, MINING_FORTUNE, 4 + 4 * t, MINING_SPEED, 30 + 20 * t, MINING_FORTUNE, 4 + 6 * t);
		tool(mat, "shovel", "Shovel", ItemKind.SHOVEL, Items.IRON_SHOVEL, 1, MINING_SPEED, 15 + 10 * t, MINING_SPEED, 35 + 20 * t);
		tool(mat, "hoe", "Hoe", ItemKind.HOE, Items.IRON_HOE, 2, FARMING_FORTUNE, 5 + 5 * t, FARMING_FORTUNE, 10 + 8 * t);
	}

	private static void tool(Mat mat, String piece, String pieceName, ItemKind kind, Item base, int slots, Stat perkStat, int perkAmount, Object... stats) {
		String id = mat.id + "_" + piece;
		item(mat, id, mat.name + " " + pieceName, kind, Look.of(base), stats)
			.ability(GearPerks.worn(mat.perk, id, mat.when, perkStat, perkAmount))
			.register();
		Costs.of(Recipe.shapeless(id, 1), mat.block, PER[mat.tier] * slots, "minecraft:stick", 2).register();
	}

	private static CustomItem item(Mat mat, String id, String name, ItemKind kind, Look look, Object... stats) {
		ItemTags.file("Copy pattern stock", id);
		return CustomItem.of(id, name, kind, RARITY[mat.tier])
			.look(look)
			.stats(stats)
			.lore("&7A copy's gear pattern, pressed from " + mat.name.toLowerCase(java.util.Locale.ROOT) + ".")
			.tier(mat.tier)
			.source(Source.CRAFTED)
			.sell(60L << (2 * mat.tier));
	}
}
