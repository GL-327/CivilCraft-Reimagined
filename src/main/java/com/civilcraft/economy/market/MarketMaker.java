package com.civilcraft.economy.market;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.random.RandomGenerator;

/**
 * Named NPC traders that keep every product's order book liquid, plus the fair-value model behind their quotes.
 *
 * Why a player cannot farm it. Quotes hang at fair * (1 +/- halfSpread) and step away from fair by levelStep per
 * level; every level holds at most one levelSize of items, so the n-th item bought or sold costs at least
 * (n / levelSize) * levelStep more than the first. Trading moves fair value by flowImpact per levelSize, which is
 * no more than the levelStep walk and no more than the spread, so the price move a player causes never pays for the
 * spread and walk he already paid. Spread widening (volatility, inventory skew) only ever adds to that, and prices
 * round against the player. Resting player orders are only taken inside the spread and outside
 * fair * (1 -/+ restingEdge), by at most a small slice per step, for the same reason. Per-player window caps bound
 * how much one player can push the market in an hour. Fair value itself has no randomness, so there is nothing to
 * time: with the anchor held constant, every round trip loses coins.
 */
public final class MarketMaker {
	public enum Role {
		/** Mostly sells what it collects, buys a little. */
		GATHERER(1.0, 0.3, 0.6),
		/** Mostly buys raw goods, keeps little stock. */
		CRAFTER(0.3, 1.0, 0.3),
		MERCHANT(1.0, 1.0, 0.5);

		public final double askWeight;
		public final double bidWeight;
		/** Target stock as a share of the trader's per-product capacity. */
		public final double stockShare;

		Role(double askWeight, double bidWeight, double stockShare) {
			this.askWeight = askWeight;
			this.bidWeight = bidWeight;
			this.stockShare = stockShare;
		}
	}

	public static final class NpcTrader {
		public UUID id;
		public String name;
		public Role role;
		public long coins;
		public long coinTarget;
		/** Products this trader deals in; empty means all of them. */
		public List<String> products = new ArrayList<>();
		public Map<String, Integer> inventory = new LinkedHashMap<>();

		public boolean trades(String product) {
			return products.isEmpty() || products.contains(product);
		}

		public int stock(String product) {
			return inventory.getOrDefault(product, 0);
		}
	}

	public static final class Product {
		public String id;
		public long basePrice;
		/** Items per quote level: the unit that fair-value impact, depth and caps are measured in. */
		public int levelSize;
		public double anchor;
		public double fair;
		public double lastFair;
		public double volatility;
		public OrderBook book;
	}

	/** Items one player traded with the NPCs in the current window. */
	public static final class Quota {
		public long windowStart;
		public int bought;
		public int sold;
	}

	public Map<String, Product> products = new LinkedHashMap<>();
	public List<NpcTrader> traders = new ArrayList<>();
	public Map<String, Quota> quotas = new HashMap<>();
	private transient MarketConfig cfg;
	/** Names of traders that post no bids for now; set by whoever pauses the floor, never saved (so null after a load until it is set). */
	public transient Set<String> bidsPaused = Set.of();

	public MarketMaker(MarketConfig cfg) {
		this.cfg = cfg;
	}

	/** Re-attaches the config after loading saved state. */
	public void bind(MarketConfig cfg) {
		this.cfg = cfg;
		for (Product product : products.values()) {
			product.book.maxOpenPerPlayer = cfg.maxOpenOrdersPerProduct;
			product.book.feeBps = cfg.bazaarTaxBps;
			product.book.recentFillsKept = cfg.recentFillsKept;
		}
	}

	public boolean sells(String id) {
		return products.containsKey(id);
	}

	public Product addProduct(String id, long basePrice) {
		long size = cfg.levelValueCoins / Math.max(1, basePrice);
		return addProduct(id, basePrice, (int) Math.max(cfg.minLevelSize, Math.min(cfg.maxLevelSize, size)));
	}

