package com.civilcraft.economy.stocks;

import com.civilcraft.core.data.JsonStore;
import com.civilcraft.economy.Coins;
import com.civilcraft.economy.MarketMakerService;
import com.civilcraft.economy.Reason;
import com.civilcraft.economy.Treasury;
import com.civilcraft.economy.market.StockMarket;
import com.civilcraft.economy.market.StockMarket.Trade;
import com.civilcraft.economy.stocks.Listings.Listing;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Players trading against the brokers. The broker's coins are its own treasury account, so a buy moves coins from the
 * purse to the broker (fee to the Exchange Fee Pool) and a sell the other way; the broker pays only what it holds,
 * and trades at most a daily number of shares per side.
 */
public final class Stocks {
	public static final class Position {
		public int shares;
		/** Coins paid for the shares still held, fees included. */
		public long cost;
	}

	static class State {
		Map<UUID, Map<String, Position>> positions = new HashMap<>();
		/** Shares the brokers traded, by ticker, side and epoch day. */
		Map<String, Integer> traded = new HashMap<>();
	}

	public record Outcome(String error, int shares, long coins, long fee) {
		static Outcome fail(String error) {
			return new Outcome(error, 0, 0, 0);
		}

		public boolean ok() {
			return error == null;
		}
	}

	private static final JsonStore<State> STORE = JsonStore.open("stocks.json", State.class, State::new);
	/** The Treasury's own holder id: a Treasury Backstop buys shares under it, and its dividends go back to the Treasury. */
	public static final UUID TREASURY = UUID.nameUUIDFromBytes("civilcraft:treasury".getBytes());
	private static final int STOCK_DAILY_SHARES = 2_000;
	private static final int CRYPTO_DAILY_COINS = 50_000;

	private static boolean halted;

	private Stocks() {
	}

	/** While halted nobody trades: a Trading Halt closes the Exchange. */
	public static void setHalted(boolean closed) {
		halted = closed;
	}

	public static boolean halted() {
		return halted;
	}

	/**
	 * Spends up to {@code budget} of the Treasury on the stock listings, an equal share on each, and holds what it
	 * buys under {@link #TREASURY}. Daily broker limits can leave some of the budget unspent. Returns what was spent.
	 */
	public static long buyForTreasury(long budget) {
		List<Listing> listings = new ArrayList<>();
		for (Listing listing : Listings.ALL) {
			if (!listing.crypto()) {
				listings.add(listing);
			}
		}
		long share = Math.min(budget, Treasury.national().balance()) / listings.size();
		long spent = 0;
		if (share <= 0) {
			return 0;
		}
		StockMarket market = MarketMakerService.stocks();
		for (Listing listing : listings) {
			int allowed = dailyLeft(listing, true);
			Trade trade = market.buy(listing.symbol(), allowed, held(TREASURY, listing.symbol()), share);
			if (trade.shares() == 0) {
				continue;
			}
			long gross = trade.coins() - trade.fee();
			if (!Treasury.national().transferTo(broker(listing), gross, Reason.STOCKS, "backstop " + listing.symbol())
					|| !Treasury.national().transferTo(pool(), trade.fee(), Reason.STOCKS, "fee " + listing.symbol())) {
				throw new IllegalStateException("Treasury changed during a backstop");
			}
			Position position = STORE.get().positions.computeIfAbsent(TREASURY, id -> new HashMap<>()).computeIfAbsent(listing.symbol(), id -> new Position());
			position.shares += trade.shares();
			position.cost += trade.coins();
			STORE.get().traded.merge(key(listing, true), trade.shares(), Integer::sum);
			spent += trade.coins();
		}
		STORE.markDirty();
		return spent;
	}

