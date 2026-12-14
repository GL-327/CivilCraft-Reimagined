package com.civilcraft.economy.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.economy.bazaar.Products;
import com.civilcraft.economy.shop.ShopCatalog.Entry;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.TestItems;
import com.civilcraft.items.content.ItemContent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Walks the price list for loops that turn coins into more coins. {@link StoreCosts} works out the cheapest way to get
 * every item from the stores, through the hand-listed vanilla makes and the mod's real recipes, at the Night Market
 * discount. Selling anything must then pay less than that, and a Bazaar product must cost far more to make from store
 * goods than the Bazaar could ever pay for it.
 */
class ShopPricesTest {
	/**
	 * Fair value may reach twice its anchor and the anchor may be pushed up to about 1.37 times the base price (scarcity,
	 * season and a crop crisis together); the traders bid 15% under fair. So no trader bid passes about 2.33 times base.
	 */
	private static final double BAZAAR_CEILING = 2.5;

	@BeforeAll
	static void load() {
		TestItems.bootstrap();
		TestItems.reset();
		ItemContent.registerAll();
		Shop.lowestAsk = id -> 0;
	}

	/** The chain of makes behind an item's cheapest cost, for the failure message. */
	private static String path(String id, Map<String, Double> cost, int depth) {
		StoreCosts.Make via = StoreCosts.via(id);
		if (via == null || depth > 6) {
			return "";
		}
		StringBuilder out = new StringBuilder("[");
		for (Map.Entry<String, Integer> input : via.in().entrySet()) {
			out.append(input.getValue()).append(' ').append(input.getKey()).append('@').append(Math.round(cost.get(input.getKey())))
				.append(path(input.getKey(), cost, depth + 1)).append(", ");
		}
		return out.append(']').toString();
	}

	@Test
	void everyVanillaMakeNamesRealItems() {
		for (StoreCosts.Make make : StoreCosts.vanilla()) {
			assertTrue(BuiltInRegistries.ITEM.containsKey(Identifier.parse(make.out())), make.out());
			for (String input : make.in().keySet()) {
				assertTrue(BuiltInRegistries.ITEM.containsKey(Identifier.parse(input)), input);
			}
		}
	}

	@Test
	void catalogPricesHaveNoLoopsOfTheirOwn() {
		Map<String, Double> cost = StoreCosts.cheapest();
		List<String> problems = new ArrayList<>();
		for (Entry entry : ShopCatalog.all()) {
			Double each = cost.get(entry.id());
			if (entry.bought() && each != null && entry.sell() >= each - 1e-9) {
				problems.add(entry.id() + " sells for " + entry.sell() + " but can be had for " + each + " " + path(entry.id(), cost, 0));
			}
		}
		assertTrue(problems.isEmpty(), String.join("\n", problems));
	}

	@Test
	void madeItemsNeverSellForWhatTheirStoreGoodsCost() {
		Map<String, Double> cost = StoreCosts.cheapest();
		List<String> problems = new ArrayList<>();
		for (CustomItem item : CustomItems.all()) {
			Double each = cost.get(item.id());
			long paid = Shop.sellPrice(item.id());
			if (paid > 0 && each != null && paid >= each - 1e-9) {
				problems.add(item.id() + " sells for " + paid + " but can be made from store goods for " + each + " " + path(item.id(), cost, 0));
			}
		}
		assertTrue(problems.isEmpty(), String.join("\n", problems));
	}

	@Test
	void theStoresPayHalfAtMostForWhatTheirGoodsMake() {
		// Plain blocks are no longer sold, so what is made from store goods is a short list. Any item on it that lists a
		// price above its cost is held to half the cost.
		for (CustomItem item : CustomItems.all()) {
			Double cost = StoreCosts.cost(item.id());
			if (cost != null && item.sellPrice() >= cost) {
				assertEquals((long) Math.floor(cost / 2), Shop.sellPrice(item.id()), item.id());
			}
		}
	}

	@Test
	void bazaarProductsCostFarMoreToMakeThanTheBazaarPays() {
		Map<String, Double> cost = StoreCosts.cheapest();
		List<String> problems = new ArrayList<>();
		for (Products.Product product : Products.all()) {
			Double each = cost.get(product.id());
			if (each != null && product.base() * BAZAAR_CEILING >= each) {
				problems.add(product.id() + " can be made from store goods for " + each + ", too close to its Bazaar base " + product.base()
					+ " " + path(product.id(), cost, 0));
			}
		}
		assertTrue(problems.isEmpty(), String.join("\n", problems));
	}

	@Test
	void theStoresNeverPayWhatTheyCharge() {
		for (Entry entry : ShopCatalog.all()) {
			if (entry.sold() && entry.bought()) {
				assertTrue(entry.sell() * entry.per() < Shop.buyCost(entry.buy(), 1, StoreCosts.BEST_PERMILLE), entry.id());
			}
		}
	}

	@Test
	void theBuyListStaysShort() {
		long sold = ShopCatalog.all().stream().filter(Entry::sold).count();
		long bought = ShopCatalog.all().stream().filter(Entry::bought).count();
		assertTrue(sold <= 80, "the stores sell " + sold + " goods; keep it to the basics");
		assertTrue(bought > sold, "the stores should buy more kinds of goods than they sell");
	}
}
