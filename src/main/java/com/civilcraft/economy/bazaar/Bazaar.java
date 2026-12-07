package com.civilcraft.economy.bazaar;

import com.civilcraft.core.data.JsonStore;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.MarketMakerService;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import com.civilcraft.economy.market.Fill;
import com.civilcraft.economy.market.MarketMaker;
import com.civilcraft.economy.market.Order;
import com.civilcraft.economy.market.OrderBook;
import com.civilcraft.economy.market.PlaceResult;
import com.civilcraft.politics.Taxes;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Coins and items of the order book. Every coin a buyer escrows, and every coin a fill pays out before the seller
 * claims it, sits in the "bazaar" treasury account; items escrowed by sellers and bought by buyers are plain counts
 * here (the menu removes them from, and hands them to, real inventories). Fills reach players through claims, which
 * are saved with the rest of the state, so an offline player or a restart loses nothing.
 */
public final class Bazaar {
	/** Everything owed to one player. Refunds are untaxed, proceeds pay the sales tax when claimed. */
	public static final class Claim {
		public long refund;
		public long proceeds;
		public Map<String, Integer> items = new HashMap<>();

		public boolean isEmpty() {
			return refund == 0 && proceeds == 0 && items.isEmpty();
		}
	}

	static class State {
		Map<UUID, Claim> claims = new HashMap<>();
		/** Items players sold to the market, by product and epoch day, for the scarcity pressure. */
		Map<String, Integer> sold = new HashMap<>();
	}

	/** What a trade did: an error to show the player, or the items and coins moved (coins before sales tax). */
	public record Outcome(String error, int items, long coins, Order resting) {
		static Outcome fail(String error) {
			return new Outcome(error, 0, 0, null);
		}

		public boolean ok() {
			return error == null;
		}
	}

	public record Paid(long refund, long proceeds, long tax) {
		public long total() {
			return refund + proceeds - tax;
		}
	}

	private static final JsonStore<State> STORE = JsonStore.open("bazaar.json", State.class, State::new);
	private static final Treasury ESCROW = Treasury.account("bazaar");
	private static final int KEEP_DAYS = 5;
	public static final int MAX_QUANTITY = 100_000;
	public static final long MAX_PRICE = Coins.MAX_BALANCE / MAX_QUANTITY;

	/** Tells a player something happened to an order of theirs; the server wires this up. */
	public static BiConsumer<UUID, String> notifier = (player, text) -> {
	};

	private Bazaar() {
	}

	private static MarketMaker maker() {
		return MarketMakerService.maker();
	}

	public static Claim claim(UUID player) {
		Claim claim = STORE.get().claims.get(player);
		return claim == null ? new Claim() : claim;
	}

	private static Claim claimFor(UUID player) {
		STORE.markDirty();
		return STORE.get().claims.computeIfAbsent(player, id -> new Claim());
	}

	/** Buys now at up to the price that walks {@code quantity} items deep into the asks. */
	public static Outcome buyNow(UUID player, String product, int quantity) {
		OrderBook book = maker().book(product);
		long cost = book.instantBuyCost(quantity);
		if (quantity <= 0 || cost < 0) {
			return Outcome.fail("Only " + stockForSale(book) + " for sale right now.");
		}
		long worst = worstPrice(book.asks, quantity);
		if (!ESCROW.collectFrom(player, worst * quantity, Reason.BAZAAR, "buy " + product)) {
			return Outcome.fail("You need " + (worst * quantity) + " coins in your purse.");
		}
		PlaceResult result = maker().buy(player, product, quantity, worst, MarketMakerService.marketStep());
		long spent = result.filledCoins();
		process(player, product, result);
		return new Outcome(null, result.filledQuantity(), spent, null);
	}

	public static Outcome sellNow(UUID player, String product, int quantity) {
		OrderBook book = maker().book(product);
		if (quantity <= 0 || book.instantSellProceeds(quantity) < 0) {
			return Outcome.fail("Nobody is buying that many right now.");
		}
		PlaceResult result = maker().sell(player, product, quantity, worstPrice(book.bids, quantity), MarketMakerService.marketStep());
		long gross = result.filledCoins();
		process(player, product, result);
		return new Outcome(null, result.filledQuantity(), gross, null);
	}

	/** Bounds that keep price times quantity inside a purse, so the escrow sum can never wrap around to a small number. */
	private static boolean sane(long price, int quantity) {
		return price > 0 && price <= MAX_PRICE && quantity > 0 && quantity <= MAX_QUANTITY;
	}

	/** The caller has already taken the items; a rejected offer is returned as an error and the items are the caller's again. */
	public static Outcome placeSellOffer(UUID player, String product, long price, int quantity) {
		if (!sane(price, quantity)) {
			return Outcome.fail("Invalid order");
		}
		PlaceResult result = maker().placeOrder(player, product, false, price, quantity, MarketMakerService.marketStep());
		if (!result.accepted()) {
			return Outcome.fail(result.rejected());
		}
		process(player, product, result);
		return new Outcome(null, result.filledQuantity(), result.filledCoins(), result.resting());
	}

