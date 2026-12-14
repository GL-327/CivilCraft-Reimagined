package com.civilcraft.economy.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.economy.shop.ShopCatalog.Entry;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.TestItems;
import com.civilcraft.items.content.ItemContent;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The derived sell prices and the no-blocks rule. Walks every item the game has and every recipe the stores know and
 * proves that no craft, buy or sell loop pays: a derived price is under the store price and under the parts it is made from.
 */
class DerivedPricesTest {
	@BeforeAll
	static void load() {
		TestItems.bootstrap();
		TestItems.reset();
		ItemContent.registerAll();
		Shop.lowestAsk = id -> 0;
	}

	private static Set<String> everyId() {
		Set<String> ids = new LinkedHashSet<>();
		for (Item item : BuiltInRegistries.ITEM) {
			ids.add(BuiltInRegistries.ITEM.getKey(item).toString());
		}
		for (CustomItem item : CustomItems.all()) {
			ids.add(item.id());
		}
		ids.remove("minecraft:air");
		return ids;
	}

	private static boolean derived(String id) {
		Entry entry = ShopCatalog.find(id);
		CustomItem custom = CustomItems.find(id);
		return (entry == null || entry.sell() <= 0) && (custom == null || custom.sellPrice() <= 0);
	}

	@Test
	void mostItemsGetAPriceAndTheRestAreNeverGoods() {
		int priced = 0;
		List<String> refused = new ArrayList<>();
		for (String id : everyId()) {
			if (DerivedPrices.refused(id)) {
				// What was priced by hand keeps its price. Only a made-up one is refused.
				assertTrue(!derived(id) || Shop.sellPrice(id) == 0, id);
				refused.add(id);
			} else if (Shop.sellPrice(id) > 0) {
				priced++;
			}
		}
		assertTrue(priced > 1_000, "only " + priced + " items have a price");
		assertTrue(refused.contains("minecraft:command_block") && refused.contains("minecraft:skeleton_spawn_egg"));
	}

	@Test
	void aDerivedPriceIsAlwaysUnderTheStorePrice() {
		List<String> problems = new ArrayList<>();
		for (Entry entry : ShopCatalog.all()) {
			if (entry.sold() && derived(entry.id()) && Shop.sellPrice(entry.id()) * entry.per() >= Shop.buyCost(entry.buy(), 1, StoreCosts.BEST_PERMILLE)) {
				problems.add(entry.id() + " buys for " + entry.buy() + " but pays " + Shop.sellPrice(entry.id()));
			}
		}
		assertTrue(problems.isEmpty(), String.join("\n", problems));
	}

	@Test
	void noCraftThenSellLoopPaysForADerivedItem() {
		List<String> problems = new ArrayList<>();
		int checked = 0;
		for (String id : everyId()) {
			long price = Shop.sellPrice(id);
			if (!derived(id) || price <= 0) {
				continue;
			}
			for (StoreCosts.Make make : StoreCosts.makes(id)) {
				long parts = 0;
				for (Map.Entry<String, Integer> input : make.in().entrySet()) {
					parts += Shop.sellPrice(input.getKey()) * input.getValue();
				}
				checked++;
				if (price * make.outCount() >= parts) {
					problems.add(id + " x" + make.outCount() + " pays " + price * make.outCount() + " but " + make.in() + " pays " + parts);
				}
			}
		}
		assertTrue(checked > 20, "only " + checked + " recipes were walked");
		assertTrue(problems.isEmpty(), String.join("\n", problems));
	}

	@Test
	void noStoreMadeItemIsPaidMoreThanItCostsToBuyTheParts() {
		// What the stores pay for anything made of store goods stays under the cost of those goods.
		Map<String, Double> cost = StoreCosts.cheapest();
		List<String> problems = new ArrayList<>();
		for (String id : everyId()) {
			Double each = cost.get(id);
			if (each != null && derived(id) && Shop.sellPrice(id) >= each) {
				problems.add(id + " pays " + Shop.sellPrice(id) + " and costs " + each);
			}
		}
		assertTrue(problems.isEmpty(), String.join("\n", problems));
	}

	@Test
	void anItemWithNoBasisFallsToASmallFloorByRarity() {
		long common = DerivedPrices.floor("minecraft:flower_pot");
		long epic = DerivedPrices.floor("minecraft:enchanted_golden_apple");
		assertTrue(common >= 1 && epic > common && epic < 100, common + " " + epic);
	}

	@Test
	void plainBlocksAreNeverSoldAndIronToolsAreGone() {
		for (Entry entry : ShopCatalog.all()) {
			if (ShopCatalog.isBlock(entry.id())) {
				assertFalse(entry.sold(), entry.id() + " is a block but is for sale");
			}
			assertFalse(entry.id().startsWith("minecraft:iron_") && entry.id().matches(".*_(pickaxe|axe|shovel|hoe)"), entry.id());
		}
		for (String block : new String[] {"cobblestone", "stone", "dirt", "sand", "gravel", "glass", "oak_log", "white_wool", "terracotta"}) {
			Entry entry = ShopCatalog.find("minecraft:" + block);
			assertTrue(entry != null && !entry.sold() && entry.bought(), block);
		}
	}

	@Test
	void enchantedMaterialsAreOnTheShelfAtMoreThanTenTimesWhatTheyPay() {
		List<Entry> enchanted = ItemDiscovery.enchantedEntries();
		assertTrue(enchanted.size() >= 15, "only " + enchanted.size());
		for (Entry entry : enchanted) {
			assertTrue(ItemDiscovery.isEnchanted(entry.id()));
			assertTrue(entry.sold() && entry.buy() >= 10 * entry.sell(), entry.id());
			assertFalse(ShopCatalog.isBlock(entry.id()));
		}
		Entry iron = enchanted.stream().filter(e -> e.id().equals("enchanted_iron")).findFirst().orElseThrow();
		assertEquals(ShopCatalog.Category.MINING, iron.category());
	}
}
