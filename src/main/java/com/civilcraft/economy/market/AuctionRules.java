package com.civilcraft.economy.market;

/** Bid increments, anti-snipe timing and fee maths shared by the live event auction and the auction house. */
public final class AuctionRules {
	private AuctionRules() {
	}

	/** Smallest allowed raise on top of {@code currentBid}: a percentage that shrinks as the price band grows. */
	public static long minIncrement(MarketConfig cfg, long currentBid) {
		int bps = cfg.incrementBps[cfg.incrementBps.length - 1];
		for (int i = 0; i < cfg.incrementBandUpTo.length; i++) {
			if (currentBid <= cfg.incrementBandUpTo[i]) {
				bps = cfg.incrementBps[i];
				break;
			}
		}
		return Math.max(1, (currentBid * bps + 9_999) / 10_000);
	}

	/** The lowest bid that is currently accepted: the start price for the first bid, then bid plus increment. */
	public static long minNextBid(MarketConfig cfg, long startPrice, long currentBid) {
		return currentBid <= 0 ? startPrice : currentBid + minIncrement(cfg, currentBid);
	}

	/**
	 * Closing time after a bid at {@code bidStep}. A bid in the last snipeWindowSteps pushes the end out to
	 * snipeExtendSteps after the bid, at most maxExtensions times, so a last-second bid cannot win unanswered
	 * but a lot cannot be dragged out for ever either.
	 */
	public static long extendedEnd(MarketConfig cfg, long endStep, long bidStep, int extensionsUsed) {
		if (extensionsUsed < cfg.maxExtensions && bidStep >= endStep - cfg.snipeWindowSteps) {
			return Math.max(endStep, bidStep + cfg.snipeExtendSteps);
		}
		return endStep;
	}

	/** Fee for listing at the asking price, rounded up, never below {@code minFee}. */
	public static long listingFee(long price, int feeBps, long minFee) {
		return Math.max(minFee, (price * feeBps + 9_999) / 10_000);
	}

	/** Tax on a sale, rounded up so the seller never gains from rounding. */
	public static long salesTax(long price, int taxBps) {
		return (price * taxBps + 9_999) / 10_000;
	}

	public static long sellerProceeds(long price, int taxBps) {
		return price - salesTax(price, taxBps);
	}
}
