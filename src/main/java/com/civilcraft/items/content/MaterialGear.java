package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.ABILITY_DAMAGE;
import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FARMING_FORTUNE;
import static com.civilcraft.stats.Stat.FEROCITY;
import static com.civilcraft.stats.Stat.FISHING_SPEED;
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
import com.civilcraft.items.content.GearPerks.Aura;
import com.civilcraft.items.content.GearPerks.Strike;
import com.civilcraft.items.content.GearPerks.When;
import com.civilcraft.stats.Stat;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Pattern gear. The copies keep the old gear patterns, and a pattern takes whatever block it is fed: a chestplate of crying
 * obsidian is as easy to make as one of iron. Each material imparts a distinct passive, secondary stat, subtle utility aura
 * and weapon/tool trait so even early sets like Andesite, Diorite, Granite and Copper feel unique and worthwhile.
 */
public final class MaterialGear {
	private record Mat(String id, String name, String block, int tier, int color, String perk,
			Stat stat, int amount, Stat stat2, int amount2, When when, Aura aura, Strike strike, Aura toolAura) {
	}

	private static final List<Mat> MATS = List.of(
		// Tier 0: Distinctive early stone, wood and overworld specialty sets
		new Mat("andesite", "Andesite", "minecraft:andesite", 0, 0x8A8A8E, "Bedrock Stance", DEFENSE, 9, HEALTH, 10, When.SNEAKING, Aura.BRACE, Strike.SHOVE, Aura.HASTE),
		new Mat("diorite", "Diorite", "minecraft:diorite", 0, 0xD8D8D2, "Quicksilver Gleam", SPEED, 7, CRIT_CHANCE, 3, When.BRIGHT, Aura.SWIFTNESS, Strike.GLOW, Aura.SWIFTNESS),
		new Mat("granite", "Granite", "minecraft:granite", 0, 0x9A6A55, "Quarry Grit", STRENGTH, 8, CRIT_DAMAGE, 8, When.ABOVE_HALF, Aura.NONE, Strike.STAGGER, Aura.HASTE),
		new Mat("tuff", "Tuff", "minecraft:tuff", 0, 0x6D6E65, "Deep Anchor", HEALTH, 16, DEFENSE, 7, When.BELOW_SIXTY, Aura.BRACE, Strike.STAGGER, Aura.HASTE),
		new Mat("calcite", "Calcite", "minecraft:calcite", 0, 0xE6E4DE, "Skyline Grace", HEALTH_REGEN, 4, SPEED, 6, When.OUTDOORS, Aura.SLOW_FALL, Strike.BLIND, Aura.SWIFTNESS),
		new Mat("terracotta", "Terracotta", "minecraft:terracotta", 0, 0x985E43, "Kiln Baked", DEFENSE, 10, HEALTH, 12, When.BURNING, Aura.FIRE_WARD, Strike.BURN, Aura.HASTE),
		new Mat("mud", "Mud", "minecraft:packed_mud", 0, 0x8C6A4E, "Bog Cushion", HEALTH, 18, DEFENSE, 6, When.WET, Aura.REGEN, Strike.SLOW, Aura.NONE),
		new Mat("basalt", "Basalt", "minecraft:basalt", 0, 0x4D4D52, "Cooling Flow", DEFENSE, 11, STRENGTH, 6, When.NETHER, Aura.FIRE_WARD, Strike.BURN, Aura.HASTE),
		new Mat("blackstone", "Blackstone", "minecraft:blackstone", 0, 0x2E2A30, "Bastion Edge", STRENGTH, 10, CRIT_DAMAGE, 10, When.NETHER, Aura.BRACE, Strike.WITHER, Aura.HASTE),
		new Mat("deepslate", "Deepslate", "minecraft:cobbled_deepslate", 0, 0x4A4A50, "Abyssal Slab", DEFENSE, 12, HEALTH, 12, When.DEEP, Aura.BRACE, Strike.STAGGER, Aura.HASTE),
		new Mat("bone", "Bone", "minecraft:bone_block", 0, 0xE3DDC4, "Hollow Marrow", CRIT_DAMAGE, 12, FEROCITY, 4, When.DARK, Aura.NIGHT_EYES, Strike.WEAKEN, Aura.SWIFTNESS),
		new Mat("hay", "Hay", "minecraft:hay_block", 0, 0xC9A63A, "Golden Harvest", FARMING_FORTUNE, 8, HEALTH_REGEN, 4, When.BRIGHT, Aura.REGEN, Strike.SLOW, Aura.SWIFTNESS),
		new Mat("kelp", "Kelp", "minecraft:dried_kelp_block", 0, 0x3B4A2A, "Undertow", SPEED, 9, FISHING_SPEED, 6, When.WET, Aura.WATER_GRACE, Strike.SLOW, Aura.SWIFTNESS),
		new Mat("cactus", "Cactus", "minecraft:cactus", 0, 0x5D8A3A, "Briar Shell", DEFENSE, 7, STRENGTH, 5, When.ALWAYS, Aura.NONE, Strike.POISON, Aura.NONE),
		new Mat("pumpkin", "Pumpkin", "minecraft:pumpkin", 0, 0xD8822A, "Lantern Watch", HEALTH, 14, MAGIC_FIND, 3, When.DARK, Aura.NIGHT_EYES, Strike.GLOW, Aura.NONE),
		new Mat("snow", "Snow", "minecraft:snow_block", 0, 0xF0F6F8, "Powder Drift", SPEED, 8, DEFENSE, 6, When.OUTDOORS, Aura.SLOW_FALL, Strike.FREEZE, Aura.SWIFTNESS),
		new Mat("cherry", "Cherry", "minecraft:cherry_log", 0, 0xE8A6B8, "Petal Wind", SPEED, 7, HEALTH_REGEN, 4, When.BRIGHT, Aura.REGEN, Strike.DRAIN, Aura.SWIFTNESS),
		new Mat("bamboo", "Bamboo", "minecraft:bamboo_block", 0, 0x9AB53A, "Springstep", SPEED, 9, FEROCITY, 4, When.SPRINTING, Aura.JUMP, Strike.SHOVE, Aura.SWIFTNESS),
		new Mat("mangrove", "Mangrove", "minecraft:mangrove_log", 0, 0x6A2A2A, "Root Tangle", HEALTH, 16, HEALTH_REGEN, 3, When.WET, Aura.WATER_GRACE, Strike.POISON, Aura.NONE),
		new Mat("pale_oak", "Pale Oak", "minecraft:pale_oak_log", 0, 0xD8D0C8, "Pale Stalker", CRIT_CHANCE, 4, CRIT_DAMAGE, 10, When.DARK, Aura.NIGHT_EYES, Strike.BLIND, Aura.SWIFTNESS),
		new Mat("crimson", "Crimson", "minecraft:crimson_stem", 0, 0x8A2A3A, "Fungal Fury", STRENGTH, 9, FEROCITY, 5, When.NETHER, Aura.FIRE_WARD, Strike.BURN, Aura.HASTE),
		new Mat("warped", "Warped", "minecraft:warped_stem", 0, 0x2A8A7A, "Warp Current", INTELLIGENCE, 16, SPEED, 6, When.NETHER, Aura.MANA_FLOW, Strike.LIFT, Aura.SWIFTNESS),

		// Tier 1: Mid-early specialty materials
		new Mat("prismarine", "Prismarine", "minecraft:prismarine", 1, 0x5FA59A, "Tidewall", DEFENSE, 14, FISHING_SPEED, 8, When.WET, Aura.WATER_GRACE, Strike.SLOW, Aura.HASTE),
		new Mat("quartz", "Quartz", "minecraft:quartz_block", 1, 0xEDE6DD, "Sharp Facet", CRIT_CHANCE, 5, CRIT_DAMAGE, 10, When.BRIGHT, Aura.NONE, Strike.CRYSTAL_REND, Aura.HASTE),
		new Mat("purpur", "Purpur", "minecraft:purpur_block", 1, 0xA67BA6, "Shulker Drift", SPEED, 10, INTELLIGENCE, 16, When.ALWAYS, Aura.SLOW_FALL, Strike.LIFT, Aura.SWIFTNESS),
		new Mat("end_stone", "End Stone", "minecraft:end_stone", 1, 0xDCDD9F, "Void Footing", DEFENSE, 12, HEALTH, 16, When.END, Aura.SLOW_FALL, Strike.LIFT, Aura.HASTE),
		new Mat("magma", "Magma", "minecraft:magma_block", 1, 0x8E3A1E, "Molten Core", STRENGTH, 14, CRIT_DAMAGE, 10, When.BURNING, Aura.FIRE_WARD, Strike.HELLFIRE, Aura.HASTE),
		new Mat("glowstone", "Glowstone", "minecraft:glowstone", 1, 0xD6B25A, "Radiant Core", INTELLIGENCE, 18, ABILITY_DAMAGE, 4, When.DARK, Aura.NIGHT_EYES, Strike.GLOW, Aura.NONE),
		new Mat("sea_lantern", "Sea Lantern", "minecraft:sea_lantern", 1, 0xB8D8D0, "Beacon Light", INTELLIGENCE, 16, HEALTH_REGEN, 5, When.WET, Aura.WATER_GRACE, Strike.GLOW, Aura.NONE),
		new Mat("nether_brick", "Nether Brick", "minecraft:nether_bricks", 1, 0x452326, "Fortress Wall", DEFENSE, 14, HEALTH, 16, When.NETHER, Aura.FIRE_WARD, Strike.BURN, Aura.HASTE),
		new Mat("red_nether_brick", "Red Nether Brick", "minecraft:red_nether_bricks", 1, 0x6A1A1D, "Crimson Mortar", STRENGTH, 13, FEROCITY, 5, When.NETHER, Aura.FIRE_WARD, Strike.WEAKEN, Aura.HASTE),
		new Mat("copper", "Copper", "minecraft:copper_block", 1, 0xC06B45, "Live Conductor", SPEED, 9, DEFENSE, 10, When.WET, Aura.HASTE, Strike.SPARK, Aura.HASTE),
		new Mat("amethyst", "Amethyst", "minecraft:amethyst_block", 1, 0x9A6FCF, "Crystal Resonance", INTELLIGENCE, 22, ABILITY_DAMAGE, 5, When.ABOVE_HALF, Aura.MANA_FLOW, Strike.CRYSTAL_REND, Aura.HASTE),
		new Mat("lapis", "Lapis", "minecraft:lapis_block", 1, 0x2F4FA8, "Arcane Scholar", INTELLIGENCE, 18, MAGIC_FIND, 4, When.ALWAYS, Aura.MANA_FLOW, Strike.WEAKEN, Aura.NONE),
		new Mat("redstone", "Redstone", "minecraft:redstone_block", 1, 0xA51C10, "Overclocked", SPEED, 10, MINING_SPEED, 14, When.SPRINTING, Aura.SWIFTNESS, Strike.SPARK, Aura.HASTE),
		new Mat("coal", "Coal", "minecraft:coal_block", 1, 0x303030, "Banked Fire", STRENGTH, 11, MINING_FORTUNE, 8, When.BELOW_SIXTY, Aura.FIRE_WARD, Strike.BURN, Aura.HASTE),
		new Mat("packed_ice", "Packed Ice", "minecraft:packed_ice", 1, 0x8DB4F0, "Glacier Glide", SPEED, 10, CRIT_DAMAGE, 8, When.ALWAYS, Aura.SWIFTNESS, Strike.FREEZE, Aura.SWIFTNESS),
		new Mat("slime", "Slime", "minecraft:slime_block", 1, 0x7EBF5E, "Elastic Coat", HEALTH, 24, SPEED, 6, When.ALWAYS, Aura.JUMP, Strike.SHOVE, Aura.JUMP),
		new Mat("honeycomb", "Honeycomb", "minecraft:honeycomb_block", 1, 0xE19A2A, "Royal Comb", HEALTH_REGEN, 6, HEALTH, 16, When.HURT, Aura.REGEN, Strike.SLOW, Aura.NONE),
		new Mat("resin", "Resin", "minecraft:resin_block", 1, 0xD8702A, "Amber Seal", HEALTH_REGEN, 6, DEFENSE, 10, When.HURT, Aura.REGEN, Strike.SLOW, Aura.NONE),
		new Mat("sculk", "Sculk", "minecraft:sculk", 1, 0x0F2A33, "Listening Dark", CRIT_DAMAGE, 15, CRIT_CHANCE, 4, When.DARK, Aura.NIGHT_EYES, Strike.BLIND, Aura.HASTE),

		// Tier 2 & 3: Heavy/rare specialty materials
		new Mat("crying_obsidian", "Crying Obsidian", "minecraft:crying_obsidian", 2, 0x3A1260, "Weeping Ward", HEALTH_REGEN, 9, DEFENSE, 14, When.HURT, Aura.REGEN, Strike.DRAIN, Aura.HASTE),
		new Mat("obsidian", "Obsidian", "minecraft:obsidian", 2, 0x1E1430, "Unbroken Wall", DEFENSE, 18, HEALTH, 18, When.ALWAYS, Aura.BRACE, Strike.STAGGER, Aura.HASTE),
		new Mat("gilded_blackstone", "Gilded Blackstone", "minecraft:gilded_blackstone", 2, 0x5B4B22, "Hoard Keeper", MAGIC_FIND, 6, STRENGTH, 12, When.ALWAYS, Aura.FIRE_WARD, Strike.GILDED, Aura.HASTE),
		new Mat("emerald", "Emerald", "minecraft:emerald_block", 2, 0x2FBF5A, "Merchant Fortune", MAGIC_FIND, 6, SPEED, 8, When.ALWAYS, Aura.REGEN, Strike.GILDED, Aura.HASTE),
		new Mat("blue_ice", "Blue Ice", "minecraft:blue_ice", 2, 0x74A8F0, "Permafrost", SPEED, 12, CRIT_DAMAGE, 12, When.ALWAYS, Aura.SWIFTNESS, Strike.FREEZE, Aura.SWIFTNESS),
		new Mat("shroomlight", "Shroomlight", "minecraft:shroomlight", 2, 0xF0A050, "Warm Hearth", HEALTH_REGEN, 8, INTELLIGENCE, 20, When.ALWAYS, Aura.REGEN, Strike.BURN, Aura.NONE),
		new Mat("honey", "Honey", "minecraft:honey_block", 2, 0xE8A030, "Amber Cushion", HEALTH, 30, HEALTH_REGEN, 6, When.ALWAYS, Aura.REGEN, Strike.SLOW, Aura.NONE),
		new Mat("dark_prismarine", "Dark Prismarine", "minecraft:dark_prismarine", 2, 0x335B4F, "Deepwater Hunt", STRENGTH, 16, DEFENSE, 14, When.WET, Aura.WATER_GRACE, Strike.POISON, Aura.HASTE),
		new Mat("echo", "Echo", "minecraft:echo_shard", 3, 0x0D4A5A, "Resonant Echo", CRIT_CHANCE, 7, CRIT_DAMAGE, 18, When.DARK, Aura.NIGHT_EYES, Strike.BLIND, Aura.HASTE),
		new Mat("ancient_debris", "Ancient Debris", "minecraft:ancient_debris", 3, 0x6A4A3C, "Old Forge", STRENGTH, 20, DEFENSE, 18, When.ALWAYS, Aura.FIRE_WARD, Strike.HELLFIRE, Aura.HASTE),
		new Mat("dragon", "Dragon", "minecraft:dragon_breath", 3, 0x9A3AB0, "Last Breath", CRIT_DAMAGE, 22, ABILITY_DAMAGE, 8, When.ALWAYS, Aura.MANA_FLOW, Strike.WITHER, Aura.HASTE));

