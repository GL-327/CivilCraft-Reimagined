package com.civilcraft.economy.market;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrderBookTest {
	private final MarketConfig cfg = new MarketConfig();
	private final UUID alice = UUID.randomUUID();
	private final UUID bob = UUID.randomUUID();
	private final UUID carol = UUID.randomUUID();

	private OrderBook book() {
		return new OrderBook("wheat", cfg);
	}

	@Test
	void bestPriceThenOldestFirst() {
		OrderBook book = book();
		book.place(alice, false, false, 12, 5, 0);
		book.place(bob, false, false, 10, 5, 0);
		book.place(carol, false, false, 10, 5, 1);
		assertEquals(10, book.bestAsk());

		PlaceResult result = book.instant(alice, true, 7, 12, 2, OrderBook.NO_CAP);
		assertEquals(2, result.fills().size());
		assertEquals(bob, result.fills().get(0).seller());
		assertEquals(5, result.fills().get(0).quantity());
		assertEquals(carol, result.fills().get(1).seller());
		assertEquals(2, result.fills().get(1).quantity());
		assertEquals(3, book.asks.get(0).quantity);
		assertEquals(carol, book.asks.get(0).owner);
	}

	@Test
	void bidsSortHighestFirst() {
		OrderBook book = book();
		book.place(alice, false, true, 8, 1, 0);
		book.place(bob, false, true, 9, 1, 0);
		book.place(carol, false, true, 9, 1, 0);
		assertEquals(9, book.bestBid());
		assertEquals(bob, book.bids.get(0).owner);
		assertEquals(carol, book.bids.get(1).owner);
		assertEquals(alice, book.bids.get(2).owner);
		assertEquals(0, book().bestBid());
	}

	@Test
	void partialFillRestsTheRemainderAndTradesAtTheRestingPrice() {
		OrderBook book = book();
		book.place(alice, false, false, 10, 4, 0);
		PlaceResult result = book.place(bob, false, true, 15, 10, 1);
		assertEquals(1, result.fills().size());
		Fill fill = result.fills().get(0);
		assertEquals(10, fill.price());
		assertEquals(4, fill.quantity());
		// Bob escrowed 15 per item but paid 10: the difference comes back.
		assertEquals(20, fill.buyerRefund());
		assertNotNull(result.resting());
		assertEquals(6, result.resting().quantity);
		assertEquals(15, book.bestBid());
		assertEquals(0, book.bestAsk());
		assertEquals(150, result.escrowCoins());
	}

	@Test
	void instantOrdersNeverPassTheWorstPriceAndReleaseTheRest() {
		OrderBook book = book();
		book.place(alice, false, false, 10, 3, 0);
		book.place(alice, false, false, 20, 3, 0);
		PlaceResult buy = book.instant(bob, true, 5, 12, 1, OrderBook.NO_CAP);
		assertEquals(3, buy.filledQuantity());
		assertEquals(30, buy.filledCoins());
		assertEquals(2 * 12, buy.releaseCoins());
		assertNull(buy.resting());
		assertEquals(20, book.bestAsk());

		PlaceResult sell = book.instant(bob, false, 5, 1, 2, OrderBook.NO_CAP);
		assertEquals(0, sell.filledQuantity());
		assertEquals(5, sell.releaseItems());
	}

	@Test
	void cancelReturnsTheEscrowAndOnlyForTheOwner() {
		OrderBook book = book();
		Order buy = book.place(alice, false, true, 10, 6, 0).resting();
		Order sell = book.place(alice, false, false, 50, 3, 0).resting();
		assertNull(book.cancel(bob, buy.id));
		assertEquals(60, book.cancel(alice, buy.id).escrowedCoins());
		assertEquals(3, book.cancel(alice, sell.id).escrowedItems());
		assertNull(book.cancel(alice, sell.id));
		assertEquals(0, book.openOrders(alice));
	}

	@Test
	void sellerPaysTaxRoundedUpAndNpcSellersPayNone() {
		OrderBook book = book();
		book.place(alice, false, false, 10, 1, 0);
		book.place(bob, true, false, 11, 1, 0);
		PlaceResult result = book.instant(carol, true, 2, 11, 1, OrderBook.NO_CAP);
		// 1.25% of 10 coins is 0.125, rounded up to 1.
		assertEquals(1, result.fills().get(0).fee());
		assertEquals(9, result.fills().get(0).sellerProceeds());
		assertEquals(0, result.fills().get(1).fee());
	}

	@Test
	void npcOrdersFillAtTheirOwnPriceWhenTheyCrossAPlayerOrder() {
		OrderBook book = book();
		book.place(alice, false, true, 20, 5, 0);
		PlaceResult result = book.place(bob, true, false, 12, 5, 1);
		Fill fill = result.fills().get(0);
		assertEquals(12, fill.price());
		assertEquals(5 * 8, fill.buyerRefund());
		assertTrue(fill.sellerNpc());
	}

	@Test
	void npcAllowanceCapsWhatAPlayerTakesFromNpcOrders() {
		OrderBook book = book();
		book.place(bob, true, false, 10, 10, 0);
		book.place(carol, false, false, 11, 10, 0);
		PlaceResult result = book.instant(alice, true, 8, 20, 1, 3);
		assertEquals(1, result.fills().size());
		assertEquals(3, result.fills().get(0).quantity());
		assertTrue(result.fills().get(0).sellerNpc());
		assertNull(result.resting());
		assertEquals(5 * 20, result.releaseCoins());
		// A limit order that is blocked this way does not rest either.
		PlaceResult limit = book.place(alice, false, true, 20, 4, 2, 0);
		assertNull(limit.resting());
		assertEquals(0, limit.filledQuantity());
	}

	@Test
	void openOrderLimitAppliesToRestingOrdersOnly() {
		OrderBook book = book();
		for (int i = 0; i < cfg.maxOpenOrdersPerProduct; i++) {
			assertTrue(book.place(alice, false, true, 5, 1, 0).accepted());
		}
		assertFalse(book.place(alice, false, true, 5, 1, 0).accepted());
		assertTrue(book.instant(alice, true, 1, 5, 0, OrderBook.NO_CAP).accepted());
		assertFalse(book.place(alice, false, true, 0, 1, 0).accepted());
		assertFalse(book.place(bob, false, true, 5, 0, 0).accepted());
	}

	@Test
	void depthAggregatesPriceLevels() {
		OrderBook book = book();
		book.place(alice, false, false, 10, 3, 0);
		book.place(bob, false, false, 10, 4, 0);
		book.place(carol, false, false, 11, 1, 0);
		book.place(carol, false, false, 15, 1, 0);
		List<OrderBook.Level> levels = book.depth(false, 2);
		assertEquals(2, levels.size());
		assertEquals(new OrderBook.Level(10, 7, 2), levels.get(0));
		assertEquals(new OrderBook.Level(11, 1, 1), levels.get(1));
		assertEquals(3, book.depth(false, 10).size());
		assertEquals(7 * 10 + 11, book.instantBuyCost(8));
		assertEquals(-1, book.instantBuyCost(100));
	}

	@Test
	void recentFillsAreTrimmed() {
		OrderBook book = book();
		for (int i = 0; i < cfg.recentFillsKept + 10; i++) {
			book.place(alice, false, false, 10, 1, i);
			book.instant(bob, true, 1, 10, i, OrderBook.NO_CAP);
		}
		assertEquals(cfg.recentFillsKept, book.recentFills().size());
	}

	/** Coins and items are only ever moved between player balances, book escrow and the tax sink. */
	@Test
	void escrowNeverCreatesOrDestroysCoinsOrItems() {
		for (int seed = 0; seed < 200; seed++) {
			Random rng = new Random(seed);
			OrderBook book = book();
			UUID[] players = {alice, bob, carol, UUID.randomUUID()};
			long[] coins = new long[players.length];
			long[] items = new long[players.length];
			for (int i = 0; i < players.length; i++) {
				coins[i] = 10_000;
				items[i] = 500;
			}
			long fees = 0;
			for (int op = 0; op < 150; op++) {
				int who = rng.nextInt(players.length);
				UUID player = players[who];
				int kind = rng.nextInt(10);
				if (kind == 0) {
					List<Order> mine = book.ordersOf(player);
					if (!mine.isEmpty()) {
						Order order = book.cancel(player, mine.get(rng.nextInt(mine.size())).id);
						coins[who] += order.escrowedCoins();
						items[who] += order.escrowedItems();
					}
					continue;
				}
				boolean buy = rng.nextBoolean();
				int quantity = 1 + rng.nextInt(30);
				long price = 5 + rng.nextInt(20);
				if (buy ? coins[who] < price * quantity : items[who] < quantity) {
					continue;
				}
				PlaceResult result = kind < 6
						? book.place(player, false, buy, price, quantity, op)
						: book.instant(player, buy, quantity, price, op, OrderBook.NO_CAP);
				if (!result.accepted()) {
					continue;
				}
				coins[who] -= result.escrowCoins();
				items[who] -= result.escrowItems();
				coins[who] += result.releaseCoins();
				items[who] += result.releaseItems();
				for (Fill fill : result.fills()) {
					int b = indexOf(players, fill.buyer());
					int s = indexOf(players, fill.seller());
					items[b] += fill.quantity();
					coins[b] += fill.buyerRefund();
					coins[s] += fill.sellerProceeds();
					fees += fill.fee();
				}
			}
			long bookCoins = 0;
			long bookItems = 0;
			List<Order> all = new ArrayList<>(book.bids);
			all.addAll(book.asks);
			for (Order order : all) {
				bookCoins += order.escrowedCoins();
				bookItems += order.escrowedItems();
			}
			long totalCoins = bookCoins + fees;
			long totalItems = bookItems;
			for (int i = 0; i < players.length; i++) {
				totalCoins += coins[i];
				totalItems += items[i];
			}
			assertEquals(players.length * 10_000L, totalCoins, "coins, seed " + seed);
			assertEquals(players.length * 500L, totalItems, "items, seed " + seed);
			assertTrue(book.bestBid() == 0 || book.bestAsk() == 0 || book.bestBid() < book.bestAsk(), "crossed book, seed " + seed);
		}
	}

	private static int indexOf(UUID[] players, UUID id) {
		for (int i = 0; i < players.length; i++) {
			if (players[i].equals(id)) {
				return i;
			}
		}
		throw new IllegalStateException();
	}
}
