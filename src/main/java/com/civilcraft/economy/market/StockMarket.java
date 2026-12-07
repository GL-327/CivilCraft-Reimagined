package com.civilcraft.economy.market;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

/**
 * A handful of tickers whose prices follow named input signals blended with simulated trader types, plus the
 * rules for players trading against the market.
 *
 * Signals are activity ratios where 1.0 is normal (2.0 = twice the usual slayer kills, war state 1.0 = peace);
 * a ticker's fundamental value is its base price times (1 + sum of weight * (signal - 1)). Each step a price moves by
 * value investors pulling it towards the fundamental (companies) or towards a sentiment level (crypto), momentum
 * traders chasing the recent trend, noise traders, whales (crypto only) and any running news drift.
 *
 * Players never get a free round trip: they buy at price * (1 + halfSpread), the execution price walks up with the
 * size of the trade, the price then moves by stockImpact per `depth` shares, and a fee applies. The walk is as steep
 * as the push, so a sell that follows a buy in the same step always receives less than the buy cost, whatever the size.
 */
public final class StockMarket {
	public static final class Candle {
		public long startStep;
		public long open;
		public long high;
		public long low;
		public long close;
		/** Shares traded by players. */
		public long volume;
	}

	public static final class Ticker {
		public String symbol;
		public String name;
		public boolean crypto;
		public boolean paysDividend;
		public long basePrice;
		/** Shares that move the price by stockImpact: the unit of market depth. */
		public int depth;
		/** Most shares one player may hold. */
		public int maxPosition;
		/** Half-spread and fee of this ticker; zero means the config default. */
		public double halfSpread;
		public int feeBps;
		public Map<String, Double> weights = new LinkedHashMap<>();
		public double price;
		public double fundamental;
		public double trend;
		public double sentiment;
		public double newsDrift;
		public int newsDriftLeft;
		public List<Candle> candles = new ArrayList<>();
		public Candle forming;

		/** How strongly the named signal moves this ticker; negative weights fall when the signal rises. */
		public Ticker weight(String signal, double weight) {
			weights.put(signal, weight);
			return this;
		}
	}

	public static final class ScheduledNews {
		public long step;
		public String symbol;
		public String headline;
		/** Total price effect as a fraction, e.g. 0.06 for +6%. */
		public double effect;
	}

	public static final class NewsItem {
		public long step;
		public String symbol;
		public String headline;
	}

	/** Something the caller should announce or pay out: a headline, or a dividend per share when {@code dividendPerShare > 0}. */
	public record Event(String symbol, String headline, long dividendPerShare) {
	}

	/** Result of a player trade: shares actually traded and coins paid (buy, fee included) or received (sell, after fee). */
	public record Trade(boolean buy, int shares, long coins, long fee) {
	}

	private static final String[] GOOD_NEWS = {
		"%s posts a record quarter", "%s wins a large supply contract", "%s announces an expansion", "Analysts upgrade %s"
	};
	private static final String[] BAD_NEWS = {
		"%s hit by a supply shortage", "%s faces an inquiry", "Investors sell %s after a weak outlook", "%s delays a major project"
	};
	private static final String[] GOOD_COIN_NEWS = {
		"Whales are accumulating %s", "%s trading volume surges", "A big merchant now accepts %s"
	};
	private static final String[] BAD_COIN_NEWS = {
		"Exploit rumours shake %s", "An exchange outage hits %s", "Traders flee %s"
	};

	public List<Ticker> tickers = new ArrayList<>();
	public List<ScheduledNews> scheduled = new ArrayList<>();
	/** Most recent headlines, oldest first. */
	public List<NewsItem> news = new ArrayList<>();
	private transient MarketConfig cfg;

	public StockMarket(MarketConfig cfg) {
		this.cfg = cfg;
	}

	/** Re-attaches the config after loading saved state. */
	public void bind(MarketConfig cfg) {
		this.cfg = cfg;
	}