	/**
	 * A sword's Damage by material. What the block is decides how well it holds an edge, not how deep in the copies it turns up:
	 * slime and hay make poor blades and obsidian a fine one. For scale, a vanilla iron sword is 25, diamond 30 and netherite 35.
	 */
	private static final Map<String, Integer> EDGE = Map.ofEntries(
		Map.entry("andesite", 18), Map.entry("diorite", 17), Map.entry("granite", 19), Map.entry("tuff", 16), Map.entry("calcite", 14),
		Map.entry("terracotta", 15), Map.entry("mud", 10), Map.entry("basalt", 20), Map.entry("blackstone", 21), Map.entry("deepslate", 22),
		Map.entry("bone", 16), Map.entry("hay", 8), Map.entry("kelp", 9), Map.entry("cactus", 13), Map.entry("pumpkin", 9), Map.entry("snow", 7),
		Map.entry("cherry", 12), Map.entry("bamboo", 13), Map.entry("mangrove", 13), Map.entry("pale_oak", 14), Map.entry("crimson", 15),
		Map.entry("warped", 14),
		Map.entry("prismarine", 23), Map.entry("quartz", 24), Map.entry("purpur", 22), Map.entry("end_stone", 24), Map.entry("magma", 22),
		Map.entry("glowstone", 16), Map.entry("sea_lantern", 17), Map.entry("nether_brick", 23), Map.entry("red_nether_brick", 24),
		Map.entry("copper", 20), Map.entry("amethyst", 22), Map.entry("lapis", 18), Map.entry("redstone", 19), Map.entry("coal", 17),
		Map.entry("packed_ice", 18), Map.entry("slime", 11), Map.entry("honeycomb", 12), Map.entry("resin", 14), Map.entry("sculk", 21),
		Map.entry("crying_obsidian", 30), Map.entry("obsidian", 32), Map.entry("gilded_blackstone", 27), Map.entry("emerald", 28),
		Map.entry("blue_ice", 25), Map.entry("shroomlight", 18), Map.entry("honey", 13), Map.entry("dark_prismarine", 29),
		Map.entry("echo", 34), Map.entry("ancient_debris", 38), Map.entry("dragon", 42));

