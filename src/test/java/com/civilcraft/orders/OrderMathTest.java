package com.civilcraft.orders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class OrderMathTest {
	private static Order order(int need, long coins) {
		return new Order(OrderKind.GATHER, "logs", "Chop " + need + " Logs", "Logs", need, 0, coins, "foraging", 100);
	}

	private static OrderBook book(long day, Order... orders) {
		OrderBook book = new OrderBook();
		book.post(day, List.of(orders));
		return book;
	}

	@Test
	void progressStopsAtTheNeedAndFinishesOnce() {
		Order order = order(10, 100);
		assertFalse(order.add(4));
		assertFalse(order.add(0));
		assertFalse(order.add(-3));
		assertEquals(4, order.have);
		assertTrue(order.add(50), "the call that crosses the need finishes it");
		assertEquals(10, order.have);
		assertFalse(order.add(1), "a finished order takes no more");
		assertEquals(10, order.have);
	}

	@Test
	void depthOrdersKeepTheDeepestReached() {
		Order order = new Order(OrderKind.DEPTH, "copy", "Walk into copy 7", "Copy 7", 7, 0, 300, "combat", 100);
		assertFalse(order.reach(3));
		assertFalse(order.reach(2), "going back up does not lose progress");
		assertEquals(3, order.have);
		assertTrue(order.reach(9));
		assertEquals(7, order.have);
		assertFalse(order.reach(10));
	}

	@Test
	void copyOrdersCountOnlyDeepEnough() {
		Order anywhere = order(5, 100);
		assertTrue(anywhere.countsIn(0));
		Order deep = new Order(OrderKind.KILL, "undead", "Clear 5 Undead in copy 12 or deeper", "Undead", 5, 12, 100, "combat", 100);
		assertFalse(deep.countsIn(0));
		assertFalse(deep.countsIn(11));
		assertTrue(deep.countsIn(12));
		assertTrue(deep.countsIn(40));
	}

	@Test
	void anOrderIsPaidOnlyOnce() {
		Order order = order(2, 100);
		assertFalse(order.claim(), "nothing is paid before the work is done");
		order.add(2);
		assertTrue(order.claim());
		assertFalse(order.claim());
		assertFalse(order.claim());
		assertTrue(order.paid);
	}

	@Test
	void theDayBonusIsClaimedOnceAndOnlyWhenEveryOrderIsPaid() {
		Order a = order(1, 100);
		Order b = order(1, 200);
		OrderBook book = book(50, a, b);
		a.add(1);
		a.claim();
		assertFalse(book.claimDay(50));
		b.add(1);
		assertFalse(book.claimDay(50), "done is not enough, it has to be paid");
		b.claim();
		assertFalse(book.claimDay(49), "only for the day on the book");
		assertTrue(book.claimDay(50));
		assertFalse(book.claimDay(50));
		assertEquals(1, book.streak);
	}

	@Test
	void streaksGrowOnDaysInARowAndStartAgainAfterAGap() {
		OrderBook book = new OrderBook();
		long day = 1_000;
		for (int i = 0; i < 4; i++) {
			finishDay(book, day + i);
		}
		assertEquals(4, book.streak);
		assertEquals(4, book.streak(day + 4), "still alive the day after");
		assertEquals(0, book.streak(day + 5), "a missed day breaks it");
		finishDay(book, day + 5);
		assertEquals(1, book.streak);
		assertEquals(4, book.bestStreak);
	}

	@Test
	void postingANewDayKeepsTheStreakAndClearsTheDay() {
		OrderBook book = new OrderBook();
		finishDay(book, 10);
		book.swapped = true;
		book.post(11, List.of(order(5, 100)));
		assertFalse(book.swapped);
		assertFalse(book.bonusPaid);
		assertEquals(1, book.streak(11));
		assertTrue(book.stale(12));
		assertFalse(book.stale(11));
	}

	@Test
	void theStreakRaisesTheDayBonusUpToDouble() {
		assertEquals(1.0, OrderMath.streakMultiplier(0));
		assertEquals(1.0, OrderMath.streakMultiplier(1));
		assertEquals(1.25, OrderMath.streakMultiplier(2));
		assertEquals(2.0, OrderMath.streakMultiplier(5));
		assertEquals(2.0, OrderMath.streakMultiplier(30));
		List<Order> orders = List.of(order(1, 400), order(1, 400), order(1, 200));
		assertEquals(500, OrderMath.dayBonus(orders, 1));
		assertEquals(1000, OrderMath.dayBonus(orders, 5));
	}

	@Test
	void payGrowsWithTheFileAndRoundsToTens() {
		assertTrue(OrderMath.coins(40, 1) > OrderMath.coins(1, 1));
		assertTrue(OrderMath.coins(10, 1.5) > OrderMath.coins(10, 1));
		assertEquals(0, OrderMath.coins(25, 1.3) % 10);
		assertEquals(0, OrderMath.xp(25, 1.3) % 10);
		assertTrue(OrderMath.swapFee(30) > OrderMath.swapFee(1));
		assertEquals(0, OrderMath.coins(5, -1));
	}

	@Test
	void percentAndBarNeverOverstate() {
		assertEquals(0, OrderMath.percent(0, 64));
		assertEquals(99, OrderMath.percent(127, 128), "rounded down");
		assertEquals(100, OrderMath.percent(64, 64));
		assertEquals(100, OrderMath.percent(80, 64));
		String half = OrderMath.bar(5, 10, 10);
		assertTrue(half.startsWith(OrderMath.BAR_COLOUR + "■■■■■&8"));
		assertTrue(half.endsWith("&8■■■■■"));
		assertTrue(OrderMath.bar(10, 10, 10).startsWith(OrderMath.DONE_COLOUR + "■■■■■■■■■■"));
		assertTrue(OrderMath.bar(0, 10, 10).endsWith("&8■■■■■■■■■■"));
		assertEquals(OrderMath.bar(999, 10, 10), OrderMath.bar(10, 10, 10));
	}

	@Test
	void theSidebarShowsTheOrderClosestToDone() {
		Order far = order(100, 100);
		far.add(10);
		Order near = order(10, 100);
		near.add(8);
		Order done = order(1, 100);
		done.add(1);
		OrderBook book = book(1, far, near, done);
		assertSame(near, book.closest());
		near.add(2);
		far.add(90);
		assertNull(book.closest());
	}

	private static void finishDay(OrderBook book, long day) {
		Order only = order(1, 100);
		book.post(day, List.of(only));
		only.add(1);
		only.claim();
		assertTrue(book.claimDay(day));
	}
}
