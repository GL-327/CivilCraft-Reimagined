package com.civilcraft.economy.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.economy.shop.ShopCatalog.Entry;
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.ItemData;
import com.civilcraft.items.ItemKind;
import com.civilcraft.items.Look;
import com.civilcraft.items.Rarity;
import com.civilcraft.items.TestItems;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ShopTest {
	@BeforeAll
	static void bootstrap() {
		TestItems.bootstrap();
	}

	@BeforeEach
	void clean() {
		// Other tests bind custom items to vanilla stand-ins; start from plain vanilla.
		TestItems.reset();
		RecentSales.clear();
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

	@Test
	void packedBlocksPayTheirPartsAndShareTheirLimit() {
		Entry block = ShopCatalog.find("minecraft:iron_block");
		assertNotNull(block);
		assertEquals(9 * ShopCatalog.find("minecraft:iron_ingot").sell(), block.sell());
		assertEquals(new Shop.Raw("minecraft:iron_ingot", 9), Shop.raw("minecraft:iron_block"));
		Map<String, Integer> counts = new LinkedHashMap<>();
		counts.put("minecraft:iron_ingot", 100);
		counts.put("minecraft:iron_block", 10);
		List<Selling.Line> lines = Selling.lines(counts, raw -> 3_150, 3_200, 50);
		// 50 ingots fit under the limit and 50 go at half; the blocks start past it.
		assertEquals(50 * 10 + 50 * 10 / 2, lines.get(0).gross());
		assertEquals(10 * 90 / 2, lines.get(1).gross());
		assertEquals(90, lines.get(1).units());
	}

	@Test
	void onlyPlainStacksAreBought() {
		assertNull(Selling.refusal(new ItemStack(Items.WHEAT, 10)));
		assertEquals("minecraft:wheat", Selling.sellableId(new ItemStack(Items.WHEAT, 10)));

		ItemStack renamed = new ItemStack(Items.WHEAT, 10);
		renamed.set(DataComponents.CUSTOM_NAME, Component.literal("Gold"));
		assertNotNull(Selling.refusal(renamed));

		ItemStack tagged = new ItemStack(Items.PAPER);
		CompoundTag tag = new CompoundTag();
		tag.putLong("coins", 1_000_000);
		tagged.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		assertNotNull(Selling.refusal(tagged));

		// Base-game items have durability removed, so setDamageValue is a no-op and items stay undamaged.
		ItemStack worn = new ItemStack(Items.IRON_PICKAXE);
		worn.setDamageValue(5);
		assertEquals(0, worn.getDamageValue());
		// The stores now take it at a derived price, but never a worn one.
		assertNull(Selling.refusal(worn));

		ItemStack full = new ItemStack(Items.SHULKER_BOX);
		full.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 64))));
		assertTrue(Selling.refusal(full).startsWith("Empty"));

		// Nothing is left unbought for lack of a price, except what is never goods.
		assertNull(Selling.refusal(new ItemStack(Items.DIAMOND_SWORD)));
		assertNull(Selling.refusal(new ItemStack(Items.TORCH)));
		assertEquals(Selling.NOT_BOUGHT, Selling.refusal(new ItemStack(Items.COMMAND_BLOCK)));
		assertEquals(Selling.NOT_BOUGHT, Selling.refusal(new ItemStack(Items.ZOMBIE_SPAWN_EGG)));
	}

	@Test
	void customItemsAreBoughtOnlyAsIssued() {
		CustomItem.of("test_ore", "Test Ore", ItemKind.MATERIAL, Rarity.COMMON).look(Look.of(Items.COAL)).sell(50).register();
		ItemStack fresh = CustomItems.stack("test_ore", 4);
		assertNull(Selling.refusal(fresh));
		assertEquals("test_ore", Selling.sellableId(fresh));
		ItemStack worked = CustomItems.stack("test_ore", 4);
		ItemData.setReforge(worked, "sharp");
		assertNotNull(Selling.refusal(worked));
	}

	@Test
	void aSaleTakesOnlyWhatStillMatchesAndNeverASlotTwice() {
		SimpleContainer box = new SimpleContainer(3);
		box.setItem(0, new ItemStack(Items.WHEAT, 10));
		ItemStack renamed = new ItemStack(Items.WHEAT, 5);
		renamed.set(DataComponents.CUSTOM_NAME, Component.literal("Wheat"));
		box.setItem(1, renamed);
		box.setItem(2, new ItemStack(Items.CARROT, 4));

		List<Selling.Take> plan = List.of(
			new Selling.Take(0, Items.WHEAT, 64),
			new Selling.Take(0, Items.WHEAT, 5),
			new Selling.Take(1, Items.WHEAT, 5),
			new Selling.Take(2, Items.WHEAT, 4),
			new Selling.Take(7, Items.WHEAT, 4));
		List<Selling.Take> ready = Selling.check(box, plan);
		assertEquals(List.of(new Selling.Take(0, Items.WHEAT, 10)), ready);

		Map<String, Integer> taken = Selling.takeOut(box, ready);
		assertEquals(Map.of("minecraft:wheat", 10), taken);
		assertTrue(box.getItem(0).isEmpty());
		assertEquals(5, box.getItem(1).getCount());
		assertEquals(4, box.getItem(2).getCount());
		// Selling the same plan again finds nothing left to take.
		assertTrue(Selling.check(box, plan).isEmpty());
	}

	@Test
	void aPlanStopsAtTheLimit() {
		SimpleContainer box = new SimpleContainer(3);
		box.setItem(0, new ItemStack(Items.WHEAT, 10));
		box.setItem(2, new ItemStack(Items.CARROT, 4));
		List<Selling.Take> plan = Selling.plan(box, 0, 3, null, 12);
		assertEquals(List.of(new Selling.Take(0, Items.WHEAT, 10), new Selling.Take(2, Items.CARROT, 2)), plan);
		assertEquals(List.of(new Selling.Take(2, Items.CARROT, 4)), Selling.plan(box, 0, 3, "minecraft:carrot", 64));
	}

	@Test
	void roomCountsOnlyMatchingAndEmptySlots() {
		SimpleContainer pack = new SimpleContainer(4);
		pack.setItem(0, new ItemStack(Items.WHEAT, 60));
		pack.setItem(2, new ItemStack(Items.CARROT, 10));
		ItemStack renamed = new ItemStack(Items.WHEAT, 5);
		renamed.set(DataComponents.CUSTOM_NAME, Component.literal("Wheat"));
		pack.setItem(3, renamed);
		assertEquals(4 + 64, Shop.room(pack, 4, new ItemStack(Items.WHEAT)));
	}

	@Test
	void takingBackNeverReturnsMoreThanWasPaid() {
		assertEquals(0, RecentSales.refund(100, 10, 10));
		assertEquals(30, RecentSales.refund(100, 10, 7));
		assertEquals(66, RecentSales.refund(100, 3, 1));
		assertEquals(100, RecentSales.refund(100, 3, 0));
	}

	@Test
	void recentSalesKeepTheNewestFew() {
		UUID player = UUID.randomUUID();
		for (int i = 1; i <= 7; i++) {
			RecentSales.add(player, List.of(new Selling.Line("minecraft:wheat", i, i * 6L, "minecraft:wheat", i)));
		}
		List<RecentSales.Entry> recent = RecentSales.of(player);
		assertEquals(RecentSales.KEEP, recent.size());
		assertEquals(7, recent.get(0).count());
		assertEquals(42, recent.get(0).price());
		assertTrue(RecentSales.of(UUID.randomUUID()).isEmpty());
	}

	@Test
	void everyCategoryHasACommandWord() {
		for (ShopCatalog.Category category : ShopCatalog.Category.values()) {
			assertEquals(category, ShopCatalog.category(category.key()));
		}
	}
}