	/** Four companies and two coins wired to the signals the rest of the mod can provide. */
	public static StockMarket withDefaultTickers(MarketConfig cfg) {
		StockMarket market = new StockMarket(cfg);
		market.addTicker("GRVS", "Gravemark Salvage", false, false, 800, 40, 600)
				.weight("slayer_kills", 0.5).weight("bazaar_volume", 0.1);
		market.addTicker("VLTL", "Vaultline Bank", false, true, 1_500, 30, 400)
				.weight("bank_reserves", 0.7);
		market.addTicker("HRTH", "Hearthfield Trading", false, true, 1_200, 30, 500)
				.weight("settlement_output", 0.6).weight("bazaar_volume", 0.2).weight("war_state", -0.2);
		market.addTicker("IRNW", "Ironwake Arms", false, false, 2_000, 25, 300)
				.weight("war_state", 0.5).weight("slayer_kills", 0.2);
		market.addTicker("EMBR", "Emberchain", true, false, 500, 80, 2_000)
				.weight("bazaar_volume", 0.3);
		market.addTicker("NTHR", "Nethercoin", true, false, 250, 120, 4_000)
				.weight("slayer_kills", 0.2).weight("war_state", 0.1);
		return market;
	}

	public Ticker addTicker(String symbol, String name, boolean crypto, boolean paysDividend, long basePrice, int depth,
			int maxPosition) {
		if (basePrice < 10 || depth < 1 || maxPosition < 1 || ticker(symbol) != null) {
			throw new IllegalArgumentException("Bad ticker " + symbol);
		}
		Ticker ticker = new Ticker();
		ticker.symbol = symbol;
		ticker.name = name;
		ticker.crypto = crypto;
		ticker.paysDividend = paysDividend && !crypto;
		ticker.basePrice = basePrice;
		ticker.depth = depth;
		ticker.maxPosition = maxPosition;
		ticker.price = basePrice;
		ticker.fundamental = basePrice;
		ticker.forming = newCandle(0, basePrice);
		tickers.add(ticker);
		return ticker;
	}

	public Ticker ticker(String symbol) {
		for (Ticker ticker : tickers) {
			if (ticker.symbol.equals(symbol)) {
				return ticker;
			}
		}
		return null;
	}

	public void scheduleNews(long step, String symbol, String headline, double effect) {
		ScheduledNews item = new ScheduledNews();
		item.step = step;
		item.symbol = symbol;
		item.headline = headline;
		item.effect = effect;
		scheduled.add(item);
	}

	/** Closed candles plus the one still forming, oldest first. */
	public List<Candle> history(String symbol) {
		Ticker ticker = require(symbol);
		List<Candle> result = new ArrayList<>(ticker.candles);
		result.add(ticker.forming);
		return result;
	}

	public long price(String symbol) {
		return Math.round(require(symbol).price);
	}

	/** What one share costs right now before size effects and fee. */
	public long askPrice(String symbol) {
		Ticker t = require(symbol);
		return (long) Math.ceil(t.price * (1 + spread(t)));
	}

	public long bidPrice(String symbol) {
		Ticker t = require(symbol);
		return (long) Math.floor(t.price * (1 - spread(t)));
	}

	/**
	 * Buys up to {@code shares}, limited by the position limit ({@code held} is what the player already owns), the
	 * per-trade size limit and, when {@code maxSpend > 0}, the budget. Returns what was actually bought and paid.
	 */
	public Trade buy(String symbol, int shares, int held, long maxSpend) {
		Trade trade = quoteBuy(symbol, shares, held, maxSpend);
		if (trade.shares() > 0) {
			Ticker t = require(symbol);
			move(t, trade.shares(), t.price * (1 + cfg.stockImpact * trade.shares() / t.depth));
		}
		return trade;
	}

	/** What {@link #buy} would do right now, without doing it. */
	public Trade quoteBuy(String symbol, int shares, int held, long maxSpend) {
		Ticker t = require(symbol);
		int count = Math.min(Math.min(shares, t.maxPosition - held), maxTrade(t));
		if (maxSpend > 0) {
			int low = 0;
			int high = Math.max(count, 0);
			while (low < high) {
				int mid = (low + high + 1) / 2;
				long gross = buyCost(t, mid);
				if (gross + fee(t, gross) <= maxSpend) {
					low = mid;
				} else {
					high = mid - 1;
				}
			}
			count = low;
		}
		if (count <= 0) {
			return new Trade(true, 0, 0, 0);
		}
		long gross = buyCost(t, count);
		long fee = fee(t, gross);
		return new Trade(true, count, gross + fee, fee);
	}

