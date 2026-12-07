package com.civilcraft.economy.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.economy.shop.ShopCatalog.Entry;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ShopTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void everyVanillaItemInTheCatalogExists() {
		Set<String> seen = new HashSet<>();
		for (Entry entry : ShopCatalog.all()) {
			assertTrue(seen.add(entry.id()), "duplicate " + entry.id());
			if (entry.id().startsWith("minecraft:")) {
				assertTrue(BuiltInRegistries.ITEM.containsKey(Identifier.parse(entry.id())), entry.id());
			}
		}
		assertNotNull(ShopCatalog.find("minecraft:diamond"));
	}

	@Test
	void buyingThenSellingAlwaysLosesMoney() {
		for (Entry entry : ShopCatalog.all()) {
			if (entry.buy() > 0 && entry.sell() > 0) {
				assertTrue(entry.buy() >= 4 * entry.sell(), entry.id());
				for (int permille : new int[] {1000, 900}) {
					long cost = Shop.buyCost(entry.buy(), 64, permille);
					long back = Shop.sellGross(entry.sell(), 64, 1, 0, 3_200, 50);
					assertTrue(cost > back * 3, entry.id());
				}
			}
		}
	}

	@Test
	void buyCostRoundsUp() {
		assertEquals(36, Shop.buyCost(40, 1, 900));
		assertEquals(37, Shop.buyCost(41, 1, 900));
		assertEquals(100, Shop.buyCost(100, 1, 1000));
	}

	@Test
	void sellCapHalvesThePriceOnlyPastTheLimit() {
		assertEquals(10 * 100, Shop.sellGross(10, 100, 1, 0, 3_200, 50));
		assertEquals(10 * 50 + 10 * 50 / 2, Shop.sellGross(10, 100, 1, 3_150, 3_200, 50));
		assertEquals(10 * 100 / 2, Shop.sellGross(10, 100, 1, 3_200, 3_200, 50));
		// Enchanted items stand for 160 raw: one starts below the cap so it is paid in full, the next is not.
		assertEquals(1_600 + 800, Shop.sellGross(1_600, 2, 160, 3_100, 3_200, 50));
	}
}