	/** Sells everything the Treasury holds back to the brokers, within their daily limits. Returns the coins received. */
	public static long sellForTreasury() {
		long received = 0;
		for (String symbol : List.copyOf(positions(TREASURY).keySet())) {
			Listing listing = Listings.get(symbol);
			int allowed = sellLimit(listing, TREASURY, held(TREASURY, symbol));
			Trade trade = MarketMakerService.stocks().sell(symbol, allowed, held(TREASURY, symbol));
			if (trade.shares() == 0) {
				continue;
			}
			if (!broker(listing).transferTo(Treasury.national(), trade.coins(), Reason.STOCKS, "sell " + symbol)
					|| !broker(listing).transferTo(pool(), trade.fee(), Reason.STOCKS, "fee " + symbol)) {
				throw new IllegalStateException("Broker changed during a Treasury sale");
			}
			Position position = position(TREASURY, symbol);
			long costOut = position.cost * trade.shares() / position.shares;
			position.shares -= trade.shares();
			position.cost -= costOut;
			if (position.shares == 0) {
				STORE.get().positions.get(TREASURY).remove(symbol);
			}
			STORE.get().traded.merge(key(listing, false), trade.shares(), Integer::sum);
			received += trade.coins();
		}
		STORE.markDirty();
		return received;
	}

	public static Treasury pool() {
		return Treasury.account("exchange_pool");
	}

	public static Treasury broker(Listing listing) {
		return MarketMakerService.npcAccount(listing.crypto() ? MarketMakerService.NYX : MarketMakerService.HALDEN);
	}

	public static int held(UUID player, String symbol) {
		Position position = position(player, symbol);
		return position == null ? 0 : position.shares;
	}

	public static Position position(UUID player, String symbol) {
		Map<String, Position> mine = STORE.get().positions.get(player);
		return mine == null ? null : mine.get(symbol);
	}

	public static Map<String, Position> positions(UUID player) {
		return STORE.get().positions.getOrDefault(player, Map.of());
	}

	/** Shares the broker will still trade on this side today. Halved while its capital is below a fifth of its start. */
	public static int dailyLeft(Listing listing, boolean playerBuys) {
		long capital = listing.crypto() ? MarketMakerService.NYX_CAPITAL : MarketMakerService.HALDEN_CAPITAL;
		int cap = listing.crypto() ? CRYPTO_DAILY_COINS : STOCK_DAILY_SHARES;
		if (broker(listing).balance() < capital / 5) {
			cap /= 2;
		}
		return Math.max(0, cap - STORE.get().traded.getOrDefault(key(listing, playerBuys), 0));
	}

	/** What a buy of {@code shares} would cost right now, after the position and daily limits. Changes nothing. */
	public static Trade quoteBuy(UUID player, String symbol, int shares) {
		Listing listing = Listings.get(symbol);
		long purse = Coins.purse(player);
		// The market reads a budget of 0 as no budget at all, so an empty purse asks for no shares.
		int allowed = purse <= 0 ? 0 : Math.min(shares, dailyLeft(listing, true));
		return MarketMakerService.stocks().quoteBuy(symbol, allowed, held(player, symbol), purse);
	}

	public static Trade quoteSell(UUID player, String symbol, int shares) {
		Listing listing = Listings.get(symbol);
		return MarketMakerService.stocks().quoteSell(symbol, sellLimit(listing, player, shares), held(player, symbol));
	}

	public static Outcome buy(UUID player, String symbol, int shares) {
		if (halted) {
			return Outcome.fail("The Exchange is closed.");
		}
		Listing listing = Listings.get(symbol);
		StockMarket market = MarketMakerService.stocks();
		if (held(player, symbol) >= market.ticker(symbol).maxPosition) {
			return Outcome.fail("You already hold the most allowed: " + market.ticker(symbol).maxPosition + ".");
		}
		int allowed = Math.min(shares, dailyLeft(listing, true));
		if (allowed <= 0) {
			return Outcome.fail("The broker has sold all it will today.");
		}
		long purse = Coins.purse(player);
		if (purse <= 0) {
			return Outcome.fail("You cannot afford a single share.");
		}
		Trade trade = market.buy(symbol, allowed, held(player, symbol), purse);
		if (trade.shares() == 0) {
			return Outcome.fail("You cannot afford a single share.");
		}
		long gross = trade.coins() - trade.fee();
		if (!broker(listing).collectFrom(player, gross, Reason.STOCKS, "buy " + symbol)) {
			throw new IllegalStateException("Purse changed during a stock trade");
		}
		if (!pool().collectFrom(player, trade.fee(), Reason.STOCKS, "fee " + symbol)) {
			// The first leg is paid already. Give it back before failing, or the coins are gone with no shares to show for them.
			broker(listing).payTo(player, gross, Reason.STOCKS, "buy " + symbol + " undone");
			throw new IllegalStateException("Purse changed during a stock trade");
		}
		Position position = STORE.get().positions.computeIfAbsent(player, id -> new HashMap<>()).computeIfAbsent(symbol, id -> new Position());
		position.shares += trade.shares();
		position.cost += trade.coins();
		STORE.get().traded.merge(key(listing, true), trade.shares(), Integer::sum);
		STORE.markDirty();
		return new Outcome(null, trade.shares(), trade.coins(), trade.fee());
	}

