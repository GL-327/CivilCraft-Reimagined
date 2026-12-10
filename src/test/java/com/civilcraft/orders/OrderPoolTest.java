package com.civilcraft.orders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.bestiary.BestiaryFamily;
import com.civilcraft.items.TestItems;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrderPoolTest {
	private static final OrderPool.Craftable BLADE = new OrderPool.Craftable("test_blade", "Test Blade", 1, 40);

	private static OrderPool.Progress fresh() {
		return new OrderPool.Progress(1, 0, 0, "alchemy", List.of());
	}

	private static OrderPool.Progress veteran() {
		return new OrderPool.Progress(40, 60, 20, "enchanting", List.of(BLADE));
	}

	@Test
	void aDayHasThreeOrdersOfDifferentKinds() {
		for (int seed = 0; seed < 500; seed++) {
			List<Order> orders = OrderPool.draw(veteran(), new Random(seed));
			assertEquals(OrderPool.PER_DAY, orders.size());
			Set<OrderKind> kinds = EnumSet.noneOf(OrderKind.class);
			orders.forEach(order -> kinds.add(order.kind));
			assertEquals(OrderPool.PER_DAY, kinds.size(), "seed " + seed);
		}
	}

	@Test
	void theSameSeedDrawsTheSameDay() {
		UUID id = UUID.fromString("00000000-0000-0000-0000-000000000327");
		List<Order> first = OrderPool.draw(veteran(), OrderPool.random(id, 20_000, 0));
		List<Order> again = OrderPool.draw(veteran(), OrderPool.random(id, 20_000, 0));
		for (int i = 0; i < first.size(); i++) {
			assertEquals(first.get(i).title, again.get(i).title);
			assertEquals(first.get(i).coins, again.get(i).coins);
		}
	}

	@Test
	void aFreshFileOnlyGetsWhatItCanReach() {
		for (int seed = 0; seed < 2_000; seed++) {
			for (Order order : OrderPool.draw(fresh(), new Random(seed))) {
				assertNotEquals(OrderKind.CRAFT, order.kind, "no recipes means no crafting orders");
				assertEquals(0, order.minCopy, "no copy walked means no copy orders");
				if (order.kind == OrderKind.GATHER) {
					assertTrue(OrderPool.GATHER.stream().anyMatch(g -> g.key().equals(order.target) && g.fileLevel() <= 1), order.target);
				}
				if (order.kind == OrderKind.KILL) {
					assertNotEquals("sea_creatures", order.target, "sea creatures need fishing first");
					assertTrue(OrderPool.CLEAR.stream().anyMatch(c -> c.family().equals(order.target) && c.fileLevel() <= 1), order.target);
				}
				if (order.kind == OrderKind.FISH) {
					assertEquals("any", order.target);
				}
				if (order.kind == OrderKind.DEPTH) {
					assertTrue(order.need >= 1 && order.need <= 3, "a first tunnel order asks for one of the first copies");
				}
			}
		}
	}

	@Test
	void copyOrdersNeverAskPastTheDeepestCopyWalked() {
		OrderPool.Progress walked = new OrderPool.Progress(20, 12, 0, "mining", List.of());
		boolean sawCopyOrder = false;
		for (int seed = 0; seed < 3_000; seed++) {
			Order order = OrderPool.make(OrderKind.KILL, walked, new Random(seed));
			if (order.minCopy > 0) {
				sawCopyOrder = true;
				assertTrue(order.minCopy <= 12, "copy " + order.minCopy);
				assertTrue(order.title.endsWith("in copy " + order.minCopy + " or deeper"));
			}
		}
		assertTrue(sawCopyOrder);
	}

	@Test
	void tunnelOrdersGoDeeperAndStopAtTheWall() {
		for (int seed = 0; seed < 500; seed++) {
			Order order = OrderPool.make(OrderKind.DEPTH, new OrderPool.Progress(10, 98, 0, "mining", List.of()), new Random(seed));
			assertTrue(order.need > 98 && order.need <= OrderPool.LAST_OPEN, "copy " + order.need);
		}
		assertFalse(OrderPool.available(new OrderPool.Progress(10, 100, 0, "mining", List.of())).contains(OrderKind.DEPTH));
		assertFalse(OrderPool.available(new OrderPool.Progress(10, 101, 0, "mining", List.of())).contains(OrderKind.DEPTH));
	}

	@Test
	void craftingOrdersComeFromTheRecipesGiven() {
		Order order = OrderPool.make(OrderKind.CRAFT, veteran(), new Random(1));
		assertEquals("test_blade", order.target);
		assertEquals("Craft 1 Test Blade", order.title);
		assertEquals("enchanting", order.skill, "orders with no skill of their own feed the weakest one");
	}

	@Test
	void needsStayInsideTheirTemplateAndGrowWithTheFile() {
		long freshTotal = 0;
		long veteranTotal = 0;
		for (int seed = 0; seed < 2_000; seed++) {
			int low = OrderPool.need(48, 160, 1, new Random(seed));
			int high = OrderPool.need(48, 160, 40, new Random(seed));
			assertTrue(low >= 48 && low <= 160);
			assertTrue(high >= 48 && high <= 160);
			freshTotal += low;
			veteranTotal += high;
		}
		assertTrue(veteranTotal > freshTotal);
	}

	@Test
	void everyOrderPaysCoinsAndXp() {
		for (int seed = 0; seed < 500; seed++) {
			for (Order order : OrderPool.draw(veteran(), new Random(seed))) {
				assertTrue(order.coins > 0 && order.coins % 10 == 0, order.title);
				assertTrue(order.xp > 0, order.title);
				assertNotNull(order.skill);
				assertFalse(order.title.contains("—"), "no em dashes");
			}
		}
	}

	@Test
	void aSwapGivesADifferentKindWhenThereIsOne() {
		OrderPool.Progress progress = veteran();
		for (int seed = 0; seed < 500; seed++) {
			List<Order> orders = OrderPool.draw(progress, new Random(seed));
			Order fresh = OrderPool.replace(orders, 1, progress, new Random(seed + 7));
			assertNotEquals(orders.get(1).kind, fresh.kind);
			assertNotEquals(orders.get(0).kind, fresh.kind);
			assertNotEquals(orders.get(2).kind, fresh.kind);
		}
	}

	@Test
	void everyFamilyThePoolAsksForIsABestiaryFamily() {
		TestItems.bootstrap();
		Set<String> ids = new HashSet<>();
		for (BestiaryFamily family : BestiaryFamily.values()) {
			ids.add(family.id());
		}
		for (String family : OrderPool.families()) {
			assertTrue(ids.contains(family), family);
		}
	}
}