	/** Sells up to {@code shares} of the {@code held} amount; the price falls with the size of the sale. */
	public Trade sell(String symbol, int shares, int held) {
		Trade trade = quoteSell(symbol, shares, held);
		if (trade.shares() > 0) {
			Ticker t = require(symbol);
			move(t, trade.shares(), t.price * (1 - cfg.stockImpact * trade.shares() / t.depth));
		}
		return trade;
	}

	/** What {@link #sell} would do right now, without doing it. */
	public Trade quoteSell(String symbol, int shares, int held) {
		Ticker t = require(symbol);
		int count = Math.min(Math.min(shares, held), maxTrade(t));
		if (count <= 0) {
			return new Trade(false, 0, 0, 0);
		}
		long gross = (long) Math.floor(count * t.price * (1 - spread(t)) * (1 - cfg.stockImpact * count / t.depth));
		long fee = fee(t, gross);
		return new Trade(false, count, gross - fee, fee);
	}

	/**
	 * Advances every ticker one step. {@code signals} maps signal name to its current ratio (missing = 1.0).
	 * Returns headlines to announce and dividends to pay to holders.
	 */
	public List<Event> step(long step, Map<String, Double> signals, RandomGenerator rng) {
		List<Event> events = new ArrayList<>();
		fireScheduledNews(step, events);
		if (rng.nextDouble() < cfg.newsChancePerStep) {
			randomNews(step, rng, events);
		}
		for (Ticker t : tickers) {
			double ratio = t.crypto ? stepCrypto(t, signals, rng) : stepCompany(t, signals);
			double move = ratio + noiseAndWhales(t, rng) + (t.newsDriftLeft > 0 ? t.newsDrift : 0);
			if (t.newsDriftLeft > 0 && --t.newsDriftLeft == 0) {
				t.newsDrift = 0;
			}
			move += cfg.momentumGain * t.trend;
			move = Math.max(-cfg.maxStepMove, Math.min(cfg.maxStepMove, move));
			t.trend = cfg.momentumDecay * t.trend + (1 - cfg.momentumDecay) * move;
			t.price = clamp(t, t.price * Math.exp(move));
			record(t, step);
			if (t.paysDividend && step > 0 && step % cfg.dividendEverySteps == 0) {
				long perShare = (long) Math.floor(t.price * cfg.dividendYield);
				if (perShare > 0) {
					events.add(new Event(t.symbol, t.name + " pays a dividend", perShare));
				}
			}
		}
		return events;
	}

	/** Value investors: pull towards the fundamental value that the signals imply. */
	private double stepCompany(Ticker t, Map<String, Double> signals) {
		double target = t.basePrice * (1 + signalPush(t, signals));
		target = Math.max(t.basePrice * 0.4, Math.min(t.basePrice * 2.5, target));
		t.fundamental += (target - t.fundamental) * cfg.fundamentalSmoothing;
		return cfg.valuePull * Math.log(t.fundamental / t.price);
	}

	/** Crypto: sentiment wanders around a signal-driven mean and the price chases base * exp(sentiment). */
	private double stepCrypto(Ticker t, Map<String, Double> signals, RandomGenerator rng) {
		double mean = signalPush(t, signals);
		t.sentiment = cfg.sentimentDecay * t.sentiment + (1 - cfg.sentimentDecay) * mean
				+ cfg.sentimentNoise * rng.nextGaussian();
		t.fundamental = t.basePrice * Math.exp(t.sentiment);
		return cfg.cryptoPull * Math.log(t.fundamental / t.price);
	}

	private double signalPush(Ticker t, Map<String, Double> signals) {
		double push = 0;
		for (Map.Entry<String, Double> weight : t.weights.entrySet()) {
			push += weight.getValue() * (signals.getOrDefault(weight.getKey(), 1.0) - 1);
		}
		return push;
	}

	/** Noise traders for everyone; whales for crypto, who occasionally make a large move and sway sentiment with it. */
	private double noiseAndWhales(Ticker t, RandomGenerator rng) {
		double move = (t.crypto ? cfg.cryptoNoise : cfg.companyNoise) * rng.nextGaussian();
		if (t.crypto && rng.nextDouble() < cfg.whaleChancePerStep) {
			double size = cfg.whaleMinMove + rng.nextDouble() * (cfg.whaleMaxMove - cfg.whaleMinMove);
			double whale = rng.nextBoolean() ? size : -size;
			t.sentiment += whale * 0.5;
			move += whale;
		}
		return move;
	}