	public Product addProduct(String id, long basePrice, int levelSize) {
		if (basePrice < 2 || levelSize < 1 || products.containsKey(id)) {
			throw new IllegalArgumentException("Bad product " + id);
		}
		Product product = new Product();
		product.id = id;
		product.basePrice = basePrice;
		product.levelSize = levelSize;
		product.anchor = basePrice;
		product.fair = basePrice;
		product.lastFair = basePrice;
		product.book = new OrderBook(id, cfg);
		products.put(id, product);
		for (NpcTrader trader : traders) {
			if (trader.trades(id)) {
				trader.inventory.put(id, targetStock(trader, product));
			}
		}
		return product;
	}

	public NpcTrader addTrader(String name, Role role, long coins, String... tradedProducts) {
		NpcTrader trader = new NpcTrader();
		trader.id = UUID.nameUUIDFromBytes(("npc:" + name).getBytes(StandardCharsets.UTF_8));
		trader.name = name;
		trader.role = role;
		trader.coins = coins;
		trader.coinTarget = coins;
		trader.products.addAll(List.of(tradedProducts));
		for (Product product : products.values()) {
			if (trader.trades(product.id)) {
				trader.inventory.put(product.id, targetStock(trader, product));
			}
		}
		traders.add(trader);
		return trader;
	}

	public OrderBook book(String product) {
		return require(product).book;
	}

	public double fairValue(String product) {
		return require(product).fair;
	}

	public int openOrders(UUID player) {
		int total = 0;
		for (Product product : products.values()) {
			total += product.book.openOrders(player);
		}
		return total;
	}

	/** Items this player can still buy from (buying = true) or sell to the NPC traders in the current window. */
	public int remainingQuota(UUID player, String product, boolean buying, long step) {
		return quotaLeft(player, require(product), buying, step);
	}

	public PlaceResult buy(UUID player, String product, int quantity, long worstPrice, long step) {
		Product p = require(product);
		PlaceResult result = p.book.instant(player, true, quantity, worstPrice, step, quotaLeft(player, p, true, step));
		settle(p, result.fills());
		return result;
	}

	public PlaceResult sell(UUID player, String product, int quantity, long worstPrice, long step) {
		Product p = require(product);
		PlaceResult result = p.book.instant(player, false, quantity, worstPrice, step, quotaLeft(player, p, false, step));
		settle(p, result.fills());
		return result;
	}

	public PlaceResult placeOrder(UUID player, String product, boolean buy, long price, int quantity, long step) {
		Product p = require(product);
		if (openOrders(player) >= cfg.maxOpenOrdersTotal) {
			return PlaceResult.reject("Too many open orders");
		}
		PlaceResult result = p.book.place(player, false, buy, price, quantity, step, quotaLeft(player, p, buy, step));
		settle(p, result.fills());
		return result;
	}

	/** Cancels one of the player's own orders; returns it (see {@link Order#escrowedCoins()}) or null if not found. */
	public Order cancelOrder(UUID player, String product, long orderId) {
		return require(product).book.cancel(player, orderId);
	}

	/**
	 * Advances every product by one market step: fair value, trader restocking, slow fills of resting player
	 * orders, and fresh quotes. {@code anchorMultipliers} maps product id to the external multiplier (season, war,
	 * crisis); a missing product counts as 1. Returns the fills that involve players, to be paid out by the caller.
	 */
	public List<Fill> step(long step, Map<String, Double> anchorMultipliers, RandomGenerator rng) {
		List<Fill> payouts = new ArrayList<>();
		List<Product> all = new ArrayList<>(products.values());
		for (Product product : all) {
			releaseQuotes(product);
		}
		quotas.values().removeIf(quota -> step - quota.windowStart >= cfg.windowSteps);
		if (cfg.coinRestockRate > 0) {
			for (NpcTrader trader : traders) {
				trader.coins += towards(trader.coins, trader.coinTarget, trader.coinTarget * cfg.coinRestockRate);
			}
		}
		// Rotate the start so the same product does not always get first pick of the traders' coins.
		int offset = all.isEmpty() ? 0 : (int) (step % all.size());
		for (int n = 0; n < all.size(); n++) {
			Product p = all.get((n + offset) % all.size());
			updateFair(p, anchorMultipliers.getOrDefault(p.id, 1.0));
			restock(p);
			List<NpcTrader> dealers = dealers(p, step);
			if (dealers.isEmpty()) {
				continue;
			}
			double[] halfSpreads = halfSpreads(p, dealers);
			fillResting(p, dealers, halfSpreads, step, rng, payouts);
			quote(p, dealers, halfSpreads, step, payouts);
		}
		return payouts;
	}

