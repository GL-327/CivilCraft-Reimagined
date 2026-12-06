package com.civilcraft.economy.market;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.economy.market.StockMarket.Candle;
import com.civilcraft.economy.market.StockMarket.Event;
import com.civilcraft.economy.market.StockMarket.Ticker;
import com.civilcraft.economy.market.StockMarket.Trade;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class StockMarketTest {
	private static final Map<String, Double> NORMAL = Map.of();

	private final MarketConfig cfg = new MarketConfig();

	private StockMarket market() {
		return StockMarket.withDefaultTickers(cfg);
	}

	@Test
	void pricesStayInsideTheirBoundsOverAVeryLongRunEvenUnderExtremeSignals() {
		StockMarket market = market();
		Random rng = new Random(99);
		for (int step = 1; step <= 200_000; step++) {
			Map<String, Double> signals = new HashMap<>();
			if (step % 500 < 250) {
				for (String name : List.of("slayer_kills", "bank_reserves", "settlement_output", "bazaar_volume", "war_state")) {
					signals.put(name, step % 1_000 < 500 ? 8.0 : 0.0);
				}
			}
			market.step(step, signals, rng);
			for (Ticker t : market.tickers) {
				double min = t.basePrice * (t.crypto ? cfg.cryptoMinFactor : cfg.companyMinFactor);
				double max = t.basePrice * (t.crypto ? cfg.cryptoMaxFactor : cfg.companyMaxFactor);
				assertTrue(t.price >= min && t.price <= max, t.symbol + " left its bounds: " + t.price);
				assertTrue(Math.round(t.price) >= 1);
			}
		}
	}

	@Test
	void sameSeedSameSeries() {
		assertEquals(series(5, NORMAL), series(5, NORMAL));
		assertTrue(!series(5, NORMAL).equals(series(6, NORMAL)));
	}

	private List<Long> series(int seed, Map<String, Double> signals) {
		StockMarket market = market();
		Random rng = new Random(seed);
		List<Long> prices = new ArrayList<>();
		for (int step = 1; step <= 2_000; step++) {
			market.step(step, signals, rng);
			for (Ticker t : market.tickers) {
				prices.add(Math.round(t.price));
			}
		}
		return prices;
	}

	@Test
	void priceFollowsItsSignalsInTheRightDirection() {
		for (String symbol : List.of("GRVS", "VLTL", "HRTH", "IRNW", "EMBR", "NTHR")) {
			StockMarket probe = market();
			String signal = probe.ticker(symbol).weights.entrySet().stream()
					.max((a, b) -> Double.compare(Math.abs(a.getValue()), Math.abs(b.getValue()))).orElseThrow().getKey();
			double sign = Math.signum(probe.ticker(symbol).weights.get(signal));
			double base = meanPrice(symbol, Map.of(), 3);
			double raised = meanPrice(symbol, Map.of(signal, 2.0), 3);
			double lowered = meanPrice(symbol, Map.of(signal, 0.2), 3);
			if (sign > 0) {
				assertTrue(raised > base * 1.03 && lowered < base * 0.97, symbol + " ignores " + signal);
			} else {
				assertTrue(raised < base * 0.97 && lowered > base * 1.03, symbol + " ignores " + signal);
			}
		}
	}

	/** Average price over the second half of a run, with the same noise seed for every signal setting. */
	private double meanPrice(String symbol, Map<String, Double> signals, int seed) {
		StockMarket market = market();
		Random rng = new Random(seed);
		double total = 0;
		int count = 0;
		for (int step = 1; step <= 3_000; step++) {
			market.step(step, signals, rng);
			if (step > 1_500) {
				total += market.ticker(symbol).price;
				count++;
			}
		}
		return total / count;
	}

	@Test
	void theSeriesLooksAliveWithTrendsPullbacksAndSpikes() {
		StockMarket market = market();
		Random rng = new Random(2);
		double biggestCoinMove = 0;
		Map<String, Double> low = new HashMap<>();
		Map<String, Double> high = new HashMap<>();
		double[] previous = new double[market.tickers.size()];
		for (int i = 0; i < previous.length; i++) {
			previous[i] = market.tickers.get(i).price;
		}
		int ups = 0;
		int downs = 0;
		for (int step = 1; step <= 10_000; step++) {
			market.step(step, step / 2_000 % 2 == 0 ? low : high, rng);
			for (int i = 0; i < previous.length; i++) {
				Ticker t = market.tickers.get(i);
				double move = Math.log(t.price / previous[i]);
				if (t.crypto) {
					biggestCoinMove = Math.max(biggestCoinMove, Math.abs(move));
				}
				if (i == 0) {
					ups += move > 0 ? 1 : 0;
					downs += move < 0 ? 1 : 0;
				}
				previous[i] = t.price;
			}
		}
		assertTrue(biggestCoinMove > 0.04, "crypto needs the occasional spike, biggest " + biggestCoinMove);
		assertTrue(ups > 3_000 && downs > 3_000, "both directions should happen: " + ups + " up, " + downs + " down");
		List<Candle> candles = market.history("GRVS");
		assertEquals(cfg.maxCandles + 1, candles.size());
		for (Candle candle : candles) {
			assertTrue(candle.low <= candle.open && candle.low <= candle.close);
			assertTrue(candle.high >= candle.open && candle.high >= candle.close);
		}
		double min = Double.MAX_VALUE;
		double max = 0;
		for (Candle candle : candles) {
			min = Math.min(min, candle.low);
			max = Math.max(max, candle.high);
		}
		assertTrue(max / min > 1.05, "the chart should move");
	}

	@Test
	void aRoundTripInTheSameStepAlwaysLosesWhateverTheSizes() {
		for (int seed = 0; seed < 3_000; seed++) {
			Random rng = new Random(seed);
			StockMarket market = market();
			Ticker t = market.tickers.get(rng.nextInt(market.tickers.size()));
			// Let the price wander a little first so the test does not only see the opening price.
			for (int step = 1; step <= rng.nextInt(50); step++) {
				market.step(step, NORMAL, rng);
			}
			long coins = 100_000_000;
			long start = coins;
			int held = 40;
			int startHeld = held;
			for (int op = 0; op < 30; op++) {
				if (rng.nextBoolean()) {
					Trade trade = market.buy(t.symbol, 1 + rng.nextInt(t.depth * 5), held, rng.nextInt(4) == 0 ? 1 + rng.nextInt(2_000_000) : 0);
					coins -= trade.coins();
					held += trade.shares();
				} else {
					Trade trade = market.sell(t.symbol, 1 + rng.nextInt(t.depth * 5), held);
					coins += trade.coins();
					held -= trade.shares();
				}
			}
			while (held != startHeld) {
				Trade trade = held > startHeld ? market.sell(t.symbol, held - startHeld, held) : market.buy(t.symbol, startHeld - held, held, 0);
				coins += trade.buy() ? -trade.coins() : trade.coins();
				held += trade.buy() ? trade.shares() : -trade.shares();
			}
			assertTrue(coins <= start, "seed " + seed + " made " + (coins - start));
		}
	}

	@Test
	void tradingAcrossRandomGapsLosesOnAverage() {
		double total = 0;
		int players = 400;
		for (int seed = 0; seed < players; seed++) {
			Random rng = new Random(seed);
			StockMarket market = market();
			Ticker t = market.tickers.get(rng.nextInt(market.tickers.size()));
			long coins = 100_000_000;
			long start = coins;
			int held = 0;
			for (int step = 1; step <= 300; step++) {
				market.step(step, NORMAL, rng);
				if (rng.nextInt(10) == 0) {
					if (rng.nextBoolean()) {
						Trade trade = market.buy(t.symbol, 1 + rng.nextInt(t.depth * 3), held, 0);
						coins -= trade.coins();
						held += trade.shares();
					} else {
						Trade trade = market.sell(t.symbol, 1 + rng.nextInt(t.depth * 3), held);
						coins += trade.coins();
						held -= trade.shares();
					}
				}
			}
			coins += market.sell(t.symbol, held, held).coins();
			total += coins - start;
		}
		assertTrue(total / players < 0, "average result " + total / players);
	}

	@Test
	void buyingPushesThePriceUpSellingDownAndSizeIsLimited() {
		StockMarket market = market();
		Ticker t = market.ticker("VLTL");
		long before = market.price("VLTL");
		Trade buy = market.buy("VLTL", 1_000_000, 0, 0);
		assertEquals((int) (t.depth * cfg.stockMaxTradeDepths), buy.shares());
		assertTrue(market.price("VLTL") > before);
		assertTrue(buy.coins() > buy.shares() * before);
		assertTrue(buy.fee() > 0);
		long afterBuy = market.price("VLTL");
		market.sell("VLTL", buy.shares(), buy.shares());
		assertTrue(market.price("VLTL") < afterBuy);
		assertTrue(market.askPrice("VLTL") > market.price("VLTL") && market.bidPrice("VLTL") < market.price("VLTL"));
	}

	@Test
	void positionLimitAndBudgetAreRespected() {
		StockMarket market = market();
		Ticker t = market.ticker("GRVS");
		assertEquals(0, market.buy("GRVS", 10, t.maxPosition, 0).shares());
		assertEquals(5, market.buy("GRVS", 10, t.maxPosition - 5, 0).shares());
		assertEquals(0, market.sell("GRVS", 10, 0).shares());
		Trade capped = market.buy("GRVS", 30, 0, 10_000);
		assertTrue(capped.coins() <= 10_000 && capped.shares() > 0 && capped.shares() < 30);
		assertEquals(0, market.buy("GRVS", 5, 0, 100).shares());
	}

	@Test
	void newsMovesThePriceInItsDirectionButMostlyAtOnce() {
		StockMarket market = market();
		Random rng = new Random(1);
		market.scheduleNews(5, "IRNW", "Ironwake lands a royal contract", 0.10);
		market.scheduleNews(5, "GRVS", "Gravemark loses its main vein", -0.10);
		for (int step = 1; step <= 4; step++) {
			market.step(step, NORMAL, rng);
		}
		double irnBefore = market.ticker("IRNW").price;
		double grvBefore = market.ticker("GRVS").price;
		List<Event> events = market.step(5, NORMAL, rng);
		assertTrue(events.stream().anyMatch(e -> e.headline().equals("Ironwake lands a royal contract") && e.dividendPerShare() == 0));
		assertTrue(market.ticker("IRNW").price > irnBefore * 1.05);
		assertTrue(market.ticker("GRVS").price < grvBefore * 0.95);
		assertEquals(2, market.news.size());
		// The scheduled items fire once.
		assertTrue(market.scheduled.isEmpty());
	}

	@Test
	void randomNewsHappensAndDividendsOnlyForFlaggedTickers() {
		StockMarket market = market();
		Random rng = new Random(12);
		int headlines = 0;
		Map<String, Long> dividends = new HashMap<>();
		for (int step = 1; step <= 6 * cfg.dividendEverySteps; step++) {
			for (Event event : market.step(step, NORMAL, rng)) {
				if (event.dividendPerShare() > 0) {
					dividends.merge(event.symbol(), 1L, Long::sum);
				} else {
					headlines++;
				}
			}
		}
		assertTrue(headlines > 10, "headlines " + headlines);
		assertEquals(Map.of("VLTL", 6L, "HRTH", 6L), dividends);
		assertTrue(market.news.size() <= 20);
	}
}
