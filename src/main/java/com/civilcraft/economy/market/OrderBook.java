package com.civilcraft.economy.market;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Resting buy orders and sell offers for one product, price-time priority.
 * The book never touches balances: callers escrow coins or items before placing and pay out the returned fills
 * (see {@link PlaceResult} and {@link Fill}).
 */
public final class OrderBook {
	public static final int NO_CAP = Integer.MAX_VALUE;

	public String product;
	public int maxOpenPerPlayer;
	public int feeBps;
	public int recentFillsKept;
	public long nextOrderId = 1;
	/** Best price first, then oldest first. */
	public List<Order> bids = new ArrayList<>();
	/** Best (lowest) price first, then oldest first. */
	public List<Order> asks = new ArrayList<>();
	public List<Fill> recentFills = new ArrayList<>();

	public record Level(long price, int quantity, int orders) {
	}

	public OrderBook(String product, MarketConfig cfg) {
		this.product = product;
		this.maxOpenPerPlayer = cfg.maxOpenOrdersPerProduct;
		this.feeBps = cfg.bazaarTaxBps;
		this.recentFillsKept = cfg.recentFillsKept;
	}

	public PlaceResult place(UUID owner, boolean npc, boolean buy, long price, int quantity, long step) {
		return execute(owner, npc, buy, price, quantity, true, NO_CAP, step);
	}

	/**
	 * Limit order that matches what it can and rests the remainder. {@code npcAllowance} caps how many items
	 * a player order may take from NPC orders in this call (the market maker's per-window volume cap); an order
	 * that hits the cap while still crossing an NPC quote releases its remainder instead of resting.
	 */
	public PlaceResult place(UUID owner, boolean npc, boolean buy, long price, int quantity, long step, int npcAllowance) {
		return execute(owner, npc, buy, price, quantity, true, npcAllowance, step);
	}

	/** Walks the book up to {@code quantity} items without going past {@code worstPrice}; nothing rests. */
	public PlaceResult instant(UUID owner, boolean buy, int quantity, long worstPrice, long step, int npcAllowance) {
		return execute(owner, false, buy, worstPrice, quantity, false, npcAllowance, step);
	}

	private PlaceResult execute(UUID owner, boolean npc, boolean buy, long limit, int quantity, boolean rest,
			int npcAllowance, long step) {
		if (quantity <= 0 || limit <= 0) {
			return PlaceResult.reject("Invalid order");
		}
		if (rest && !npc && openOrders(owner) >= maxOpenPerPlayer) {
			return PlaceResult.reject("Too many open orders on this product");
		}
		long id = nextOrderId++;
		List<Order> opposite = buy ? asks : bids;
		List<Fill> fills = new ArrayList<>();
		int left = quantity;
		int npcLeft = npcAllowance;
		int i = 0;
		while (i < opposite.size() && left > 0) {
			Order resting = opposite.get(i);
			if (buy ? resting.price > limit : resting.price < limit) {
				break;
			}
			boolean capped = resting.npc && !npc;
			if (capped && npcLeft <= 0) {
				// Cannot skip past the best price, and an order that still crosses the NPC quote must not rest:
				// it would be filled at the next requote and slip past the volume cap.
				rest = false;
				break;
			}
			int count = Math.min(left, resting.quantity);
			if (capped) {
				count = Math.min(count, npcLeft);
				npcLeft -= count;
			}
			// An NPC quote is a standing offer, so a player crossing it always gets the NPC's price
			// (including a player order that the NPC's refreshed quote now crosses). Otherwise the older order sets it.
			long price = npc && !resting.npc ? limit : resting.price;
			long buyLimit = buy ? limit : resting.price;
			fills.add(makeFill(buy ? owner : resting.owner, buy ? resting.owner : owner,
					buy ? npc : resting.npc, buy ? resting.npc : npc,
					buy ? id : resting.id, buy ? resting.id : id,
					count, price, buyLimit, step));
			resting.quantity -= count;
			left -= count;
			if (resting.quantity == 0) {
				opposite.remove(i);
			}
		}
		recordFills(fills);

		Order restingOrder = null;
		long releaseCoins = 0;
		int releaseItems = 0;
		if (left > 0 && rest) {
			restingOrder = new Order();
			restingOrder.id = id;
			restingOrder.owner = owner;
			restingOrder.npc = npc;
			restingOrder.buy = buy;
			restingOrder.price = limit;
			restingOrder.quantity = left;
			restingOrder.originalQuantity = quantity;
			restingOrder.placedStep = step;
			insert(restingOrder);
		} else if (left > 0) {
			if (buy) {
				releaseCoins = left * limit;
			} else {
				releaseItems = left;
			}
		}
		return new PlaceResult(null, restingOrder, fills, buy ? limit * quantity : 0, buy ? 0 : quantity,
				releaseCoins, releaseItems);
	}