	private void updateFair(Product p, double multiplier) {
		p.anchor = Math.max(1, p.basePrice * multiplier);
		p.fair += (p.anchor - p.fair) * cfg.reversion;
		p.fair = clampFair(p, p.fair);
		double change = Math.abs(p.fair / p.lastFair - 1);
		p.volatility = p.volatility * cfg.volatilityDecay + change * (1 - cfg.volatilityDecay);
		p.lastFair = p.fair;
	}

	private double clampFair(Product p, double fair) {
		return Math.min(p.anchor * cfg.maxFairFactor, Math.max(p.anchor * cfg.minFairFactor, fair));
	}

	private void releaseQuotes(Product p) {
		for (Order order : p.book.removeNpcOrders()) {
			NpcTrader trader = trader(order.owner);
			if (order.buy) {
				trader.coins += order.escrowedCoins();
			} else {
				trader.inventory.merge(p.id, order.quantity, Integer::sum);
			}
		}
	}

	private void restock(Product p) {
		int cap = stockCap(p);
		for (NpcTrader trader : traders) {
			if (trader.trades(p.id)) {
				int stock = trader.stock(p.id);
				trader.inventory.put(p.id, stock + (int) towards(stock, targetStock(trader, p), Math.max(1, cap * cfg.restockRate)));
			}
		}
	}

	/** Moves a value towards its target by at most {@code maxMove}, rounded to whole units, never past the target. */
	private static long towards(long value, long target, double maxMove) {
		long move = Math.max(1, Math.round(maxMove));
		long gap = target - value;
		return Math.abs(gap) <= move ? gap : Long.signum(gap) * move;
	}

	private int stockCap(Product p) {
		return Math.max(1, (int) (p.levelSize * cfg.inventoryCapLevels));
	}

	private int targetStock(NpcTrader trader, Product p) {
		return (int) Math.round(stockCap(p) * trader.role.stockShare);
	}

	private List<NpcTrader> dealers(Product p, long step) {
		List<NpcTrader> result = new ArrayList<>();
		for (NpcTrader trader : traders) {
			if (trader.trades(p.id)) {
				result.add(trader);
			}
		}
		if (result.size() > 1) {
			Collections.rotate(result, (int) (step % result.size()));
		}
		return result;
	}

	/**
	 * Half-spread of the ask side [0] and the bid side [1]. Volatility widens both. Skew widens only the side the
	 * traders are short of (low stock: asks, glut: bids), so inventory pressure can never make a quote more
	 * generous than the base spread.
	 */
	private double[] halfSpreads(Product p, List<NpcTrader> dealers) {
		double base = cfg.halfSpread + Math.min(cfg.volatilitySpread * p.volatility, cfg.halfSpread * 2);
		double stock = 0;
		double target = 0;
		double cap = 0;
		for (NpcTrader trader : dealers) {
			stock += trader.stock(p.id);
			target += targetStock(trader, p);
			cap += stockCap(p);
		}
		double skew = Math.max(-1, Math.min(1, (stock - target) / cap));
		return new double[] {base + Math.max(0, -skew) * cfg.skewSpread, base + Math.max(0, skew) * cfg.skewSpread};
	}

	private static long askPrice(Product p, double halfSpread, double levelOffset) {
		return Math.max(2, (long) Math.ceil(p.fair * (1 + halfSpread + levelOffset)));
	}