	public static Outcome placeBuyOrder(UUID player, String product, long price, int quantity) {
		if (!sane(price, quantity)) {
			return Outcome.fail("Invalid order");
		}
		long escrow = price * quantity;
		if (!ESCROW.collectFrom(player, escrow, Reason.BAZAAR, "order " + product)) {
			return Outcome.fail("You need " + escrow + " coins in your purse to back this order.");
		}
		PlaceResult result = maker().placeOrder(player, product, true, price, quantity, MarketMakerService.marketStep());
		if (!result.accepted()) {
			ESCROW.payTo(player, escrow, Reason.BAZAAR, "order refused");
			return Outcome.fail(result.rejected());
		}
		process(player, product, result);
		return new Outcome(null, result.filledQuantity(), result.filledCoins(), result.resting());
	}

	/** Takes the order off the book; what it still held waits in the player's claim. */
	public static boolean cancel(UUID player, String product, long orderId) {
		Order order = maker().cancelOrder(player, product, orderId);
		if (order == null) {
			return false;
		}
		Claim claim = claimFor(player);
		claim.refund += order.escrowedCoins();
		if (order.escrowedItems() > 0) {
			claim.items.merge(product, order.escrowedItems(), Integer::sum);
		}
		return true;
	}

	/** Pays out the coins owed to the player; items are handed over by the caller through {@link #itemsTaken}. */
	public static Paid claimCoins(UUID player) {
		Claim claim = STORE.get().claims.get(player);
		if (claim == null || claim.refund + claim.proceeds == 0) {
			return new Paid(0, 0, 0);
		}
		long refund = claim.refund;
		long proceeds = claim.proceeds;
		if (!ESCROW.payTo(player, refund + proceeds, Reason.BAZAAR, "claim")) {
			return new Paid(0, 0, 0);
		}
		claim.refund = 0;
		claim.proceeds = 0;
		long tax = Taxes.onSale(player, proceeds, Taxes.Kind.SALES);
		prune(player, claim);
		return new Paid(refund, proceeds, tax);
	}

	public static void itemsTaken(UUID player, String product, int count) {
		Claim claim = STORE.get().claims.get(player);
		if (claim == null || count <= 0) {
			return;
		}
		claim.items.computeIfPresent(product, (id, left) -> left > count ? left - count : null);
		prune(player, claim);
	}

	/** Pays out fills that happened without the player present: slow NPC fills and requotes. */
	public static void settle(List<Fill> fills) {
		for (Fill fill : fills) {
			apply(fill);
		}
	}

	/** Items players sold to the market over the last {@code days} days. */
	public static int soldRecently(String product, int days) {
		long today = day();
		int total = 0;
		for (int i = 0; i < days; i++) {
			total += STORE.get().sold.getOrDefault(product + "|" + (today - i), 0);
		}
		return total;
	}

	public static void prune() {
		long oldest = day() - KEEP_DAYS;
		if (STORE.get().sold.keySet().removeIf(key -> Long.parseLong(key.substring(key.indexOf('|') + 1)) < oldest)) {
			STORE.markDirty();
		}
	}

	private static void process(UUID player, String product, PlaceResult result) {
		settle(result.fills());
		Claim claim = claimFor(player);
		claim.refund += result.releaseCoins();
		if (result.releaseItems() > 0) {
			claim.items.merge(product, result.releaseItems(), Integer::sum);
		}
	}

	private static void apply(Fill fill) {
		if (fill.buyerNpc() && fill.sellerNpc()) {
			return;
		}
		String product = fill.product();
		if (fill.buyerNpc()) {
			MarketMakerService.npcAccount(fill.buyer()).transferTo(ESCROW, fill.coins(), Reason.BAZAAR, product);
		} else {
			Claim buyer = claimFor(fill.buyer());
			buyer.items.merge(product, fill.quantity(), Integer::sum);
			buyer.refund += fill.buyerRefund();
			notifier.accept(fill.buyer(), "&aBought &f" + fill.quantity() + " " + product + " &afor &6" + (fill.coins()) + "&a. Claim it at the Bazaar.");
		}
		if (fill.sellerNpc()) {
			ESCROW.transferTo(MarketMakerService.npcAccount(fill.seller()), fill.coins(), Reason.BAZAAR, product);
			return;
		}
		ESCROW.take(fill.fee(), Reason.BAZAAR_FEE, product);
		claimFor(fill.seller()).proceeds += fill.sellerProceeds();
		STORE.get().sold.merge(product + "|" + day(), fill.quantity(), Integer::sum);
		notifier.accept(fill.seller(), "&aSold &f" + fill.quantity() + " " + product + " &afor &6" + fill.sellerProceeds() + "&a. Claim it at the Bazaar.");
	}

	private static void prune(UUID player, Claim claim) {
		if (claim.isEmpty()) {
			STORE.get().claims.remove(player);
		}
		STORE.markDirty();
	}

	private static long worstPrice(List<Order> side, int quantity) {
		int left = quantity;
		for (Order order : side) {
			left -= order.quantity;
			if (left <= 0) {
				return order.price;
			}
		}
		return side.isEmpty() ? 1 : side.get(side.size() - 1).price;
	}

	public static int stockForSale(OrderBook book) {
		int total = 0;
		for (Order order : book.asks) {
			total += order.quantity;
		}
		return total;
	}

	private static long day() {
		return MarketMakerService.clock.getAsLong() / 86_400_000L;
	}

}