	private Fill makeFill(UUID buyer, UUID seller, boolean buyerNpc, boolean sellerNpc, long buyOrderId, long sellOrderId,
			int count, long price, long buyLimit, long step) {
		long coins = price * count;
		// Rounded up against the player selling. NPC sellers pay no tax.
		long fee = sellerNpc ? 0 : (coins * feeBps + 9_999) / 10_000;
		return new Fill(product, buyOrderId, sellOrderId, buyer, seller, buyerNpc, sellerNpc, count, price,
				(buyLimit - price) * count, fee, step);
	}

	/** Fills part of a resting order at its own price against a counterparty that is not on the book (used for slow NPC fills). */
	public Fill fillResting(Order resting, UUID counterparty, boolean counterpartyNpc, int count, long step) {
		if (count <= 0 || count > resting.quantity) {
			throw new IllegalArgumentException("Cannot fill " + count + " of " + resting.quantity);
		}
		long id = nextOrderId++;
		Fill fill = resting.buy
				? makeFill(resting.owner, counterparty, resting.npc, counterpartyNpc, resting.id, id, count, resting.price, resting.price, step)
				: makeFill(counterparty, resting.owner, counterpartyNpc, resting.npc, id, resting.id, count, resting.price, resting.price, step);
		resting.quantity -= count;
		if (resting.quantity == 0) {
			(resting.buy ? bids : asks).remove(resting);
		}
		recordFills(List.of(fill));
		return fill;
	}

	/** Removes a player's own order and returns it; its remaining escrow is {@link Order#escrowedCoins()} / {@link Order#escrowedItems()}. */
	public Order cancel(UUID owner, long orderId) {
		for (List<Order> side : List.of(bids, asks)) {
			for (int i = 0; i < side.size(); i++) {
				Order order = side.get(i);
				if (order.id == orderId && order.owner.equals(owner)) {
					side.remove(i);
					return order;
				}
			}
		}
		return null;
	}

	/** Removes every NPC order so the market maker can quote afresh. */
	public List<Order> removeNpcOrders() {
		List<Order> removed = new ArrayList<>();
		for (List<Order> side : List.of(bids, asks)) {
			for (int i = side.size() - 1; i >= 0; i--) {
				if (side.get(i).npc) {
					removed.add(side.remove(i));
				}
			}
		}
		return removed;
	}

	public int openOrders(UUID owner) {
		int count = 0;
		for (Order order : bids) {
			if (order.owner.equals(owner)) {
				count++;
			}
		}
		for (Order order : asks) {
			if (order.owner.equals(owner)) {
				count++;
			}
		}
		return count;
	}

	public List<Order> ordersOf(UUID owner) {
		List<Order> result = new ArrayList<>();
		for (Order order : bids) {
			if (order.owner.equals(owner)) {
				result.add(order);
			}
		}
		for (Order order : asks) {
			if (order.owner.equals(owner)) {
				result.add(order);
			}
		}
		return result;
	}

	/** Highest bid, or 0 when there is none. */
	public long bestBid() {
		return bids.isEmpty() ? 0 : bids.get(0).price;
	}

	/** Lowest ask, or 0 when there is none. */
	public long bestAsk() {
		return asks.isEmpty() ? 0 : asks.get(0).price;
	}

	/** Aggregated price levels for a menu, best first. */
	public List<Level> depth(boolean buySide, int maxLevels) {
		List<Level> levels = new ArrayList<>();
		long price = 0;
		int quantity = 0;
		int orders = 0;
		for (Order order : buySide ? bids : asks) {
			if (orders > 0 && order.price != price) {
				levels.add(new Level(price, quantity, orders));
				if (levels.size() == maxLevels) {
					return levels;
				}
				quantity = 0;
				orders = 0;
			}
			price = order.price;
			quantity += order.quantity;
			orders++;
		}
		if (orders > 0 && levels.size() < maxLevels) {
			levels.add(new Level(price, quantity, orders));
		}
		return levels;
	}

	/** Cost in coins of buying {@code quantity} items right now, or -1 if the book is too thin. */
	public long instantBuyCost(int quantity) {
		return walkCost(asks, quantity);
	}

	/** Coins received (before tax) for selling {@code quantity} items right now, or -1 if the book is too thin. */
	public long instantSellProceeds(int quantity) {
		return walkCost(bids, quantity);
	}

	private static long walkCost(List<Order> side, int quantity) {
		long total = 0;
		int left = quantity;
		for (Order order : side) {
			int count = Math.min(left, order.quantity);
			total += count * order.price;
			left -= count;
			if (left == 0) {
				return total;
			}
		}
		return -1;
	}

	/** The last fills, oldest first. */
	public List<Fill> recentFills() {
		return recentFills;
	}

	private void insert(Order order) {
		List<Order> side = order.buy ? bids : asks;
		int index = side.size();
		// Walk back past every order this one does not beat, so equal prices keep arrival order.
		while (index > 0 && (order.buy ? side.get(index - 1).price < order.price : side.get(index - 1).price > order.price)) {
			index--;
		}
		side.add(index, order);
	}

	private void recordFills(List<Fill> fills) {
		recentFills.addAll(fills);
		int excess = recentFills.size() - recentFillsKept;
		if (excess > 0) {
			recentFills.subList(0, excess).clear();
		}
	}
}
