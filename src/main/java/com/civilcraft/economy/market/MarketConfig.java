package com.civilcraft.economy.market;

/**
 * Every market tunable in one place. Units: a market step is meant to be about 10 s, a stock step
 * about 1 minute, an auction step about 1 second; the caller decides how often it actually calls them.
 *
 * The anti-arbitrage guarantee of the market maker rests on three relations between the numbers below,
 * so change them together: flowImpact <= levelStep, flowImpact <= 2 * halfSpread, and one resting fill
 * (fillRateLevels * flowImpact) well below 2 * restingEdge. The tests check the property over random play.
 */
public final class MarketConfig {
	// Order book
	public int maxOpenOrdersPerProduct = 5;
	public int maxOpenOrdersTotal = 14;
	public int recentFillsKept = 40;
	/** Tax on the proceeds of a player selling on the order book, in basis points. Rounded up. */
	public int bazaarTaxBps = 125;

	// Market maker: quotes
	/** Distance of the best quote from fair value. Players pay twice this on a round trip. */
	public double halfSpread = 0.025;
	/** Extra distance per deeper quote level; this is what makes dumping or cornering progressively costly. */
	public double levelStep = 0.02;
	public int quoteLevels = 5;
	/** Spread added per unit of recent volatility (fractional fair-value change per step). Capped at 2x halfSpread. */
	public double volatilitySpread = 3.0;
	public double volatilityDecay = 0.9;
	/** Extra spread on the side the traders are short of: low stock widens asks, a glut widens bids. Never narrows. */
	public double skewSpread = 0.04;

	// Market maker: fair value
	/** Fair value rises by this fraction per levelSize items bought from the traders (falls when sold). */
	public double flowImpact = 0.01;
	/** Share of the gap to the anchor closed each step. */
	public double reversion = 0.03;
	public double minFairFactor = 0.5;
	public double maxFairFactor = 2.0;

	// Market maker: depth and caps
	/** Coins worth of items shown per quote level when a product does not set its own size. */
	public long levelValueCoins = 25_000;
	public int minLevelSize = 2;
	public int maxLevelSize = 2_000;
	/** A trader holds at most this many level sizes of a product. */
	public double inventoryCapLevels = 6;
	/** Per player, per product, per direction: items the traders will trade with one player in one window. */
	public double windowCapLevels = 3.0;
	public int windowSteps = 360;

	// Market maker: resting player orders
	/** A resting sell is only taken at or below fair * (1 - edge), a resting buy at or above fair * (1 + edge). */
	public double restingEdge = 0.008;
	public double fillChancePerStep = 0.35;
	/** Items taken from one resting order per step, as a share of the level size. */
	public double fillRateLevels = 0.15;

	// Market maker: traders
	public long defaultTraderCoins = 2_000_000;
	/** Share of the gap to target closed per step for trader stock and coins (both directions). */
	public double restockRate = 0.002;
	/** Share of the gap to its starting capital a trader's coins close each step. Zero makes capital a hard budget that only trading changes. */
	public double coinRestockRate = 0.002;

	// Stocks (one step is about a minute)
	public double stockHalfSpread = 0.015;
	public int stockFeeBps = 50;
	/** Price moves by this fraction per `depth` shares traded. The execution price walks as far, so a same-step round trip always loses. */
	public double stockImpact = 0.005;
	public double stockMaxTradeDepths = 4.0;
	public double fundamentalSmoothing = 0.05;
	/** Value investors close this share of the log gap to the fundamental value each step. */
	public double valuePull = 0.04;
	public double momentumDecay = 0.8;
	public double momentumGain = 0.35;
	public double companyNoise = 0.004;
	public double cryptoNoise = 0.012;
	public double sentimentDecay = 0.97;
	public double sentimentNoise = 0.02;
	/** Crypto has no fundamentals: price is pulled towards base * exp(sentiment) at this rate per step. */
	public double cryptoPull = 0.02;
	public double whaleChancePerStep = 0.01;
	public double whaleMinMove = 0.03;
	public double whaleMaxMove = 0.09;
	public double maxStepMove = 0.12;
	public double companyMinFactor = 0.25;
	public double companyMaxFactor = 4.0;
	public double cryptoMinFactor = 0.1;
	public double cryptoMaxFactor = 10.0;
	public int candleSteps = 15;
	public int maxCandles = 288;
	public double newsChancePerStep = 0.004;
	public double companyNewsMax = 0.08;
	public double cryptoNewsMax = 0.15;
	/** Share of a news effect that hits at once; the rest drifts in, kept below the round-trip cost so reading the headline is not free money. */
	public double newsJump = 0.7;
	public int newsDriftSteps = 30;
	public int dividendEverySteps = 1_440;
	public double dividendYield = 0.0025;

	// Auctions (one step is about a second)
	/** Minimum raise by current bid: up to the bound in coins, raise by at least that many basis points. */
	public long[] incrementBandUpTo = {1_000, 10_000, 100_000, 1_000_000, 10_000_000, Long.MAX_VALUE};
	public int[] incrementBps = {1_000, 700, 500, 300, 200, 100};
	public int snipeWindowSteps = 30;
	public int snipeExtendSteps = 30;
	public int maxExtensions = 20;
	public int listingFeeBps = 200;
	public long minListingFee = 10;
	public int salesTaxBps = 500;
	public int collectorCount = 4;
	public double startPriceShare = 0.30;
	/** Collector valuations are fair * (1 + valuationSpread * gaussian), clamped to this range. */
	public double valuationSpread = 0.10;
	public double minValuation = 0.80;
	public double maxValuation = 1.20;
	public int collectorMinPace = 2;
	public int collectorMaxPace = 7;
	/** NPC consignment listings are priced above fair value by a premium in this range, never below. */
	public double consignmentMinPremium = 0.04;
	public double consignmentMaxPremium = 0.14;
	public int consignmentSlots = 5;
	public int consignmentLifeSteps = 8_640;
	public double consignmentRefreshChance = 0.02;
}
