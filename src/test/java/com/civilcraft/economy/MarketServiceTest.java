package com.civilcraft.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.core.config.Config;
import com.civilcraft.core.data.JsonStore;
import com.civilcraft.economy.bazaar.Bazaar;
import com.civilcraft.economy.bazaar.Products;
import com.civilcraft.economy.market.MarketMaker.NpcTrader;
import com.civilcraft.economy.market.Order;
import com.civilcraft.economy.stocks.Listings;
import com.civilcraft.economy.stocks.Stocks;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The market logic wired to real coin accounts, run on a fake clock. */
class MarketServiceTest {
	private static final long START = 1_800_000_000_000L;
	private static final String[] PRODUCTS = {"enchanted_iron", "feral_essence", "brine_scale", "enchanted_diamond", "rift_shard", "refined_iron"};

	@TempDir
	Path dir;

	private long now;
	private final Random rng = new Random(11);
	/** Items players carry. */
	private final Map<UUID, Map<String, Integer>> held = new HashMap<>();

	@BeforeAll
	static void loadClasses() throws ClassNotFoundException {
		for (Class<?> type : List.of(Coins.class, Treasury.class, Ledger.class, MarketMakerService.class, Bazaar.class, Stocks.class,
				com.civilcraft.politics.Government.class)) {
			Class.forName(type.getName());
		}
	}

	@BeforeEach
	void start() {
		now = START;
		Config.get().startingPurse = 0;
		Ledger.clock = () -> now;
		MarketMakerService.clock = () -> now;
		MarketMakerService.random = new Random(5);
		MarketMakerService.announcer = text -> {
		};
		MarketMakerService.clearPressure();
		JsonStore.loadAll(dir);
		Ledger.start(dir);
		MarketMakerService.ready();
	}

	/** A world saved before the mod gained an ore knew nothing of it, and every step of the market failed from then on. */
	@Test
	void aSavedMarketTakesInWhatWasAddedToTheModSince() {
		var state = MarketMakerService.STORE.get();
		state.maker = com.civilcraft.core.data.Json.GSON.fromJson(com.civilcraft.core.data.Json.GSON.toJson(state.maker), com.civilcraft.economy.market.MarketMaker.class);
		var products = state.maker.products;
		String late = products.keySet().stream().toList().getLast();
		products.remove(late);
		MarketMakerService.ready();
		MarketMakerService.step(3);
		assertTrue(MarketMakerService.STORE.get().maker.sells(late));
	}

	@AfterEach
	void stop() {
		Ledger.stop();
		JsonStore.unloadAll();
		Ledger.clock = System::currentTimeMillis;
		MarketMakerService.clock = System::currentTimeMillis;
	}

	private UUID player(long coins) {
		UUID id = UUID.randomUUID();
		Coins.give(id, coins, Reason.ADMIN, "test");
		return id;
	}

	private void advance(int marketSteps) {
		for (int i = 0; i < marketSteps; i++) {
			now += MarketMakerService.MARKET_MILLIS;
			MarketMakerService.catchUp();
		}
	}

	private int carried(UUID id, String product) {
		return held.getOrDefault(id, Map.of()).getOrDefault(product, 0);
	}

	private void add(UUID id, String product, int n) {
		held.computeIfAbsent(id, k -> new HashMap<>()).merge(product, n, Integer::sum);
	}

	/** What the menu does after every action: collect the coins and move claimed items into the player's inventory. */
	private void deliver(UUID id) {
		Bazaar.claimCoins(id);
		for (Map.Entry<String, Integer> entry : new ArrayList<>(Bazaar.claim(id).items.entrySet())) {
			add(id, entry.getKey(), entry.getValue());
			Bazaar.itemsTaken(id, entry.getKey(), entry.getValue());
		}
	}

	/** Items the player owns anywhere: carried, waiting to be claimed, or held in resting offers. */
	private int owned(UUID id, String product) {
		int total = carried(id, product) + Bazaar.claim(id).items.getOrDefault(product, 0);
		for (Order order : MarketMakerService.maker().book(product).ordersOf(id)) {
			total += order.escrowedItems();
		}
		return total;
	}

	private void assertLedgerSound() {
		long accounts = Coins.sum() + Treasury.sum();
		assertEquals(accounts, Ledger.supply());
		long net = 0;
		for (Reason reason : Reason.values()) {
			net += Ledger.created(reason, 7) - Ledger.destroyed(reason, 7);
		}
		assertEquals(accounts, net);
		long orderCoins = 0;
		long claimed = 0;
		for (Products.Product product : Products.all()) {
			for (Order order : MarketMakerService.maker().book(product.id()).bids) {
				if (!order.npc) {
					orderCoins += order.escrowedCoins();
				}
			}
		}
		for (UUID id : held.keySet()) {
			claimed += Bazaar.claim(id).refund + Bazaar.claim(id).proceeds;
		}
		assertEquals(orderCoins + claimed, Treasury.account("bazaar").balance());
		for (NpcTrader trader : MarketMakerService.maker().traders) {
			long inBook = 0;
			for (Products.Product product : Products.all()) {
				for (Order order : MarketMakerService.maker().book(product.id()).bids) {
					if (order.npc && order.owner.equals(trader.id)) {
						inBook += order.escrowedCoins();
					}
				}
			}
			assertTrue(trader.coins >= 0 && trader.inventory.values().stream().allMatch(n -> n >= 0));
			assertEquals(trader.coins + inBook, MarketMakerService.npcAccount(trader.name).balance(), trader.name);
		}
	}

