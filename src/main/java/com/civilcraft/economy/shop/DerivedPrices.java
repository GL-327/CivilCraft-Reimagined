package com.civilcraft.economy.shop;

import com.civilcraft.economy.shop.ShopCatalog.Entry;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Source;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * What the stores pay for an item nobody gave a price. Every item the stores can take has one, so nothing is left
 * stuck in a pack, but the price is built so it can never be a way to make coins:
 *
 * <ul>
 * <li>It starts from a small floor by rarity: one coin for common goods, a few more for the rare ones.</li>
 * <li>It stays under what the stores charge for the same item, at the deepest Night Market discount.</li>
 * <li>For every recipe that makes the item, the pieces made must be worth less than the pieces put in at what the
 * stores pay for those. If that leaves less than a coin each, the item is simply not bought, because a whole coin
 * would pay more than its parts do.</li>
 * </ul>
 *
 * <p>The vanilla recipe book is closed to this code at startup, so only the hand-listed vanilla makes of
 * {@link StoreCosts} count for vanilla goods. Whatever a make does not cover is held to the floor, and the daily
 * limit on derived items ({@link Shop#raw}) keeps the floor from adding up.
 */
final class DerivedPrices {
	/** Floor by rarity: common, uncommon, rare, epic, legendary, mythic, sovereign. */
	private static final long[] FLOOR = {1, 2, 5, 15, 50, 150, 500};
	/** Items that are not goods: creative-only blocks, spawn eggs and what the mod keeps for itself. */
	private static final Set<String> NEVER = Set.of("minecraft:command_block", "minecraft:chain_command_block", "minecraft:repeating_command_block",
		"minecraft:command_block_minecart", "minecraft:barrier", "minecraft:light", "minecraft:structure_block", "minecraft:structure_void",
		"minecraft:jigsaw", "minecraft:test_block", "minecraft:test_instance_block", "minecraft:debug_stick", "minecraft:knowledge_book",
		"minecraft:spawner", "minecraft:trial_spawner", "minecraft:vault", "minecraft:bedrock", "minecraft:end_portal_frame",
		"minecraft:reinforced_deepslate", "minecraft:petrified_oak_slab", "minecraft:chorus_plant", "minecraft:budding_amethyst",
		"minecraft:farmland", "minecraft:dirt_path", "minecraft:frogspawn", "minecraft:infested_stone", "minecraft:player_head",
		"minecraft:written_book", "minecraft:filled_map", "minecraft:air");

	private static Map<String, Long> memo = new HashMap<>();
	private static int memoRecipes = -1;
	private static int memoItems = -1;

	private DerivedPrices() {
	}

	/** True for ids never bought at a made-up price. Menu, bound, quest and admin items carry data of their own and are turned away by the stack check. */
	static boolean refused(String id) {
		if (NEVER.contains(id) || id.endsWith("_spawn_egg") || id.endsWith("_command_block")) {
			return true;
		}
		CustomItem custom = CustomItems.find(id);
		if (custom == null) {
			return false;
		}
		// Placed machines and companions hold state of their own, and auction lots are tickets rather than goods.
		return custom.kind() == ItemKind.STATION || custom.kind() == ItemKind.PET || custom.source() == Source.AUCTION;
	}

	/** The derived price of one item, or 0 when it is refused or its recipes leave no whole coin. */
	static synchronized long price(String id) {
		reload();
		Long known = memo.get(id);
		if (known != null) {
			return known;
		}
		long price = work(id, new HashSet<>());
		memo.put(id, price);
		return price;
	}

	private static void reload() {
		int recipes = com.civilcraft.items.Recipes.all().size();
		int items = CustomItems.all().size();
		if (recipes != memoRecipes || items != memoItems) {
			memo = new HashMap<>();
			memoRecipes = recipes;
			memoItems = items;
		}
	}

	private static long work(String id, Set<String> walking) {
		if (refused(id) || !CustomItems.exists(id)) {
			return 0;
		}
		walking.add(id);
		long price = floor(id);
		Entry entry = ShopCatalog.find(id);
		if (entry != null && entry.sold()) {
			// Strictly under the cheapest the stores ever charge for it.
			price = Math.min(price, Math.floorDiv(Shop.buyCost(entry.buy(), 1, StoreCosts.BEST_PERMILLE) - 1, (long) entry.per()));
		}
		for (StoreCosts.Make make : StoreCosts.makes(id)) {
			long parts = 0;
			for (Map.Entry<String, Integer> input : make.in().entrySet()) {
				parts += Math.multiplyExact(value(input.getKey(), walking), (long) input.getValue());
			}
			price = Math.min(price, Math.floorDiv(parts - 1, (long) Math.max(1, make.outCount())));
		}
		walking.remove(id);
		return Math.max(0, price);
	}

	/** What the stores pay for an ingredient, without the Bazaar's live asks so that the answer holds still. */
	private static long value(String id, Set<String> walking) {
		Entry entry = ShopCatalog.find(id);
		if (entry != null && entry.sell() > 0) {
			return entry.sell();
		}
		CustomItem custom = CustomItems.find(id);
		if (custom != null && custom.sellPrice() > 0) {
			return Math.min(custom.sellPrice(), StoreCosts.ceiling(id));
		}
		if (walking.contains(id)) {
			return 0;
		}
		Long known = memo.get(id);
		if (known != null) {
			return known;
		}
		long price = work(id, walking);
		if (walking.isEmpty()) {
			memo.put(id, price);
		}
		return price;
	}

	/** The small floor for an item with no better basis. */
	static long floor(String id) {
		CustomItem custom = CustomItems.find(id);
		if (custom != null) {
			return FLOOR[Math.min(custom.rarity().ordinal(), FLOOR.length - 1)];
		}
		Item item = id.indexOf(':') < 0 ? null : BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).orElse(null);
		if (item == null) {
			return 1;
		}
		return FLOOR[Math.min(new ItemStack(item).getRarity().ordinal(), FLOOR.length - 1)];
	}
}
