package com.civilcraft.items.content;

import static com.civilcraft.stats.Stat.CRIT_CHANCE;
import static com.civilcraft.stats.Stat.CRIT_DAMAGE;
import static com.civilcraft.stats.Stat.DAMAGE;
import static com.civilcraft.stats.Stat.DEFENSE;
import static com.civilcraft.stats.Stat.FARMING_FORTUNE;
import static com.civilcraft.stats.Stat.FISHING_SPEED;
import static com.civilcraft.stats.Stat.FORAGING_FORTUNE;
import static com.civilcraft.stats.Stat.HEALTH;
import static com.civilcraft.stats.Stat.HEALTH_REGEN;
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
import com.civilcraft.items.ability.gather.Buffs;
import com.civilcraft.items.ability.slayer.Gear;
import com.civilcraft.stats.StatMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a survivor makes before there is iron: a suit of leaves, tools of bone, flint and reed, and one instrument that was lying
 * about. Everything here is tier 0, below the standard kit, and crafted on the grid from what the first copy grows. The matter
 * of the copy is not quite what it was outside, which is why any of it holds up.
 *
 * <p>This is also the pattern for a batch of content: one class, one {@code register()}, a model for every item from
 * {@code tools/models_makeshift.py} and worn textures for the set from {@code tools/armor_makeshift.py}. See {@code tools/README.md}.
 */
final class MakeshiftGear {
	static final String LEAFWRAP = "leafwrap";