	private void randomAction(UUID id) {
		String product = PRODUCTS[rng.nextInt(PRODUCTS.length)];
		var book = MarketMakerService.maker().book(product);
		double fair = MarketMakerService.maker().fairValue(product);
		switch (rng.nextInt(7)) {
			case 0, 1 -> {
				int before = owned(id, product);
				boolean wash = !book.ordersOf(id).isEmpty();
				Bazaar.Outcome out = Bazaar.buyNow(id, product, 1 + rng.nextInt(30));
				deliver(id);
				// A buy that meets the player's own resting offer trades with itself, which moves no items overall.
				if (!wash) {
					assertEquals(before + (out.ok() ? out.items() : 0), owned(id, product));
				}
			}
			case 2 -> {
				int n = Math.min(carried(id, product), 1 + rng.nextInt(30));
				if (n > 0) {
					boolean wash = !book.ordersOf(id).isEmpty();
					add(id, product, -n);
					int before = owned(id, product) + n;
					Bazaar.Outcome out = Bazaar.sellNow(id, product, n);
					if (!out.ok()) {
						add(id, product, n);
					}
					deliver(id);
					if (!wash) {
						assertEquals(before - (out.ok() ? out.items() : 0), owned(id, product));
					}
				}
			}
			case 3 -> {
				Bazaar.placeBuyOrder(id, product, Math.max(1, Math.round(fair * (0.85 + rng.nextDouble() * 0.3))), 1 + rng.nextInt(20));
				deliver(id);
			}
			case 4 -> {
				int n = Math.min(carried(id, product), 1 + rng.nextInt(20));
				if (n > 0) {
					add(id, product, -n);
					if (!Bazaar.placeSellOffer(id, product, Math.max(2, Math.round(fair * (0.85 + rng.nextDouble() * 0.3))), n).ok()) {
						add(id, product, n);
					}
					deliver(id);
				}
			}
			case 5 -> {
				List<Order> mine = book.ordersOf(id);
				if (!mine.isEmpty()) {
					Bazaar.cancel(id, product, mine.get(rng.nextInt(mine.size())).id);
				}
				deliver(id);
			}
			default -> deliver(id);
		}
	}

	@Test
	void theCatalogHasSeventyProductsAndTheOresOfTheCopies() {
		assertEquals(70, Products.all().stream().filter(product -> product.category() != Products.Category.COPIES).count());
		assertEquals(Products.all().size(), MarketMakerService.maker().products.size());
	}

	@Test
	void coinsAndItemsAreConservedUnderRandomPlay() {
		List<UUID> players = new ArrayList<>();
		for (int i = 0; i < 8; i++) {
			players.add(player(3_000_000));
		}
		for (int step = 0; step < 1_500; step++) {
			advance(1);
			for (int a = 0; a < 6; a++) {
				randomAction(players.get(rng.nextInt(players.size())));
			}
			if (step % 100 == 0) {
				assertLedgerSound();
			}
		}
		assertLedgerSound();
	}

	@Test
	void playersCannotProfitFromTheMarketWithPressureHeldConstant() {
		List<UUID> players = new ArrayList<>();
		long total = 0;
		for (int i = 0; i < 10; i++) {
			players.add(player(2_000_000));
			total += 2_000_000;
		}
		for (int step = 0; step < 2_500; step++) {
			advance(1);
			for (int a = 0; a < 8; a++) {
				randomAction(players.get(rng.nextInt(players.size())));
			}
		}
		for (UUID id : players) {
			for (String product : PRODUCTS) {
				for (Order order : new ArrayList<>(MarketMakerService.maker().book(product).ordersOf(id))) {
					Bazaar.cancel(id, product, order.id);
				}
			}
			deliver(id);
		}
		for (int round = 0; round < 500; round++) {
			advance(1);
			for (UUID id : players) {
				for (String product : PRODUCTS) {
					int n = carried(id, product);
					if (n > 0) {
						add(id, product, -n);
						Bazaar.Outcome out = Bazaar.sellNow(id, product, Math.min(n, 25));
						add(id, product, n - (out.ok() ? Math.min(n, 25) : 0));
						if (out.ok() && out.items() < Math.min(n, 25)) {
							add(id, product, Math.min(n, 25) - out.items());
						}
						deliver(id);
					}
				}
			}
		}
		long after = 0;
		for (UUID id : players) {
			after += Coins.purse(id);
		}
		assertTrue(after <= total, "players ended with " + after + " from " + total);
		assertLedgerSound();
	}

