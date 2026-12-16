package com.civilcraft.world.loot;

import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Holder;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;

/**
 * The chests of the old world hold the odd early piece of the copied world's kit. The system filed what its first visitors left
 * behind in every kind of structure it copied, so a ruin has scraps of it. Only tier 1 gear, hand made sets and the plain drops
 * of early mobs are used, and the odds rise with how dangerous the place is, so nothing here skips a step of the climb.
 */
public final class StructureLoot {
	/** What one kind of chest may add: the share of its chests that get a piece, and the pieces with their weights. */
	record Rule(String match, int percent, String... lines) {
		List<Line> parsed() {
			List<Line> out = new ArrayList<>();
			for (String line : lines) {
				String[] parts = line.split(":");
				out.add(new Line(parts[0], parts.length > 1 ? Integer.parseInt(parts[1]) : 3));
			}
			return out;
		}
	}

	record Line(String item, int weight) {
	}

	/** First match wins. A match ending in a slash covers every table under it. */
	static final List<Rule> RULES = List.of(
		new Rule("chests/village/village_weaponsmith", 10, "bone_club", "flint_knife", "reed_spear", "greenwood_bow", "feral_blade:1"),
		new Rule("chests/village/village_toolsmith", 10, "flint_pick", "flint_hatchet", "bark_scoop", "fieldstone_hammer", "tempered_pickaxe:1"),
		new Rule("chests/village/village_armorer", 10, "bonework_boots", "barkhide_helmet", "reedweave_chestplate", "leafwrap_helmet", "rawhide_boots:1"),
		new Rule("chests/village/village_fisher", 10, "reed_pole", "reedweave_boots", "frost_shard", "riverglass_rod:1"),
		new Rule("chests/village/village_plains_house", 8, "jawbone_hoe", "feral_essence", "tainted_marrow", "furrow_hoe:1"),
		new Rule("chests/village/village_", 8, "feral_essence", "tainted_marrow", "chitin_plate", "knotted_staff:2"),
		new Rule("chests/abandoned_mineshaft", 12, "flint_pick", "bark_scoop", "ember_cinder:2", "tainted_marrow:2", "tempered_pickaxe:1"),
		new Rule("chests/simple_dungeon", 15, "bone_club", "flint_knife", "reed_spear", "feral_essence", "tainted_marrow", "spectral_dust:2", "bonework_chestplate:2"),
		new Rule("chests/desert_pyramid", 15, "kilnware_helmet:2", "kilnware_boots:2", "ember_cinder", "blast_core:2", "flint_hatchet"),
		new Rule("chests/jungle_temple", 15, "pollen_pouch:2", "apex_tooth_charm:1", "reedweave_helmet:2", "splitting_axe:1", "chitin_fang_dagger:1", "spectral_dust"),
		new Rule("chests/shipwreck_", 10, "reed_pole", "reedweave_boots", "frost_shard", "feral_essence", "riverglass_rod:1"),
		new Rule("chests/buried_treasure", 12, "frost_shard", "tainted_marrow", "chitin_plate", "riverglass_rod:1"),
		new Rule("chests/underwater_ruin_", 10, "reed_pole", "reedweave_helmet", "frost_shard", "chitin_plate"),
		new Rule("chests/pillager_outpost", 15, "greenwood_bow", "raider_steel:2", "rawhide_chestplate:2", "wildstalker_crossbow:1", "ironbark_mace:1"),
		new Rule("chests/igloo_chest", 10, "frost_shard:4", "barkhide_chestplate", "knotted_staff", "flint_knife"),
		new Rule("chests/ruined_portal", 12, "ember_cinder", "blast_core", "kilnware_chestplate:2", "fieldstone_helmet:2", "flint_knife"),
		new Rule("chests/stronghold_", 20, "spectral_dust", "raider_steel", "ironbark_helmet:2", "ironbark_leggings:2", "feral_blade:1", "marrow_spear:1", "ironbark_mace:1"),
		new Rule("chests/woodland_mansion", 25, "raider_steel:2", "ironbark_chestplate:2", "wildstalker_chestplate:2", "gourd_pike:1", "ashwood_bow:1", "apex_tooth_charm:1", "spectral_dust"),
		new Rule("chests/ancient_city", 25, "spectral_dust:2", "ironbark_boots:2", "wildstalker_leggings:2", "apex_tooth_charm:1", "stride_boots:1", "frost_shard"));

	private StructureLoot() {
	}

	public static void init() {
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			if (!source.isBuiltin() || !key.identifier().getNamespace().equals("minecraft")) {
				return;
			}
			Rule rule = ruleFor(key.identifier().getPath());
			if (rule != null) {
				LootPool.Builder pool = pool(rule);
				if (pool != null) {
					table.withPool(pool);
				}
			}
		});
	}

	static Rule ruleFor(String path) {
		for (Rule rule : RULES) {
			if (rule.match.endsWith("_") || rule.match.endsWith("/") ? path.startsWith(rule.match) : path.equals(rule.match)) {
				return rule;
			}
		}
		return null;
	}

	/** Weight given to coming up empty so the rule's share of chests, and no more, gets a piece. */
	static int emptyWeight(int total, int percent) {
		return Math.max(1, Math.round(total * (100 - percent) / (float) percent));
	}

	private static LootPool.Builder pool(Rule rule) {
		List<Line> lines = rule.parsed().stream().filter(line -> CustomItems.find(line.item) != null).toList();
		if (lines.isEmpty()) {
			return null;
		}
		int total = lines.stream().mapToInt(Line::weight).sum();
		Holder<ContextIntProvider> one = Holder.direct(new ConstantValue(1));
		LootPool.Builder pool = LootPool.lootPool().setRolls(one).add(EmptyLootItem.emptyItem().setWeight(emptyWeight(total, rule.percent)));
		for (Line line : lines) {
			CustomItem item = CustomItems.find(line.item);
			pool.add(LootItem.lootTableItem(item.item()).setWeight(line.weight));
		}
		return pool;
	}
}