	private static long bidPrice(Product p, double halfSpread, double levelOffset) {
		return (long) Math.floor(p.fair * (1 - halfSpread - levelOffset));
	}

	/**
	 * Takes slices of resting player orders that sit inside the spread but at least restingEdge beyond fair value.
	 * Orders better for the NPC than the quote are handled by the quotes themselves (they cross and fill at the
	 * NPC's price); orders worse than the edge never fill, which is what keeps this from being a cheaper way to trade.
	 */
	private void fillResting(Product p, List<NpcTrader> dealers, double[] halfSpreads, long step, RandomGenerator rng,
			List<Fill> out) {
		long ask = askPrice(p, halfSpreads[0], 0);
		long bid = bidPrice(p, halfSpreads[1], 0);
		double sellMax = p.fair * (1 - cfg.restingEdge);
		double buyMin = p.fair * (1 + cfg.restingEdge);
		int rate = Math.max(1, (int) (p.levelSize * cfg.fillRateLevels));
		List<Order> candidates = new ArrayList<>();
		for (Order order : p.book.bids) {
			if (!order.npc && order.price >= buyMin && order.price < ask) {
				candidates.add(order);
			}
		}
		for (Order order : p.book.asks) {
			if (!order.npc && order.price <= sellMax && order.price > bid) {
				candidates.add(order);
			}
		}
		for (Order order : candidates) {
			if (rng.nextDouble() >= cfg.fillChancePerStep) {
				continue;
			}
			// A player buy order is filled by an NPC selling, and the other way round.
			boolean npcSells = order.buy;
			List<NpcTrader> able = new ArrayList<>();
			for (NpcTrader trader : dealers) {
				boolean can = npcSells
						? trader.role.askWeight > 0 && trader.stock(p.id) > 0
						: trader.role.bidWeight > 0 && trader.coins >= order.price && trader.stock(p.id) < stockCap(p);
				if (can) {
					able.add(trader);
				}
			}
			if (able.isEmpty()) {
				continue;
			}
			NpcTrader trader = able.get(rng.nextInt(able.size()));
			int count = Math.min(Math.min(order.quantity, rate), quotaLeft(order.owner, p, order.buy, step));
			count = npcSells
					? Math.min(count, trader.stock(p.id))
					: (int) Math.min(Math.min(count, trader.coins / order.price), stockCap(p) - trader.stock(p.id));
			if (count <= 0) {
				continue;
			}
			if (npcSells) {
				trader.inventory.merge(p.id, -count, Integer::sum);
			} else {
				trader.coins -= order.price * count;
			}
			Fill fill = p.book.fillResting(order, trader.id, true, count, step);
			settle(p, List.of(fill));
			out.add(fill);
		}
	}

	/**
	 * Posts the ladder: levels of at most levelSize items split between the traders by role weight, priced
	 * rounded against the player. A trader quotes only what it actually holds, so quotes thin out and vanish
	 * as capital or stock runs dry. Quotes that cross a resting player order fill it at the NPC price.
	 */
	private void quote(Product p, List<NpcTrader> dealers, double[] halfSpreads, long step, List<Fill> out) {
		int[] askShares = apportion(p.levelSize, dealers, true);
		int[] bidShares = apportion(p.levelSize, dealers, false);
		List<Fill> fills = new ArrayList<>();
		for (int level = 0; level < cfg.quoteLevels; level++) {
			long price = askPrice(p, halfSpreads[0], level * cfg.levelStep);
			for (int i = 0; i < dealers.size(); i++) {
				NpcTrader trader = dealers.get(i);
				int count = Math.min(askShares[i], trader.stock(p.id));
				if (count > 0) {
					trader.inventory.merge(p.id, -count, Integer::sum);
					fills.addAll(p.book.place(trader.id, true, false, price, count, step).fills());
				}
			}
		}
		for (int level = 0; level < cfg.quoteLevels; level++) {
			long price = bidPrice(p, halfSpreads[1], level * cfg.levelStep);
			if (price < 1) {
				break;
			}
			for (int i = 0; i < dealers.size(); i++) {
				NpcTrader trader = dealers.get(i);
				int count = bidsPaused != null && bidsPaused.contains(trader.name) ? 0 : (int) Math.min(bidShares[i], trader.coins / price);
				if (count > 0) {
					trader.coins -= count * price;
					fills.addAll(p.book.place(trader.id, true, true, price, count, step).fills());
				}
			}
		}
		settle(p, fills);
		out.addAll(fills);
	}