	private void fireScheduledNews(long step, List<Event> events) {
		for (int i = scheduled.size() - 1; i >= 0; i--) {
			ScheduledNews item = scheduled.get(i);
			if (item.step <= step) {
				scheduled.remove(i);
				Ticker t = ticker(item.symbol);
				if (t != null) {
					announce(t, step, item.headline, item.effect, events);
				}
			}
		}
	}

	private void randomNews(long step, RandomGenerator rng, List<Event> events) {
		if (tickers.isEmpty()) {
			return;
		}
		Ticker t = tickers.get(rng.nextInt(tickers.size()));
		boolean good = rng.nextBoolean();
		String[] pool = t.crypto ? (good ? GOOD_COIN_NEWS : BAD_COIN_NEWS) : (good ? GOOD_NEWS : BAD_NEWS);
		double size = (0.3 + 0.7 * rng.nextDouble()) * (t.crypto ? cfg.cryptoNewsMax : cfg.companyNewsMax);
		announce(t, step, pool[rng.nextInt(pool.length)].formatted(t.name), good ? size : -size, events);
	}

	/** Most of the effect lands at once so reading the headline is not free money; the rest drifts in. */
	private void announce(Ticker t, long step, String headline, double effect, List<Event> events) {
		t.price = clamp(t, t.price * (1 + effect * cfg.newsJump));
		t.newsDrift += effect * (1 - cfg.newsJump) / cfg.newsDriftSteps;
		t.newsDriftLeft = cfg.newsDriftSteps;
		NewsItem item = new NewsItem();
		item.step = step;
		item.symbol = t.symbol;
		item.headline = headline;
		news.add(item);
		if (news.size() > 20) {
			news.remove(0);
		}
		events.add(new Event(t.symbol, headline, 0));
	}

	private double clamp(Ticker t, double price) {
		double min = t.basePrice * (t.crypto ? cfg.cryptoMinFactor : cfg.companyMinFactor);
		double max = t.basePrice * (t.crypto ? cfg.cryptoMaxFactor : cfg.companyMaxFactor);
		return Math.max(min, Math.min(max, price));
	}

	private int maxTrade(Ticker t) {
		return Math.max(1, (int) (t.depth * cfg.stockMaxTradeDepths));
	}

	/** Rounded up: the average execution price is the ask times the walk, which rises with the size of the trade. */
	private long buyCost(Ticker t, int count) {
		return (long) Math.ceil(count * t.price * (1 + spread(t)) * (1 + cfg.stockImpact * count / t.depth));
	}

	private long fee(Ticker t, long gross) {
		return (gross * (t.feeBps > 0 ? t.feeBps : cfg.stockFeeBps) + 9_999) / 10_000;
	}

	private double spread(Ticker t) {
		return t.halfSpread > 0 ? t.halfSpread : cfg.stockHalfSpread;
	}

	private void move(Ticker t, int shares, double newPrice) {
		t.price = clamp(t, newPrice);
		t.forming.volume += shares;
		long rounded = Math.round(t.price);
		t.forming.high = Math.max(t.forming.high, rounded);
		t.forming.low = Math.min(t.forming.low, rounded);
		t.forming.close = rounded;
	}

	private void record(Ticker t, long step) {
		long rounded = Math.round(t.price);
		if (step - t.forming.startStep >= cfg.candleSteps) {
			t.candles.add(t.forming);
			if (t.candles.size() > cfg.maxCandles) {
				t.candles.remove(0);
			}
			t.forming = newCandle(step, rounded);
			return;
		}
		t.forming.high = Math.max(t.forming.high, rounded);
		t.forming.low = Math.min(t.forming.low, rounded);
		t.forming.close = rounded;
	}

	private static Candle newCandle(long step, long price) {
		Candle candle = new Candle();
		candle.startStep = step;
		candle.open = price;
		candle.high = price;
		candle.low = price;
		candle.close = price;
		return candle;
	}

	private Ticker require(String symbol) {
		Ticker ticker = ticker(symbol);
		if (ticker == null) {
			throw new IllegalArgumentException("Unknown ticker " + symbol);
		}
		return ticker;
	}
}