	private static final String[] PIECE = {"helmet", "chestplate", "leggings", "boots"};
	private static final String[] PIECE_NAME = {"Helmet", "Chestplate", "Leggings", "Boots"};
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
	/** Slots each piece fills in its vanilla shape. */
	private static final int[] SLOTS = {5, 8, 7, 4};
	/** Health and Defense of each piece at the lowest tier (slightly buffed so early patterns feel worth crafting). */
	private static final int[][] ARMOUR = {{12, 7}, {18, 11}, {15, 9}, {11, 6}};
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
				.ability(GearPerks.worn(mat.perk, id, mat.when, mat.stat, mat.amount, mat.stat2, mat.amount2, mat.aura))
				.register();
			Costs.of(Recipe.shapeless(id, 1), mat.block, PER[mat.tier] * SLOTS[i]).register();
		}
	}

	private static void weapons(Mat mat) {
		int t = mat.tier;
		int edge = EDGE.get(mat.id);
		String sword = mat.id + "_sword";
		item(mat, sword, mat.name + " Sword", ItemKind.SWORD, Look.of(Items.IRON_SWORD), withTrait(mat, DAMAGE, edge, STRENGTH, 4 + 5 * t))
			.ability(GearPerks.strike(mat.perk, mat.strike))
			.register();
		Costs.of(Recipe.shapeless(sword, 1), mat.block, PER[t] * 2, "minecraft:stick", 1).register();
		String axe = mat.id + "_axe";
		item(mat, axe, mat.name + " Axe", ItemKind.AXE, Look.of(Items.IRON_AXE), withTrait(mat, DAMAGE, Math.round(edge * 1.2F), STRENGTH, 3 + 4 * t))
			.ability(GearPerks.strike(mat.perk, mat.strike))
			.attackSpeed(0.9)
			.register();
		Costs.of(Recipe.shapeless(axe, 1), mat.block, PER[t] * 3, "minecraft:stick", 2).register();
	}

	private static void tools(Mat mat) {
		int t = mat.tier;
		// A harder material digs faster, the same way it cuts better.
		int dig = Math.round(EDGE.get(mat.id) * 1.6F);
		tool(mat, "pickaxe", "Pickaxe", ItemKind.PICKAXE, Items.IRON_PICKAXE, 3,
			MINING_FORTUNE, 10 + 6 * t, MINING_SPEED, 16 + 10 * t, MINING_SPEED, 14 + dig + 6 * t, MINING_FORTUNE, 8 + 7 * t);
		tool(mat, "shovel", "Shovel", ItemKind.SHOVEL, Items.IRON_SHOVEL, 1,
			MINING_SPEED, 22 + 12 * t, SPEED, 5 + 2 * t, MINING_SPEED, 18 + dig + 6 * t);
		tool(mat, "hoe", "Hoe", ItemKind.HOE, Items.IRON_HOE, 2,
			FARMING_FORTUNE, 12 + 7 * t, SPEED, 5 + 2 * t, FARMING_FORTUNE, 14 + 10 * t);
	}

	/** The two base stats and half of whichever of the material's own stats is not one of them, so no two materials make the same blade. */
	private static Object[] withTrait(Mat mat, Stat first, int amount, Stat second, int amount2) {
		boolean secondFits = mat.stat2 != first && mat.stat2 != second;
		boolean firstFits = mat.stat != first && mat.stat != second;
		if (!secondFits && !firstFits) {
			return new Object[] {first, amount, second, amount2 + Math.max(1, mat.amount / 2)};
		}
		Stat trait = secondFits ? mat.stat2 : mat.stat;
		int traitAmount = secondFits ? mat.amount2 : mat.amount;
		return new Object[] {first, amount, second, amount2, trait, Math.max(1, traitAmount / 2)};
	}

	private static void tool(Mat mat, String piece, String pieceName, ItemKind kind, Item base, int slots,
			Stat perkStat, int perkAmount, Stat perkStat2, int perkAmount2, Object... stats) {
		String id = mat.id + "_" + piece;
		item(mat, id, mat.name + " " + pieceName, kind, Look.of(base), stats)
			.ability(GearPerks.worn(mat.perk, id, mat.when, perkStat, perkAmount, perkStat2, perkAmount2, mat.toolAura))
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