	private static final int LEAF_GREEN = 0x4C9A34;
	private static final ItemKind[] KIND = {ItemKind.HELMET, ItemKind.CHESTPLATE, ItemKind.LEGGINGS, ItemKind.BOOTS};
	private static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};

	private MakeshiftGear() {
	}

	static void register() {
		Buffs.init();
		leafwrap();
		weapons();
		tools();
		gauge();
		ItemTags.file("Improvised kit | Made on site", LEAFWRAP, "bone_club", "flint_knife", "reed_spear", "greenwood_bow", "fieldstone_hammer",
			"knotted_staff", "flint_pick", "jawbone_hoe", "flint_hatchet", "reed_pole", "bark_scoop");
	}

	private static void leafwrap() {
		String[] ids = {"leafwrap_helmet", "leafwrap_chestplate", "leafwrap_leggings", "leafwrap_boots"};
		String[] names = {"Leafwrap Hood", "Leafwrap Tunic", "Leafwrap Kilt", "Leafwrap Sandals"};
		int[][] stats = {{14, 9}, {20, 14}, {17, 11}, {13, 8}};
		int[] leaves = {24, 40, 32, 16};
		for (int i = 0; i < ids.length; i++) {
			CustomItem.of(ids[i], names[i], KIND[i], Rarity.COMMON)
				// The leather and its dye are what a client without the pack sees. With it, the set wears its own textures and shows its own model.
				.look(Look.of(LEATHER[i]).armor(ArmorLook.LEATHER, LEAF_GREEN).worn(LEAFWRAP).model(ids[i]))
				.stats(HEALTH, stats[i][0], DEFENSE, stats[i][1])
				.set(LEAFWRAP)
				.lore("&7Picked a month ago. None of it has wilted.")
				.tier(0).source(Source.CRAFTED).sell(60).register();
			Recipe.shapeless(ids[i], 1).with("minecraft:oak_leaves", leaves[i]).register();
		}
		ArmorSet.of(LEAFWRAP, "Leafwrap")
			.bonus(Gear.FULL_SET, "Green Cover: +6 Health Regen & +10 Speed while you stand on grass, moss or leaves.")
			.passive(Gear.FULL_SET, MakeshiftGear::greenCover)
			.register();
	}

	/** Runs once a second while the whole set is worn. */
	private static void greenCover(ServerPlayer player) {
		BlockState under = player.getBlockStateOn();
		boolean green = under.is(BlockTags.LEAVES) || under.is(Blocks.GRASS_BLOCK) || under.is(Blocks.MOSS_BLOCK);
		Buffs.set(player, "green_cover", green, StatMap.of(HEALTH_REGEN, 6, SPEED, 10), LEAFWRAP);
	}

	private static void weapons() {
		gear("bone_club", "Bone Club", ItemKind.AXE, Items.WOODEN_AXE, "&7A long bone with a flint driven through the end.", 120,
			new Object[] {DAMAGE, 52, STRENGTH, 13}, GearPerks.strike("Heavy Bonk", GearPerks.Strike.STAGGER),
			"minecraft:bone", 16, "minecraft:flint", 2, "minecraft:string", 2);
		gear("flint_knife", "Flint Knife", ItemKind.DAGGER, Items.STONE_SWORD, "&7Knapped on a doorstep. The edge came out right the first time.", 100,
			new Object[] {DAMAGE, 36, CRIT_CHANCE, 7, CRIT_DAMAGE, 14}, GearPerks.strike("Keen Nick", GearPerks.Strike.CRYSTAL_REND),
			"minecraft:flint", 4, "minecraft:stick", 1, "minecraft:string", 2);
		gear("reed_spear", "Reed Spear", ItemKind.SPEAR, Items.WOODEN_SPEAR, "&7A reed with a bone point. It is straighter than a reed should be.", 100,
			new Object[] {DAMAGE, 44, STRENGTH, 11}, GearPerks.strike("Quick Thrust", GearPerks.Strike.SPLINTER),
			"minecraft:sugar_cane", 8, "minecraft:bone", 4, "minecraft:string", 2);
		gear("greenwood_bow", "Greenwood Bow", ItemKind.BOW, Items.BOW, "&7Cut green and strung the same day. It has not dried out since.", 100,
			new Object[] {DAMAGE, 40, CRIT_DAMAGE, 12}, GearPerks.strike("Sap Shot", GearPerks.Strike.SLOW),
			"minecraft:stick", 8, "minecraft:string", 6);
		gear("fieldstone_hammer", "Fieldstone Hammer", ItemKind.AXE, Items.STONE_AXE, "&7A rock tied to a branch. It works.", 120,
			new Object[] {DAMAGE, 62, STRENGTH, 18}, GearPerks.strike("Stone Slam", GearPerks.Strike.SHOVE),
			"minecraft:cobblestone", 32, "minecraft:oak_log", 4, "minecraft:string", 4).attackSpeed(0.8);
		gear("knotted_staff", "Knotted Staff", ItemKind.STAFF, Items.STICK, "&7The knots were in the branch before anyone tied one.", 100,
			new Object[] {DAMAGE, 20, INTELLIGENCE, 45}, GearPerks.strike("Arcane Tap", GearPerks.Strike.LIFT),
			"minecraft:stick", 8, "minecraft:bone", 2, "minecraft:feather", 2);
	}

	private static void tools() {
		gear("flint_pick", "Flint Pick", ItemKind.PICKAXE, Items.STONE_PICKAXE, "&7Two flints and a forked branch.", 100,
			new Object[] {MINING_SPEED, 25, MINING_FORTUNE, 8},
			GearPerks.worn("Sharp Flake", "flint_pick", GearPerks.When.BELOW_SIXTY, MINING_SPEED, 16, MINING_FORTUNE, 8, GearPerks.Aura.HASTE),
			"minecraft:flint", 6, "minecraft:stick", 2, "minecraft:string", 2);
		gear("jawbone_hoe", "Jawbone Hoe", ItemKind.HOE, Items.STONE_HOE, "&7The teeth are still in it. They do the work.", 100,
			new Object[] {FARMING_FORTUNE, 12},
			GearPerks.worn("Deep Furrow", "jawbone_hoe", GearPerks.When.OUTDOORS, FARMING_FORTUNE, 12, SPEED, 6, GearPerks.Aura.SWIFTNESS),
			"minecraft:bone", 8, "minecraft:stick", 2, "minecraft:string", 2);
		gear("flint_hatchet", "Flint Hatchet", ItemKind.TOOL_AXE, Items.STONE_AXE, "&7It has held its edge for a month. Flint should not.", 100,
			new Object[] {FORAGING_FORTUNE, 10, MINING_SPEED, 15},
			GearPerks.worn("Clean Split", "flint_hatchet", GearPerks.When.OUTDOORS, FORAGING_FORTUNE, 12, MINING_SPEED, 12, GearPerks.Aura.HASTE),
			"minecraft:flint", 4, "minecraft:stick", 2, "minecraft:string", 2);
		gear("reed_pole", "Reed Pole", ItemKind.FISHING_ROD, Items.FISHING_ROD, "&7A reed, a line and a bone hook. The fish cannot tell.", 100,
			new Object[] {FISHING_SPEED, 8, SEA_CREATURE_CHANCE, 1},
			GearPerks.worn("Light Cast", "reed_pole", GearPerks.When.OUTDOORS, FISHING_SPEED, 10, null, 0, GearPerks.Aura.NONE),
			"minecraft:sugar_cane", 6, "minecraft:string", 4, "minecraft:bone", 1);
		gear("bark_scoop", "Bark Scoop", ItemKind.SHOVEL, Items.WOODEN_SHOVEL, "&7A curl of bark on a stick. It digs.", 80,
			new Object[] {MINING_SPEED, 25},
			GearPerks.worn("Quick Scoop", "bark_scoop", GearPerks.When.ALWAYS, MINING_SPEED, 18, SPEED, 6, GearPerks.Aura.SWIFTNESS),
			"minecraft:oak_log", 4, "minecraft:stick", 2);
	}

	/** One plain item: its model is named after its id, the base is the vanilla item a client without the pack sees, the cost is id and total pairs. */
	private static CustomItem gear(String id, String name, ItemKind kind, Item base, String lore, long sell,
			Object[] stats, com.civilcraft.items.Ability ability, Object... cost) {
		CustomItem item = CustomItem.of(id, name, kind, Rarity.COMMON)
			.look(Look.of(base).model(id))
			.stats(stats)
			.ability(ability)
			.lore(lore)
			.tier(0).source(Source.CRAFTED).sell(sell).register();
		Costs.of(Recipe.shapeless(id, 1), cost).register();
		return item;
	}

	/** A relic is any item of that kind: the bag counts its stats, and the records file it without being told. */
	private static void gauge() {
		CustomItem.of("fidelity_gauge", "Fidelity Gauge", ItemKind.RELIC, Rarity.RARE)
			.look(Look.of(Items.COMPASS).model("fidelity_gauge"))
			.stats(INTELLIGENCE, 8, SPEED, 3)
			.lore("&7The needle sits a little under a hundred. It drops as you walk out.")
			.source(Source.CRAFTED).sell(4_000).register();
		Costs.of(Recipe.shapeless("fidelity_gauge", 1), "enchanted_redstone", 8, "enchanted_iron", 4, "rift_shard", 32)
			.gate("collection", "rift_shard:2").register();
	}
}