	@Test
	void anOrderWhoseTotalWouldOverflowIsRefused() {
		UUID buyer = player(1_000);
		advance(3);
		long escrow = Treasury.account("bazaar").balance();
		// 2^48 x 2^16 wraps to zero in a long: such an order used to cost nothing and still bought.
		assertFalse(Bazaar.placeBuyOrder(buyer, "enchanted_iron", 1L << 48, 1 << 16).ok());
		assertFalse(Bazaar.placeBuyOrder(buyer, "enchanted_iron", Bazaar.MAX_PRICE + 1, 1).ok());
		assertFalse(Bazaar.placeSellOffer(buyer, "enchanted_iron", 1L << 48, 1 << 16).ok());
		assertEquals(1_000, Coins.purse(buyer));
		assertEquals(escrow, Treasury.account("bazaar").balance());
		assertTrue(Bazaar.claim(buyer).items.isEmpty());
	}

	@Test
	void aRestartKeepsOrdersAndClaims() {
		UUID buyer = player(5_000_000);
		UUID seller = player(0);
		add(seller, "enchanted_iron", 50);
		advance(3);
		double fair = MarketMakerService.maker().fairValue("enchanted_iron");
		long price = Math.round(fair * 0.9);
		assertTrue(Bazaar.placeBuyOrder(buyer, "enchanted_iron", price, 30).ok());
		add(seller, "enchanted_iron", -20);
		assertTrue(Bazaar.placeSellOffer(seller, "enchanted_iron", price, 20).ok());
		Bazaar.placeBuyOrder(buyer, "enchanted_iron", Math.round(fair * 0.5), 5);
		String claimsBefore = Bazaar.claim(buyer).items + "/" + Bazaar.claim(buyer).refund + "/" + Bazaar.claim(seller).proceeds;
		int ordersBefore = MarketMakerService.maker().book("enchanted_iron").ordersOf(buyer).size();
		long escrow = Treasury.account("bazaar").balance();

		JsonStore.saveAll();
		JsonStore.loadAll(dir);
		MarketMakerService.ready();

		assertEquals(claimsBefore, Bazaar.claim(buyer).items + "/" + Bazaar.claim(buyer).refund + "/" + Bazaar.claim(seller).proceeds);
		assertEquals(ordersBefore, MarketMakerService.maker().book("enchanted_iron").ordersOf(buyer).size());
		assertEquals(escrow, Treasury.account("bazaar").balance());
		for (Order order : MarketMakerService.maker().book("enchanted_iron").ordersOf(buyer)) {
			assertTrue(Bazaar.cancel(buyer, "enchanted_iron", order.id));
		}
		deliver(buyer);
		deliver(seller);
		assertEquals(carried(seller, "enchanted_iron"), owned(seller, "enchanted_iron"));
		assertLedgerSound();
	}

	@Test
	void catchUpAfterDowntimeIsBounded() {
		long step = MarketMakerService.marketStep();
		now += 7L * 24 * 3_600_000;
		MarketMakerService.catchUp();
		assertEquals(step + MarketMakerService.MAX_MARKET_CATCH_UP, MarketMakerService.marketStep());
		MarketMakerService.catchUp();
		assertEquals(step + MarketMakerService.MAX_MARKET_CATCH_UP, MarketMakerService.marketStep());
	}

	@Test
	void signalsMoveTickersTheRightWay() {
		double[] result = new double[2];
		for (int run = 0; run < 2; run++) {
			MarketMakerService.signal("slayer_kills", run == 0 ? 2.5 : 0.4);
			MarketMakerService.random = new Random(9);
			for (int i = 0; i < 600; i++) {
				MarketMakerService.signal("slayer_kills", run == 0 ? 2.5 : 0.4);
				now += MarketMakerService.STOCK_MILLIS;
				MarketMakerService.catchUp();
			}
			result[run] = MarketMakerService.stocks().ticker("ALT").price;
			MarketMakerService.stocks().ticker("ALT").price = 2_500;
		}
		assertTrue(result[0] > result[1] * 1.2, result[0] + " vs " + result[1]);
	}

	@Test
	void stockTradesMoveRealCoinsAndDividendsComeFromTheFeePool() {
		UUID holder = player(5_000_000);
		assertFalse(Stocks.buy(holder, "CBT", 20).error() != null);
		assertTrue(Stocks.buy(holder, "SHRD", 400).ok());
		assertLedgerSound();
		assertTrue(Stocks.pool().balance() > 0);
		long pool = Stocks.pool().balance();
		long before = Coins.purse(holder);
		long paid = Stocks.payDividends();
		assertTrue(paid > 0 && paid <= pool);
		assertEquals(before + paid, Coins.purse(holder));
		assertEquals(pool - paid, Stocks.pool().balance());
		assertTrue(Stocks.sell(holder, "CBT", 20).ok());
		assertTrue(MarketMakerService.npcAccount(MarketMakerService.HALDEN).balance() >= 0);
		assertLedgerSound();
		assertEquals(0, Stocks.held(holder, "CBT"));
		assertTrue(Listings.ALL.size() == 13);
	}
}
