package com.civilcraft.economy.market;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.economy.market.MarketMaker.NpcTrader;
import com.civilcraft.economy.market.MarketMaker.Role;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MarketMakerTest {
	private static final Map<String, Double> NO_CHANGE = Map.of();

	/** A player's purse and bag, updated only from the escrow and fill records the market returns. */
	private static final class Player {
		final UUID id = UUID.randomUUID();
		long coins;
		final Map<String, Integer> items = new HashMap<>();

		Player(long coins) {
			this.coins = coins;
		}

		int held(String product) {
			return items.getOrDefault(product, 0);
		}

		boolean apply(PlaceResult result, boolean buy, String product) {
			if (!result.accepted()) {
				return false;
			}
			coins -= result.escrowCoins();
			items.merge(product, -result.escrowItems(), Integer::sum);
			coins += result.releaseCoins();
			items.merge(product, result.releaseItems(), Integer::sum);
			pay(result.fills());
			return true;
		}

		void pay(List<Fill> fills) {
			for (Fill fill : fills) {
				if (fill.buyer().equals(id)) {
					items.merge(fill.product(), fill.quantity(), Integer::sum);
					coins += fill.buyerRefund();
				}
				if (fill.seller().equals(id)) {
					coins += fill.sellerProceeds();
				}
			}
		}
	}

	private static MarketMaker market(MarketConfig cfg, long traderCoins) {
		MarketMaker maker = new MarketMaker(cfg);
		maker.addProduct("wheat", 40);
		maker.addProduct("ruby", 1_000);
		maker.addProduct("crown", 250_000);
		for (int i = 0; i < 2; i++) {
			maker.addTrader("Gatherer " + i, Role.GATHERER, traderCoins);
			maker.addTrader("Crafter " + i, Role.CRAFTER, traderCoins);
			maker.addTrader("Merchant " + i, Role.MERCHANT, traderCoins);
		}
		return maker;
	}

	private static void advance(MarketMaker maker, Player player, long from, long to, Random rng) {
		for (long step = from + 1; step <= to; step++) {
			player.pay(maker.step(step, NO_CHANGE, rng));
		}
	}

	/**
	 * Random players and deliberate pump-and-dump, dump-and-rebuy and resting-order cyclists, with random gaps
	 * between actions. Each starts with some stock; whoever ends with at least their starting stock must not have
	 * more coins than they began with.
	 */
	@Test
	void noSequenceOfTradesMakesCoinsFromTheNpcs() {
		MarketConfig cfg = configForArbitrageTests();
		String[] products = {"wheat", "ruby", "crown"};
		int checked = 0;
		for (int seed = 0; seed < 600; seed++) {
			Random rng = new Random(seed);
			MarketMaker maker = market(cfg, 5_000_000);
			Player player = new Player(100_000_000);
			for (String product : products) {
				player.items.put(product, maker.products.get(product).levelSize * 2);
			}
			Map<String, Integer> startItems = new HashMap<>(player.items);
			long start = player.coins;
			long now = 0;
			advance(maker, player, -1, 0, rng);
			int style = seed % 4;
			for (int op = 0; op < 50; op++) {
				String product = products[rng.nextInt(products.length)];
				MarketMaker.Product p = maker.products.get(product);
				switch (style) {
					case 0 -> randomAction(maker, player, product, rng, now);
					case 1 -> {
						if (op % 2 == 0) {
							int count = maker.remainingQuota(player.id, product, true, now);
							player.apply(maker.buy(player.id, product, count, p.basePrice * 3, now), true, product);
						} else {
							player.apply(maker.sell(player.id, product, player.held(product), 1, now), false, product);
						}
					}
					case 2 -> {
						if (op % 2 == 0) {
							int count = Math.min(player.held(product), maker.remainingQuota(player.id, product, false, now));
							player.apply(maker.sell(player.id, product, count, 1, now), false, product);
						} else {
							int count = Math.max(0, startItems.get(product) - player.held(product));
							player.apply(maker.buy(player.id, product, count, p.basePrice * 3, now), true, product);
						}
					}
					default -> {
						if (rng.nextInt(3) == 0) {
							int count = maker.remainingQuota(player.id, product, true, now);
							player.apply(maker.buy(player.id, product, count, p.basePrice * 3, now), true, product);
						} else {
							restingAction(maker, player, product, rng, now);
						}
					}
				}
				long gap = new long[] {0, 0, 1, 1, 2, 3, 10, 50}[rng.nextInt(8)];
				advance(maker, player, now, now + gap, rng);
				now += gap;
			}
			for (String product : products) {
				for (Order order : new ArrayList<>(maker.book(product).ordersOf(player.id))) {
					maker.cancelOrder(player.id, product, order.id);
					player.coins += order.escrowedCoins();
					player.items.merge(product, order.escrowedItems(), Integer::sum);
				}
			}
			// Put the stock back to what it was, over as many windows as the caps need.
			for (int attempt = 0; attempt < 12; attempt++) {
				for (String product : products) {
					int diff = player.held(product) - startItems.get(product);
					if (diff > 0) {
						player.apply(maker.sell(player.id, product, diff, 1, now), false, product);
					} else if (diff < 0) {
						player.apply(maker.buy(player.id, product, -diff, Long.MAX_VALUE / 4_000_000, now), true, product);
					}
				}
				if (products.length == java.util.Arrays.stream(products).filter(x -> player.held(x) == startItems.get(x)).count()) {
					break;
				}
				advance(maker, player, now, now + cfg.windowSteps, rng);
				now += cfg.windowSteps;
			}
			if (java.util.Arrays.stream(products).allMatch(x -> player.held(x) >= startItems.get(x))) {
				checked++;
				assertTrue(player.coins <= start, "seed " + seed + " (style " + style + ") ended " + (player.coins - start) + " coins ahead");
			}
		}
		assertTrue(checked > 450, "only " + checked + " strategies could restore their stock");
	}

	private static MarketConfig configForArbitrageTests() {
		MarketConfig cfg = new MarketConfig();
		// The sales tax would hide a leak; the spread, walk and price impact must hold up on their own.
		cfg.bazaarTaxBps = 0;
		return cfg;
	}

	private static void randomAction(MarketMaker maker, Player player, String product, Random rng, long now) {
		MarketMaker.Product p = maker.products.get(product);
		int quantity = 1 + rng.nextInt(Math.max(1, (int) (p.levelSize * 2.5)));
		switch (rng.nextInt(6)) {
			case 0, 1 -> player.apply(maker.buy(player.id, product, quantity, p.basePrice * 3, now), true, product);
			case 2, 3 -> {
				int held = player.held(product);
				if (held > 0) {
					player.apply(maker.sell(player.id, product, 1 + rng.nextInt(held), 1, now), false, product);
				}
			}
			case 4 -> restingAction(maker, player, product, rng, now);
			default -> {
				List<Order> mine = maker.book(product).ordersOf(player.id);
				if (!mine.isEmpty()) {
					Order order = maker.cancelOrder(player.id, product, mine.get(rng.nextInt(mine.size())).id);
					player.coins += order.escrowedCoins();
					player.items.merge(product, order.escrowedItems(), Integer::sum);
				}
			}
		}
	}

	/** A resting order somewhere between 0.2% and 4% off fair value, on a random side. */
	private static void restingAction(MarketMaker maker, Player player, String product, Random rng, long now) {
		MarketMaker.Product p = maker.products.get(product);
		double offset = 0.002 + rng.nextDouble() * 0.038;
		int quantity = 1 + rng.nextInt(Math.max(1, p.levelSize));
		if (rng.nextBoolean()) {
			long price = Math.max(2, Math.round(p.fair * (1 + offset)));
			if (player.coins >= price * quantity) {
				player.apply(maker.placeOrder(player.id, product, true, price, quantity, now), true, product);
			}
		} else if (player.held(product) >= quantity) {
			long price = Math.max(2, Math.round(p.fair * (1 - offset)));
			player.apply(maker.placeOrder(player.id, product, false, price, quantity, now), false, product);
		}
	}

	@Test
	void roundTripInOneBreathLosesAtLeastTheSpread() {
		MarketMaker maker = market(new MarketConfig(), 5_000_000);
		Random rng = new Random(1);
		Player player = new Player(10_000_000);
		advance(maker, player, -1, 0, rng);
		long start = player.coins;
		int quantity = maker.products.get("ruby").levelSize;
		player.apply(maker.buy(player.id, "ruby", quantity, 100_000, 0), true, "ruby");
		assertEquals(quantity, player.held("ruby"));
		player.apply(maker.sell(player.id, "ruby", quantity, 1, 0), false, "ruby");
		// Two half-spreads of 2.5% on 1,000 coins per item, before tax.
		assertTrue(start - player.coins >= quantity * 1_000L * 0.05, "lost " + (start - player.coins));
	}

	@Test
	void tradersNeverGoNegativeAndQuotesVanishWhenCapitalRunsOut() {
		MarketConfig cfg = new MarketConfig();
		MarketMaker maker = market(cfg, 30_000);
		Random rng = new Random(7);
		Player player = new Player(1_000_000_000L);
		for (int step = 0; step < 400; step++) {
			String product = new String[] {"wheat", "ruby", "crown"}[rng.nextInt(3)];
			if (rng.nextBoolean()) {
				player.apply(maker.buy(player.id, product, 1 + rng.nextInt(2000), 10_000_000, step), true, product);
			} else if (player.held(product) > 0) {
				player.apply(maker.sell(player.id, product, player.held(product), 1, step), false, product);
			}
			player.pay(maker.step(step + 1, NO_CHANGE, rng));
			for (NpcTrader trader : maker.traders) {
				assertTrue(trader.coins >= 0, trader.name + " coins");
				for (int stock : trader.inventory.values()) {
					assertTrue(stock >= 0, trader.name + " stock");
				}
			}
		}
		// Nobody has the money for crowns (250,000 each): that bid side is empty, not negative.
		assertTrue(maker.book("crown").bids.isEmpty());
	}

	@Test
	void emptyTradersQuoteNothingAndRecoverSlowly() {
		MarketConfig cfg = new MarketConfig();
		MarketMaker maker = new MarketMaker(cfg);
		MarketMaker.Product ruby = maker.addProduct("ruby", 1_000);
		NpcTrader trader = maker.addTrader("Lone Merchant", Role.MERCHANT, 2_000_000);
		Random rng = new Random(3);
		Player player = new Player(1_000_000_000L);
		maker.step(1, NO_CHANGE, rng);
		// Caps are per window, so empty the shelves over several windows.
		long step = 1;
		for (int window = 0; window < 20; window++) {
			player.apply(maker.buy(player.id, "ruby", ruby.levelSize * 10, 1_000_000, step), true, "ruby");
			assertTrue(trader.stock("ruby") >= 0);
			step += cfg.windowSteps;
			maker.step(step, NO_CHANGE, rng);
		}
		int total = trader.stock("ruby") + maker.book("ruby").asks.stream().mapToInt(o -> o.quantity).sum();
		int target = (int) Math.round(ruby.levelSize * cfg.inventoryCapLevels * Role.MERCHANT.stockShare);
		assertTrue(total < target, "players drained the merchant: " + total + " of " + target);
		for (int i = 0; i < 10; i++) {
			step++;
			maker.step(step, NO_CHANGE, rng);
		}
		int later = trader.stock("ruby") + maker.book("ruby").asks.stream().mapToInt(o -> o.quantity).sum();
		int perStep = Math.max(1, (int) Math.round(ruby.levelSize * cfg.inventoryCapLevels * cfg.restockRate));
		assertTrue(later - total <= 10 * perStep, "recovery is slow");
		for (int i = 0; i < 20_000; i++) {
			step++;
			maker.step(step, NO_CHANGE, rng);
		}
		int recovered = trader.stock("ruby") + maker.book("ruby").asks.stream().mapToInt(o -> o.quantity).sum();
		assertEquals(target, recovered);
	}

	private static long stepsUntilGone(MarketMaker maker, Player player, long from, Random rng) {
		for (long step = from + 1; step <= from + 400; step++) {
			player.pay(maker.step(step, NO_CHANGE, rng));
			if (maker.book("ruby").ordersOf(player.id).isEmpty()) {
				return step - from;
			}
		}
		return -1;
	}

	@Test
	void aFairlyPricedOrderFillsInBoundedStepsAndAnAbsurdOneNever() {
		MarketConfig cfg = new MarketConfig();
		MarketMaker maker = market(cfg, 5_000_000);
		Random rng = new Random(11);
		Player player = new Player(100_000_000);
		advance(maker, player, -1, 0, rng);
		player.apply(maker.buy(player.id, "ruby", 12, 10_000, 0), true, "ruby");
		// Wait out the volume this bought pushes into the price, then rest an order just inside the spread.
		advance(maker, player, 0, 600, rng);
		// 2% off the 1,000 anchor: between the quote (2.5%) and the resting edge (0.8%).
		long sellPrice = 980;
		assertTrue(sellPrice > maker.book("ruby").bestBid());
		// The two orders would cross each other, so they take turns.
		player.apply(maker.placeOrder(player.id, "ruby", false, sellPrice, 12, 600), false, "ruby");
		long sellDone = stepsUntilGone(maker, player, 600, rng);
		assertTrue(sellDone > 1 && sellDone <= 200, "sell filled after " + sellDone + " steps");
		long boughtBefore = player.held("ruby");
		player.apply(maker.placeOrder(player.id, "ruby", true, 1_020, 12, 800), true, "ruby");
		long buyDone = stepsUntilGone(maker, player, 800, rng);
		assertTrue(buyDone > 1 && buyDone <= 200, "buy filled after " + buyDone + " steps");
		assertEquals(boughtBefore + 12, player.held("ruby"));

		long start = 1_000;
		player.items.put("ruby", 5);
		player.apply(maker.placeOrder(player.id, "ruby", false, start * 2, 5, 1_000), false, "ruby");
		Player buyer = new Player(100_000_000);
		buyer.apply(maker.placeOrder(buyer.id, "ruby", true, 400, 5, 1_000), true, "ruby");
		advance(maker, player, 1_000, 1_000 + 2_000, rng);
		assertEquals(1, maker.book("ruby").ordersOf(player.id).size());
		assertEquals(1, maker.book("ruby").ordersOf(buyer.id).size());
	}

	@Test
	void dumpingAHugeStackCrashesThePriceProgressivelyAndIsCapped() {
		MarketConfig cfg = new MarketConfig();
		MarketMaker maker = market(cfg, 50_000_000);
		Player player = new Player(0);
		player.items.put("ruby", 1_000_000);
		maker.step(0, NO_CHANGE, new Random(5));
		double fairBefore = maker.fairValue("ruby");
		long bestBid = maker.book("ruby").bestBid();
		PlaceResult result = maker.sell(player.id, "ruby", 1_000_000, 1, 0);
		player.apply(result, false, "ruby");
		int levelSize = maker.products.get("ruby").levelSize;
		assertTrue(result.filledQuantity() <= (int) (cfg.windowCapLevels * levelSize));
		assertTrue(result.filledQuantity() > levelSize);
		long first = result.fills().get(0).price();
		long last = result.fills().get(result.fills().size() - 1).price();
		assertTrue(last < first * 0.97, "price should step down while dumping: " + first + " to " + last);
		assertTrue(first <= bestBid);
		assertTrue(maker.fairValue("ruby") < fairBefore * 0.98);
		assertEquals(0, maker.remainingQuota(player.id, "ruby", false, 0));
		assertEquals(0, maker.sell(player.id, "ruby", 10, 1, 1).filledQuantity());
	}

	@Test
	void corneringSupplyGetsProgressivelyExpensive() {
		MarketConfig cfg = new MarketConfig();
		MarketMaker maker = market(cfg, 50_000_000);
		Player player = new Player(1_000_000_000L);
		maker.step(0, NO_CHANGE, new Random(5));
		PlaceResult result = maker.buy(player.id, "ruby", 1_000_000, 1_000_000, 0);
		long first = result.fills().get(0).price();
		long last = result.fills().get(result.fills().size() - 1).price();
		assertTrue(last > first * 1.03, first + " to " + last);
		assertTrue(maker.fairValue("ruby") > 1_000 * 1.02);
	}

	@Test
	void fairValueRevertsToTheAnchorAndFollowsTheMultiplier() {
		MarketConfig cfg = new MarketConfig();
		MarketMaker maker = market(cfg, 5_000_000);
		Random rng = new Random(2);
		Player player = new Player(1_000_000_000L);
		maker.step(0, NO_CHANGE, rng);
		player.apply(maker.buy(player.id, "ruby", 60, 10_000, 0), true, "ruby");
		double pushed = maker.fairValue("ruby");
		assertTrue(pushed > 1_000);
		for (int step = 1; step <= 600; step++) {
			maker.step(step, NO_CHANGE, rng);
		}
		assertEquals(1_000, maker.fairValue("ruby"), 5);
		for (int step = 601; step <= 1_200; step++) {
			maker.step(step, Map.of("ruby", 1.5), rng);
		}
		assertEquals(1_500, maker.fairValue("ruby"), 10);
	}

	@Test
	void quotesNeverCrossAndRespectTheSpread() {
		MarketConfig cfg = new MarketConfig();
		MarketMaker maker = market(cfg, 5_000_000);
		Random rng = new Random(9);
		Player player = new Player(1_000_000_000L);
		for (int step = 0; step < 300; step++) {
			player.apply(maker.buy(player.id, "wheat", rng.nextInt(80), 400, step), true, "wheat");
			player.apply(maker.sell(player.id, "wheat", Math.min(player.held("wheat"), rng.nextInt(80)), 1, step), false, "wheat");
			player.pay(maker.step(step + 1, NO_CHANGE, rng));
			OrderBook book = maker.book("wheat");
			assertTrue(book.bestBid() == 0 || book.bestAsk() == 0 || book.bestBid() < book.bestAsk());
		}
		OrderBook book = maker.book("wheat");
		assertTrue(book.bestBid() < maker.fairValue("wheat") && book.bestAsk() > maker.fairValue("wheat"));
		assertEquals(cfg.quoteLevels, Math.min(cfg.quoteLevels, book.depth(false, 20).size()));
	}

	@Test
	void sameSeedSameMarket() {
		List<Long> a = run(21);
		List<Long> b = run(21);
		assertEquals(a, b);
		assertFalse(a.equals(run(22)));
	}

	private static List<Long> run(int seed) {
		MarketMaker maker = market(new MarketConfig(), 5_000_000);
		Random rng = new Random(seed);
		Player player = new Player(1_000_000_000L);
		List<Long> trace = new ArrayList<>();
		maker.step(0, NO_CHANGE, rng);
		player.apply(maker.buy(player.id, "ruby", 30, 100_000, 0), true, "ruby");
		maker.step(0, NO_CHANGE, rng);
		player.apply(maker.placeOrder(player.id, "ruby", false, 990, 20, 0), false, "ruby");
		for (int step = 1; step < 300; step++) {
			player.pay(maker.step(step, NO_CHANGE, rng));
			trace.add(maker.book("ruby").bestAsk());
			trace.add(player.coins);
		}
		return trace;
	}

	@Test
	void roleMixSetsWhichSideIsDeep() {
		MarketConfig cfg = new MarketConfig();
		MarketMaker maker = new MarketMaker(cfg);
		maker.addProduct("ruby", 1_000);
		maker.addTrader("Miner", Role.GATHERER, 5_000_000);
		maker.addTrader("Jeweller", Role.CRAFTER, 5_000_000);
		maker.step(0, NO_CHANGE, new Random(1));
		OrderBook book = maker.book("ruby");
		int asks = book.asks.stream().mapToInt(o -> o.quantity).sum();
		int bids = book.bids.stream().mapToInt(o -> o.quantity).sum();
		int size = maker.products.get("ruby").levelSize * cfg.quoteLevels;
		assertTrue(asks <= size && bids <= size);
		assertTrue(asks > 0 && bids > 0);
		assertTrue(book.asks.stream().allMatch(o -> o.npc) && book.bids.stream().allMatch(o -> o.npc));
	}

	@Test
	void orderLimitsAcrossProducts() {
		MarketConfig cfg = new MarketConfig();
		MarketMaker maker = market(cfg, 5_000_000);
		Player player = new Player(1_000_000_000L);
		maker.step(0, NO_CHANGE, new Random(1));
		int accepted = 0;
		String[] products = {"wheat", "ruby", "crown"};
		for (int i = 0; i < 30; i++) {
			String product = products[i % 3];
			PlaceResult result = maker.placeOrder(player.id, product, true, 1, 1, 0);
			if (result.accepted()) {
				accepted++;
			}
		}
		assertEquals(cfg.maxOpenOrdersTotal, accepted);
		assertEquals(cfg.maxOpenOrdersTotal, maker.openOrders(player.id));
	}
}