	public static Outcome sell(UUID player, String symbol, int shares) {
		if (halted) {
			return Outcome.fail("The Exchange is closed.");
		}
		Listing listing = Listings.get(symbol);
		int held = held(player, symbol);
		int allowed = sellLimit(listing, player, shares);
		if (held <= 0) {
			return Outcome.fail("You hold none.");
		}
		if (allowed <= 0) {
			return Outcome.fail("The broker cannot buy more today.");
		}
		Trade trade = MarketMakerService.stocks().sell(symbol, allowed, held);
		if (trade.shares() == 0 || !broker(listing).payTo(player, trade.coins(), Reason.STOCKS, "sell " + symbol)) {
			throw new IllegalStateException("Broker changed during a stock trade");
		}
		// The player has the coins now, so the shares go whatever happens to the fee. A broker that cannot cover it skips it.
		if (!broker(listing).transferTo(pool(), trade.fee(), Reason.STOCKS, "fee " + symbol)) {
			com.civilcraft.CivilCraft.LOGGER.warn("The broker for {} could not pay the fee of {} coins on a sale", symbol, trade.fee());
		}
		Position position = position(player, symbol);
		long costOut = position.cost * trade.shares() / position.shares;
		position.shares -= trade.shares();
		position.cost -= costOut;
		if (position.shares == 0) {
			STORE.get().positions.get(player).remove(symbol);
		}
		STORE.get().traded.merge(key(listing, false), trade.shares(), Integer::sum);
		STORE.markDirty();
		return new Outcome(null, trade.shares(), trade.coins(), trade.fee());
	}

	/** Weekly: yield times price per share, paid from the fee pool only, scaled down together if the pool is short. */
	public static long payDividends() {
		StockMarket market = MarketMakerService.stocks();
		double owed = 0;
		for (Map<String, Position> mine : STORE.get().positions.values()) {
			for (Map.Entry<String, Position> entry : mine.entrySet()) {
				owed += entry.getValue().shares * market.ticker(entry.getKey()).price * Listings.get(entry.getKey()).weeklyYield();
			}
		}
		if (owed < 1) {
			return 0;
		}
		double scale = Math.min(1, pool().balance() / owed);
		long paid = 0;
		for (Map.Entry<UUID, Map<String, Position>> holder : STORE.get().positions.entrySet()) {
			double due = 0;
			for (Map.Entry<String, Position> entry : holder.getValue().entrySet()) {
				due += entry.getValue().shares * market.ticker(entry.getKey()).price * Listings.get(entry.getKey()).weeklyYield();
			}
			long amount = (long) Math.floor(due * scale);
			boolean treasury = holder.getKey().equals(TREASURY);
			if (amount > 0 && (treasury ? pool().transferTo(Treasury.national(), amount, Reason.STOCKS, "dividend")
					: pool().payTo(holder.getKey(), amount, Reason.STOCKS, "dividend"))) {
				paid += amount;
			}
		}
		return paid;
	}

	public static void prune() {
		long oldest = MarketMakerService.clock.getAsLong() / 86_400_000L - 2;
		if (STORE.get().traded.keySet().removeIf(key -> Long.parseLong(key.substring(key.lastIndexOf('|') + 1)) < oldest)) {
			STORE.markDirty();
		}
	}

	private static int sellLimit(Listing listing, UUID player, int shares) {
		long price = Math.max(1, (long) Math.ceil(MarketMakerService.stocks().ticker(listing.symbol()).price));
		int affordable = (int) Math.min(Integer.MAX_VALUE, broker(listing).balance() / price);
		return Math.min(Math.min(shares, dailyLeft(listing, false)), affordable);
	}

	private static String key(Listing listing, boolean playerBuys) {
		return listing.symbol() + "|" + (playerBuys ? "buy" : "sell") + "|" + MarketMakerService.clock.getAsLong() / 86_400_000L;
	}
}