	/** Splits {@code total} items between traders in proportion to their weights, whole items, largest remainder first. */
	private static int[] apportion(int total, List<NpcTrader> dealers, boolean ask) {
		int[] shares = new int[dealers.size()];
		double weights = 0;
		for (NpcTrader trader : dealers) {
			weights += ask ? trader.role.askWeight : trader.role.bidWeight;
		}
		if (weights <= 0) {
			return shares;
		}
		double[] remainders = new double[shares.length];
		int given = 0;
		for (int i = 0; i < shares.length; i++) {
			double exact = total * (ask ? dealers.get(i).role.askWeight : dealers.get(i).role.bidWeight) / weights;
			shares[i] = (int) exact;
			remainders[i] = exact - shares[i];
			given += shares[i];
		}
		for (; given < total; given++) {
			int best = 0;
			for (int i = 1; i < shares.length; i++) {
				if (remainders[i] > remainders[best]) {
					best = i;
				}
			}
			shares[best]++;
			remainders[best] = -1;
		}
		return shares;
	}

	/** Credits NPC sides, counts player volume against the window cap and pushes fair value by net flow. */
	private void settle(Product p, List<Fill> fills) {
		double bought = 0;
		double sold = 0;
		for (Fill fill : fills) {
			if (fill.buyerNpc()) {
				trader(fill.buyer()).inventory.merge(p.id, fill.quantity(), Integer::sum);
			}
			if (fill.sellerNpc()) {
				trader(fill.seller()).coins += fill.coins();
			}
			if (fill.sellerNpc() && !fill.buyerNpc()) {
				bought += fill.quantity();
				quota(fill.buyer(), p, fill.step()).bought += fill.quantity();
			} else if (fill.buyerNpc() && !fill.sellerNpc()) {
				sold += fill.quantity();
				quota(fill.seller(), p, fill.step()).sold += fill.quantity();
			}
		}
		if (bought > 0) {
			p.fair *= 1 + cfg.flowImpact * bought / p.levelSize;
		}
		if (sold > 0) {
			p.fair *= Math.max(0.5, 1 - cfg.flowImpact * sold / p.levelSize);
		}
		p.fair = clampFair(p, p.fair);
	}

	private Quota quota(UUID player, Product p, long step) {
		Quota quota = quotas.computeIfAbsent(player + "|" + p.id, key -> new Quota());
		if (step - quota.windowStart >= cfg.windowSteps) {
			quota.windowStart = step;
			quota.bought = 0;
			quota.sold = 0;
		}
		return quota;
	}

	private int quotaLeft(UUID player, Product p, boolean buying, long step) {
		Quota quota = quotas.get(player + "|" + p.id);
		int cap = Math.max(1, (int) (cfg.windowCapLevels * p.levelSize));
		if (quota == null || step - quota.windowStart >= cfg.windowSteps) {
			return cap;
		}
		return Math.max(0, cap - (buying ? quota.bought : quota.sold));
	}

	private NpcTrader trader(UUID id) {
		for (NpcTrader trader : traders) {
			if (trader.id.equals(id)) {
				return trader;
			}
		}
		throw new IllegalStateException("Unknown trader " + id);
	}

	private Product require(String id) {
		Product product = products.get(id);
		if (product == null) {
			throw new IllegalArgumentException("Unknown product " + id);
		}
		return product;
	}
}
